#!/bin/bash

# 天文学计算器APK构建脚本
# 用于构建Android应用APK文件

echo "🚀 开始构建天文学计算器APK..."

# 检查Java环境
if ! command -v java &> /dev/null; then
    echo "❌ Java未安装，请先安装Java 17或更高版本"
    exit 1
fi

# 检查Android SDK环境
if [ -z "$ANDROID_HOME" ]; then
    echo "❌ ANDROID_HOME环境变量未设置"
    echo "请设置Android SDK路径，例如："
    echo "export ANDROID_HOME=/path/to/android-sdk"
    exit 1
fi

# 检查Gradle
if ! command -v gradle &> /dev/null; then
    echo "❌ Gradle未安装，请先安装Gradle"
    exit 1
fi

# 进入项目目录
cd "$(dirname "$0")"

# 清理之前的构建
echo "🧹 清理之前的构建..."
./gradlew clean

# 构建APK
echo "🔨 构建APK文件..."
./gradlew assembleDebug

# 检查构建结果
if [ -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    echo "✅ APK构建成功！"
    echo "📱 APK文件位置：app/build/outputs/apk/debug/app-debug.apk"
    
    # 显示APK信息
    echo "📊 APK信息："
    aapt dump badging app/build/outputs/apk/debug/app-debug.apk | grep -E "package|versionCode|versionName"
    
    # 计算文件大小
    file_size=$(du -h app/build/outputs/apk/debug/app-debug.apk | cut -f1)
    echo "📦 文件大小：$file_size"
    
    echo ""
    echo "🎉 天文学计算器APK构建完成！"
    echo "📱 可以通过以下方式安装："
    echo "   1. 将APK文件传输到Android设备并安装"
    echo "   2. 使用adb安装：adb install app/build/outputs/apk/debug/app-debug.apk"
    echo "   3. 在Android设备上直接点击APK文件安装"
    
else
    echo "❌ APK构建失败！"
    echo "请检查以下内容："
    echo "1. Java版本是否为17或更高"
    echo "2. Android SDK是否正确配置"
    echo "3. 项目依赖是否完整"
    echo "4. 网络连接是否正常"
    exit 1
fi