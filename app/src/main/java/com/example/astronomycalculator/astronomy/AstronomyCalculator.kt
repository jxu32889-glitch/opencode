package com.example.astronomycalculator.astronomy

import com.example.astronomycalculator.calculator.CalculatorEngine
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * 天文学计算器
 * 提供各种天文学相关的精确计算功能
 */
class AstronomyCalculator {
    
    private val calculator = CalculatorEngine()
    private val precision = MathContext(128, RoundingMode.HALF_EVEN)
    
    // 天文常数
    companion object {
        // 天文单位 (AU) - 天文单位
        val AU = BigDecimal("149597870.700")
        
        // 光年 (ly) - 光年
        val LIGHT_YEAR = BigDecimal("9460730472580.8")
        
        // 秒差距 (pc) - 秒差距
        val PARSEC = BigDecimal("30856775814913672.8") // 1 pc = 3.26156 ly
        
        // 恒星日 (sidereal day) - 秒
        val SIDEREAL_DAY = BigDecimal("86164.0905")
        
        // 回归年 (tropical year) - 秒
        val TROPICAL_YEAR = BigDecimal("31556925.9747")
        
        // 儒略年 (Julian year) - 秒
        val JULIAN_YEAR = BigDecimal("31557600.0")
        
        // 格里历年 (Gregorian year) - 秒
        val GREGORIAN_YEAR = BigDecimal("31556952.0")
        
        // 原子秒 (TAI) - 秒
        val ATOMIC_SECOND = BigDecimal("1.0")
    }
    
    /**
     * 坐标系统类
     */
    data class Coordinate(
        val ra: BigDecimal, // 赤经 (小时)
        val dec: BigDecimal, // 赤纬 (度)
        val epoch: BigDecimal = BigDecimal("2000.0") // 历元
    )
    
    data class EclipticCoordinate(
        val longitude: BigDecimal, // 黄经 (度)
        val latitude: BigDecimal, // 黄纬 (度)
        val distance: BigDecimal // 距离 (AU)
    )
    
    data class HorizontalCoordinate(
        val azimuth: BigDecimal, // 方位角 (度)
        val altitude: BigDecimal, // 高度角 (度)
        val distance: BigDecimal // 距离 (AU)
    )
    
    /**
     * 天体类
     */
    data class CelestialBody(
        val name: String,
        val ra: BigDecimal, // 赤经 (小时)
        val dec: BigDecimal, // 赤纬 (度)
        val distance: BigDecimal, // 距离 (AU)
        val magnitude: BigDecimal, // 视星等
        val type: BodyType
    )
    
    enum class BodyType {
        STAR, PLANET, MOON, ASTEROID, COMET, GALAXY, NEBULA
    }
    
    /**
     * 时间转换
     */
    
    /**
     * 将日期转换为儒略日
     * @param year 年
     * @param month 月
     * @param day 日
     * @param hour 时 (可选)
     * @param minute 分 (可选)
     * @param second 秒 (可选)
     * @return 儒略日
     */
    fun dateToJulianDay(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 0,
        minute: Int = 0,
        second: Int = 0
    ): BigDecimal {
        // 使用Gregorian历法转换公式
        var y = year
        var m = month
        var d = day + (hour + (minute + second / 60.0) / 60.0) / 24.0
        
        if (month <= 2) {
            y -= 1
            m += 12
        }
        
        val A = y / 100
        val B = 2 - A + A / 4
        
        val julianDay = BigDecimal(d)
            .add(BigDecimal(365.25 * (y + 4716)))
            .add(BigDecimal(30.6001 * (m + 1)))
            .add(B)
            .add(BigDecimal(1524.5))
        
        return julianDay
    }
    
