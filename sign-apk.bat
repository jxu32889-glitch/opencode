@echo off
echo 开始签名APK...

REM 检查APK文件是否存在
if not exist "app\build\outputs\apk\debug\app-debug.apk" (
    echo 错误: APK文件不存在
    echo 请先构建APK
    pause
    exit /b 1
)

REM 创建密钥库（如果不存在）
if not exist "android-keystore.jks" (
    echo 创建Android密钥库...
    keytool -genkey -v -keystore android-keystore.jks ^
        -alias androidvirtual ^
        -keyalg RSA ^
        -keysize 2048 ^
        -validity 10000 ^
        -storepass androidvirtual ^
        -keypass androidvirtual ^
        -dname "CN=Android Virtual Machine, OU=Android, O=Android Virtual Machine, C=US"
    
    if %errorlevel% neq 0 (
        echo 创建密钥库失败
        pause
        exit /b 1
    )
    echo 密钥库创建成功
)

REM 签名APK
echo 签名APK...
jarsigner -verbose -sigalg SHA1withRSA -digestalg SHA1 ^
    -keystore android-keystore.jks ^
    -storepass androidvirtual ^
    -keypass androidvirtual ^
    app\build\outputs\apk\debug\app-debug.apk ^
    androidvirtual

if %errorlevel% neq 0 (
    echo APK签名失败
    pause
    exit /b 1
)

REM 对齐APK
echo 对齐APK...
zipalign -v 4 app\build\outputs\apk\debug\app-debug.apk app\build\outputs\apk\debug\app-debug-aligned.apk

if %errorlevel% neq 0 (
    echo APK对齐失败
    pause
    exit /b 1
)

REM 重命名最终APK
move app\build\outputs\apk\debug\app-debug-aligned.apk app\build\outputs\apk\debug\app-debug.apk

echo APK签名和对齐完成！
echo 已签名的APK文件位置: app\build\outputs\apk\debug\app-debug.apk

pause