# Android Virtual Machine App - 发布说明

## 版本信息
- 版本号: 1.0
- 构建日期: 2026-12-14
- 构建时间: 13:44:33

## 文件说明

### 应用文件
- app/ - Android应用源代码和资源
- build.gradle - 项目构建配置
- settings.gradle - 项目设置
- gradle.properties - Gradle属性
- gradlew - Linux/macOS Gradle包装器
- gradlew.bat - Windows Gradle包装器
- gradle/ - Gradle包装器目录

### 脚本文件
- init-virtual-env.sh/.bat - 初始化开发环境
- build-apk.sh/.bat - 构建APK
- sign-apk.sh/.bat - 签名APK
- install.sh/.bat - 安装到设备
- build-and-install.sh/.bat - 一键构建和安装

### 文档文件
- README.md - 项目说明
- INSTALL_GUIDE.md - 安装指南
- DEVELOPMENT_GUIDE.md - 开发指南
- PROJECT_COMPLETION_REPORT.md - 项目完成报告
- FINAL_PROJECT_SUMMARY.md - 项目总结
- RELEASE_NOTES.md - 发布说明

## 使用方法

### 1. 快速开始
Android Virtual Machine App - 一键构建和安装
==============================================
检查环境...
错误: ANDROID_HOME 环境变量未设置
请设置Android SDK的路径，例如：
export ANDROID_HOME=/path/to/android-sdk

### 2. 手动构建
初始化 Android Virtual Environment...
检查依赖项...
错误: ANDROID_HOME 环境变量未设置
请设置Android SDK的路径，例如：
export ANDROID_HOME=/path/to/android-sdk
开始构建 Android Virtual Machine App...
错误: ANDROID_HOME 环境变量未设置
请设置Android SDK的路径，例如：
export ANDROID_HOME=/path/to/android-sdk
开始签名APK...
错误: APK文件不存在
请先构建APK
开始安装 Android Virtual Machine App...
错误: APK文件不存在
请先构建APK

## 系统要求

### 设备要求
- Android 7.0+ (API 24+)
- ARM架构处理器
- KVM虚拟化支持
- 2GB+ 存储空间
- Root权限

### 开发环境
- Java JDK 11+
- Android SDK
- Android NDK (可选)

## 注意事项

1. 确保设备支持KVM虚拟化
2. 确保有足够的存储空间
3. 确保已授予Root权限
4. 首次启动可能需要几分钟时间

## 技术支持

如遇问题，请查看INSTALL_GUIDE.md中的故障排除部分。

## 免责声明

本应用仅供学习和研究使用。使用本应用可能导致设备性能下降或其他问题，请在充分了解风险的情况下使用。开发者不对使用本应用造成的任何损失负责。

---