    /**
     * 将儒略日转换为日期
     * @param julianDay 儒略日
     * @return 年、月、日、时、分、秒
     */
    fun julianDayToDate(julianDay: BigDecimal): Quadruple<Int, Int, Int, Triple<Int, Int, Int>> {
        val jd = julianDay.add(BigDecimal(0.5))
        val Z = jd.toBigInteger()
        val F = jd.subtract(BigDecimal(Z))
        
        var A = Z
        if (F >= BigDecimal(0.5)) {
            A = A.add(BigDecimal(1))
        }
        
        val alpha = A.subtract(BigDecimal(1867216.25)).divide(BigDecimal(36524.25), precision)
            .plus(BigDecimal(0.25)).toBigInteger()
        val B = A.add(BigDecimal(alpha).multiply(BigDecimal(36524.0)).divide(BigDecimal(36524.25), precision))
            .plus(BigDecimal(1.0))
        
        val C = B.add(BigDecimal(1524.0))
        val D = (C.subtract(BigDecimal(122.1)).divide(BigDecimal(365.25), precision)).toBigInteger()
        val E = BigDecimal(365.25).multiply(BigDecimal(D)).add(BigDecimal(365.25))
        val G = (C.subtract(E).divide(BigDecimal(30.6001), precision)).toBigInteger()
        
        var day = C.subtract(BigDecimal(365.25).multiply(BigDecimal(D))).subtract(BigDecimal(30.6001).multiply(BigDecimal(G)))
        var month = G
        var year = D
        
        if (G <= 13) {
            month = G.subtract(BigDecimal(1)).toBigInteger()
        } else {
            month = G.subtract(BigDecimal(13)).toBigInteger()
        }
        
        if (month > 2) {
            year = D.subtract(BigDecimal(1)).toBigInteger()
        } else {
            year = D
        }
        
        val temp = BigDecimal(30.6001).multiply(BigDecimal(G))
        day = C.subtract(temp)
        
        val hours = F.multiply(BigDecimal(24.0))
        val wholeHours = hours.toBigInteger()
        val minutes = (hours.subtract(BigDecimal(wholeHours))).multiply(BigDecimal(60.0))
        val wholeMinutes = minutes.toBigInteger()
        val seconds = (minutes.subtract(BigDecimal(wholeMinutes))).multiply(BigDecimal(60.0))
        
        return Quadruple(
            year.toInt(),
            month.toInt(),
            day.toInt(),
            Triple(wholeHours.toInt(), wholeMinutes.toInt(), seconds.toInt())
        )
    }
    
    /**
     * 计算恒星时
     * @param longitude 经度 (度)
     * @param jd 儒略日
     * @return 恒星时 (小时)
     */
    fun calculateSiderealTime(longitude: BigDecimal, jd: BigDecimal): BigDecimal {
        // 计算格林尼治恒星时
        val t = (jd.subtract(BigDecimal(2451545.0))).divide(BigDecimal(36525.0), precision)
        
        // 计算格林尼治平恒星时 (GST)
        val gst = BigDecimal(280.46061837)
            .add(BigDecimal(360.98564736629) * (jd.subtract(BigDecimal(2451545.0))))
            .add(BigDecimal(0.000387933) * t.pow(2, precision))
            .subtract(BigDecimal(t.pow(3, precision)).multiply(BigDecimal(1/38710000.0), precision))
        
        // 转换为0-360度范围
        val gstNormalized = gst.remainder(BigDecimal(360), precision)
        
        // 转换为本地恒星时
        var lst = gstNormalized.add(longitude)
        
        // 转换为0-360度范围
        lst = lst.remainder(BigDecimal(360), precision)
        
        // 转换为小时
        return lst.divide(BigDecimal(15), precision)
    }
    
    /**
     * 坐标转换
     */
    
