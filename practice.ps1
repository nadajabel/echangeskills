# Lance une demonstration locale independante du volume Compose.
param([ValidateSet('Start','Sara','Omar','Verify','Desktop','DesktopTest')][string]$Action = 'Start')
$ErrorActionPreference = 'Stop'
$OutputEncoding = [System.Text.UTF8Encoding]::new($false)
Set-Location -LiteralPath $PSScriptRoot

if ($Action -in 'Sara','Omar') {
    if ($env:DB_URL -notmatch '^jdbc:mysql://127\.0\.0\.1:(?!3306/)\d+/skillswap$' -or !$env:DB_PASSWORD -or !$env:SKILLSWAP_PORT) {
        throw 'Start the practice guide first.'
    }
    $Host.UI.RawUI.WindowTitle = "SkillSwap practice - $Action"
    Write-Host "PRACTICE | $Action | $($Action.ToLower())@test.ma | demo123" -ForegroundColor Cyan
    Write-Host 'This window uses the temporary database. Enter one answer at a time.'
    java -cp "out;lib/*" network.Client
    if ($LASTEXITCODE -ne 0) { Read-Host 'Client stopped. Press Enter to close' | Out-Null }
    exit $LASTEXITCODE
}

function Open-PracticeClient([string]$Name) {
    $child = Start-Process -FilePath powershell.exe -WorkingDirectory $PSScriptRoot -WindowStyle Normal -ArgumentList @('-NoProfile','-ExecutionPolicy','Bypass','-File','.\practice.ps1',$Name) -PassThru
    Write-Host "$Name window started (PID $($child.Id))"
}

function Invoke-PracticeSql([string]$Query) {
    $Query | docker exec -i $containerId sh -c 'export MYSQL_PWD=$MYSQL_PASSWORD; exec mysql --default-character-set=utf8mb4 -u skillswap_local --table skillswap'
    if ($LASTEXITCODE -ne 0) { throw 'Practice SQL failed.' }
}

function Test-PracticeFlow([string]$Name,[string]$Steps,[string[]]$Expected,[int]$Errors=0) {
    $inputs = @("$Name@test.ma",'demo123') + ($Steps -split '\|') + @('0','0')
    $result = ($inputs | java -cp "out;lib/*" network.Client) -join [Environment]::NewLine
    if ($LASTEXITCODE -ne 0 -or [regex]::Matches($result,'Erreur').Count -ne $Errors) {throw "Unexpected output for $Name ($Steps): $result"}
    foreach ($item in @('Messagerie en direct connectee')+$Expected) {
        if (!$result.Contains($item)) { throw "Missing $item for $Name ($Steps): $result" }
    }
    Write-Host "OK: $Name - $($Expected -join ', ')"
}

if ($Action -eq 'Start') { $Host.UI.RawUI.WindowTitle = 'SkillSwap practice - Guide' }
# A Windows PowerShell child may inherit a PowerShell 7 module path.
if ($PSVersionTable.PSEdition -eq 'Desktop' -and !(Get-Command Get-FileHash -ErrorAction SilentlyContinue)) {
    Import-Module "$PSHOME\Modules\Microsoft.PowerShell.Utility\Microsoft.PowerShell.Utility.psd1"
}
Write-Host 'Preparing SkillSwap practice. Your usual MySQL database stays separate.'
try { docker info --format '{{.ServerVersion}}' 2>$null | Out-Null } catch { }
if ($LASTEXITCODE -ne 0) { docker desktop start; if ($LASTEXITCODE -ne 0) {throw 'Open Docker Desktop and retry.'} }
if ($Action -like 'Desktop*') { & .\desktop.ps1 Prepare } else { & .\run.ps1 Build }

