param(
    [ValidateSet('Check', 'Setup', 'Test', 'Demo')]
    [string]$Action = 'Check'
)

$ErrorActionPreference = 'Stop'
$OutputEncoding = [System.Text.UTF8Encoding]::new($false)

function Initialize-SkillSwapSecrets {
    $folder = Join-Path $env:LOCALAPPDATA 'SkillSwap\mysql'
    $paths = @((Join-Path $folder 'local.txt'), (Join-Path $folder 'root.txt'))
    $existing = @($paths | Where-Object { Test-Path -LiteralPath $_ -PathType Leaf })
    if ($existing.Count -eq 2) { return }

    $volumes = docker volume ls --format '{{.Name}}'
    if ($LASTEXITCODE -ne 0) { throw 'Docker indisponible.' }
    if ($existing.Count -gt 0 -or $volumes -contains 'skillswap_donnees_mysql') {
        throw "Secrets incomplets. Restaurer local.txt et root.txt dans $folder."
    }

    [System.IO.Directory]::CreateDirectory($folder) | Out-Null
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        foreach ($path in $paths) {
            $bytes = [byte[]]::new(32)
            $rng.GetBytes($bytes)
            $data = [Text.Encoding]::ASCII.GetBytes([Convert]::ToBase64String($bytes))
            $file = [IO.File]::Open($path, [IO.FileMode]::CreateNew)
            try { $file.Write($data, 0, $data.Length) } finally { $file.Dispose() }
        }
    } finally { $rng.Dispose() }
}

function Invoke-SkillSwapSql([string]$Sql) {
    $client = 'exec mysql --default-character-set=utf8mb4 --user=skillswap_local --batch skillswap'
    if ($Action -eq 'Test') {
        $Sql | docker exec -i $testId sh -c ('export MYSQL_PWD=$MYSQL_PASSWORD; ' + $client)
    } else {
        $Sql | docker compose exec -T mysql sh -c ('export MYSQL_PWD=$(cat /run/secrets/mysql_local); ' + $client)
    }
    if ($LASTEXITCODE -ne 0) { throw 'Echec de la commande MySQL.' }
}

function Import-SkillSwapDemo {
    foreach ($script in 'schema.sql', 'migration_08.sql', 'migration_10.sql', 'migration_11.sql', 'migration_12.sql', 'seed.sql') {
        Invoke-SkillSwapSql (Get-Content -LiteralPath $script -Raw -Encoding UTF8)
    }
}

Push-Location $PSScriptRoot
$testId = $null
try {
    if ($Action -eq 'Setup') {
        Initialize-SkillSwapSecrets
        docker compose up -d --wait mysql
        if ($LASTEXITCODE -ne 0) { throw 'Demarrage de MySQL impossible.' }
        Import-SkillSwapDemo
    } elseif ($Action -eq 'Demo') {
        Invoke-SkillSwapSql (Get-Content demo_seance.sql -Raw -Encoding UTF8)
    } elseif ($Action -eq 'Test') {
        # Port local aleatoire et stockage temporaire, sans le volume de developpement.
        $secretTest = [guid]::NewGuid().ToString('N')
        $settings = @(
            '--rm', '-d', '-p', '127.0.0.1::3306', '--tmpfs', '/var/lib/mysql',
            '-e', 'MYSQL_RANDOM_ROOT_PASSWORD=yes', '-e', 'MYSQL_DATABASE=skillswap',
            '-e', 'MYSQL_USER=skillswap_local', '-e', "MYSQL_PASSWORD=$secretTest"
        )
        $testId = docker run @settings mysql:8.4 --skip-log-bin
        if ($LASTEXITCODE -ne 0) { $testId = $null; throw 'Demarrage du test impossible.' }
        $deadline = (Get-Date).AddMinutes(2)
        do {
            Start-Sleep -Seconds 2
            docker exec $testId mysqladmin ping --protocol=tcp -h 127.0.0.1 --silent | Out-Null
            if ($LASTEXITCODE -eq 0) { break }
            if ((Get-Date) -gt $deadline) { throw 'MySQL de test indisponible.' }
        } while ($true)

        Import-SkillSwapDemo
        $adresse = docker port $testId 3306/tcp
        if ($adresse -notmatch '^127\.0\.0\.1:(\d+)$') { throw 'Port de test introuvable.' }
        & ../tests/jdbc.ps1 -Port ([int]$Matches[1]) -Password $secretTest
        Import-SkillSwapDemo
        Invoke-SkillSwapSql (Get-Content ../tests/database.sql -Raw -Encoding UTF8)
        & ../tests/jdbc.ps1 -Port ([int]$Matches[1]) -Password $secretTest -Suite @('ParcoursTest','ReseauTest','ConsoleTest','AdminTest','TransactionTest')
        1..2 | ForEach-Object { Invoke-SkillSwapSql (Get-Content demo_seance.sql -Raw -Encoding UTF8) }
        & ../tests/jdbc.ps1 -Port ([int]$Matches[1]) -Password $secretTest -Suite @('DemoTest')
        Write-Output 'TEST OK - schema, donnees, portefeuilles et echanges'
    }
    if ($Action -ne 'Test') {
        Invoke-SkillSwapSql (Get-Content queries_test.sql -Raw -Encoding UTF8)
    }
} finally {
    if ($testId) { docker stop --time 10 $testId | Out-Null }
    Pop-Location
}
