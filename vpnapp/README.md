# Local VPN Guard (本地 VPN 管控)

独立的 Android 模块，完全基于 Android 系统 `VpnService`，不依赖第三方 VPN 服务器。

## 功能
1. **管控所有手机软件联网**：本地 VPN 接管全部应用流量；在“选择要管控(禁止联网)的应用”中勾选的应用会被系统级禁止联网（`addDisallowedApplication`）。
2. **记录联网日志**：解析经过本地隧道的 IPv4/IPv6 包，记录协议、源/目的 IP 与端口、包长，写入应用私有日志文件并实时显示（自动限制日志大小）。
3. **安全检查**：Root 检测、无障碍服务/设备管理器审计、高危权限应用（短信/悬浮窗/通话记录 + 联网）启发式审计。属于本地启发式检测，不能替代专业杀毒引擎。

## 构建
由 GitHub Actions 工作流 `.github/workflows/build-vpn-apk.yml` 自动构建：
- JDK 17 + Android SDK 34 + Gradle 8.2
- 命令：`gradle -p vpnapp assembleDebug`
- 产物 artifact：`local-vpn-debug`
