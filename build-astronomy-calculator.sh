#!/bin/bash

# 天文学计算器构建脚本
# 用于构建和安装天文学计算器安卓应用

echo "开始构建天文学计算器..."

# 检查Java环境
if ! command -v java &> /dev/null; then
    echo "错误: 未找到Java环境，请安装Java JDK 11或更高版本"
    exit 1
fi

# 检查Android SDK环境
if [ -z "$ANDROID_HOME" ] && [ -z "$ANDROID_SDK_ROOT" ]; then
    echo "错误: 未设置ANDROID_HOME或ANDROID_SDK_ROOT环境变量"
    echo "请设置Android SDK路径"
    exit 1
fi

# 设置路径
SDK_ROOT=${ANDROID_HOME:-$ANDROID_SDK_ROOT}
BUILD_TOOLS="$SDK_ROOT/build-tools/"
AAPT="$BUILD_TOOLS/aapt"

# 检查aapt工具
if [ ! -f "$AAPT" ]; then
    echo "错误: 未找到aapt工具，请确保Android SDK已正确安装"
    exit 1
fi

# 创建输出目录
mkdir -p app/build/outputs/apk/debug

# 清理之前的构建
echo "清理之前的构建..."
./gradlew clean

# 构建应用
echo "构建应用..."
./gradlew assembleDebug

if [ $? -eq 0 ]; then
    echo "构建成功！"
    
    # 查找生成的APK文件
    APK_FILE=$(find app/build/outputs/apk/debug -name "*.apk" | head -n 1)
    
    if [ -n "$APK_FILE" ]; then
        echo "APK文件生成: $APK_FILE"
        
        # 检查是否连接了设备
        if adb devices | grep -v "List of devices" | grep -q "device"; then
            echo "检测到已连接的设备，正在安装..."
            adb install "$APK_FILE"
            
            if [ $? -eq 0 ]; then
                echo "安装成功！"
                echo "请在设备上启动'天文学计算器'应用"
            else
                echo "安装失败！"
                exit 1
            fi
        else
            echo "未检测到已连接的设备"
            echo "请连接Android设备并启用USB调试模式"
            echo "然后运行以下命令手动安装:"
            echo "adb install \"$APK_FILE\""
        fi
    else
        echo "错误: 未找到生成的APK文件"
        exit 1
    fi
else
    echo "构建失败！"
    exit 1
fi