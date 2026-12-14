#!/bin/bash

# Android Virtual Machine App 安装脚本

echo "开始安装 Android Virtual Machine App..."

# 检查APK文件是否存在
if [ ! -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    echo "错误: APK文件不存在"
    echo "请先构建APK"
    exit 1
fi

# 检查是否连接了设备
if ! adb devices | grep -q "device"; then
    echo "错误: 未连接Android设备"
    echo "请连接Android设备并启用USB调试"
    exit 1
fi

# 安装APK
echo "安装APK到设备..."
adb install app/build/outputs/apk/debug/app-debug.apk

if [ $? -eq 0 ]; then
    echo "APK安装成功！"
    echo ""
    echo "启动应用..."
    adb shell am start -n com.example.androidvirtual/.MainActivity
else
    echo "APK安装失败！"
    exit 1
fi