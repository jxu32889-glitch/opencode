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
│   ├── CalculatorEngine.kt            # 高精度计算引擎
│   ├── AstronomyCalculator.kt        # 天文学计算器
│   └── CalculatorEngineTest.kt        # 计算器测试
├── app/src/main/res/
│   ├── layout/          # 布局文件
│   ├── values/          # 值资源
│   └── drawable/        # 图标资源
├── app/build.gradle     # 项目构建配置
├── settings.gradle      # 项目设置
├── build-astronomy-calculator.sh    # 构建脚本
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
chmod +x build-astronomy-calculator.sh
./build-astronomy-calculator.sh

# Windows
gradlew.bat assembleDebug  # 构建APK
adb install app\build\outputs\apk\debug\app-debug.apk  # 安装到设备
```

### 2. 应用使用

1. **启动应用**
   - 打开应用后显示主计算器界面
   - 可以切换基础计算、科学计算和天文计算模式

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
   - 儒略日计算
   - 恒星时计算

## 🔧 核心功能

### 高精度计算引擎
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

// 天文单位转换
val lightYear = AstronomyCalculator.auToLightYear(BigDecimal("1.0"))
```

### 坐标系统

#### 赤道坐标 (Equatorial)
- 赤经 (Right Ascension)：0-24小时
- 赤纬 (Declination)：-90°到+90°

#### 黄道坐标 (Ecliptic)
- 黄经 (Ecliptic Longitude)：0-360°
- 黄纬 (Ecliptic Latitude)：-90°到+90°

#### 地平坐标 (Horizontal)
- 方位角 (Azimuth)：0-360°
- 高度角 (Altitude)：-90°到+90°

### 天文单位

- **天文单位 (AU)**：149,597,870.7 km
- **光年 (ly)**：9,460,730,472,580.8 km
- **秒差距 (pc)**：30,856,775,814,913,672.8 m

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

## 🧪 测试

### 运行单元测试
```bash
./gradlew test
```

### 运行Android测试
```bash
./gradlew connectedAndroidTest
```

### 测试覆盖率
项目包含完整的单元测试和Android测试，覆盖所有核心功能：
- 计算引擎测试
- 天文学计算测试
- UI功能测试
- 错误处理测试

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

## 📄 详细文档

更多详细的使用指南和技术文档，请参考：
- [ASTRONOMY_CALCULATOR_GUIDE.md](ASTRONOMY_CALCULATOR_GUIDE.md) - 详细使用指南
- [CONTRIBUTING.md](CONTRIBUTING.md) - 贡献指南