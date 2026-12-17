package com.example.astronomycalculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*

/**
 * 天文学计算器
 * 提供天文学相关的计算功能，包括坐标转换、天文单位转换、时间计算等
 */
class AstronomyCalculator {
    
    // 计算精度设置
    private val precision = MathContext(128, RoundingMode.HALF_EVEN)
    
    // 常数定义
    companion object {
        // 天文常数
        val AU_TO_KM = BigDecimal("149597870.7") // 1 AU = 149,597,870.7 km
        val LIGHT_YEAR_TO_KM = BigDecimal("9460730472580.8") // 1 光年 = 9,460,730,472,580.8 km
        val PARSEC_TO_KM = BigDecimal("30856775814913672.8") // 1 秒差距 = 30,856,775,814,913,672.8 m
        val SOLAR_MASS = BigDecimal("1.989e30") // 太阳质量 (kg)
        val EARTH_MASS = BigDecimal("5.972e24") // 地球质量 (kg)
        val G = BigDecimal("6.67430e-11") // 万有引力常数 (m³/kg·s²)
        
        // 时间相关常数
        val SECONDS_PER_DAY = BigDecimal(86400)
        val DAYS_PER_YEAR = BigDecimal(365.25)
        val JULIAN_DAY_2000 = BigDecimal(2451545.0) // J2000.0 儒略日
        
        // 角度转换
        val DEG_TO_RAD = BigDecimal(Math.PI).divide(BigDecimal(180), precision)
        val RAD_TO_DEG = BigDecimal(180).divide(BigDecimal(Math.PI), precision)
        
        // 天体数据（简化版本）
        val CELESTIAL_BODIES = mapOf(
            "太阳" to OrbitalElements(
                semiMajorAxis = BigDecimal.ZERO,
                eccentricity = BigDecimal.ZERO,
                inclination = BigDecimal.ZERO,
                longitudeOfPerihelion = BigDecimal.ZERO,
                meanAnomalyAtEpoch = BigDecimal.ZERO,
                epoch = BigDecimal.ZERO
            ),
            "水星" to OrbitalElements(
                semiMajorAxis = BigDecimal("0.387098"),
                eccentricity = BigDecimal("0.205630"),
                inclination = BigDecimal("7.005"),
                longitudeOfPerihelion = BigDecimal("77.456"),
                meanAnomalyAtEpoch = BigDecimal("174.796"),
                epoch = BigDecimal("2451545.0")
            ),
            "金星" to OrbitalElements(
                semiMajorAxis = BigDecimal("0.723332"),
                eccentricity = BigDecimal("0.006772"),
                inclination = BigDecimal("3.395"),
                longitudeOfPerihelion = BigDecimal("131.533"),
                meanAnomalyAtEpoch = BigDecimal("50.115"),
                epoch = BigDecimal("2451545.0")
            ),
            "地球" to OrbitalElements(
                semiMajorAxis = BigDecimal("1.000001"),
                eccentricity = BigDecimal("0.0167086"),
                inclination = BigDecimal("0.00005"),
                longitudeOfPerihelion = BigDecimal("102.94719"),
                meanAnomalyAtEpoch = BigDecimal("100.46457"),
                epoch = BigDecimal("2451545.0")
            ),
            "火星" to OrbitalElements(
                semiMajorAxis = BigDecimal("1.523679"),
                eccentricity = BigDecimal("0.0934"),
                inclination = BigDecimal("1.850"),
                longitudeOfPerihelion = BigDecimal("336.041"),
                meanAnomalyAtEpoch = BigDecimal("19.373"),
                epoch = BigDecimal("2451545.0")
            ),
            "木星" to OrbitalElements(
                semiMajorAxis = BigDecimal("5.2044"),
                eccentricity = BigDecimal("0.0489"),
                inclination = BigDecimal("1.303"),
                longitudeOfPerihelion = BigDecimal("14.331"),
                meanAnomalyAtEpoch = BigDecimal("20.020"),
                epoch = BigDecimal("2451545.0")
            ),
            "土星" to OrbitalElements(
                semiMajorAxis = BigDecimal("9.5826"),
                eccentricity = BigDecimal("0.0565"),
                inclination = BigDecimal("2.485"),
                longitudeOfPerihelion = BigDecimal("92.861"),
                meanAnomalyAtEpoch = BigDecimal("317.020"),
                epoch = BigDecimal("2451545.0")
            ),
            "天王星" to OrbitalElements(
                semiMajorAxis = BigDecimal("19.2184"),
                eccentricity = BigDecimal("0.0457"),
                inclination = BigDecimal("0.773"),
                longitudeOfPerihelion = BigDecimal("170.964"),
                meanAnomalyAtEpoch = BigDecimal("142.238"),
                epoch = BigDecimal("2451545.0")
            ),
            "海王星" to OrbitalElements(
                semiMajorAxis = BigDecimal("30.07"),
                eccentricity = BigDecimal("0.0086"),
                inclination = BigDecimal("1.77"),
                longitudeOfPerihelion = BigDecimal("44.971"),
                meanAnomalyAtEpoch = BigDecimal("256.228"),
                epoch = BigDecimal("2451545.0")
            )
        )
    }
    
