﻿<#
.SYNOPSIS
    停止 start-dev.ps1 启动的开发服务。

.DESCRIPTION
    1. 读取项目根目录 .dev-pids.json，按 PID 结束进程树（npm 会派生子进程）；
    2. 兜底检查 8090 / 5183 / 5184 / 5185 的监听进程并结束；
    3. 删除 PID 文件。

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\stop-dev.ps1
#>

[CmdletBinding()]
param()

$ErrorActionPreference = 'Continue'

$Root = $PSScriptRoot
$PidFile = Join-Path $Root '.dev-pids.json'
$Ports = @(8090, 5183, 5184, 5185)

function Stop-ProcessTree([int]$TargetPid) {
    if ($TargetPid -le 4) {
        return
    }
    if ($TargetPid -eq $PID) {
        return
    }
    $process = Get-Process -Id $TargetPid -ErrorAction SilentlyContinue
    if ($null -eq $process) {
        return
    }
    Write-Host "    停止 $($process.ProcessName) (PID $TargetPid)" -ForegroundColor Yellow
    & taskkill /PID $TargetPid /T /F 2>&1 | Out-Null
}

Write-Host '==> 停止开发服务' -ForegroundColor Cyan

if (Test-Path $PidFile) {
    try {
        $saved = Get-Content $PidFile -Raw | ConvertFrom-Json
        foreach ($property in $saved.PSObject.Properties) {
            $processId = [int]$property.Value
            Stop-ProcessTree -TargetPid $processId
        }
    } catch {
        Write-Host "    读取 PID 文件失败：$($_.Exception.Message)" -ForegroundColor Yellow
    }
    Remove-Item $PidFile -Force -ErrorAction SilentlyContinue
} else {
    Write-Host '    未找到 .dev-pids.json，按端口兜底清理' -ForegroundColor Yellow
}

foreach ($port in $Ports) {
    $listeners = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    if ($null -eq $listeners) {
        continue
    }
    foreach ($listener in $listeners) {
        $ownerPid = [int]$listener.OwningProcess
        Stop-ProcessTree -TargetPid $ownerPid
    }
}

Start-Sleep -Seconds 1

$remaining = @()
foreach ($port in $Ports) {
    if ($null -ne (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)) {
        $remaining += $port
    }
}

if ($remaining.Count -eq 0) {
    Write-Host '    所有开发端口已释放（8090/5183/5184/5185）' -ForegroundColor Green
} else {
    Write-Host "    以下端口仍被占用：$($remaining -join ', ')（可能为其他程序，请手工确认）" -ForegroundColor Yellow
}
