param(
    [string]$FrontendDir = "D:\VS\XH\campus-food-frontend",
    [string]$JdkHome = "",
    [string]$MavenCmd = "",
    [switch]$SkipBackendTests,
    [switch]$SkipFrontend,
    [switch]$RunNewman,
    [string]$BaseUrl = "http://localhost:8080"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$backendDir = Join-Path $root "backend"

# ---------- 解析 JDK / Maven（优先环境变量与本机 D 盘工具链） ----------
if (-not $JdkHome) {
    if ($env:JAVA_HOME) { $JdkHome = $env:JAVA_HOME }
    elseif (Test-Path -LiteralPath "D:\DevEnv\jdk-21") { $JdkHome = "D:\DevEnv\jdk-21" }
}
if ($JdkHome) {
    $env:JAVA_HOME = $JdkHome
    $env:Path = "$JdkHome\bin;$env:Path"
    Write-Host "==> JAVA_HOME = $JdkHome"
}
if (-not $MavenCmd) {
    # 优先使用 D 盘工具链中的 Maven 3.9（PATH 里可能残留旧版 Maven 3.6.1，而 compiler 插件 3.13 要求 >= 3.6.3）
    if (Test-Path -LiteralPath "D:\DevEnv\maven-3.9.16\bin\mvn.cmd") { $MavenCmd = "D:\DevEnv\maven-3.9.16\bin\mvn.cmd" }
    else {
        $mvnOnPath = Get-Command mvn.cmd -ErrorAction SilentlyContinue
        if (-not $mvnOnPath) { $mvnOnPath = Get-Command mvn -ErrorAction SilentlyContinue }
        if ($mvnOnPath) { $MavenCmd = $mvnOnPath.Source }
        else { throw "未找到 Maven，请通过 -MavenCmd 指定 mvn 可执行文件路径" }
    }
}
Write-Host "==> Maven = $MavenCmd"

Write-Host ""
Write-Host "============================================================"
Write-Host " 校园菜品评价与推荐系统 · 本地 CI 检查"
Write-Host "============================================================"

# ---------- 1. 后端单测 + 打包 ----------
Push-Location $backendDir
try {
    if (-not $SkipBackendTests) {
        Write-Host "==> [1/3] 后端单元测试：mvn -B test"
        & $MavenCmd -B test
        if ($LASTEXITCODE -ne 0) { throw "后端单元测试失败（退出码 $LASTEXITCODE）" }
    } else {
        Write-Host "==> [1/3] 已跳过后端单元测试"
    }

    Write-Host "==> [2/3] 后端打包：mvn -B -DskipTests package"
    & $MavenCmd -B -DskipTests package
    if ($LASTEXITCODE -ne 0) { throw "后端打包失败（退出码 $LASTEXITCODE）" }
} finally {
    Pop-Location
}

# ---------- 2. 前端构建 ----------
if (-not $SkipFrontend) {
    if (-not (Test-Path -LiteralPath (Join-Path $FrontendDir "package.json"))) {
        throw "未找到前端工程：$FrontendDir（可通过 -FrontendDir 指定，或加 -SkipFrontend 跳过）"
    }
    Push-Location $FrontendDir
    try {
        if (-not (Test-Path -LiteralPath (Join-Path $FrontendDir "node_modules"))) {
            Write-Host "==> 前端依赖未安装，执行 npm ci"
            & npm ci
            if ($LASTEXITCODE -ne 0) { throw "npm ci 失败（退出码 $LASTEXITCODE）" }
        }
        Write-Host "==> [3/3] 前端生产构建：npm run build"
        & npm run build
        if ($LASTEXITCODE -ne 0) { throw "前端构建失败（退出码 $LASTEXITCODE）" }
    } finally {
        Pop-Location
    }
} else {
    Write-Host "==> [3/3] 已跳过前端构建"
}

# ---------- 3. 可选：Newman 接口回归 ----------
if ($RunNewman) {
    Write-Host ""
    Write-Host "==> 运行 Newman 接口回归测试"
    & (Join-Path $PSScriptRoot "run-newman.ps1") -BaseUrl $BaseUrl
}

Write-Host ""
Write-Host "============================================================"
Write-Host " 本地 CI 检查全部通过"
Write-Host "============================================================"