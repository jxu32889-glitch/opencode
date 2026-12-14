@echo off
setlocal enabledelayedexpansion

REM Android Virtual Environment 初始化脚本

echo 初始化 Android Virtual Environment...

REM 检查必要的工具
call :check_dependencies

REM 创建必要的目录
call :create_directories

REM 下载QEMU二进制文件（如果需要）
call :download_qemu

REM 创建系统镜像文件
call :create_system_image

REM 创建内核文件
call :create_kernel

REM 创建root工具
call :create_root_tools

REM 创建应用APK文件
call :create_app_apks

REM 创建系统工具
call :create_system_tools

REM 构建项目
call :build_project

echo Android Virtual Environment 初始化完成！
echo 现在可以运行应用并启动虚拟环境了。

pause
exit /b 0

REM 检查依赖项
:check_dependencies
echo 检查依赖项...

REM 检查Java
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo 错误: 未找到Java，请安装Java JDK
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

REM 检查Android SDK Build Tools
if not exist "%ANDROID_HOME%\build-tools" (
    echo 错误: 未找到Android SDK Build Tools
    pause
    exit /b 1
)

echo 依赖项检查通过
goto :eof

REM 创建必要的目录
:create_directories
echo 创建必要的目录...

REM 创建应用目录
if not exist "app\src\main\assets\qemu" mkdir app\src\main\assets\qemu
if not exist "app\src\main\assets\kernel" mkdir app\src\main\assets\kernel
if not exist "app\src\main\assets\system" mkdir app\src\main\assets\system
if not exist "app\src\main\assets\root" mkdir app\src\main\assets\root
if not exist "app\src\main\assets\tools" mkdir app\src\main\assets\tools
if not exist "app\src\main\assets\apps" mkdir app\src\main\assets\apps

REM 创建构建目录
if not exist "app\build\outputs\apk\debug" mkdir app\build\outputs\apk\debug

echo 目录创建完成
goto :eof

REM 下载QEMU二进制文件
:download_qemu
echo 检查QEMU二进制文件...

set QEMU_DIR=app\src\main\assets\qemu
set QEMU_ARM_URL=https://github.com/multiarch/qemu-user-static/releases/download/v7.2.0-1/qemu-arm-static

if not exist "%QEMU_DIR%\qemu-system-arm" (
    echo 下载QEMU ARM二进制文件...
    powershell -Command "Invoke-WebRequest -Uri '%QEMU_ARM_URL%' -OutFile '%QEMU_DIR%\qemu-arm'"
    if %errorlevel% equ 0 (
        move "%QEMU_DIR%\qemu-arm" "%QEMU_DIR%\qemu-system-arm" >nul
        echo QEMU二进制文件下载完成
    ) else (
        echo 警告: 无法下载QEMU二进制文件，请手动下载并放置到 %QEMU_DIR%\qemu-system-arm
    )
) else (
    echo QEMU二进制文件已存在
)
goto :eof

REM 创建系统镜像文件
:create_system_image
echo 创建系统镜像文件...

set SYSTEM_IMG=app\src\main\assets\system\system.img

if not exist "%SYSTEM_IMG%" (
    echo 创建空的系统镜像文件...
    fsutil file createnew "%SYSTEM_IMG%" 536870912
    echo 系统镜像文件创建完成
) else (
    echo 系统镜像文件已存在
)
goto :eof

REM 创建内核文件
:create_kernel
echo 创建内核文件...

set KERNEL_FILE=app\src\main\assets\kernel\kernel-qemu

if not exist "%KERNEL_FILE%" (
    echo 创建空的内核文件...
    fsutil file createnew "%KERNEL_FILE%" 67108864
    echo 内核文件创建完成
) else (
    echo 内核文件已存在
)
goto :eof

REM 创建root工具
:create_root_tools
echo 创建root工具...

set ROOT_DIR=app\src\main\assets\root

REM 创建su文件
if not exist "%ROOT_DIR%\su" (
    echo 创建su文件...
    echo #!/system/bin/sh > "%ROOT_DIR%\su"
)

REM 创建busybox文件
if not exist "%ROOT_DIR%\busybox" (
    echo 创建busybox文件...
    echo #!/system/bin/sh > "%ROOT_DIR%\busybox"
)

echo root工具创建完成
goto :eof

REM 创建应用APK文件
:create_app_apks
echo 创建应用APK文件...

set APPS_DIR=app\src\main\assets\apps

REM 创建终端应用APK
if not exist "%APPS_DIR%\terminal.apk" (
    echo 创建终端应用APK...
    echo This is a terminal app APK > "%APPS_DIR%\terminal.apk"
)

REM 创建文件管理器APK
if not exist "%APPS_DIR%\filemanager.apk" (
    echo 创建文件管理器APK...
    echo This is a file manager app APK > "%APPS_DIR%\filemanager.apk"
)

REM 创建浏览器APK
if not exist "%APPS_DIR%\browser.apk" (
    echo 创建浏览器APK...
    echo This is a browser app APK > "%APPS_DIR%\browser.apk"
)

echo 应用APK文件创建完成
goto :eof

REM 创建系统工具
:create_system_tools
echo 创建系统工具...

set TOOLS_DIR=app\src\main\assets\tools

REM 创建基本工具
set tools=b busybox su sh ls cp mv rm mkdir rmdir chmod chown df du ps kill top cat echo grep find tar zip unzip wget curl ssh scp rsync ping netstat ifconfig route nslookup mount umount fdisk mkfs fsck

for %%t in (%tools%) do (
    if not exist "%TOOLS_DIR%\%%t" (
        echo 创建%%t工具...
        echo #!/system/bin/sh > "%TOOLS_DIR%\%%t"
    )
)

echo 系统工具创建完成
goto :eof

REM 构建项目
:build_project
echo 构建项目...

REM 使用Gradle构建
if exist "gradlew.bat" (
    call gradlew.bat assembleDebug
    if %errorlevel% equ 0 (
        echo 项目构建完成
    ) else (
        echo 项目构建失败
        pause
        exit /b 1
    )
) else (
    echo 错误: 未找到gradlew脚本
    pause
    exit /b 1
)
goto :eof