# Android Virtual Machine App 构建说明

## 环境要求

1. **Android Studio** - 官方Android开发IDE
2. **Android SDK** - 包含以下组件：
   - Android SDK Build-Tools
   - Android SDK Platform-Tools
   - Android API 34 (或其他最新API)
3. **Java JDK** - 版本11或更高
4. **Android NDK** - 可选，用于原生代码编译

## 构建步骤

### 方法1: 使用Android Studio (推荐)

1. 打开Android Studio
2. 选择"Open an existing Android Studio project"
3. 导航到项目目录并选择
4. 等待Gradle同步完成
5. 点击"Run"按钮或按Shift+F10构建并运行

### 方法2: 使用命令行

1. 设置环境变量：
   ```bash
   export ANDROID_HOME=/path/to/android-sdk
   export PATH=$PATH:$ANDROID_HOME/tools:$ANDROID_HOME/platform-tools
   ```

2. 使用Gradle构建：
   ```bash
   ./gradlew assembleDebug
   ```

3. 安装到设备：
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### 方法3: 手动构建 (适用于高级用户)

1. 确保已安装所有必要的工具
2. 运行构建脚本：
   ```bash
   ./build-simple.sh
   ```

## 项目结构

```
AndroidVirtualMachine/
├── app/                          # 应用模块
│   ├── src/main/               # 主要源代码
│   │   ├── java/               # Java源代码
│   │   │   └── com/example/androidvirtual/
│   │   │       ├── MainActivity.java                 # 主界面
│   │   │       ├── VirtualAndroidManager.java         # 虚拟环境管理
│   │   │       ├── VirtualAndroidManagerService.java # 后台服务
│   │   │       ├── RootManager.java                  # Root权限管理
│   │   │       ├── AppStore.java                     # 应用商店
│   │   │       ├── AppStoreActivity.java             # 应用商店界面
│   │   │       ├── PermissionsActivity.java          # 权限管理界面
│   │   │       └── VirtualAndroidUIActivity.java      # 虚拟环境UI
│   │   ├── res/                 # 资源文件
│   │   │   ├── layout/          # 布局文件
│   │   │   ├── values/          # 值资源
│   │   │   └── ...              # 其他资源目录
│   │   └── AndroidManifest.xml  # 应用配置
│   ├── build.gradle            # 模块构建配置
│   └── proguard-rules.pro      # 代码混淆规则
├── build.gradle                 # 项目构建配置
├── settings.gradle              # 项目设置
├── gradle.properties            # Gradle属性
├── gradlew                      # Gradle包装器脚本
├── gradlew.bat                  # Windows Gradle包装器脚本
├── README.md                    # 项目说明
├── BUILD_INSTRUCTIONS.md        # 构建说明
├── build.sh                     # 构建脚本 (Linux/macOS)
└── build.bat                    # 构建脚本 (Windows)
```

## 常见问题

### 1. Gradle同步失败

确保：
- 已安装正确版本的Gradle
- 网络连接正常
- Android SDK路径正确

### 2. 编译错误

检查：
- Java版本是否兼容
- Android SDK版本是否匹配
- 是否缺少必要的依赖

### 3. 设备不兼容

确保：
- 设备Android版本为7.0或更高
- 设备支持ARM架构
- 设备支持KVM虚拟化

## 发布APK

要发布应用到Google Play商店：

1. 构建发布版本：
   ```bash
   ./gradlew assembleRelease
   ```

2. 签名APK：
   - 创建密钥库
   - 配置签名配置
   - 构建已签名的APK

3. 上传到Google Play Console

## 注意事项

- 首次构建可能需要较长时间
- 确保有足够的磁盘空间 (至少2GB)
- 建议在高速网络环境下构建
- 构建过程中可能需要多次重试