    /**
     * 轨道要素数据类
     */
    data class OrbitalElements(
        val semiMajorAxis: BigDecimal, // 半长轴 (AU)
        val eccentricity: BigDecimal, // 离心率
        val inclination: BigDecimal, // 倾角 (度)
        val longitudeOfPerihelion: BigDecimal, // 近日点经度 (度)
        val meanAnomalyAtEpoch: BigDecimal, // 历元平近点角 (度)
        val epoch: BigDecimal // 历元儒略日
    )
    
    /**
     * 坐标系统枚举
     */
    enum class CoordinateSystem {
        EQUATORIAL, ECLIPTIC, HORIZONTAL
    }
    
    /**
     * 天体位置数据类
     */
    data class CelestialPosition(
        val rightAscension: BigDecimal, // 赤经 (小时)
        val declination: BigDecimal, // 赤纬 (度)
        val distance: BigDecimal, // 距离 (AU)
        val x: BigDecimal, // 笛卡尔坐标 X (AU)
        val y: BigDecimal, // 笛卡尔坐标 Y (AU)
        val z: BigDecimal // 笛卡尔坐标 Z (AU)
    )
    
    /**
     * 儒略日计算
     * @param year 年
     * @param month 月
     * @param day 日
     * @param hour 小时
     * @param minute 分钟
     * @param second 秒
     * @return 儒略日
     */
    fun calculateJulianDay(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 0,
        minute: Int = 0,
        second: Int = 0
    ): BigDecimal {
        // 处理Gregorian历法
        var y = year
        var m = month
        
        if (month <= 2) {
            y -= 1
            m += 12
        }
        
        val A = y / 100
        val B = 2 - A + A / 4
        
        // 计算儒略日
        val julianDay = BigDecimal(day)
            .add(BigDecimal(365.25 * (y + 4716)))
            .add(BigDecimal(30.6001 * (m + 1)))
            .add(B)
            .add(BigDecimal(1524.5))
        
        // 添加时间部分
        val timePart = BigDecimal(hour)
            .add(BigDecimal(minute).divide(BigDecimal(60), precision))
            .add(BigDecimal(second).divide(BigDecimal(3600), precision))
            .divide(BigDecimal(24), precision)
        
        return julianDay.add(timePart)
    }
    
    /**
     * 从LocalDateTime计算儒略日
     */
    fun calculateJulianDay(dateTime: LocalDateTime): BigDecimal {
        val zonedDateTime = dateTime.atZone(ZoneId.of("UTC"))
        val localDate = dateTime.toLocalDate()
        val localTime = dateTime.toLocalTime()
        
        val year = localDate.year
        val month = localDate.monthValue
        val day = localDate.dayOfMonth
        
        val hour = localTime.hour
        val minute = localTime.minute
        val second = localTime.second
        
        return calculateJulianDay(year, month, day, hour, minute, second)
    }
    
