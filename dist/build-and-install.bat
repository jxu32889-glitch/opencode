@echo off
echo Android Virtual Machine App - 一键构建和安装
echo ==============================================

REM 检查环境
echo 检查环境...

REM 检查Java
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo 错误: Java 未安装
    echo 请安装 Java JDK
    pause
    exit /b 1
)

REM 检查Android SDK
if "%ANDROID_HOME%"=="" (
    echo 错误: ANDROID_HOME 环境变量未设置
    echo 请设置Android SDK的路径，例如：
    echo set ANDROID_HOME=C:\path\to\android-sdk
    pause
    exit /b 1
)

REM 检查设备连接
adb devices | findstr "device" >nul
if %errorlevel% neq 0 (
    echo 警告: 未连接Android设备
    echo 将构建APK文件，但不会自动安装
    echo.
)

REM 初始化环境
echo 初始化环境...
call init-virtual-env.bat

REM 构建APK
echo 构建APK...
call build-apk.bat

if %errorlevel% neq 0 (
    echo 构建失败！
    pause
    exit /b 1
)

REM 签名APK
echo 签名APK...
call sign-apk.bat

if %errorlevel% neq 0 (
    echo 签名失败！
    pause
    exit /b 1
)

REM 检查设备连接
adb devices | findstr "device" >nul
if %errorlevel% equ 0 (
    REM 安装APK
    echo 安装APK...
    call install.bat
    
    if %errorlevel% equ 0 (
        echo.
        echo ==============================================
        echo 安装完成！
        echo 请在Android设备上打开应用并按照提示操作
        echo ==============================================
    )
) else (
    echo.
    echo ==============================================
    echo 构建完成！
    echo APK文件位置: app\build\outputs\apk\debug\app-debug.apk
    echo 请手动安装到Android设备
    echo ==============================================
)

pause