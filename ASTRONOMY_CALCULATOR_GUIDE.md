# 天文学计算器使用指南

## 项目概述

天文学计算器是一个专为天文学计算而设计的安卓科学计算器应用，提供高精度的数学计算功能，适用于天文观测、天体物理计算等专业领域。

## 主要特性

### 🧮 高精度计算
- 使用 BigDecimal 实现128位精度计算
- 支持复数运算、矩阵运算、微积分等高级数学功能
- 避免浮点数累积误差

### 🌌 天文学功能
- 坐标系统转换（赤道坐标、黄道坐标、地平坐标）
- 天文单位转换（AU、光年、秒差距）
- 儒略日计算和恒星时计算
- 太阳和月球位置计算

### 📱 专业界面
- 专为天文观测设计的暗色主题界面
- 三种计算模式：基础、科学、天文
- 直观的按钮布局和操作体验

### 🔧 技术架构
- **语言**：Kotlin
- **精度处理**：Java BigDecimal
- **UI框架**：Android原生UI + Material Design
- **构建工具**：Gradle

## 快速开始

### 1. 环境要求

- **Android Studio** - 主要开发IDE
- **Java JDK** - 11或更高版本
- **Android SDK** - 包含Build Tools
- **Android设备** - Android 5.0 (API 21) 或更高版本

### 2. 构建应用

#### 使用Android Studio（推荐）
1. 克隆此项目到本地
2. 在Android Studio中打开项目
3. 等待Gradle同步完成
4. 连接Android设备或启动模拟器
5. 点击"运行"按钮构建并安装应用

#### 使用命令行
```bash
# 赋予构建脚本执行权限
chmod +x build-astronomy-calculator.sh

# 运行构建脚本
./build-astronomy-calculator.sh
```

### 3. 应用使用

#### 基础计算模式
- 支持基本四则运算
- 支持括号和优先级计算
- 显示精确到小数点后20位的结果

#### 科学计算模式
- 三角函数（sin, cos, tan）
- 对数和指数函数
- 幂运算和根运算
- 阶乘和排列组合

#### 天文学计算模式
- 坐标系统转换
- 天文单位转换
- 儒略日计算
- 恒星时计算

## 核心功能详解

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

## 开发指南

### 项目结构

```
AstronomyCalculator/
├── app/src/main/java/com/example/astronomycalculator/
│   ├── MainActivity.kt                 # 主界面
│   ├── calculator/
│   │   ├── CalculatorEngine.kt        # 计算引擎
│   │   ├── AstronomyCalculator.kt      # 天文学计算器
│   │   └── PrecisionManager.kt        # 精度管理器
│   ├── models/
│   │   ├── AstronomicalData.kt        # 天文数据模型
│   │   ├── CoordinateSystem.kt        # 坐标系统
│   │   └── CelestialBody.kt           # 天体对象
│   └── ui/
│       ├── CalculatorUI.kt           # 计算器界面
│       └── ThemeManager.kt             # 主题管理器
├── app/src/main/res/
│   ├── layout/          # 布局文件
│   ├── values/          # 值资源
│   └── drawable/        # 图标资源
└── build.gradle         # 项目构建配置
```

### 核心算法

#### 高精度三角函数
使用泰勒级数展开计算sin和cos函数，确保高精度：

```kotlin
fun sinTaylorSeries(x: BigDecimal): BigDecimal {
    var result = BigDecimal.ZERO
    var term = x
    var n = 1
    
    for (i in 0 until 50) {
        result = result.add(term, precision)
        n += 2
        val sign = if (i % 2 == 0) -1 else 1
        term = term.multiply(x.multiply(x), precision)
            .divide(BigDecimal(n * (n - 1)), precision)
            .multiply(BigDecimal(sign), precision)
    }
    
    return result
}
```

#### 儒略日计算
使用Gregorian历法转换公式：

```kotlin
fun dateToJulianDay(year: Int, month: Int, day: Int): BigDecimal {
    var y = year
    var m = month
    if (month <= 2) {
        y -= 1
        m += 12
    }
    
    val A = y / 100
    val B = 2 - A + A / 4
    
    val julianDay = BigDecimal(day)
        .add(BigDecimal(365.25 * (y + 4716)))
        .add(BigDecimal(30.6001 * (m + 1)))
        .add(B)
        .add(BigDecimal(1524.5))
    
    return julianDay
}
```

## 故障排除

### 常见问题

#### 1. 构建失败
- 确保已安装Java JDK 11或更高版本
- 检查Android SDK路径是否正确设置
- 确保网络连接正常，Gradle可以下载依赖

#### 2. 安装失败
- 检查设备是否启用USB调试模式
- 确保设备Android版本为5.0或更高
- 检查设备存储空间是否充足

#### 3. 计算结果不精确
- 确认使用的是高精度模式
- 检查输入数值的精度
- 重启应用重置计算状态

### 调试方法

#### 查看日志
```bash
adb logcat | grep "AstronomyCalculator"
```

#### 清除缓存
```bash
adb shell pm clear com.example.astronomycalculator
```

## 性能优化

### 高精度计算优化
- 使用BigDecimal进行所有计算
- 避免不必要的类型转换
- 使用MathContext控制精度

### UI优化
- 使用ViewBinding减少findViewById调用
- 优化布局层次结构
- 使用Material Design组件

### 内存优化
- 及时释放不再使用的对象
- 避免内存泄漏
- 使用适当的数据结构

## 未来计划

### 计划功能
- [ ] 函数图像绘制
- [ ] 天文数据导入/导出
- [ ] 更多天体位置计算
- [ ] 暗色主题切换
- [ ] 历史记录功能
- [ ] 单位转换扩展

### 技术改进
- [ ] 使用Kotlin协程优化异步计算
- [ ] 添加单元测试
- [ ] 性能监控和分析
- [ ] 支持更多数学函数

## 许可证

MIT License - 详见 LICENSE 文件

## 技术支持

如果您遇到问题，请：
1. 查看故障排除部分
2. 检查设备兼容性
3. 确认系统要求
4. 查看应用日志

## 贡献指南

欢迎提交Issue和Pull Request来改进这个项目。

### 开发流程
1. Fork项目
2. 创建功能分支
3. 提交更改
4. 发起Pull Request

### 代码规范
- 使用Kotlin编码规范
- 添加适当的注释
- 编写单元测试
- 确保代码风格一致

---

**注意**：本应用仅供学习和研究使用。计算结果仅供参考，重要计算请使用专业天文软件验证。