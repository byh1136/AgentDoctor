$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

mvn -q -pl ui -am clean package
mvn -q -pl ui dependency:copy-dependencies -DoutputDirectory=target/libs

$libs = Join-Path $root 'ui/target/libs'
Copy-Item (Join-Path $root 'ui/target/agentdoctor-ui-0.1.0.jar') $libs -Force
Copy-Item (Join-Path $root 'core/target/agentdoctor-core-0.1.0.jar') $libs -Force

jpackage `
  --type exe `
  --name AgentDoctor `
  --app-version 0.1.0 `
  --input $libs `
  --main-jar agentdoctor-ui-0.1.0.jar `
  --main-class dev.agentdoctor.ui.MainApp `
  --module-path $libs `
  --add-modules javafx.controls,javafx.graphics,javafx.base `
  --dest (Join-Path $root 'dist') `
  --win-menu `
  --win-shortcut

Write-Host "Installer at dist/AgentDoctor-0.1.0.exe"