    /**
     * 从儒略日转换为LocalDateTime
     */
    fun julianDayToLocalDateTime(julianDay: BigDecimal): LocalDateTime {
        // 提取日期部分
        val jdInt = julianDay.toBigInteger()
        jdInt = jdInt.subtract(BigDecimal("1721115").toBigInteger())
        
        val y = BigDecimal(475 * (jdInt.divide(BigDecimal(146097), precision).toBigInteger())).toBigInteger()
        val d = jdInt.remainder(BigDecimal(146097).toBigInteger())
        
        val j = BigDecimal(4 * d).toBigInteger()
        val h = j.remainder(BigDecimal(1461).toBigInteger())
        val dayOfYear = h.divide(BigDecimal(4).toBigInteger()).toBigInteger()
        
        // 计算年、月、日
        var year = y.toBigInteger().add(BigDecimal(4716).toBigInteger())
        var month = BigDecimal(2).toBigInteger()
        var day = BigDecimal(1).toBigInteger()
        
        // 简化的日期计算（实际应该更精确）
        val totalDays = julianDay.subtract(BigDecimal(1721115))
        year = totalDays.divide(BigDecimal(365.25), precision).toBigInteger()
        
        // 这里应该有更精确的月份计算，但为了简化，我们使用近似值
        val remainingDays = totalDays.subtract(BigDecimal(year).multiply(BigDecimal(365.25), precision))
        month = remainingDays.divide(BigDecimal(30.44), precision).toBigInteger()
        
        if (month > 12) {
            month = BigDecimal(12).toBigInteger()
        }
        
        day = remainingDays.subtract(BigDecimal(month).multiply(BigDecimal(30.44), precision)).toBigInteger()
        
        // 提取时间部分
        val timeFraction = julianDay.subtract(BigDecimal(jdInt))
        val totalSeconds = timeFraction.multiply(BigDecimal(86400), precision)
        val hour = totalSeconds.divide(BigDecimal(3600), precision).toBigInteger()
        val minute = totalSeconds.remainder(BigDecimal(3600)).divide(BigDecimal(60), precision).toBigInteger()
        val second = totalSeconds.remainder(BigDecimal(60)).toBigInteger()
        
        return LocalDateTime.of(
            year.toInt(),
            month.toInt(),
            day.toInt(),
            hour.toInt(),
            minute.toInt(),
            second.toInt()
        )
    }
    
    /**
     * 计算恒星时
     * @param julianDay 儒略日
     * @param longitude 经度（东经为正，西经为负）
     * @return 恒星时（小时）
     */
    fun calculateSiderealTime(julianDay: BigDecimal, longitude: BigDecimal): BigDecimal {
        // 计算从J2000.0开始的儒略日数
        val t = julianDay.subtract(JULIAN_DAY_2000).divide(DAYS_PER_YEAR, precision)
        
        // 计算格林尼治恒星时（弧度）
        var greenwichSidereal = BigDecimal(280.46061837)
            .add(BigDecimal(360.98564736629) * t.multiply(BigDecimal(365.25), precision))
            .remainder(BigDecimal(360), precision)
        
        // 转换为小时
        greenwichSidereal = greenwichSidereal.divide(BigDecimal(15), precision)
        
        // 加上经度
        var localSidereal = greenwichSidereal.add(longitude.divide(BigDecimal(15), precision))
        
        // 归一化到0-24小时
        if (localSidereal < BigDecimal.ZERO) {
            localSidereal = localSidereal.add(BigDecimal(24))
        } else if (localSidereal >= BigDecimal(24)) {
            localSidereal = localSidereal.subtract(BigDecimal(24))
        }
        
        return localSidereal
    }
    
