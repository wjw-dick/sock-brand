﻿<#
.SYNOPSIS
    袜业品牌 SaaS 一键开发启动脚本（Windows PowerShell 5.1+）。

.DESCRIPTION
    按顺序完成：
      1. 检查 JDK 17（默认 D:\ai\tools\jdk17）与 Maven；
      2. 构建 backend/target/sock-brand-backend.jar（可 -SkipBuild）；
      3. 后台启动后端（local profile，H2 本地库），轮询 /actuator/health；
      4. 检查 web-admin / web-portal / h5 目录与端口，必要时 npm install；
      5. 后台启动各 Vite 开发服务，最后打印地址与健康状态。

    脚本可重复执行：端口已占用时不会重复启动；后端健康时直接复用。
    首次运行会写入 .dev-pids.json，stop-dev.ps1 依据该文件停止进程。

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\start-dev.ps1
    powershell -ExecutionPolicy Bypass -File .\start-dev.ps1 -SkipBuild -SkipInstall
#>

[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [switch]$SkipInstall,
    [int]$BackendTimeoutSeconds = 90
)

$ErrorActionPreference = 'Stop'

$Root = $PSScriptRoot
$PidFile = Join-Path $Root '.dev-pids.json'
$LogDir = Join-Path $Root 'logs'
$JdkDir = 'D:\ai\tools\jdk17'
$BackendPort = 8090
$AdminPort = 5183
$PortalPort = 5184
$H5Port = 5185

function Write-Step([string]$Message) {
    Write-Host "==> $Message" -ForegroundColor Cyan
}

function Write-Ok([string]$Message) {
    Write-Host "    [OK] $Message" -ForegroundColor Green
}

function Write-Warn([string]$Message) {
    Write-Host "    [WARN] $Message" -ForegroundColor Yellow
}

function Test-PortInUse([int]$Port) {
    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $async = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
        if (-not $async.AsyncWaitHandle.WaitOne(300)) {
            return $false
        }
        $client.EndConnect($async)
        return $true
    } catch {
        return $false
    } finally {
        $client.Close()
    }
}

function Wait-BackendHealthy([int]$TimeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $health = Invoke-RestMethod -Uri "http://127.0.0.1:$BackendPort/actuator/health" -TimeoutSec 2
            if ($health.status -eq 'UP') {
                return $true
            }
        } catch {
            # 服务尚未就绪
        }
        Start-Sleep -Seconds 2
    }
    return $false
}

function Check-Http([string]$Url, [int]$TimeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $response = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec 2
            if ($response.StatusCode -ge 200 -and $response.StatusCode -lt 400) {
                return $true
            }
        } catch {
            # 继续轮询
        }
        Start-Sleep -Seconds 1
    }
    return $false
}

function Start-DevServer([string]$Name, [string]$RelativeDir, [int]$Port) {
    $dir = Join-Path $Root $RelativeDir
    $packageJson = Join-Path $dir 'package.json'
    if (-not (Test-Path $packageJson)) {
        Write-Warn "$Name 目录不存在（$RelativeDir），跳过"
        return $null
    }
    if (Test-PortInUse $Port) {
        Write-Warn "$Name 端口 $Port 已被占用，跳过启动"
        return $null
    }

    $nodeModules = Join-Path $dir 'node_modules'
    if (-not (Test-Path $nodeModules)) {
        if ($SkipInstall) {
            Write-Warn "$Name 缺少 node_modules 且指定了 -SkipInstall，跳过"
            return $null
        }
        Write-Step "安装 $Name 依赖（npm install）"
        Push-Location $dir
        try {
            & npm.cmd install --no-audit --no-fund
            if ($LASTEXITCODE -ne 0) {
                throw "$Name npm install 失败（exit=$LASTEXITCODE）"
            }
        } finally {
            Pop-Location
        }
    }

    $npm = (Get-Command npm.cmd -ErrorAction SilentlyContinue).Source
    if (-not $npm) {
        throw '未找到 npm.cmd，请安装 Node.js 并加入 PATH'
    }

    $stdout = Join-Path $LogDir "$Name.out.log"
    $stderr = Join-Path $LogDir "$Name.err.log"
    $cmdExe = $env:ComSpec
    if (-not $cmdExe) {
        $cmdExe = 'cmd.exe'
    }
    $proc = Start-Process -FilePath $cmdExe `
        -ArgumentList @('/c', 'npm', 'run', 'dev', '--', '--port', "$Port") `
        -WorkingDirectory $dir `
        -RedirectStandardOutput $stdout `
        -RedirectStandardError $stderr `
        -WindowStyle Hidden `
        -PassThru
    Write-Ok "$Name 已启动（PID $($proc.Id)，端口 $Port）"
    return $proc
}

