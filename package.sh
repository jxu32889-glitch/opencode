#!/bin/bash

# Android Virtual Machine App - 打包脚本
# 创建一个完整的发布包，包含所有必要的文件

echo "开始打包 Android Virtual Machine App..."
echo "========================================"

# 创建发布目录
rm -rf dist
mkdir -p dist

# 创建应用子目录
mkdir -p dist/app

# 复制项目文件
echo "复制项目文件..."
cp -r app dist/
cp build.gradle dist/
cp settings.gradle dist/
cp gradle.properties dist/
cp gradlew dist/
cp gradlew.bat dist/
cp -r gradle dist/

# 复制脚本文件
echo "复制脚本文件..."
cp init-virtual-env.sh dist/
cp init-virtual-env.bat dist/
cp build-apk.sh dist/
cp build-apk.bat dist/
cp sign-apk.sh dist/
cp sign-apk.bat dist/
cp install.sh dist/
cp install.bat dist/
cp build-and-install.sh dist/
cp build-and-install.bat dist/

# 复制文档
echo "复制文档..."
cp README.md dist/
cp INSTALL_GUIDE.md dist/
cp DEVELOPMENT_GUIDE.md dist/
cp PROJECT_COMPLETION_REPORT.md dist/
cp FINAL_PROJECT_SUMMARY.md dist/

# 创建发布说明
cat > dist/RELEASE_NOTES.md << EOF
# Android Virtual Machine App - 发布说明

## 版本信息
- 版本号: 1.0
- 构建日期: $(date +%Y-%m-%d)
- 构建时间: $(date +%H:%M:%S)

## 文件说明

### 应用文件
- app/ - Android应用源代码和资源
- build.gradle - 项目构建配置
- settings.gradle - 项目设置
- gradle.properties - Gradle属性
- gradlew - Linux/macOS Gradle包装器
- gradlew.bat - Windows Gradle包装器
- gradle/ - Gradle包装器目录

### 脚本文件
- init-virtual-env.sh/.bat - 初始化开发环境
- build-apk.sh/.bat - 构建APK
- sign-apk.sh/.bat - 签名APK
- install.sh/.bat - 安装到设备
- build-and-install.sh/.bat - 一键构建和安装

### 文档文件
- README.md - 项目说明
- INSTALL_GUIDE.md - 安装指南
- DEVELOPMENT_GUIDE.md - 开发指南
- PROJECT_COMPLETION_REPORT.md - 项目完成报告
- FINAL_PROJECT_SUMMARY.md - 项目总结
- RELEASE_NOTES.md - 发布说明

## 使用方法

### 1. 快速开始
```bash
# 进入发布目录
cd dist

# Linux/macOS
./build-and-install.sh

# Windows
build-and-install.bat
```

### 2. 手动构建
```bash
# 1. 初始化环境
./init-virtual-env.sh

# 2. 构建APK
./build-apk.sh

# 3. 签名APK
./sign-apk.sh

# 4. 安装到设备
./install.sh
```

## 系统要求

### 设备要求
- Android 7.0+ (API 24+)
- ARM架构处理器
- KVM虚拟化支持
- 2GB+ 存储空间
- Root权限

### 开发环境
- Java JDK 11+
- Android SDK
- Android NDK (可选)

## 注意事项

1. 确保设备支持KVM虚拟化
2. 确保有足够的存储空间
3. 确保已授予Root权限
4. 首次启动可能需要几分钟时间

## 技术支持

如遇问题，请查看INSTALL_GUIDE.md中的故障排除部分。

## 免责声明

本应用仅供学习和研究使用。使用本应用可能导致设备性能下降或其他问题，请在充分了解风险的情况下使用。开发者不对使用本应用造成的任何损失负责。

---
EOF

# 创建压缩包
echo "创建压缩包..."
cd dist
zip -r ../AndroidVirtualMachine-1.0.zip .
cd ..

# 创建tar.gz压缩包
echo "创建tar.gz压缩包..."
tar -czf AndroidVirtualMachine-1.0.tar.gz -C dist .

echo "========================================"
echo "打包完成！"
echo "文件位置:"
echo "- 完整发布包: AndroidVirtualMachine-1.0.zip"
echo "- 压缩包: AndroidVirtualMachine-1.0.tar.gz"
echo "- 发布目录: dist/"
echo "========================================"