# FocusTime MySQL SSH 隧道（免密 + 断线自动重连）
#
# 前置条件：已配置 SSH 密钥免密登录（见 docs/环境变量配置指南.md §5.4）
# 手动运行：powershell -ExecutionPolicy Bypass -File scripts\mysql-tunnel.ps1
# 开机自启：用 schtasks 注册（见指南 §5.4 第 3 步）
#
# 隧道建立后本机 127.0.0.1:13306 -> 服务器上的 MySQL 3306

$SshUser    = "root"
$SshHost    = "47.116.136.15"
$LocalPort  = 13306
$RemotePort = 3306

while ($true) {
    Write-Host "[$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')] 建立隧道 127.0.0.1:$LocalPort -> ${SshHost}:$RemotePort ..."
    ssh -N `
        -o ServerAliveInterval=30 `
        -o ServerAliveCountMax=3 `
        -o ExitOnForwardFailure=yes `
        -o ConnectTimeout=10 `
        -L "${LocalPort}:127.0.0.1:${RemotePort}" `
        "$SshUser@$SshHost"
    Write-Host "[$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')] 隧道断开，5 秒后重连（Ctrl+C 退出）"
    Start-Sleep -Seconds 5
}