# ------------------------------ 环境检查 ------------------------------
Write-Step '检查运行环境'

if (-not (Test-Path (Join-Path $JdkDir 'bin\java.exe'))) {
    Write-Warn "未找到 $JdkDir，尝试使用 JAVA_HOME"
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\java.exe'))) {
        $JdkDir = $env:JAVA_HOME
    } else {
        throw "未找到 JDK 17：请安装到 $JdkDir 或设置 JAVA_HOME"
    }
}
$env:JAVA_HOME = $JdkDir
$env:Path = "$(Join-Path $JdkDir 'bin');$env:Path"
Write-Ok "JDK: $JdkDir"

$mvn = 'D:\soft\apache-maven-3.8.8\bin\mvn.cmd'
if (-not (Test-Path $mvn)) {
    $mvnCommand = Get-Command mvn -ErrorAction SilentlyContinue
    if ($mvnCommand) {
        $mvn = $mvnCommand.Source
    } else {
        throw '未找到 Maven（D:\soft\apache-maven-3.8.8 或 PATH）'
    }
}
Write-Ok "Maven: $mvn"

if (-not (Get-Command npm.cmd -ErrorAction SilentlyContinue)) {
    Write-Warn '未找到 npm.cmd，前端开发服务将跳过'
}

New-Item -ItemType Directory -Force -Path $LogDir | Out-Null

# 快速通道：四端都已在监听且后端健康时，直接打印地址退出，避免重复启动
$allPortsReady = $true
foreach ($port in @($BackendPort, $AdminPort, $PortalPort, $H5Port)) {
    if (-not (Test-PortInUse $port)) {
        $allPortsReady = $false
    }
}
if ($allPortsReady) {
    $healthRaw = ''
    try {
        $healthRaw = (& curl.exe -s -m 3 "http://127.0.0.1:$BackendPort/actuator/health") -join ''
    } catch {
        $healthRaw = ''
    }
    if ($healthRaw -match '"status"\s*:\s*"UP"') {
        Write-Host ''
        Write-Host '================ 开发环境已在运行 ================' -ForegroundColor Cyan
        Write-Host ("管理后台        http://127.0.0.1:{0}" -f $AdminPort)
        Write-Host ("品牌官网        http://127.0.0.1:{0}" -f $PortalPort)
        Write-Host ("H5              http://127.0.0.1:{0}" -f $H5Port)
        Write-Host ("后端 API        http://127.0.0.1:{0}/api/v1" -f $BackendPort)
        Write-Host ("后端健康        http://127.0.0.1:{0}/actuator/health" -f $BackendPort)
        Write-Host '停止服务：powershell -ExecutionPolicy Bypass -File .\stop-dev.ps1'
        Write-Host '==================================================' -ForegroundColor Cyan
        exit 0
    }
}

$started = [ordered]@{}
$backendStatus = '未启动'

# ------------------------------ 后端 ------------------------------
Write-Step '检查后端服务（端口 8090）'

