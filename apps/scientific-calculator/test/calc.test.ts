import { describe, expect, test } from "bun:test"

// calc.js is the script the WebView loads; importing it defines globalThis.Calc.
import "../android/assets/calc.js"

const Calc = (globalThis as { Calc?: any }).Calc

function evaluate(expression: string, degrees = true) {
  return Calc.evaluate(Calc.tokenize(expression), degrees)
}

describe("scientific calculator", () => {
  test("arithmetic follows precedence", () => {
    expect(evaluate("2+3×4")).toBe(14)
    expect(evaluate("(2+3)×4")).toBe(20)
    expect(evaluate("10−2−3")).toBe(5)
    expect(evaluate("8÷2÷2")).toBe(2)
  })

  test("exponent is right associative and binds tighter than unary minus", () => {
    expect(evaluate("2^3^2")).toBe(512)
    expect(evaluate("−2^2")).toBe(-4)
    expect(evaluate("2^−1")).toBe(0.5)
  })

  test("implicit multiplication", () => {
    expect(evaluate("2π")).toBeCloseTo(2 * Math.PI, 12)
    expect(evaluate("2(3+4)")).toBe(14)
    expect(evaluate("(1+1)(2+2)")).toBe(8)
    expect(evaluate("2sin(30)")).toBeCloseTo(1, 12)
  })

  test("trigonometry honours DEG and RAD", () => {
    expect(evaluate("sin(30)")).toBeCloseTo(0.5, 12)
    expect(evaluate("cos(60)")).toBeCloseTo(0.5, 12)
    expect(evaluate("tan(45)")).toBeCloseTo(1, 12)
    expect(evaluate("sin(π÷2)", false)).toBeCloseTo(1, 12)
    expect(evaluate("asin(0.5)")).toBeCloseTo(30, 12)
  })

  test("logs, roots and factorials", () => {
    expect(evaluate("ln(e)")).toBeCloseTo(1, 12)
    expect(evaluate("log(1000)")).toBeCloseTo(3, 12)
    expect(evaluate("√(81)")).toBe(9)
    expect(evaluate("√9")).toBe(3)
    expect(evaluate("5!")).toBe(120)
    expect(evaluate("0!")).toBe(1)
    expect(evaluate("(2+2)!")).toBe(24)
    expect(Number.isNaN(evaluate("(−1)!"))).toBe(true)
    expect(Number.isNaN(evaluate("1.5!"))).toBe(true)
  })

  test("postfix percent and reciprocal", () => {
    expect(evaluate("50%")).toBe(0.5)
    expect(evaluate("4⁻¹")).toBe(0.25)
    expect(evaluate("3^2")).toBe(9)
  })

  test("rejects malformed input", () => {
    expect(() => evaluate("2+")).toThrow()
    expect(() => evaluate("(2+3")).toThrow()
    expect(() => evaluate("2**3")).toThrow()
    expect(() => evaluate("1.2.3")).toThrow()
    expect(() => evaluate("2)")).toThrow()
  })

  test("formats results for the display", () => {
    expect(Calc.format(14)).toBe("14")
    expect(Calc.format(0.1 + 0.2)).toBe("0.3")
    expect(Calc.format(-0)).toBe("0")
    expect(Calc.format(1 / 3)).toBe("0.333333333333")
    expect(Calc.format(1e15)).toBe("1e15")
    expect(Calc.format(Infinity)).toBe("错误")
    expect(Calc.format(NaN)).toBe("错误")
  })
})
