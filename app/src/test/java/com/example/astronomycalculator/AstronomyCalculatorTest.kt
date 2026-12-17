package com.example.astronomycalculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDateTime

/**
 * 天文学计算器测试
 */
class AstronomyCalculatorTest {
    
    private val calculator = AstronomyCalculator()
    
    @Test
    fun testJulianDayCalculation() {
        // 测试已知的儒略日计算
        val jd2000 = calculator.calculateJulianDay(2000, 1, 1, 12, 0, 0)
        assertEquals(BigDecimal("2451545.0"), jd2000)
        
        val jd2023 = calculator.calculateJulianDay(2023, 1, 1, 0, 0, 0)
        assertTrue(jd2023 > BigDecimal("2459945.0"))
    }
    
    @Test
    fun testJulianDayToLocalDateTime() {
        val jd2000 = BigDecimal("2451545.0")
        val dateTime = calculator.julianDayToLocalDateTime(jd2000)
        
        // 验证年份、月份、日
        assertEquals(2000, dateTime.year)
        assertEquals(1, dateTime.monthValue)
        assertEquals(1, dateTime.dayOfMonth)
        assertEquals(12, dateTime.hour)
        assertEquals(0, dateTime.minute)
        assertEquals(0, dateTime.second)
    }
    
    @Test
    fun testSiderealTime() {
        val jd = BigDecimal("2451545.0") // J2000.0
        val longitude = BigDecimal("116.4") // 北京经度
        val siderealTime = calculator.calculateSiderealTime(jd, longitude)
        
        // 恒星时应该在0-24小时之间
        assertTrue(siderealTime >= BigDecimal.ZERO)
        assertTrue(siderealTime < BigDecimal(24))
    }
    
    @Test
    fun testCelestialPosition() {
        val jd = BigDecimal("2451545.0") // J2000.0
        val earthPosition = calculator.calculateCelestialPosition("地球", jd)
        
        // 地球应该在距离太阳约1 AU的位置
        val distance = earthPosition.distance
        assertTrue(distance >= BigDecimal("0.9"))
        assertTrue(distance <= BigDecimal("1.1"))
        
        // 验证坐标范围
        assertTrue(earthPosition.rightAscension >= BigDecimal.ZERO)
        assertTrue(earthPosition.rightAscension < BigDecimal(24))
        assertTrue(earthPosition.declination >= BigDecimal(-90))
        assertTrue(earthPosition.declination <= BigDecimal(90))
    }
    
    @Test
    fun testCoordinateSystemConversion() {
        val sourcePos = AstronomyCalculator.CelestialPosition(
            rightAscension = BigDecimal("12.0"),
            declination = BigDecimal("30.0"),
            distance = BigDecimal("1.0"),
            x = BigDecimal("0.0"),
            y = BigDecimal("0.0"),
            z = BigDecimal("0.0")
        )
        
        // 测试相同坐标系统转换
        val result = calculator.convertCoordinateSystem(
            AstronomyCalculator.CoordinateSystem.EQUATORIAL,
            AstronomyCalculator.CoordinateSystem.EQUATORIAL,
            sourcePos
        )
        
        assertEquals(sourcePos, result)
    }
    
    @Test
    fun testAstronomicalUnitConversion() {
        // 测试AU到km的转换
        val auToKm = calculator.convertAstronomicalUnits(
            BigDecimal("1.0"),
            "AU",
            "km"
        )
        assertEquals(calculator.AU_TO_KM, auToKm)
        
        // 测试km到AU的转换
        val kmToAu = calculator.convertAstronomicalUnits(
            calculator.AU_TO_KM,
            "km",
            "AU"
        )
        assertEquals(BigDecimal("1.0"), kmToAu)
        
        // 测试光年到AU的转换
        val lyToAu = calculator.convertAstronomicalUnits(
            BigDecimal("1.0"),
            "ly",
            "AU"
        )
        val expectedLyToAu = calculator.LIGHT_YEAR_TO_KM.divide(calculator.AU_TO_KM, calculator.precision)
        assertEquals(expectedLyToAu, lyToAu)
    }
    