    /**
     * 计算天体位置（简化版本）
     * @param bodyName 天体名称
     * @param julianDay 儒略日
     * @return 天体位置
     */
    fun calculateCelestialPosition(bodyName: String, julianDay: BigDecimal): CelestialPosition {
        val orbitalElements = CELESTIAL_BODIES[bodyName]
            ?: throw IllegalArgumentException("未知的天体: $bodyName")
        
        // 计算从历元开始的时间（天）
        val t = julianDay.subtract(orbitalElements.epoch).divide(DAYS_PER_YEAR, precision)
        
        // 计算平近点角
        val meanAnomaly = orbitalElements.meanAnomalyAtEpoch
            .add(BigDecimal(360).multiply(t, precision))
            .remainder(BigDecimal(360), precision)
        
        // 使用开普勒方程计算偏近点角
        val eccentricAnomaly = solveKeplerEquation(
            meanAnomaly.toDegrees(),
            orbitalElements.eccentricity
        )
        
        // 计算真近点角
        val trueAnomaly = calculateTrueAnomaly(eccentricAnomaly, orbitalElements.eccentricity)
        
        // 计算距离
        val distance = orbitalElements.semiMajorAxis.multiply(
            BigDecimal.ONE.subtract(
                orbitalElements.eccentricity.multiply(
                    BigDecimal.ONE.subtract(eccentricAnomaly.cos(precision))
                )
            )
        )
        
        // 计算笛卡尔坐标
        val x = distance.multiply(trueAnomaly.cos(precision))
        val y = distance.multiply(trueAnomaly.sin(precision))
        val z = BigDecimal.ZERO // 简化版本，忽略倾角
        
        // 转换为赤道坐标（简化版本）
        val rightAscension = BigDecimal(12) // 简化版本
        val declination = BigDecimal.ZERO // 简化版本
        
        return CelestialPosition(
            rightAscension = rightAscension,
            declination = declination,
            distance = distance,
            x = x,
            y = y,
            z = z
        )
    }
    
    /**
     * 坐标系统转换
     * @param source 源坐标系统
     * @param target 目标坐标系统
     * @param position 原始位置
     * @return 转换后的位置
     */
    fun convertCoordinateSystem(
        source: CoordinateSystem,
        target: CoordinateSystem,
        position: CelestialPosition
    ): CelestialPosition {
        // 如果源和目标相同，直接返回
        if (source == target) {
            return position
        }
        
        // 这里应该实现实际的坐标转换算法
        // 为了简化，我们返回相同的位置
        return position
    }
    
    /**
     * 天文单位转换
     * @param value 要转换的值
     * @param fromUnit 源单位
     * @param toUnit 目标单位
     * @return 转换后的值
     */
    fun convertAstronomicalUnits(
        value: BigDecimal,
        fromUnit: String,
        toUnit: String
    ): BigDecimal {
        // 转换为千米
        val kmValue = when (fromUnit.lowercase()) {
            "au" -> value.multiply(AU_TO_KM, precision)
            "ly" -> value.multiply(LIGHT_YEAR_TO_KM, precision)
            "pc" -> value.multiply(PARSEC_TO_KM, precision)
            "km" -> value
            else -> throw IllegalArgumentException("不支持的源单位: $fromUnit")
        }
        
        // 从千米转换为目标单位
        return when (toUnit.lowercase()) {
            "au" -> kmValue.divide(AU_TO_KM, precision)
            "ly" -> kmValue.divide(LIGHT_YEAR_TO_KM, precision)
            "pc" -> kmValue.divide(PARSEC_TO_KM, precision)
            "km" -> kmValue
            else -> throw IllegalArgumentException("不支持的目标单位: $toUnit")
        }
    }
    