    /**
     * 赤道坐标转黄道坐标
     * @param equatorial 赤道坐标
     * @return 黄道坐标
     */
    fun equatorialToEcliptic(equatorial: Coordinate): EclipticCoordinate {
        // 计算倾角 (J2000.0)
        val epsilon = BigDecimal(23.4392911)
        
        // 转换为弧度
        val raRad = equatorial.ra.multiply(BigDecimal.PI).divide(BigDecimal(12), precision)
        val decRad = equatorial.dec.multiply(BigDecimal.PI).divide(BigDecimal(180), precision)
        const val epsilonRad = 23.4392911 * Math.PI / 180
        
        // 计算黄道坐标
        val sinDec = sin(decRad)
        val cosDec = cos(decRad)
        const val sinEpsilon = sin(epsilonRad)
        const val cosEpsilon = cos(epsilonRad)
        
        const val sinLat = sinDec * sinEpsilon + cosDec * cosEpsilon * sin(raRad)
        val latitude = asin(sinLat)
        
        val cosLat = cos(latitude)
        val y = sinDec * cosEpsilon - cosDec * sinEpsilon * sin(raRad)
        val x = cosDec * cos(raRad)
        val longitude = atan2(y, x)
        
        return EclipticCoordinate(
            longitude = longitude.multiply(BigDecimal(180)).divide(BigDecimal.PI), precision),
            latitude = latitude.multiply(BigDecimal(180)).divide(BigDecimal.PI), precision),
            distance = equatorial.distance
        )
    }
    
    /**
     * 黄道坐标转赤道坐标
     * @param ecliptic 黄道坐标
     * @return 赤道坐标
     */
    fun eclipticToEquatorial(ecliptic: EclipticCoordinate): Coordinate {
        // 计算倾角 (J2000.0)
        val epsilon = BigDecimal(23.4392911)
        
        // 转换为弧度
        const val lonRad = ecliptic.longitude * Math.PI / 180
        const val latRad = ecliptic.latitude * Math.PI / 180
        const val epsilonRad = 23.4392911 * Math.PI / 180
        
        // 计算赤道坐标
        val sinLat = sin(latRad)
        val cosLat = cos(latRad)
        const val sinEpsilon = sin(epsilonRad)
        const val cosEpsilon = cos(epsilonRad)
        
        val sinDec = sinLat * cosEpsilon - cosLat * sinEpsilon * sin(lonRad)
        val dec = asin(sinDec)
        
        val y = sinLat * sinEpsilon + cosLat * cosEpsilon * sin(lonRad)
        val x = cosLat * cos(lonRad)
        val ra = atan2(y, x)
        
        // 将RA转换为小时
        val raHours = ra * 12 / Math.PI
        
        return Coordinate(
            ra = BigDecimal(raHours),
            dec = dec.multiply(BigDecimal(180)).divide(BigDecimal.PI), precision),
            distance = ecliptic.distance
        )
    }
    
    /**
     * 赤道坐标转地平坐标
     * @param equatorial 赤道坐标
     * @param latitude 观测地纬度
     * @param longitude 观测地经度
     * @param jd 儒略日
     * @return 地平坐标
     */
    fun equatorialToHorizontal(
        equatorial: Coordinate,
        latitude: BigDecimal,
        longitude: BigDecimal,
        jd: BigDecimal
    ): HorizontalCoordinate {
        // 计算恒星时
        const val lst = calculateSiderealTime(longitude, jd)
        
        // 计算时角
        var ha = lst.subtract(equatorial.ra)
        
        // 转换为弧度
        const val haRad = ha * Math.PI / 12
        const val decRad = equatorial.dec * Math.PI / 180
        const val latRad = latitude * Math.PI / 180
        
        // 计算地平坐标
        const val sinAlt = sin(decRad) * sin(latRad) + cos(decRad) * cos(latRad) * cos(haRad)
        val altitude = asin(sinAlt)
        
        val y = sin(decRad) * cos(latRad) - cos(decRad) * sin(latRad) * cos(haRad)
        val x = cos(decRad) * sin(haRad)
        val azimuth = atan2(y, x)
        
        return HorizontalCoordinate(
            azimuth = azimuth.multiply(BigDecimal(180)).divide(BigDecimal.PI), precision),
            altitude = altitude.multiply(BigDecimal(180)).divide(BigDecimal.PI), precision),
            distance = equatorial.distance
        )
    }
    
    /**
     * 天文单位转换
     */
    
    /**
     * AU转换为光年
     * @param au 天文单位
     * @return 光年
     */
    fun auToLightYear(au: BigDecimal): BigDecimal {
        return au.divide(LIGHT_YEAR.divide(AU, precision), precision)
    }
    
    /**
     * AU转换为秒差距
     * @param au 天文单位
     * @return 秒差距
     */
    fun auToParsec(au: BigDecimal): BigDecimal {
        return au.divide(PARSEC.divide(AU, precision), precision)
    }
    
    /**
     * 光年转换为AU
     * @param ly 光年
     * @return 天文单位
     */
    fun lightYearToAU(ly: BigDecimal): BigDecimal {
        return ly.multiply(LIGHT_YEAR.divide(AU, precision), precision)
    }
    
    /**
     * 秒差距转换为AU
     * @param pc 秒差距
     * @return 天文单位
     */
    fun parsecToAU(pc: BigDecimal): BigDecimal {
        return pc.multiply(PARSEC.divide(AU, precision), precision)
    }
    
    /**
     * 天体位置计算
     */
    
    /**
     * 计算太阳位置 (简化版)
     * @param jd 儒略日
     * @return 太阳坐标
     */
    fun calculateSunPosition(jd: BigDecimal): Coordinate {
        // 计算地球轨道上的平均近点角
        val T = (jd.subtract(BigDecimal(2451545.0))).divide(BigDecimal(36525.0), precision)
        val M = BigDecimal(357.5291092)
            .add(BigDecimal(35999.0502909) * T)
            .add(BigDecimal(0.0001536) * T.pow(2, precision))
            .add(BigDecimal(1/11740000.0) * T.pow(3, precision))
            .remainder(BigDecimal(360), precision)
        
        // 计算黄经
        val lambda = BigDecimal(280.4664567)
            .add(BigDecimal(36000.76983) * T)
            .add(BigDecimal(0.0003032) * T.pow(2, precision))
            .subtract(BigDecimal(1/49931000.0) * T.pow(3, precision))
            .remainder(BigDecimal(360), precision)
        
        // 计算黄纬 (近似为0)
        val beta = BigDecimal.ZERO
        
        // 转换为赤道坐标
        val ecliptic = EclipticCoordinate(lambda, beta, AU)
        return eclipticToEquatorial(ecliptic)
    }
    
    /**
     * 计算月球位置 (简化版)
     * @param jd 儒略日
     * @return 月球坐标
     */
    fun calculateMoonPosition(jd: BigDecimal): Coordinate {
        // 计算月球平均近点角
        val T = (jd.subtract(BigDecimal(2451545.0))).divide(BigDecimal(36525.0), precision)
        val L = BigDecimal(218.31617)
            .add(BigDecimal(481267.88088) * T)
            .remainder(BigDecimal(360), precision)
        
        // 计算太阳平黄经
        val Msun = BigDecimal(357.5291092)
            .add(BigDecimal(35999.0502909) * T)
            .remainder(BigDecimal(360), precision)
        
        // 计算月球黄经
        val lambda = L.add(BigDecimal(1.9348) * sin(Msun.toRadians()) + 
                          BigDecimal(0.0200) * sin(2 * Msun.toRadians()))
        
        // 计算月球黄纬
        val beta = BigDecimal(5.128) * sin(L.toRadians() - Msun.toRadians()) + 
                  BigDecimal(0.2806) * sin(2 * (L.toRadians() - Msun.toRadians()))
        
        // 转换为赤道坐标
        val ecliptic = EclipticCoordinate(lambda, beta, BigDecimal(384400.0).divide(AU, precision))
        return eclipticToEquatorial(ecliptic)
    }
    
    /**
     * 辅助函数
     */
    private fun BigDecimal.toRadians(): Double {
        return this.toDouble() * Math.PI / 180.0
    }
    
    private fun sin(x: BigDecimal): Double {
        return kotlin.math.sin(x.toDouble())
    }
    
    private fun cos(x: BigDecimal): Double {
        return kotlin.math.cos(x.toDouble())
    }
    
    private fun asin(x: BigDecimal): Double {
        return kotlin.math.asin(x.toDouble())
    }
    
    private fun atan2(y: BigDecimal, x: BigDecimal): Double {
        return kotlin.math.atan2(y.toDouble(), x.toDouble())
    }
}

/**
 * 四元组数据类
 */
data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)