$containerId = $null
$server = $null
try {
    $env:AI_API_KEY = ''
    $env:SKILLSWAP_CHAT = 'on'
    $env:DB_USER = 'skillswap_local'
    $env:DB_PASSWORD = [guid]::NewGuid().ToString('N')
    $env:MYSQL_PASSWORD = $env:DB_PASSWORD
    $settings = @('--rm','-d','--label','skillswap.practice=temporary','--tmpfs','/var/lib/mysql','-p','127.0.0.1::3306',
        '-e','MYSQL_RANDOM_ROOT_PASSWORD=yes','-e','MYSQL_DATABASE=skillswap','-e','MYSQL_USER=skillswap_local','-e','MYSQL_PASSWORD')
    $id = docker run @settings mysql:8.4 --skip-log-bin
    $env:MYSQL_PASSWORD = ''
    if ($LASTEXITCODE -ne 0 -or $id -notmatch '^[0-9a-f]{64}$') {throw 'Unable to start the practice database.'}
    $containerId = $id
    $deadline = (Get-Date).AddMinutes(2)
    do {
        Start-Sleep -Seconds 2
        docker exec $containerId mysqladmin ping --protocol=tcp -h 127.0.0.1 --silent | Out-Null
        if ($LASTEXITCODE -eq 0) { break }
        if ((Get-Date) -gt $deadline) {throw 'Practice database is not ready.'}
    } while ($true)
    $address = docker port $containerId 3306/tcp
    if ($address -notmatch '^127\.0\.0\.1:(?!3306$)(\d+)$') {throw 'Unexpected practice port.'}
    $env:DB_URL = "jdbc:mysql://$address/skillswap"
    $offset = (Get-Date).ToString('zzz')
    foreach ($file in 'schema.sql','migration_08.sql','migration_10.sql','migration_11.sql','migration_12.sql','seed.sql','demo_seance.sql') {
        Invoke-PracticeSql ("SET time_zone='$offset';" + [Environment]::NewLine + (Get-Content "database/$file" -Raw -Encoding UTF8))
    }

    $listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,0)
    $listener.Start()
    $env:SKILLSWAP_PORT = [string]$listener.LocalEndpoint.Port
    $listener.Stop()
    $server = Start-Process -FilePath java.exe -ArgumentList '-cp','out;lib/*','network.Server' -WorkingDirectory $PSScriptRoot -WindowStyle Hidden -PassThru
    $deadline = (Get-Date).AddSeconds(25)
    do {
        if ($server.HasExited -or (Get-Date) -gt $deadline) {throw 'Practice chat server did not start.'}
        $active = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
        if ($active.Port -contains [int]$env:SKILLSWAP_PORT) {break}
        Start-Sleep -Milliseconds 250
    } while ($true)
    Write-Host "Practice MySQL $address | server PID $($server.Id) | chat $env:SKILLSWAP_PORT"
    if ($Action -like 'Desktop*') {
        $env:SKILLSWAP_TEMPORARY = 'yes'
        # The demo administrator only exists in the disposable MySQL container.
        Invoke-PracticeSql "INSERT INTO utilisateurs(nom,email,mot_de_passe_hash,role) SELECT 'Coach','coach@test.ma',mot_de_passe_hash,'ADMIN' FROM utilisateurs WHERE email='sara@test.ma';"
        $entry = if ($Action -eq 'DesktopTest') { 'desktop.DesktopTest' } else { 'desktop.SkillSwap' }
        java --module-path lib/javafx --add-modules javafx.controls --enable-native-access=javafx.graphics -cp "out;lib/*" $entry
        if ($LASTEXITCODE -ne 0) { throw "JavaFX failed ($LASTEXITCODE)." }
        return
    }
    if ($Action -eq 'Verify') {
        Test-PracticeFlow sara '1|2|2|3|Apprendre Python|DEBUTANT|4|3|4|1|C|1|4|1|T|1|4|1|R|4|1|A|INTERMEDIAIRE|5|4' @('20 SP, bloques : 20','100/100 DIRECT','LOCAL','Progression : 33','Adaptation')
        Test-PracticeFlow sara '13|3|INTERMEDIAIRE|MAITRISEE|14||18:00|19:00|5|2|2|DIRECT|1|18' @('Disponibilite enregistree','EN_ATTENTE')
        Test-PracticeFlow omar '6|2|o' @('ACCEPTE')
        Test-PracticeFlow sara '7|2||09:00|60|15|8|2|1|5|2|2|INDIRECT' @('Reservation confirmee','Seance pas encore finie','Demande envoyee') 1
        Test-PracticeFlow omar '6|3|o' @('ACCEPTE')
        Test-PracticeFlow sara '7|3||09:30|30|7|3||11:00|30|1|16|3|o|1|12|8|1|1' @('Creneau indisponible','10 SP, bloques : 30','20 SP, bloques : 20','REMBOURSEMENT','Attente de l') 1
        Test-PracticeFlow omar '8|1|1|1|12' @('Seance terminee','60 SP, bloques : 0','TRANSFERT')
        Test-PracticeFlow sara '11|1|1|5|Merci|1|12|4|1|0' @('Evaluation enregistree','20 SP, bloques : 0','TRANSFERT','TERMINEE')
        Test-PracticeFlow omar '1' @('5.0/5')
        Write-Host 'Practice rehearsal passed.'
        return
    }
    $pages = (Get-Content -Raw -Encoding UTF8 .\docs\practice.md) -split '(?m)^## '
    Open-PracticeClient Sara
    Open-PracticeClient Omar
    $step = 0
    while ($true) {
        Write-Host ''
        Write-Host "SkillSwap practice - Guide ($step/$($pages.Count-1))" -ForegroundColor Cyan
        Write-Host $pages[$step].Trim()
        Write-Host '[Enter] Next  [B] Back  [S] Reopen Sara  [O] Reopen Omar' -ForegroundColor Yellow
        Write-Host '[A] Create practice admin  [V] Check balances  [Q] End practice' -ForegroundColor Yellow
        $choice = Read-Host 'Guide'
        if ($null -eq $choice) {break}
        switch ($choice.Trim().ToUpperInvariant()) {
            ''  { $step=[Math]::Min($pages.Count-1,$step+1) }
            'B' { $step=[Math]::Max(0,$step-1) }
            'S' { Open-PracticeClient Sara }
            'O' { Open-PracticeClient Omar }
            'A' { java -cp "out;lib/*" dao.InitialiserAdmin }
            'V' { Invoke-PracticeSql 'SELECT u.id,u.nom,u.role,u.actif,p.solde,p.points_bloques FROM utilisateurs u JOIN portefeuilles p ON u.id=p.utilisateur_id ORDER BY u.id; SELECT e.id,e.type_echange,e.statut,s.numero,s.date_seance,s.points,s.terminee,s.annulee FROM echanges e LEFT JOIN seances s ON e.id=s.echange_id ORDER BY e.id,s.numero;' }
            'Q' { if ((Read-Host 'End and discard ONLY this practice session? (y/n)') -eq 'y') {return} }
        }
    }
} finally {
    if ($server -and !$server.HasExited) { $server.Kill(); $server.WaitForExit() }
    if ($containerId) { docker stop --time 10 $containerId | Out-Null }
}