    @Test
    fun testDistanceBetweenBodies() {
        val jd = BigDecimal("2451545.0") // J2000.0
        
        // 计算地球到太阳的距离
        val earthSunDistance = calculator.calculateDistanceBetweenBodies("地球", "太阳", jd)
        
        // 地球到太阳的距离应该在1 AU左右
        assertTrue(earthSunDistance >= BigDecimal("0.9"))
        assertTrue(earthSunDistance <= BigDecimal("1.1"))
    }
    
    @Test
    fun testOrbitalPeriod() {
        // 测试地球的轨道周期（应该接近1年）
        val earthPeriod = calculator.calculateOrbitalPeriod(BigDecimal("1.0"))
        assertEquals(BigDecimal("1.0"), earthPeriod)
        
        // 测试木星的轨道周期（应该接近11.86年）
        val jupiterPeriod = calculator.calculateOrbitalPeriod(BigDecimal("5.2044"))
        val expectedJupiterPeriod = BigDecimal("5.2044").pow(3, calculator.precision).sqrt(calculator.precision)
        assertEquals(expectedJupiterPeriod, jupiterPeriod)
    }
    
    @Test
    fun testOrbitalVelocity() {
        // 测试地球的轨道速度
        val earthVelocity = calculator.calculateOrbitalVelocity(
            BigDecimal("1.0"), // 半长轴
            BigDecimal("1.0")  // 当前距离
        )
        
        // 地球轨道速度应该在29.78 km/s左右（转换为AU/年）
        val expectedVelocity = BigDecimal("29.78").multiply(
            BigDecimal("86400").divide(calculator.AU_TO_KM, calculator.precision)
        ).multiply(BigDecimal(365.25), calculator.precision)
        
        assertTrue(earthVelocity >= expectedVelocity.multiply(BigDecimal("0.9")))
        assertTrue(earthVelocity <= expectedVelocity.multiply(BigDecimal("1.1")))
    }
    
    @Test
    fun testFormatAstronomicalData() {
        val auValue = BigDecimal("1.5")
        val formatted = calculator.formatAstronomicalData(auValue, "AU")
        assertEquals("1.5 AU", formatted)
        
        val lyValue = BigDecimal("4.2")
        val formattedLy = calculator.formatAstronomicalData(lyValue, "ly")
        assertEquals("4.2 光年", formattedLy)
        
        val kmValue = BigDecimal("150000000")
        val formattedKm = calculator.formatAstronomicalData(kmValue, "km")
        assertEquals("150000000 km", formattedKm)
    }
    
    @Test
    fun testCelestialBodyData() {
        // 测试天体数据是否正确加载
        assertTrue(calculator.CELESTIAL_BODIES.containsKey("太阳"))
        assertTrue(calculator.CELESTIAL_BODIES.containsKey("地球"))
        assertTrue(calculator.CELESTIAL_BODIES.containsKey("木星"))
        
        // 测试地球的轨道要素
        val earthData = calculator.CELESTIAL_BODIES["地球"]!!
        assertEquals(BigDecimal("1.000001"), earthData.semiMajorAxis)
        assertEquals(BigDecimal("0.0167086"), earthData.eccentricity)
    }
    
    @Test
    fun testConstants() {
        // 测试天文常数
        assertTrue(calculator.AU_TO_KM > BigDecimal("1e8"))
        assertTrue(calculator.LIGHT_YEAR_TO_KM > BigDecimal("1e12"))
        assertTrue(calculator.PARSEC_TO_KM > BigDecimal("1e16"))
        
        // 测试角度转换常数
        assertTrue(calculator.DEG_TO_RAD > BigDecimal.ZERO)
        assertTrue(calculator.RAD_TO_DEG > BigDecimal.ZERO)
    }
    
    @Test
    fun testErrorHandling() {
        // 测试未知天体
        try {
            calculator.calculateCelestialPosition("未知天体", BigDecimal("2451545.0"))
            assert(false) { "应该抛出异常" }
        } catch (e: IllegalArgumentException) {
            // 期望的行为
        }
        
        // 测试无效单位
        try {
            calculator.convertAstronomicalUnits(BigDecimal("1.0"), "无效单位", "AU")
            assert(false) { "应该抛出异常" }
        } catch (e: IllegalArgumentException) {
            // 期望的行为
        }
    }
}