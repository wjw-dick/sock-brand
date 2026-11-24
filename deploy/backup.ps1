﻿﻿﻿<#
.SYNOPSIS
    每日备份 MySQL（docker compose 中的 mysql 服务），保留 7 份；每周一另存一份周备份，保留 4 份。

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\backup.ps1
    powershell -ExecutionPolicy Bypass -File .\backup.ps1 -BackupDir D:\backup\sockbrand

    建议用 Windows 任务计划程序每天 02:00 执行。

恢复说明（在 deploy 目录执行）：
    1) 解压/准备备份文件：deploy\backups\sockbrand-yyyyMMdd-HHmmss.sql
    2) 停止业务写入（建议）：
       docker compose -f docker-compose.yml stop backend
    3) 导入：
       Get-Content .\backups\sockbrand-20261121-020000.sql -Raw |
         docker compose -f docker-compose.yml exec -T mysql sh -c 'exec mysql -uroot -p"$MYSQL_ROOT_PASSWORD" sockbrand'
    4) 重启：
       docker compose -f docker-compose.yml start backend
    注意：备份使用容器内的 MYSQL_ROOT_PASSWORD，不需要在宿主机保存数据库密码。
#>

[CmdletBinding()]
param(
    [string]$BackupDir = (Join-Path $PSScriptRoot 'backups')
)

$ErrorActionPreference = 'Stop'

$DeployDir = $PSScriptRoot
$ComposeFile = Join-Path $DeployDir 'docker-compose.yml'
$EnvFile = Join-Path $DeployDir '.env'

if (-not (Test-Path $ComposeFile)) {
    throw "未找到 docker-compose.yml：$ComposeFile"
}

# 读取 .env 中的库名（不读取任何密码）
$DbName = 'sockbrand'
if (Test-Path $EnvFile) {
    foreach ($line in Get-Content $EnvFile) {
        if ($line -match '^\s*DB_NAME\s*=\s*(.+?)\s*$') {
            $DbName = $Matches[1].Trim('"', "'")
        }
    }
}
if ($env:DB_NAME) {
    $DbName = $env:DB_NAME
}

New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null

# 保证中文/UTF-8 数据原样导出
$OutputEncoding = New-Object System.Text.UTF8Encoding($false)
try {
    [Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
} catch {
    # 某些宿主控制台不支持，忽略
}

$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$file = Join-Path $BackupDir "sockbrand-$stamp.sql"

$composeArgs = @('compose', '-f', $ComposeFile)
if (Test-Path $EnvFile) {
    $composeArgs += @('--env-file', $EnvFile)
}
$composeArgs += @(
    'exec', '-T', 'mysql', 'sh', '-c',
    "exec mysqldump -uroot -p`"`$MYSQL_ROOT_PASSWORD`" --single-transaction --quick --routines --triggers --databases $DbName"
)

Write-Host "[backup] 开始备份 $DbName → $file"
$lines = & docker @composeArgs 2>&1
if ($LASTEXITCODE -ne 0) {
    throw "mysqldump 失败（exit=$LASTEXITCODE）：`n$($lines -join "`n")"
}
if (-not $lines -or ($lines -join '').Trim().Length -eq 0) {
    throw 'mysqldump 返回空内容，已中止'
}

[System.IO.File]::WriteAllLines($file, [string[]]$lines)
Write-Host "[backup] 完成：$file（$([math]::Round((Get-Item $file).Length / 1KB, 1)) KB）"

# 每日备份保留 7 天
$expired = Get-ChildItem -Path $BackupDir -Filter 'sockbrand-*.sql' |
    Where-Object { $_.LastWriteTime -lt (Get-Date).AddDays(-7) }
foreach ($item in $expired) {
    Write-Host "[backup] 清理过期备份：$($item.Name)"
    Remove-Item $item.FullName -Force
}

# 每周一保存周备份，保留最近 4 份
if ((Get-Date).DayOfWeek -eq [System.DayOfWeek]::Monday) {
    $weekly = Join-Path $BackupDir ("weekly-sockbrand-" + (Get-Date -Format 'yyyyww') + '.sql')
    Copy-Item $file $weekly -Force
    Write-Host "[backup] 已生成周备份：$weekly"
    Get-ChildItem -Path $BackupDir -Filter 'weekly-sockbrand-*.sql' |
        Sort-Object LastWriteTime -Descending |
        Select-Object -Skip 4 |
        ForEach-Object {
            Write-Host "[backup] 清理过期周备份：$($_.Name)"
            Remove-Item $_.FullName -Force
        }
}

Write-Host '[backup] 全部完成'
