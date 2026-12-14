# Android Virtual Machine App - 快速开始指南

## 📱 应用简介

这是一个在Android设备上运行完整虚拟Android环境的Android应用，具有root权限，支持安装和运行Android应用。

## 🚀 快速开始

### 1. 下载和解压

```bash
# 下载发布包
wget https://github.com/your-repo/AndroidVirtualMachine/releases/download/1.0/AndroidVirtualMachine-1.0.zip

# 解压发布包
unzip AndroidVirtualMachine-1.0.zip
cd dist
```

### 2. 一键安装

#### Linux/macOS
```bash
./build-and-install.sh
```

#### Windows
```batch
build-and-install.bat
```

### 3. 手动安装（如果一键安装失败）

#### 步骤1: 初始化环境
```bash
# Linux/macOS
./init-virtual-env.sh

# Windows
init-virtual-env.bat
```

#### 步骤2: 构建APK
```bash
# Linux/macOS
./build-apk.sh

# Windows
build-apk.bat
```

#### 步骤3: 签名APK
```bash
# Linux/macOS
./sign-apk.sh

# Windows
sign-apk.bat
```

#### 步骤4: 安装到设备
```bash
# Linux/macOS
./install.sh

# Windows
install.bat
```

## 📋 系统要求

### 设备要求
- **Android 7.0 (API 24) 或更高版本**
- **ARM架构处理器** (ARMv7, ARMv8)
- **设备需要支持KVM虚拟化**
- **至少2GB可用存储空间**
- **需要Root权限** (用于虚拟环境管理)

### 开发环境要求
- **Java JDK** - 11或更高版本
- **Android SDK** - 包含Build Tools
- **Android NDK** - 可选，用于原生代码

## 🔧 环境配置

### 1. 设置Android SDK路径

#### Linux/macOS
```bash
export ANDROID_HOME=/path/to/android-sdk
export PATH=$PATH:$ANDROID_HOME/tools:$ANDROID_HOME/platform-tools
```

#### Windows
```batch
set ANDROID_HOME=C:\path\to\android-sdk
set PATH=%PATH%;%ANDROID_HOME%\tools;%ANDROID_HOME%\platform-tools
```

### 2. 启用USB调试

1. 在Android设备上打开"设置"
2. 进入"关于手机"
3. 连续点击"版本号"7次，启用开发者选项
4. 返回"设置"，进入"系统" > "开发者选项"
5. 启用"USB调试"

### 3. 连接设备

```bash
# 检查设备连接
adb devices
```

## 📱 应用使用

### 1. 首次启动
1. 在Android设备上打开应用
2. 授予必要权限
3. 点击"启动虚拟安卓"按钮

### 2. 启动虚拟环境
- 等待虚拟环境启动（可能需要几分钟）
- 虚拟环境启动后，可以查看环境状态

### 3. 使用应用商店
- 点击"打开应用商店"浏览可用应用
- 选择应用并点击"安装"
- 安装的应用会在虚拟环境中运行

### 4. 管理Root权限
- 点击"管理Root权限"进入权限设置
- 可以配置root权限和系统工具

## 🔧 故障排除

### 常见问题

#### 1. 构建失败
- 确保已安装Java JDK
- 确保已设置ANDROID_HOME环境变量
- 确保已安装Android SDK Build Tools

#### 2. 设备连接问题
- 确保USB调试已启用
- 尝试更换USB线缆
- 重启ADB服务：`adb kill-server && adb start-server`

#### 3. APK安装失败
- 确保APK文件完整
- 检查设备存储空间
- 尝试卸载旧版本后重新安装

#### 4. 虚拟环境启动失败
- 检查设备是否支持KVM
- 确保有足够存储空间
- 检查root权限是否正确授予

### 调试方法

#### 查看日志
```bash
adb logcat | grep "AndroidVirtual"
```

#### 检查文件系统
```bash
adb shell
cd /data/data/com.example.androidvirtual
ls -la
```

#### 重启应用
```bash
adb shell am force-stop com.example.androidvirtual
adb shell am start -n com.example.androidvirtual/.MainActivity
```

## 📄 许可证

本项目仅供学习和研究使用。请遵守相关法律法规，不要用于非法用途。

## 🆘 技术支持

如果您遇到问题，请查看INSTALL_GUIDE.md文件中的故障排除部分。

## 🚨 免责声明

本应用仅供学习和研究使用。使用本应用可能导致设备性能下降或其他问题，请在充分了解风险的情况下使用。开发者不对使用本应用造成的任何损失负责。

---

## 🎉 恭喜！

您已成功安装了Android Virtual Machine App。现在您可以：

1. 启动完整的Android虚拟环境
2. 安装和管理应用
3. 使用root权限
4. 管理网络设置

享受您的虚拟Android环境！