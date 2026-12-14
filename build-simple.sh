#!/bin/bash

# Android Virtual Machine App 简单构建脚本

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

# 编译Java文件
echo "编译Java文件..."
javac -d app/build/classes -cp "$ANDROID_HOME/platforms/android-34/android.jar" \
    -sourcepath app/src/main/java \
    app/src/main/java/com/example/androidvirtual/*.java

if [ $? -ne 0 ]; then
    echo "Java编译失败！"
    exit 1
fi

# 打包APK
echo "打包APK..."
cd app
$ANDROID_HOME/build-tools/$BUILD_TOOLS_VERSION/aapt package -f -M AndroidManifest.xml \
    -S res \
    -I "$ANDROID_HOME/platforms/android-34/android.jar" \
    -F build/outputs/apk/debug/app-debug.apk

if [ $? -ne 0 ]; then
    echo "APK打包失败！"
    exit 1
fi

# 添加classes.dex
$ANDROID_HOME/build-tools/$BUILD_TOOLS_VERSION/dx --dex --output=build/classes.dex build/classes

if [ $? -ne 0 ]; then
    echo "Dex转换失败！"
    exit 1
fi

# 添加classes.dex到APK
$ANDROID_HOME/build-tools/$BUILD_TOOLS_VERSION/aapt add build/outputs/apk/debug/app-debug.apk build/classes.dex

if [ $? -ne 0 ]; then
    echo "添加classes.dex失败！"
    exit 1
fi

# 签名APK
echo "签名APK..."
$ANDROID_HOME/build-tools/$BUILD_TOOLS_VERSION/zipalign -v 4 build/outputs/apk/debug/app-debug.apk build/outputs/apk/debug/app-debug-aligned.apk

if [ $? -ne 0 ]; then
    echo "APK对齐失败！"
    exit 1
fi

# 重命名最终APK
mv build/outputs/apk/debug/app-debug-aligned.apk build/outputs/apk/debug/app-debug.apk

echo "构建成功！"
echo "APK文件位置: app/build/outputs/apk/debug/app-debug.apk"
echo ""
echo "安装APK到设备:"
echo "adb install app/build/outputs/apk/debug/app-debug.apk"