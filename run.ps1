param([switch]$ConfigureAdmin, [switch]$UseAI)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath (Join-Path $PSScriptRoot 'backend')

# Use the portable Java 21 prepared for this project, if it is available.
# On another computer, install Java 21 and set JAVA_HOME instead.
$localTools = Join-Path $PSScriptRoot '..\..\work\tools'
$projectJdk = Get-ChildItem -LiteralPath $localTools -Directory -Filter 'jdk-21*' -ErrorAction SilentlyContinue | Select-Object -First 1
if ($projectJdk) { $env:JAVA_HOME = $projectJdk.FullName }
if (-not $env:DB_USERNAME) { $env:DB_USERNAME = 'interview_app' }
$askedForPassword = -not $env:DB_PASSWORD
if ($askedForPassword) {
    $securePassword = Read-Host "MySQL password for $env:DB_USERNAME" -AsSecureString
    $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $securePassword).Password
}

$askedForAdmin = $false
$askedForApiKey = $false
if ($ConfigureAdmin) {
    $env:ADMIN_EMAIL = Read-Host 'Email for your administrator account (use a separate email from student accounts)'
    $adminSecret = Read-Host 'Choose an admin password (at least 8 characters)' -AsSecureString
    $env:ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $adminSecret).Password
    $askedForAdmin = $true
}
if ($UseAI) {
    $env:AI_ENABLED = 'true'
    if (-not $env:AI_API_KEY) {
        $apiSecret = Read-Host 'OpenAI API key' -AsSecureString
        $env:AI_API_KEY = [System.Net.NetworkCredential]::new('', $apiSecret).Password
        $askedForApiKey = $true
    }
}
$projectPort = if ($env:PORT) { $env:PORT } else { '8080' }
Write-Host "Starting InterviewPrep. Once started, open http://localhost:$projectPort"
try {
    & "$PSScriptRoot\backend\mvnw.cmd" spring-boot:run
    exit $LASTEXITCODE
} finally {
    if ($askedForPassword) { Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue }
    if ($askedForAdmin) { Remove-Item Env:ADMIN_PASSWORD -ErrorAction SilentlyContinue }
    if ($askedForApiKey) { Remove-Item Env:AI_API_KEY -ErrorAction SilentlyContinue }
}
