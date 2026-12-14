#!/bin/bash

# APK签名脚本

echo "开始签名APK..."

# 检查APK文件是否存在
if [ ! -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
    echo "错误: APK文件不存在"
    echo "请先构建APK"
    exit 1
fi

# 创建密钥库（如果不存在）
if [ ! -f "android-keystore.jks" ]; then
    echo "创建Android密钥库..."
    keytool -genkey -v -keystore android-keystore.jks \
        -alias androidvirtual \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -storepass androidvirtual \
        -keypass androidvirtual \
        -dname "CN=Android Virtual Machine, OU=Android, O=Android Virtual Machine, C=US"
    
    if [ $? -ne 0 ]; then
        echo "创建密钥库失败"
        exit 1
    fi
    echo "密钥库创建成功"
fi

# 签名APK
echo "签名APK..."
jarsigner -verbose -sigalg SHA1withRSA -digestalg SHA1 \
    -keystore android-keystore.jks \
    -storepass androidvirtual \
    -keypass androidvirtual \
    app/build/outputs/apk/debug/app-debug.apk \
    androidvirtual

if [ $? -ne 0 ]; then
    echo "APK签名失败"
    exit 1
fi

# 对齐APK
echo "对齐APK..."
zipalign -v 4 app/build/outputs/apk/debug/app-debug.apk app/build/outputs/apk/debug/app-debug-aligned.apk

if [ $? -ne 0 ]; then
    echo "APK对齐失败"
    exit 1
fi

# 重命名最终APK
mv app/build/outputs/apk/debug/app-debug-aligned.apk app/build/outputs/apk/debug/app-debug.apk

echo "APK签名和对齐完成！"
echo "已签名的APK文件位置: app/build/outputs/apk/debug/app-debug.apk"