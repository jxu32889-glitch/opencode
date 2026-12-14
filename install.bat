@echo off
echo 开始安装 Android Virtual Machine App...

REM 检查APK文件是否存在
if not exist "app\build\outputs\apk\debug\app-debug.apk" (
    echo 错误: APK文件不存在
    echo 请先构建APK
    pause
    exit /b 1
)

REM 检查是否连接了设备
adb devices | findstr "device" >nul
if %errorlevel% neq 0 (
    echo 错误: 未连接Android设备
    echo 请连接Android设备并启用USB调试
    pause
    exit /b 1
)

REM 安装APK
echo 安装APK到设备...
adb install app\build\outputs\apk\debug\app-debug.apk

if %errorlevel% equ 0 (
    echo APK安装成功！
    echo.
    echo 启动应用...
    adb shell am start -n com.example.androidvirtual/.MainActivity
) else (
    echo APK安装失败！
    pause
    exit /b 1
)

pause