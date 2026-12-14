#!/bin/bash

# Android Virtual Machine App - 验证脚本
# 验证发布包是否包含所有必要的文件

echo "验证 Android Virtual Machine App 发布包..."
echo "========================================"

# 检查发布包是否存在
if [ ! -f "AndroidVirtualMachine-1.0.zip" ]; then
    echo "错误: 发布包不存在"
    exit 1
fi

# 检查发布目录是否存在
if [ ! -d "dist" ]; then
    echo "错误: 发布目录不存在"
    exit 1
fi

# 检查应用源代码
echo "检查应用源代码..."
if [ ! -d "dist/app/src/main/java/com/example/androidvirtual" ]; then
    echo "错误: 应用源代码目录不存在"
    exit 1
fi

# 检查主要Java文件
JAVA_FILES=(
    "MainActivity.java"
    "VirtualAndroidManager.java"
    "VirtualAndroidManagerService.java"
    "VirtualEnvironment.java"
    "RootManager.java"
    "AppStore.java"
    "APKInstaller.java"
    "AssetsManager.java"
    "SystemTools.java"
    "NetworkManager.java"
    "AppStoreActivity.java"
    "PermissionsActivity.java"
    "VirtualAndroidUIActivity.java"
    "AppAdapter.java"
)

for file in "${JAVA_FILES[@]}"; do
    if [ ! -f "dist/app/src/main/java/com/example/androidvirtual/$file" ]; then
        echo "错误: Java文件不存在: $file"
        exit 1
    fi
done

# 检查资源文件
echo "检查资源文件..."
if [ ! -d "dist/app/src/main/res/layout" ]; then
    echo "错误: 布局资源目录不存在"
    exit 1
fi

if [ ! -d "dist/app/src/main/res/values" ]; then
    echo "错误: 值资源目录不存在"
    exit 1
fi

# 检查主要布局文件
LAYOUT_FILES=(
    "activity_main.xml"
    "activity_app_store.xml"
    "activity_permissions.xml"
    "activity_virtual_ui.xml"
)

for file in "${LAYOUT_FILES[@]}"; do
    if [ ! -f "dist/app/src/main/res/layout/$file" ]; then
        echo "错误: 布局文件不存在: $file"
        exit 1
    fi
done

# 检查资源值文件
VALUE_FILES=(
    "strings.xml"
    "colors.xml"
    "themes.xml"
)

for file in "${VALUE_FILES[@]}"; do
    if [ ! -f "dist/app/src/main/res/values/$file" ]; then
        echo "错误: 值资源文件不存在: $file"
        exit 1
    fi
done

# 检查AndroidManifest.xml
if [ ! -f "dist/app/src/main/AndroidManifest.xml" ]; then
    echo "错误: AndroidManifest.xml不存在"
    exit 1
fi

# 检查构建配置
echo "检查构建配置..."
if [ ! -f "dist/build.gradle" ]; then
    echo "错误: 项目构建配置不存在"
    exit 1
fi

if [ ! -f "dist/settings.gradle" ]; then
    echo "错误: 项目设置不存在"
    exit 1
fi

if [ ! -f "dist/gradle.properties" ]; then
    echo "错误: Gradle属性不存在"
    exit 1
fi

# 检查Gradle包装器
if [ ! -f "dist/gradlew" ]; then
    echo "错误: Linux Gradle包装器不存在"
    exit 1
fi

if [ ! -f "dist/gradlew.bat" ]; then
    echo "错误: Windows Gradle包装器不存在"
    exit 1
fi

if [ ! -d "dist/gradle/wrapper" ]; then
    echo "错误: Gradle包装器目录不存在"
    exit 1
fi

if [ ! -f "dist/gradle/wrapper/gradle-wrapper.jar" ]; then
    echo "错误: Gradle包装器JAR不存在"
    exit 1
fi

if [ ! -f "dist/gradle/wrapper/gradle-wrapper.properties" ]; then
    echo "错误: Gradle包装器属性不存在"
    exit 1
fi

# 检查脚本文件
echo "检查脚本文件..."
SCRIPT_FILES=(
    "init-virtual-env.sh"
    "init-virtual-env.bat"
    "build-apk.sh"
    "build-apk.bat"
    "sign-apk.sh"
    "sign-apk.bat"
    "install.sh"
    "install.bat"
    "build-and-install.sh"
    "build-and-install.bat"
)

for file in "${SCRIPT_FILES[@]}"; do
    if [ ! -f "dist/$file" ]; then
        echo "错误: 脚本文件不存在: $file"
        exit 1
    fi
done

# 检查文档文件
echo "检查文档文件..."
DOC_FILES=(
    "README.md"
    "INSTALL_GUIDE.md"
    "DEVELOPMENT_GUIDE.md"
    "PROJECT_COMPLETION_REPORT.md"
    "FINAL_PROJECT_SUMMARY.md"
    "RELEASE_NOTES.md"
)

for file in "${DOC_FILES[@]}"; do
    if [ ! -f "dist/$file" ]; then
        echo "错误: 文档文件不存在: $file"
        exit 1
    fi
done

# 检查应用构建配置
if [ ! -f "dist/app/build.gradle" ]; then
    echo "错误: 应用构建配置不存在"
    exit 1
fi

if [ ! -f "dist/app/proguard-rules.pro" ]; then
    echo "错误: Proguard规则不存在"
    exit 1
fi

# 检查XML文件
if [ ! -f "dist/app/src/main/res/xml/file_paths.xml" ]; then
    echo "错误: FileProvider路径配置不存在"
    exit 1
fi

echo "========================================"
echo "验证通过！发布包包含所有必要的文件。"
echo "========================================"

# 显示发布包大小
echo "发布包信息:"
echo "- ZIP文件大小: $(du -h AndroidVirtualMachine-1.0.zip | cut -f1)"
echo "- TAR.GZ文件大小: $(du -h AndroidVirtualMachine-1.0.tar.gz | cut -f1)"
echo "- 发布目录大小: $(du -sh dist | cut -f1)"

# 显示主要文件数量
echo "主要文件统计:"
echo "- Java文件: $(find dist/app/src/main/java/com/example/androidvirtual -name "*.java" | wc -l)"
echo "- 布局文件: $(find dist/app/src/main/res/layout -name "*.xml" | wc -l)"
echo "- 资源文件: $(find dist/app/src/main/res/values -name "*.xml" | wc -l)"
echo "- 脚本文件: ${#SCRIPT_FILES[@]}"
echo "- 文档文件: ${#DOC_FILES[@]}"

echo "========================================"
echo "验证完成！"
echo "========================================"