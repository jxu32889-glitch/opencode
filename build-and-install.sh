#!/bin/bash

# Android Virtual Machine App 一键构建和安装脚本

echo "Android Virtual Machine App - 一键构建和安装"
echo "=============================================="

# 检查环境
echo "检查环境..."

# 检查Java
if ! command -v java &> /dev/null; then
    echo "错误: Java 未安装"
    echo "请安装 Java JDK"
    exit 1
fi

# 检查Android SDK
if [ -z "$ANDROID_HOME" ]; then
    echo "错误: ANDROID_HOME 环境变量未设置"
    echo "请设置Android SDK的路径，例如："
    echo "export ANDROID_HOME=/path/to/android-sdk"
    exit 1
fi

# 检查设备连接
if ! adb devices | grep -q "device"; then
    echo "警告: 未连接Android设备"
    echo "将构建APK文件，但不会自动安装"
    echo ""
fi

# 初始化环境
echo "初始化环境..."
./init-virtual-env.sh

# 构建APK
echo "构建APK..."
./build-apk.sh

if [ $? -ne 0 ]; then
    echo "构建失败！"
    exit 1
fi

# 签名APK
echo "签名APK..."
./sign-apk.sh

if [ $? -ne 0 ]; then
    echo "签名失败！"
    exit 1
fi

# 检查设备连接
if adb devices | grep -q "device"; then
    # 安装APK
    echo "安装APK..."
    ./install.sh
    
    if [ $? -eq 0 ]; then
        echo ""
        echo "=============================================="
        echo "安装完成！"
        echo "请在Android设备上打开应用并按照提示操作"
        echo "=============================================="
    fi
else
    echo ""
    echo "=============================================="
    echo "构建完成！"
    echo "APK文件位置: app/build/outputs/apk/debug/app-debug.apk"
    echo "请手动安装到Android设备"
    echo "=============================================="
fi