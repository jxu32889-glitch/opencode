# Android Virtual Machine App

这是一个在Android设备上运行完整虚拟Android环境的Android应用。

## 📱 应用功能

- 创建一个具有root权限的虚拟Android环境
- 可以在虚拟环境中安装和运行Android应用
- 内置应用商店，支持下载和安装应用
- 后台服务运行，不影响其他应用使用
- 提供系统工具和网络管理功能

## 📋 系统要求

- **Android 7.0 (API 24) 或更高版本**
- **ARM架构处理器** (ARMv7, ARMv8)
- **设备需要支持KVM虚拟化**
- **至少2GB可用存储空间**
- **需要Root权限** (用于虚拟环境管理)

## 🛠️ 开发环境要求

- **Android Studio** - 主要开发IDE
- **Java JDK** - 11或更高版本
- **Android SDK** - 包含Build Tools
- **Android NDK** - 可选，用于原生代码

## 📂 项目结构

```
AndroidVirtualMachine/
├── app/src/main/java/com/example/androidvirtual/     # Java源代码
│   ├── MainActivity.java                 # 主界面
│   ├── VirtualAndroidManager.java         # 虚拟环境管理
│   ├── VirtualAndroidManagerService.java # 后台服务
│   ├── VirtualEnvironment.java            # 统一虚拟环境接口
│   ├── RootManager.java                  # Root权限管理
│   ├── AppStore.java                     # 应用商店
│   ├── APKInstaller.java                 # APK安装器
│   ├── AssetsManager.java                # 资源管理器
│   ├── SystemTools.java                  # 系统工具
│   ├── NetworkManager.java               # 网络管理器
│   ├── AppStoreActivity.java             # 应用商店界面
│   ├── PermissionsActivity.java          # 权限管理界面
│   └── VirtualAndroidUIActivity.java      # 虚拟环境UI
├── app/src/main/res/                     # Android资源文件
│   ├── layout/          # 布局文件
│   ├── values/          # 值资源
│   └── xml/             # 配置文件
├── build.gradle                          # 项目构建配置
├── settings.gradle                       # 项目设置
├── gradle.properties                     # Gradle属性
├── gradlew                              # Gradle包装器脚本
├── gradlew.bat                          # Windows Gradle包装器脚本
├── README.md                            # 项目说明
├── BUILD_INSTRUCTIONS.md                # 构建说明
├── init-virtual-env.sh                  # Linux初始化脚本
├── init-virtual-env.bat                 # Windows初始化脚本
├── build.sh                            # Linux构建脚本
├── build.bat                           # Windows构建脚本
├── sign-apk.sh                         # Linux签名脚本
├── sign-apk.bat                        # Windows签名脚本
└── DEVELOPMENT_GUIDE.md                # 开发指南
```

## 🚀 使用说明

### 1. 构建应用

#### 方法1: 使用Android Studio (推荐)
1. 确保已安装Android Studio和最新版本的Android SDK
2. 克隆此项目到本地
3. 在Android Studio中打开项目
4. 等待Gradle同步完成
5. 连接Android设备或启动模拟器
6. 点击"运行"按钮构建并安装应用

#### 方法2: 使用命令行
```bash
# Linux/macOS
./init-virtual-env.sh  # 初始化开发环境
./gradlew assembleDebug  # 构建APK
adb install app/build/outputs/apk/debug/app-debug.apk  # 安装到设备

# Windows
init-virtual-env.bat  # 初始化开发环境
gradlew.bat assembleDebug  # 构建APK
adb install app\build\outputs\apk\debug\app-debug.apk  # 安装到设备
```

### 2. 应用使用

1. **首次启动应用**
   - 应用会检查设备是否支持虚拟化
   - 如果支持，会显示"启动虚拟安卓"按钮

2. **启动虚拟环境**
   - 点击"启动虚拟安卓"按钮
   - 等待虚拟环境启动（可能需要几分钟）
   - 虚拟环境启动后，可以查看环境状态

3. **管理Root权限**
   - 点击"管理Root权限"进入权限设置
   - 可以配置root权限和系统工具

4. **使用应用商店**
   - 点击"打开应用商店"浏览可用应用
   - 选择应用并点击"安装"
   - 安装的应用会在虚拟环境中运行

### 3. 高级功能

#### 网络管理
- 查看网络状态
- 控制WiFi连接
- 配置网络参数

#### 系统工具
- 使用命令行工具
- 执行系统命令
- 管理文件系统

#### 应用管理
- 安装/卸载应用
- 更新应用
- 查看应用状态

## ⚠️ 重要注意事项

1. **Root权限要求**
   - 此应用需要设备root权限才能正常运行
   - 虚拟环境管理需要root权限
   - 请确保您了解root权限的风险

2. **性能影响**
   - 虚拟环境会占用大量存储空间和CPU资源
   - 首次启动可能需要较长时间初始化
   - 建议在具有足够性能的设备上使用

3. **兼容性**
   - 仅支持ARM架构设备
   - 需要Android 7.0或更高版本
   - 需要KVM虚拟化支持

4. **安全考虑**
   - 仅安装可信来源的应用
   - 虚拟环境中的应用与主系统隔离
   - 请勿在重要设备上使用

## 🔧 故障排除

### 常见问题

1. **QEMU启动失败**
   - 检查设备是否支持KVM
   - 确保有足够存储空间
   - 检查内核文件是否完整

2. **应用安装失败**
   - 检查APK文件是否完整
   - 确认签名正确
   - 检查权限设置

3. **网络连接问题**
   - 检查WiFi状态
   - 验证网络配置
   - 检查防火墙设置

### 调试方法

1. **查看日志**
   ```bash
   adb logcat | grep "AndroidVirtual"
   ```

2. **检查文件系统**
   ```bash
   adb shell
   cd /data/data/com.example.androidvirtual
   ls -la
   ```

3. **重启服务**
   ```bash
   adb shell am force-stop com.example.androidvirtual
   adb shell am start -n com.example.androidvirtual/.MainActivity
   ```

## 📝 开发说明

### Windows脚本说明

项目包含Windows脚本文件（.bat），这些是**开发辅助工具**，不会安装到Android设备：

- **init-virtual-env.bat** - 在Windows系统上初始化开发环境
- **build.bat** - 在Windows系统上构建APK
- **sign-apk.bat** - 在Windows系统上签名APK

### 实际Android应用内容

当应用部署到Android设备时，只包含以下内容：

- 所有Java类文件
- 所有Android资源文件
- AndroidManifest.xml配置
- 必要的权限声明

## 📄 许可证

本项目仅供学习和研究使用。请遵守相关法律法规，不要用于非法用途。

## 🆘 技术支持

如果您遇到问题，请：

1. 查看故障排除部分
2. 检查设备兼容性
3. 确认系统要求
4. 查看应用日志

## 🚨 免责声明

本应用仅供学习和研究使用。使用本应用可能导致设备性能下降或其他问题，请在充分了解风险的情况下使用。开发者不对使用本应用造成的任何损失负责。