@echo off
setlocal enabledelayedexpansion

REM Android Virtual Machine App - 打包脚本
REM 创建一个完整的发布包，包含所有必要的文件

echo 开始打包 Android Virtual Machine App...
echo ========================================

REM 创建发布目录
if exist dist rmdir /s /q dist
mkdir dist

REM 创建应用子目录
mkdir dist\app

REM 复制项目文件
echo 复制项目文件...
xcopy /s /e /i app dist\app
copy build.gradle dist\
copy settings.gradle dist\
copy gradle.properties dist\
copy gradlew dist\
copy gradlew.bat dist\
xcopy /s /e /i gradle dist\gradle

REM 复制脚本文件
echo 复制脚本文件...
copy init-virtual-env.sh dist\
copy init-virtual-env.bat dist\
copy build-apk.sh dist\
copy build-apk.bat dist\
copy sign-apk.sh dist\
copy sign-apk.bat dist\
copy install.sh dist\
copy install.bat dist\
copy build-and-install.sh dist\
copy build-and-install.bat dist

REM 复制文档
echo 复制文档...
copy README.md dist\
copy INSTALL_GUIDE.md dist\
copy DEVELOPMENT_GUIDE.md dist\
copy PROJECT_COMPLETION_REPORT.md dist\
copy FINAL_PROJECT_SUMMARY.md dist\

REM 创建发布说明
(
echo # Android Virtual Machine App - 发布说明
echo.
echo ## 版本信息
echo - 版本号: 1.0
echo - 构建日期: %date%
echo - 构建时间: %time%
echo.
echo ## 文件说明
echo.
echo ### 应用文件
echo - app/ - Android应用源代码和资源
echo - build.gradle - 项目构建配置
echo - settings.gradle - 项目设置
echo - gradle.properties - Gradle属性
echo - gradlew - Linux/macOS Gradle包装器
echo - gradlew.bat - Windows Gradle包装器
echo - gradle/ - Gradle包装器目录
echo.
echo ### 脚本文件
echo - init-virtual-env.sh/.bat - 初始化开发环境
echo - build-apk.sh/.bat - 构建APK
echo - sign-apk.sh/.bat - 签名APK
echo - install.sh/.bat - 安装到设备
echo - build-and-install.sh/.bat - 一键构建和安装
echo.
echo ### 文档文件
echo - README.md - 项目说明
echo - INSTALL_GUIDE.md - 安装指南
echo - DEVELOPMENT_GUIDE.md - 开发指南
echo - PROJECT_COMPLETION_REPORT.md - 项目完成报告
echo - FINAL_PROJECT_SUMMARY.md - 项目总结
echo - RELEASE_NOTES.md - 发布说明
echo.
echo ## 使用方法
echo.
echo ### 1. 快速开始
echo ```batch
echo REM 进入发布目录
echo cd dist
echo.
echo REM Windows
echo build-and-install.bat
echo ```
echo.
echo ### 2. 手动构建
echo ```batch
echo REM 1. 初始化环境
echo init-virtual-env.bat
echo.
echo REM 2. 构建APK
echo build-apk.bat
echo.
echo REM 3. 签名APK
echo sign-apk.bat
echo.
echo REM 4. 安装到设备
echo install.bat
echo ```
echo.
echo ## 系统要求
echo.
echo ### 设备要求
echo - Android 7.0+ ^(API 24^+^)
echo - ARM架构处理器
echo - KVM虚拟化支持
echo - 2GB+ 存储空间
echo - Root权限
echo.
echo ### 开发环境
echo - Java JDK 11+
echo - Android SDK
echo - Android NDK ^(可选^)
echo.
echo ## 注意事项
echo.
echo 1. 确保设备支持KVM虚拟化
echo 2. 确保有足够的存储空间
echo 3. 确保已授予Root权限
echo 4. 首次启动可能需要几分钟时间
echo.
echo ## 技术支持
echo.
echo 如遇问题，请查看INSTALL_GUIDE.md中的故障排除部分。
echo.
echo ## 免责声明
echo.
echo 本应用仅供学习和研究使用。使用本应用可能导致设备性能下降或其他问题，请在充分了解风险的情况下使用。开发者不对使用本应用造成的任何损失负责。
echo.
echo ---
) > dist\RELEASE_NOTES.md

REM 创建压缩包
echo 创建压缩包...
cd dist
powershell -Command "Compress-Archive -Path * -DestinationPath ..\AndroidVirtualMachine-1.0.zip"
cd ..

echo ========================================
echo 打包完成！
echo 文件位置:
echo - 完整发布包: AndroidVirtualMachine-1.0.zip
echo - 发布目录: dist\
echo ========================================

pause