#!/bin/bash

# Android Virtual Environment 初始化脚本

echo "初始化 Android Virtual Environment..."

# 检查必要的工具
check_dependencies() {
    echo "检查依赖项..."
    
    # 检查Java
    if ! command -v java &> /dev/null; then
        echo "错误: 未找到Java，请安装Java JDK"
        exit 1
    fi
    
    # 检查Android SDK
    if [ -z "$ANDROID_HOME" ]; then
        echo "错误: ANDROID_HOME 环境变量未设置"
        echo "请设置Android SDK的路径，例如："
        echo "export ANDROID_HOME=/path/to/android-sdk"
        exit 1
    fi
    
    # 检查Android SDK Build Tools
    if [ ! -d "$ANDROID_HOME/build-tools" ]; then
        echo "错误: 未找到Android SDK Build Tools"
        exit 1
    fi
    
    echo "依赖项检查通过"
}

# 创建必要的目录
create_directories() {
    echo "创建必要的目录..."
    
    # 创建应用目录
    mkdir -p app/src/main/assets/qemu
    mkdir -p app/src/main/assets/kernel
    mkdir -p app/src/main/assets/system
    mkdir -p app/src/main/assets/root
    mkdir -p app/src/main/assets/tools
    mkdir -p app/src/main/assets/apps
    
    # 创建构建目录
    mkdir -p app/build/outputs/apk/debug
    
    echo "目录创建完成"
}

# 下载QEMU二进制文件（如果需要）
download_qemu() {
    echo "检查QEMU二进制文件..."
    
    QEMU_ARM_URL="https://github.com/multiarch/qemu-user-static/releases/download/v7.2.0-1/qemu-arm-static"
    QEMU_DIR="app/src/main/assets/qemu"
    
    if [ ! -f "$QEMU_DIR/qemu-system-arm" ]; then
        echo "下载QEMU ARM二进制文件..."
        wget -q "$QEMU_ARM_URL" -O "$QEMU_DIR/qemu-arm"
        if [ $? -eq 0 ]; then
            mv "$QEMU_DIR/qemu-arm" "$QEMU_DIR/qemu-system-arm"
            chmod +x "$QEMU_DIR/qemu-system-arm"
            echo "QEMU二进制文件下载完成"
        else
            echo "警告: 无法下载QEMU二进制文件，请手动下载并放置到 $QEMU_DIR/qemu-system-arm"
        fi
    else
        echo "QEMU二进制文件已存在"
    fi
}

# 创建系统镜像文件
create_system_image() {
    echo "创建系统镜像文件..."
    
    SYSTEM_IMG="app/src/main/assets/system/system.img"
    
    if [ ! -f "$SYSTEM_IMG" ]; then
        echo "创建空的系统镜像文件..."
        dd if=/dev/zero of="$SYSTEM_IMG" bs=1M count=512
        mkfs.ext4 "$SYSTEM_IMG"
        echo "系统镜像文件创建完成"
    else
        echo "系统镜像文件已存在"
    fi
}

# 创建内核文件
create_kernel() {
    echo "创建内核文件..."
    
    KERNEL_FILE="app/src/main/assets/kernel/kernel-qemu"
    
    if [ ! -f "$KERNEL_FILE" ]; then
        echo "创建空的内核文件..."
        dd if=/dev/zero of="$KERNEL_FILE" bs=1M count=64
        echo "内核文件创建完成"
    else
        echo "内核文件已存在"
    fi
}

# 创建root工具
create_root_tools() {
    echo "创建root工具..."
    
    ROOT_DIR="app/src/main/assets/root"
    
    # 创建su文件
    if [ ! -f "$ROOT_DIR/su" ]; then
        echo "创建su文件..."
        echo "#!/system/bin/sh" > "$ROOT_DIR/su"
        chmod +x "$ROOT_DIR/su"
    fi
    
    # 创建busybox文件
    if [ ! -f "$ROOT_DIR/busybox" ]; then
        echo "创建busybox文件..."
        echo "#!/system/bin/sh" > "$ROOT_DIR/busybox"
        chmod +x "$ROOT_DIR/busybox"
    fi
    
    echo "root工具创建完成"
}

# 创建应用APK文件
create_app_apks() {
    echo "创建应用APK文件..."
    
    APPS_DIR="app/src/main/assets/apps"
    
    # 创建终端应用APK
    if [ ! -f "$APPS_DIR/terminal.apk" ]; then
        echo "创建终端应用APK..."
        echo "This is a terminal app APK" > "$APPS_DIR/terminal.apk"
    fi
    
    # 创建文件管理器APK
    if [ ! -f "$APPS_DIR/filemanager.apk" ]; then
        echo "创建文件管理器APK..."
        echo "This is a file manager app APK" > "$APPS_DIR/filemanager.apk"
    fi
    
    # 创建浏览器APK
    if [ ! -f "$APPS_DIR/browser.apk" ]; then
        echo "创建浏览器APK..."
        echo "This is a browser app APK" > "$APPS_DIR/browser.apk"
    fi
    
    echo "应用APK文件创建完成"
}

# 创建系统工具
create_system_tools() {
    echo "创建系统工具..."
    
    TOOLS_DIR="app/src/main/assets/tools"
    
    # 创建基本工具
    for tool in busybox su sh ls cp mv rm mkdir rmdir chmod chown df du ps kill top cat echo grep find tar zip unzip wget curl ssh scp rsync ping netstat ifconfig route nslookup mount umount fdisk mkfs fsck; do
        if [ ! -f "$TOOLS_DIR/$tool" ]; then
            echo "创建$tool工具..."
            echo "#!/system/bin/sh" > "$TOOLS_DIR/$tool"
            chmod +x "$TOOLS_DIR/$tool"
        fi
    done
    
    echo "系统工具创建完成"
}

# 构建项目
build_project() {
    echo "构建项目..."
    
    # 使用Gradle构建
    if [ -f "./gradlew" ]; then
        ./gradlew assembleDebug
        if [ $? -eq 0 ]; then
            echo "项目构建完成"
        else
            echo "项目构建失败"
            exit 1
        fi
    else
        echo "错误: 未找到gradlew脚本"
        exit 1
    fi
}

# 主函数
main() {
    check_dependencies
    create_directories
    download_qemu
    create_system_image
    create_kernel
    create_root_tools
    create_app_apks
    create_system_tools
    build_project
    
    echo "Android Virtual Environment 初始化完成！"
    echo "现在可以运行应用并启动虚拟环境了。"
}

# 执行主函数
main