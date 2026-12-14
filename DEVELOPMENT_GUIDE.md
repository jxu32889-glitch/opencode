# Android Virtual Machine 开发指南

## 项目概述

这是一个**纯Android应用**，用于在Android设备上创建和管理虚拟Android环境。项目包含以下组件：

### 核心Android组件
- **MainActivity.java** - 主界面，用户交互
- **VirtualAndroidManager.java** - 虚拟环境管理
- **VirtualAndroidManagerService.java** - 后台服务
- **VirtualEnvironment.java** - 统一虚拟环境接口
- **RootManager.java** - Root权限管理
- **AppStore.java** - 应用商店功能
- **APKInstaller.java** - APK安装器
- **AssetsManager.java** - 资源管理器
- **SystemTools.java** - 系统工具
- **NetworkManager.java** - 网络管理器

### Android资源文件
- **布局文件** (activity_main.xml等) - 用户界面
- **字符串资源** (strings.xml) - 应用文本
- **主题资源** (themes.xml, colors.xml) - 应用外观
- **AndroidManifest.xml** - 应用配置

## 开发环境要求

### 开发工具
- **Android Studio** - 主要开发IDE
- **Java JDK** - 11或更高版本
- **Android SDK** - 包含Build Tools
- **Android NDK** - 可选，用于原生代码

### 支持平台
- **目标设备**: Android 7.0+ (API 24+)
- **架构**: ARM, ARM64
- **需要**: KVM支持, Root权限

## 开发流程

### 1. 环境准备
```bash
# 克隆项目
git clone <repository-url>
cd AndroidVirtualMachine

# 初始化开发环境
./init-virtual-env.sh  # Linux/macOS
# 或
init-virtual-env.bat  # Windows
```

### 2. 构建项目
```bash
# 使用Android Studio (推荐)
# 打开项目，等待Gradle同步，然后点击Run

# 或使用命令行
./gradlew assembleDebug  # Linux/macOS
# 或
gradlew.bat assembleDebug  # Windows
```

### 3. 安装到设备
```bash
# 连接Android设备
adb install app/build/outputs/apk/debug/app-debug.apk
```

### 4. 运行应用
1. 在设备上打开应用
2. 授予必要权限
3. 点击"启动虚拟安卓"
4. 使用"应用商店"安装应用

## Windows脚本说明

### init-virtual-env.bat
- **用途**: 在Windows系统上初始化开发环境
- **功能**: 
  - 创建必要的目录结构
  - 下载QEMU二进制文件
  - 创建系统镜像文件
  - 生成工具文件
- **注意**: 这是**开发工具**，不会安装到Android设备

### build.bat
- **用途**: 在Windows系统上构建APK
- **功能**: 调用Gradle构建项目
- **注意**: 这是**开发工具**，不会安装到Android设备

### sign-apk.bat
- **用途**: 在Windows系统上签名APK
- **功能**: 使用keystore签名APK文件
- **注意**: 这是**开发工具**，不会安装到Android设备

## 实际Android应用功能

### 1. 虚拟环境管理
- 在Android设备上运行QEMU模拟器
- 创建完整的Android虚拟环境
- 支持文件系统虚拟化

### 2. Root权限
- 提供root权限管理
- 集成su二进制文件
- 支持系统工具

### 3. 应用商店
- 浏览可用应用
- 安装应用到虚拟环境
- 管理已安装应用

### 4. 网络功能
- WiFi控制
- 网络状态监控
- 网络配置管理

## 部署到Android设备

当您将此应用部署到Android设备时，只有以下内容会被安装：

### Android应用包
- 所有Java类文件
- 所有资源文件
- AndroidManifest.xml配置

### 不会安装的内容
- Windows脚本文件 (.bat)
- Linux脚本文件 (.sh)
- 开发工具脚本
- 构建配置文件

## 开发建议

### 1. 使用Android Studio
- 使用Android Studio进行开发
- 利用其可视化编辑器
- 使用Logcat查看日志

### 2. 测试设备
- 使用支持KVM的设备
- 确保设备有足够存储空间
- 测试不同Android版本

### 3. 性能优化
- 优化QEMU启动参数
- 减少内存使用
- 优化文件系统访问

### 4. 安全考虑
- 安全处理root权限
- 验证APK来源
- 保护用户数据

## 故障排除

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

### 调试技巧
- 使用Logcat查看详细日志
- 使用adb shell检查文件系统
- 使用adb logcat监控虚拟环境

## 总结

这个项目是一个**纯Android应用**，Windows脚本只是开发辅助工具。当应用部署到Android设备上时，只包含必要的Android组件和资源。开发完成后，用户可以在Android设备上使用这个应用来创建和管理虚拟Android环境。