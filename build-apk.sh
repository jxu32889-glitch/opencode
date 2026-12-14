#!/bin/bash

# Android Virtual Machine App 构建脚本

echo "开始构建 Android Virtual Machine App..."

# 检查是否安装了Android SDK
if [ -z "$ANDROID_HOME" ]; then
    echo "错误: ANDROID_HOME 环境变量未设置"
    echo "请设置Android SDK的路径，例如："
    echo "export ANDROID_HOME=/path/to/android-sdk"
    exit 1
fi

# 检查是否安装了Java
if ! command -v java &> /dev/null; then
    echo "错误: Java 未安装"
    echo "请安装 Java JDK"
    exit 1
fi

# 检查是否安装了Android SDK Build Tools
if [ ! -d "$ANDROID_HOME/build-tools" ]; then
    echo "错误: Android SDK Build Tools 未安装"
    echo "请安装 Android SDK Build Tools"
    exit 1
fi

# 获取最新的build-tools版本
BUILD_TOOLS_VERSION=$(ls -t $ANDROID_HOME/build-tools | head -1)
echo "使用 Build Tools 版本: $BUILD_TOOLS_VERSION"

# 创建输出目录
mkdir -p app/build/outputs/apk/debug

# 清理之前的构建
echo "清理之前的构建..."
./gradlew clean --no-daemon

# 构建Debug版本的APK
echo "构建Debug版本APK..."
./gradlew assembleDebug --no-daemon

if [ $? -eq 0 ]; then
    echo "构建成功！"
    echo "APK文件位置: app/build/outputs/apk/debug/app-debug.apk"
    echo ""
    echo "安装APK到设备:"
    echo "adb install app/build/outputs/apk/debug/app-debug.apk"
else
    echo "构建失败！"
    exit 1
fi