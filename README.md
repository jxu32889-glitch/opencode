# 天文学级精确的科学计算器安卓应用

这是一个专为天文学计算而设计的安卓科学计算器应用，提供高精度的数学计算功能，适用于天文观测、天体物理计算等专业领域。

## 📱 应用功能

- **高精度计算**：使用 BigDecimal 实现128位精度计算
- **天文学函数**：包含恒星坐标转换、天体位置计算、天文单位转换等
- **科学计算**：支持复数运算、矩阵运算、微积分等高级数学功能
- **专业界面**：专为天文观测设计的暗色主题界面
- **离线使用**：完全离线，无需网络连接

## 📋 系统要求

- **Android 5.0 (API 21) 或更高版本**
- **ARM架构处理器** (ARMv7, ARMv8)
- **至少100MB可用存储空间**
- **无需Root权限**

## 🛠️ 开发环境要求

- **Android Studio** - 主要开发IDE
- **Kotlin** - 主要开发语言
- **Java JDK** - 11或更高版本
- **Android SDK** - 包含Build Tools

## 📂 项目结构

```
AstronomyCalculator/
├── app/src/main/java/com/example/astronomycalculator/
│   ├── MainActivity.kt                 # 主界面
│   ├── calculator/
│   │   ├── CalculatorEngine.kt        # 计算引擎
│   │   ├── AstronomyCalculator.kt      # 天文学计算器
│   │   ├── ScientificCalculator.kt     # 科学计算器
│   │   └── PrecisionManager.kt        # 精度管理器
│   ├── models/
│   │   ├── AstronomicalData.kt        # 天文数据模型
│   │   ├── CoordinateSystem.kt        # 坐标系统
│   │   └── CelestialBody.kt           # 天体对象
│   ├── ui/
│   │   ├── CalculatorUI.kt           # 计算器界面
│   │   ├── DisplayManager.kt          # 显示管理器
│   │   └── ThemeManager.kt             # 主题管理器
│   └── utils/
│       ├── MathUtils.kt               # 数学工具函数
│       ├── AstronomyUtils.kt          # 天文学工具函数
│       └── FormatUtils.kt             # 格式化工具
├── app/src/main/res/
│   ├── layout/          # 布局文件
│   ├── values/          # 值资源
│   └── drawable/        # 图标资源
├── build.gradle                          # 项目构建配置
├── settings.gradle                       # 项目设置
├── gradle.properties                     # Gradle属性
└── README.md                            # 项目说明
```

## 🚀 使用说明

### 1. 构建应用

#### 方法1: 使用Android Studio (推荐)
1. 确保已安装Android Studio和最新版本的Android SDK
2. 克隆此项目到本地
3. 在Android Studio中打开项目
4. 等待Gradle同步完成
5. 连接Android设备或启动模拟器
6. 点击"运行"按钮构建并安装应用

#### 方法2: 使用命令行
```bash
# Linux/macOS
./gradlew assembleDebug  # 构建APK
adb install app/build/outputs/apk/debug/app-debug.apk  # 安装到设备

# Windows
gradlew.bat assembleDebug  # 构建APK
adb install app\build\outputs\apk\debug\app-debug.apk  # 安装到设备
```

### 2. 应用使用

1. **启动应用**
   - 打开应用后显示主计算器界面
   - 可以切换基础计算和科学计算模式

2. **基础计算**
   - 支持基本四则运算
   - 支持括号和优先级计算
   - 显示精确到小数点后20位的结果

3. **科学计算**
   - 三角函数（sin, cos, tan）
   - 对数和指数函数
   - 幂运算和根运算
   - 阶乘和排列组合

4. **天文学计算**
   - 坐标系统转换
   - 天体位置计算
   - 天文单位转换
   - 天文时间计算

## 🔧 核心功能

### 高精度计算
```kotlin
// 使用BigDecimal实现高精度计算
val result = PrecisionManager.calculate("2.7182818284590452353602874713527", 
                                      "3.1415926535897932384626433832795", 
                                      "+")
```

### 天文学计算
```kotlin
// 恒星坐标转换
val equatorial = EquatorialCoordinate(rightAscension = 12.34, declination = 45.67)
val ecliptic = CoordinateSystem.equatorialToEcliptic(equatorial)

// 天体位置计算
val jupiterPosition = CelestialBody.calculatePosition(CelestialBody.JUPITER, date)
```

### 科学计算
```kotlin
// 复数运算
val complex1 = Complex(real = 3.0, imaginary = 4.0)
val complex2 = Complex(real = 1.0, imaginary = 2.0)
val result = complex1.multiply(complex2)

// 矩阵运算
val matrix = Matrix(arrayOf(
    arrayOf(1.0, 2.0, 3.0),
    arrayOf(4.0, 5.0, 6.0),
    arrayOf(7.0, 8.0, 9.0)
))
val determinant = matrix.determinant()
```

## ⚠️ 重要注意事项

1. **精度保证**
   - 所有计算均使用高精度算法
   - 结果精确到小数点后20位
   - 避免浮点数精度误差

2. **性能考虑**
   - 高精度计算可能消耗更多CPU资源
   - 复杂计算可能需要较长时间
   - 建议在性能较好的设备上使用

3. **兼容性**
   - 支持Android 5.0及以上版本
   - 适配各种屏幕尺寸
   - 支持暗色和亮色主题

## 🔧 故障排除

### 常见问题

1. **计算结果不精确**
   - 检查输入数值的精度
   - 确认使用的是高精度模式
   - 重启应用重置计算状态

2. **应用闪退**
   - 检查设备Android版本
   - 确保有足够存储空间
   - 查看应用日志

3. **功能不可用**
   - 确认设备支持所需功能
   - 检查应用权限设置
   - 更新应用到最新版本

### 调试方法

1. **查看日志**
   ```bash
   adb logcat | grep "AstronomyCalculator"
   ```

2. **清除缓存**
   - 在设备设置中清除应用缓存
   - 重新安装应用

## 📝 开发说明

### 核心算法

1. **高精度计算引擎**
   - 使用Java BigDecimal实现
   - 支持自定义精度设置
   - 避免浮点数累积误差

2. **天文学计算**
   - 基于标准天文算法
   - 支持多种坐标系统
   - 考虑相对论效应

3. **用户界面**
   - Material Design规范
   - 响应式布局
   - 暗色主题优化

## 📄 许可证

MIT License - 详见 LICENSE 文件

## 🆘 技术支持

如果您遇到问题，请：
1. 查看故障排除部分
2. 检查设备兼容性
3. 确认系统要求
4. 查看应用日志

## 🚨 免责声明

本应用仅供学习和研究使用。计算结果仅供参考，重要计算请使用专业天文软件验证。