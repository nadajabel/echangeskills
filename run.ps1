param(
    [ValidateSet('MySQL','Memory','Build','Test')]
    [string]$Mode = 'MySQL'
)

$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $gson = 'lib/gson-2.13.2.jar'
    if (-not (Test-Path $gson)) {
        New-Item -ItemType Directory -Path lib -Force | Out-Null
        Invoke-WebRequest -UseBasicParsing -Uri 'https://repo.maven.apache.org/maven2/com/google/code/gson/gson/2.13.2/gson-2.13.2.jar' -OutFile $gson
    }
    if ((Get-FileHash $gson).Hash -ne 'DD0CE1B55A3ED2080CB70F9C655850CDA86C206862310009DCB5E5C95265A5E0') { throw 'Pilote JSON invalide' }
    $sources = (Get-ChildItem -Recurse src,tests -Filter '*.java').FullName
    javac --release 21 -encoding UTF-8 -cp "lib/*" -d out $sources
    if ($LASTEXITCODE -ne 0) { throw 'Compilation impossible.' }

    if ($Mode -eq 'Memory') {
        java -cp "out;lib/*" Main
        if ($LASTEXITCODE -ne 0) { throw 'Erreur Java.' }
        return
    }

    $jar = 'mysql-connector-j-8.4.0.jar'
    $path = Join-Path 'lib' $jar
    if (-not (Test-Path -LiteralPath $path)) {
        New-Item -ItemType Directory -Path lib -Force | Out-Null
        $url = "https://repo.maven.apache.org/maven2/com/mysql/mysql-connector-j/8.4.0/$jar"
        Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $path
    }
    if ((Get-FileHash $path -Algorithm SHA256).Hash -ne 'D77962877D010777CFF997015DA90EE689F0F4BB76848340E1488F2B83332AF5') {
        throw "Empreinte SHA-256 inattendue pour $path."
    }
    if ($Mode -eq 'MySQL') {
        java -cp "out;lib/*" Main --mysql
        if ($LASTEXITCODE -ne 0) { throw 'Erreur Java ou JDBC.' }
    } elseif ($Mode -eq 'Test') {
        foreach ($test in 'SmokeTest','MetierTest','IATest') {
            java -cp "out;lib/*" $test
            if ($LASTEXITCODE -ne 0) { throw "Echec du test $test" }
        }
        & .\database\mysql.ps1 Test
    }
} finally {
    Pop-Location
}
