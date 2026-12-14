@echo off
echo 开始构建 Android Virtual Machine App...

REM 检查是否安装了Android SDK
if "%ANDROID_HOME%"=="" (
    echo 错误: ANDROID_HOME 环境变量未设置
    echo 请设置Android SDK的路径，例如：
    echo set ANDROID_HOME=C:\path\to\android-sdk
    pause
    exit /b 1
)

REM 检查是否安装了Java
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo 错误: Java 未安装
    echo 请安装 Java JDK
    pause
    exit /b 1
)

REM 检查是否安装了Android SDK Build Tools
if not exist "%ANDROID_HOME%\build-tools" (
    echo 错误: Android SDK Build Tools 未安装
    echo 请安装 Android SDK Build Tools
    pause
    exit /b 1
)

REM 获取最新的build-tools版本
for /d %%d in ("%ANDROID_HOME%\build-tools\*") do set BUILD_TOOLS_VERSION=%%~nxd
echo 使用 Build Tools 版本: %BUILD_TOOLS_VERSION%

REM 创建输出目录
if not exist "app\build\outputs\apk\debug" mkdir app\build\outputs\apk\debug

REM 清理之前的构建
echo 清理之前的构建...
call gradlew.bat clean --no-daemon

REM 构建Debug版本的APK
echo 构建Debug版本APK...
call gradlew.bat assembleDebug --no-daemon

if %errorlevel% equ 0 (
    echo 构建成功！
    echo APK文件位置: app\build\outputs\apk\debug\app-debug.apk
    echo.
    echo 安装APK到设备:
    echo adb install app\build\outputs\apk\debug\app-debug.apk
) else (
    echo 构建失败！
    pause
    exit /b 1
)

pause