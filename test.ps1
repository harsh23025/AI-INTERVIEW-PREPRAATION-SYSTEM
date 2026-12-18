$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath (Join-Path $PSScriptRoot 'backend')
$localTools = Join-Path $PSScriptRoot '..\..\work\tools'
$projectJdk = Get-ChildItem -LiteralPath $localTools -Directory -Filter 'jdk-21*' -ErrorAction SilentlyContinue | Select-Object -First 1
if ($projectJdk) { $env:JAVA_HOME = $projectJdk.FullName }
& "$PSScriptRoot\backend\mvnw.cmd" test
exit $LASTEXITCODE
