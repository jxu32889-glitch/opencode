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

# 检查是否安装了Gradle
if ! command -v gradle &> /dev/null; then
    echo "错误: Gradle 未安装"
    echo "请安装 Gradle 或使用 ./gradlew 脚本"
    exit 1
fi

# 清理之前的构建
echo "清理之前的构建..."
./gradlew clean

# 构建Debug版本的APK
echo "构建Debug版本APK..."
./gradlew assembleDebug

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