$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

mvn -q -pl ui -am clean package
if ($LASTEXITCODE -ne 0) { throw "Maven 构建失败" }
mvn -q -pl core -am install -DskipTests
if ($LASTEXITCODE -ne 0) { throw "Core 模块安装失败" }
mvn -q -pl ui dependency:copy-dependencies -DoutputDirectory=target/libs
if ($LASTEXITCODE -ne 0) { throw "依赖复制失败" }

$libs = Join-Path $root 'ui/target/libs'
Copy-Item (Join-Path $root 'ui/target/agentdoctor-ui-0.1.3.jar') $libs -Force
Copy-Item (Join-Path $root 'core/target/agentdoctor-core-0.1.3.jar') $libs -Force

$dest = Join-Path $root 'dist/AgentDoctor-local'
if (Test-Path -LiteralPath $dest) {
  Remove-Item -LiteralPath $dest -Recurse -Force
}

jpackage `
  --type app-image `
  --name AgentDoctor `
  --input $libs `
  --main-jar agentdoctor-ui-0.1.3.jar `
  --main-class dev.agentdoctor.ui.MainApp `
  --module-path $libs `
  --add-modules javafx.controls,javafx.graphics,javafx.base `
  --dest $dest

Write-Host "Green build at dist/AgentDoctor-local/AgentDoctor"