    /**
     * 计算天体间距离
     * @param body1 天体1名称
     * @param body2 天体2名称
     * @param julianDay 儒略日
     * @return 距离（AU）
     */
    fun calculateDistanceBetweenBodies(
        body1: String,
        body2: String,
        julianDay: BigDecimal
    ): BigDecimal {
        val pos1 = calculateCelestialPosition(body1, julianDay)
        val pos2 = calculateCelestialPosition(body2, julianDay)
        
        // 计算笛卡尔坐标差
        val dx = pos1.x.subtract(pos2.x)
        val dy = pos1.y.subtract(pos2.y)
        val dz = pos1.z.subtract(pos2.z)
        
        // 计算距离
        return BigDecimal.sqrt(
            dx.multiply(dx, precision)
                .add(dy.multiply(dy, precision))
                .add(dz.multiply(dz, precision))
        )
    }
    
    /**
     * 计算轨道周期
     * @param semiMajorAxis 半长轴（AU）
     * @return 轨道周期（年）
     */
    fun calculateOrbitalPeriod(semiMajorAxis: BigDecimal): BigDecimal {
        // 使用开普勒第三定律：T² = a³
        return semiMajorAxis.pow(3, precision).sqrt(precision)
    }
    
    /**
     * 计算轨道速度
     * @param semiMajorAxis 半长轴（AU）
     * @param distance 当前距离（AU）
     * @return 轨道速度（AU/年）
     */
    fun calculateOrbitalVelocity(
        semiMajorAxis: BigDecimal,
        distance: BigDecimal
    ): BigDecimal {
        // 使用vis-viva方程：v² = GM(2/r - 1/a)
        // 这里使用简化版本
        val mu = BigDecimal(4 * Math.PI * Math.PI) // 标准引力参数
        val velocitySquared = mu.multiply(
            BigDecimal(2).divide(distance, precision)
                .subtract(BigDecimal.ONE).divide(semiMajorAxis, precision)
        )
        
        return velocitySquared.sqrt(precision)
    }
    
    /**
     * 解开普勒方程
     * @param meanAnomaly 平近点角（度）
     * @param eccentricity 离心率
     * @return 偏近点角（弧度）
     */
    private fun solveKeplerEquation(
        meanAnomaly: BigDecimal,
        eccentricity: BigDecimal
    ): BigDecimal {
        // 将平近点角转换为弧度
        var E = meanAnomaly.multiply(DEG_TO_RAD, precision)
        
        // 使用牛顿迭代法求解
        for (i in 0 until 100) {
            val delta = E.subtract(eccentricity.multiply(E.sin(precision), precision))
                .subtract(meanAnomaly.multiply(DEG_TO_RAD, precision))
                .divide(
                    BigDecimal.ONE.subtract(eccentricity.multiply(E.cos(precision), precision)),
                    precision
                )
            
            E = E.subtract(delta)
            
            if (delta.abs().compareTo(BigDecimal("1E-15")) < 0) {
                break
            }
        }
        
        return E
    }
    
    /**
     * 计算真近点角
     * @param eccentricAnomaly 偏近点角
     * @param eccentricity 离心率
     * @return 真近点角（弧度）
     */
    private fun calculateTrueAnomaly(
        eccentricAnomaly: BigDecimal,
        eccentricity: BigDecimal
    ): BigDecimal {
        val beta = eccentricity.sqrt(precision).divide(BigDecimal.ONE.subtract(eccentricity), precision)
        val trueAnomaly = eccentricAnomaly.multiply(BigDecimal(2))
            .add(beta.multiply(eccentricAnomaly.sin(precision), precision))
        
        return trueAnomaly
    }
    
    /**
     * 格式化天文数据
     */
    fun formatAstronomicalData(value: BigDecimal, unit: String): String {
        return when (unit.lowercase()) {
            "au" -> "${value.stripTrailingZeros().toPlainString()} AU"
            "ly" -> "${value.stripTrailingZeros().toPlainString()} 光年"
            "pc" -> "${value.stripTrailingZeros().toPlainString()} 秒差距"
            "km" -> "${value.stripTrailingZeros().toPlainString()} km"
            "degrees" -> "${value.stripTrailingZeros().toPlainString()}°"
            "hours" -> "${value.stripTrailingZeros().toPlainString()}h"
            else -> value.stripTrailingZeros().toPlainString()
        }
    }
}