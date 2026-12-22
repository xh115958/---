param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$ReportDir = "test/reports"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$collection = Join-Path $root "test\postman\campus-dish.postman_collection.json"
$environment = Join-Path $root "test\postman\campus-dish.postman_environment.json"

if (-not (Test-Path -LiteralPath $collection)) {
    throw "未找到 Postman 集合：$collection"
}
if (-not (Test-Path -LiteralPath $environment)) {
    throw "未找到 Postman 环境：$environment"
}

Write-Host "==> 检查后端是否可访问：$BaseUrl"
try {
    $probe = Invoke-WebRequest -Uri "$BaseUrl/api/stats/public" -UseBasicParsing -TimeoutSec 5
    if ($probe.StatusCode -ne 200) { throw "HTTP $($probe.StatusCode)" }
} catch {
    throw "后端未启动或不可访问（$BaseUrl）。请先启动 MySQL / Redis 与后端 jar，再执行本脚本。原因：$($_.Exception.Message)"
}

$reportsAbs = if ([System.IO.Path]::IsPathRooted($ReportDir)) { $ReportDir } else { Join-Path $root $ReportDir }
New-Item -ItemType Directory -Force -Path $reportsAbs | Out-Null

$jsonReport = Join-Path $reportsAbs "newman-report.json"
$junitReport = Join-Path $reportsAbs "newman-report.xml"
$htmlReport = Join-Path $reportsAbs "newman-report.html"

$newmanArgs = @(
    "run", $collection,
    "-e", $environment,
    "--env-var", "baseUrl=$BaseUrl",
    "--reporters", "cli,json,junit,htmlextra",
    "--reporter-json-export", $jsonReport,
    "--reporter-junit-export", $junitReport,
    "--reporter-htmlextra-export", $htmlReport
)

$newmanCmd = Get-Command newman -ErrorAction SilentlyContinue
if ($newmanCmd) {
    Write-Host "==> 使用已安装的 Newman：$($newmanCmd.Source)"
    & $newmanCmd.Source @newmanArgs
} else {
    Write-Host "==> 未检测到全局 newman，使用 npx 临时拉取 newman + htmlextra 报告插件"
    & npx --yes -p newman -p newman-reporter-htmlextra newman @newmanArgs
}

if ($LASTEXITCODE -ne 0) {
    throw "Newman 回归测试失败（退出码 $LASTEXITCODE）。报告目录：$reportsAbs"
}

Write-Host "==> Newman 回归测试通过，报告已生成："
Write-Host "    JSON : $jsonReport"
Write-Host "    JUnit: $junitReport"
Write-Host "    HTML : $htmlReport"
Write-Host "提示：本集合会写入测试工单、通知、审计与推荐反馈数据；演示前可重导 db\schema.sql + db\data.sql 恢复干净数据。"