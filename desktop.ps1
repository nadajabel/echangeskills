param([ValidateSet('Start','Build','Prepare','Demo','Test','Shortcuts')][string]$Mode='Start',[switch]$Window)
$ErrorActionPreference='Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    if ($PSVersionTable.PSEdition -eq 'Desktop' -and !(Get-Command Get-FileHash -ErrorAction SilentlyContinue)) {
        Import-Module "$PSHOME\Modules\Microsoft.PowerShell.Utility\Microsoft.PowerShell.Utility.psd1"
    }
    if ($Mode -eq 'Shortcuts') {
        $shell = New-Object -ComObject WScript.Shell
        foreach ($item in @(@('SkillSwap','Start'),@('SkillSwap Demo','Demo'))) {
            $link = $shell.CreateShortcut((Join-Path $PSScriptRoot ($item[0]+'.lnk')))
            $link.TargetPath = "$env:SystemRoot\System32\WindowsPowerShell\v1.0\powershell.exe"
            $link.Arguments = '-NoProfile -WindowStyle Hidden -ExecutionPolicy Bypass -File "' + $PSCommandPath + '" -Mode ' + $item[1] + ' -Window'
            $link.WorkingDirectory = $PSScriptRoot
            $link.IconLocation = (Get-Command javaw.exe).Source + ',0'
            $link.Description = 'SkillSwap JavaFX - ' + $item[1]
            $link.Save()
        }
        return
    }
    if ($Mode -eq 'Demo') { & .\practice.ps1 Desktop; return }
    if ($Mode -eq 'Test') { & .\practice.ps1 DesktopTest; return }
    $hashes = @{
        base='3B3FCD57062E59D6E382B22FE82BB358A90958852D166CC3DD4056C6BA551B65'
        graphics='B256FFF6BC846A618263D8FF731AB2C19BBB05DF789DB0828A2DC3A3D8686991'
        controls='40AB43A2EABF44DDEEDD81188CC577D9ABB394E13AE5453BE4896A4D7DB038A1'
    }
    New-Item -ItemType Directory -Force lib/javafx | Out-Null
    foreach ($mod in $hashes.Keys) {
        $file="javafx-$mod-21.0.7-win.jar"
        $target="lib/javafx/$file"
        if (!(Test-Path $target)) {
            Invoke-WebRequest -UseBasicParsing -Uri "https://repo.maven.apache.org/maven2/org/openjfx/javafx-$mod/21.0.7/$file" -OutFile $target
        }
        if ((Get-FileHash $target).Hash -ne $hashes[$mod]) { throw "Fichier JavaFX invalide : $file" }
    }
    $source = Get-ChildItem -Recurse src,desktop -Filter '*.java'
    $stamp = Get-Item out/desktop/.built -ErrorAction SilentlyContinue
    if ($Mode -eq 'Build' -or !$stamp -or ($source | Where-Object LastWriteTime -gt $stamp.LastWriteTime) -or !(Test-Path out/Main.class) -or !(Test-Path out/desktop/SkillSwap.class) -or !(Test-Path lib/mysql-connector-j-8.4.0.jar) -or !(Test-Path lib/gson-2.13.2.jar)) {
        & .\run.ps1 Build
        $files = (Get-ChildItem desktop -Filter '*.java').FullName
        javac --release 21 -encoding UTF-8 --module-path lib/javafx --add-modules javafx.controls -cp "out;lib/*" -d out $files
        if ($LASTEXITCODE -ne 0) { throw 'Compilation JavaFX impossible.' }
        Set-Content out/desktop/.built 'SkillSwap'
    }
    if ($Mode -in 'Build','Prepare') { return }
    # Only start the existing local Compose service when the default database is used.
    if (!$env:DB_URL -and !(Test-Path resources/db.properties) -and (Test-Path "$env:LOCALAPPDATA\SkillSwap\mysql\local.txt")) {
        $socket = New-Object Net.Sockets.TcpClient
        try {
            $ready = $false
            try { $ready = $socket.ConnectAsync('127.0.0.1',3306).Wait(700) -and $socket.Connected } catch { }
        } finally { $socket.Dispose() }
        if (!$ready) {
            try { docker info --format '{{.ServerVersion}}' 2>$null | Out-Null } catch { }
            if ($LASTEXITCODE -ne 0) { docker desktop start }
            docker compose start --wait mysql
            if ($LASTEXITCODE -ne 0) { throw 'Demarrage MySQL impossible. Consultez le README.' }
        }
    }
    java --module-path lib/javafx --add-modules javafx.controls --enable-native-access=javafx.graphics -cp "out;lib/*" desktop.SkillSwap
    if ($LASTEXITCODE -ne 0) { throw 'JavaFX ne peut pas demarrer.' }
} catch {
    if (!$Window) { throw }
    Add-Type -AssemblyName PresentationFramework
    [System.Windows.MessageBox]::Show("Verifiez Docker Desktop, Java 21+ et les bibliotheques du projet. " + $_.Exception.Message, 'SkillSwap') | Out-Null
} finally { Pop-Location }
