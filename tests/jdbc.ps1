# Lance plusieurs JVM pour verifier les donnees apres deconnexion et redemarrage.
param([Parameter(Mandatory)][int]$Port, [Parameter(Mandatory)][string]$Password, [string[]]$Suite)
$ErrorActionPreference = 'Stop'
if ($Port -le 0 -or $Port -eq 3306) { throw 'Port de test invalide' }

function Test-SkillSwapMenu([string]$Login, [string]$Choices, [string[]]$Expected, [int]$Errors = 0) {
    $lines = @("$Login@test.ma", 'demo123') + ($Choices -split '\|') + @('0','0')
    $result = ($lines | java -cp 'out;lib/*' Main --mysql) -join [Environment]::NewLine
    if ($LASTEXITCODE -ne 0 -or ([regex]::Matches($result, 'Erreur')).Count -ne $Errors) {
        throw "Echec pour $Login ($Choices) : $result"
    }
    foreach ($expectedText in $Expected) {
        if (-not $result.Contains($expectedText)) { throw "Absent : $expectedText - $result" }
    }
}

$ancienneUrl, $ancienUser, $ancienSecret = $env:DB_URL, $env:DB_USER, $env:DB_PASSWORD
$ancienChat, $ancienneIA, $ancienTest = $env:SKILLSWAP_CHAT, $env:AI_API_KEY, $env:SKILLSWAP_TEST
Push-Location (Join-Path $PSScriptRoot '..')
try {
    $env:DB_URL = "jdbc:mysql://127.0.0.1:$Port/skillswap"
    $env:DB_USER = 'skillswap_local'
    $env:DB_PASSWORD = $Password
    $env:SKILLSWAP_TEST = 'oui'
    $env:AI_API_KEY = ''
    $env:SKILLSWAP_CHAT = 'off'
    if ($Suite) {
        foreach ($test in $Suite) {
            java -cp 'out;lib/*' $test
            if ($LASTEXITCODE -ne 0) {throw "Echec $test"}
        }
        return
    }
    Test-SkillSwapMenu sara '1|2|2|3|web|DEBUTANT|3||4|1|T|1|9|2|Bonjour Omar|13|3|AVANCE|MAITRISEE|5|2|2|INDIRECT|5|2|2|DIRECT|1' @(
        'Solde : 40 SP, bloques : 0', 'Omar : 100/100 DIRECT', 'Progression : 33', 'Demande envoyee')
    Test-SkillSwapMenu omar '10|6|1|o|6|2|o' @('Sara : Bonjour Omar', 'ACCEPTE')
    Test-SkillSwapMenu sara '1|4|1|T|2|7|1||09:00|60|8|1|1|1|7|2||09:00|60|7|2||10:00|60' @(
        'nom=JavaScript', 'HTML/CSS TERMINEE', 'Progression : 66', 'Solde : 20 SP, bloques : 20',
        'Seance pas encore finie', 'Creneau indisponible', 'Reservation confirmee') 2
    java -cp 'out;lib/*' TestDates
    if ($LASTEXITCODE -ne 0) { throw 'Dates du test' }
    Test-SkillSwapMenu sara '8|1|1' @('Attente de l')
    Test-SkillSwapMenu omar '8|1|1|8|1|1|8|2|1|8|2|2|11|1|1|5|Merci|1|12' @(
        'Seance terminee', 'Evaluation enregistree', 'Solde : 60 SP, bloques : 0', 'TRANSFERT','Confirmation interdite') 1
    Test-SkillSwapMenu sara '8|2|1|8|2|2|1|12|13|3|AVANCE|MAITRISEE' @(
        'Seance terminee', 'Solde : 20 SP, bloques : 0', 'BLOCAGE', 'TRANSFERT', 'deja existant') 1
    Test-SkillSwapMenu omar '11|1|1|4|Doublon|1' @('deja existant', 'Solde : 60 SP, bloques : 0') 1
    Write-Output 'TEST OK - JDBC et redemarrage des consoles'
} finally {
    $env:DB_URL, $env:DB_USER, $env:DB_PASSWORD = $ancienneUrl, $ancienUser, $ancienSecret
    $env:SKILLSWAP_CHAT, $env:AI_API_KEY, $env:SKILLSWAP_TEST = $ancienChat, $ancienneIA, $ancienTest
    Pop-Location
}