if (Test-PortInUse $BackendPort) {
    if (Wait-BackendHealthy 5) {
        $backendStatus = '已在运行（健康）'
        Write-Ok '8090 已存在健康的后端，复用现有进程'
    } else {
        $backendStatus = '端口被占用（未确认健康）'
        Write-Warn '8090 被占用但 /actuator/health 未返回 UP，请先排查或执行 stop-dev.ps1'
    }
} else {
    $jar = Join-Path $Root 'backend\target\sock-brand-backend.jar'

    if (-not $SkipBuild) {
        Write-Step '构建后端 jar（mvn package -DskipTests）'
        Push-Location (Join-Path $Root 'backend')
        try {
            & $mvn -B -DskipTests package
            if ($LASTEXITCODE -ne 0) {
                throw "后端构建失败（exit=$LASTEXITCODE）"
            }
        } finally {
            Pop-Location
        }
        Write-Ok '后端 jar 构建完成'
    } elseif (-not (Test-Path $jar)) {
        throw "指定了 -SkipBuild，但 $jar 不存在"
    }

    if (-not (Test-Path $jar)) {
        throw "未找到后端 jar：$jar"
    }

    Write-Step '后台启动后端（spring.profiles.active=local）'
    $java = Join-Path $JdkDir 'bin\java.exe'
    $backendOut = Join-Path $LogDir 'backend.out.log'
    $backendErr = Join-Path $LogDir 'backend.err.log'
    $backendProc = Start-Process -FilePath $java `
        -ArgumentList @('-jar', $jar, '--spring.profiles.active=local') `
        -WorkingDirectory (Join-Path $Root 'backend') `
        -RedirectStandardOutput $backendOut `
        -RedirectStandardError $backendErr `
        -WindowStyle Hidden `
        -PassThru
    $started['backend'] = $backendProc.Id
    Write-Ok "后端进程已启动（PID $($backendProc.Id)）"

    Write-Step "等待后端健康检查（最多 $BackendTimeoutSeconds 秒）"
    if (Wait-BackendHealthy $BackendTimeoutSeconds) {
        $backendStatus = '健康'
        Write-Ok '后端 /actuator/health = UP'
    } else {
        $backendStatus = '启动超时'
        Write-Warn "后端未在 $BackendTimeoutSeconds 秒内就绪，请查看 logs\backend.out.log / backend.err.log"
    }
}

# ------------------------------ 前端 ------------------------------
Write-Step '启动前端开发服务（缺失目录自动跳过）'

$adminProc = Start-DevServer -Name 'web-admin' -RelativeDir 'web-admin' -Port $AdminPort
if ($adminProc) { $started['web-admin'] = $adminProc.Id }

$portalProc = Start-DevServer -Name 'web-portal' -RelativeDir 'web-portal' -Port $PortalPort
if ($portalProc) { $started['web-portal'] = $portalProc.Id }

$h5Proc = Start-DevServer -Name 'h5' -RelativeDir 'h5' -Port $H5Port
if ($h5Proc) { $started['h5'] = $h5Proc.Id }

if ($started.Count -gt 0) {
    $json = $started | ConvertTo-Json
    [System.IO.File]::WriteAllText($PidFile, $json, (New-Object System.Text.UTF8Encoding($false)))
    Write-Ok "进程 PID 已写入 $PidFile"
}

# ------------------------------ 汇总 ------------------------------
Write-Step '检查各端可访问性'

$adminOk = Check-Http "http://127.0.0.1:$AdminPort" 15
$portalOk = Check-Http "http://127.0.0.1:$PortalPort" 10
$h5Ok = Check-Http "http://127.0.0.1:$H5Port" 10

$backendUrl = 'http://127.0.0.1:8090'
$apiUrl = 'http://127.0.0.1:8090/api/v1'

Write-Host ''
Write-Host '================ 开发环境地址 ================' -ForegroundColor Cyan
Write-Host ("后端 API        {0}  [{1}]" -f $apiUrl, $backendStatus)
Write-Host ("后端健康        {0}/actuator/health" -f $backendUrl)
if ($adminOk) {
    Write-Host ("管理后台        http://127.0.0.1:{0}  [运行]" -f $AdminPort)
} else {
    Write-Host ("管理后台        http://127.0.0.1:{0}  [未就绪/未启动]" -f $AdminPort) -ForegroundColor Yellow
}
if ($portalOk) {
    Write-Host ("品牌官网        http://127.0.0.1:{0}  [运行]" -f $PortalPort)
} else {
    Write-Host ("品牌官网        http://127.0.0.1:{0}  [未就绪/未启动]" -f $PortalPort) -ForegroundColor Yellow
}
if ($h5Ok) {
    Write-Host ("H5              http://127.0.0.1:{0}  [运行]" -f $H5Port)
} else {
    Write-Host ("H5              http://127.0.0.1:{0}  [未就绪/未启动]" -f $H5Port) -ForegroundColor Yellow
}
Write-Host ''
Write-Host 'Flutter App（需已安装 Flutter SDK，Android 模拟器请把 127.0.0.1 换成 10.0.2.2）：' -ForegroundColor Cyan
Write-Host "  cd app"
Write-Host "  flutter pub get"
Write-Host "  flutter run --dart-define=API_BASE_URL=$apiUrl --dart-define=ASSET_ORIGIN=$backendUrl"
Write-Host ''
Write-Host "日志目录：$LogDir"
Write-Host '停止服务：powershell -ExecutionPolicy Bypass -File .\stop-dev.ps1'
Write-Host '==============================================' -ForegroundColor Cyan
