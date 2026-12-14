// Expression engine for the scientific calculator. No dependencies, no eval().
// Loaded by index.html in the WebView and by the tests in test/calc.test.ts.
;(function (root) {
  const OPERATORS = "+\u2212-\u00d7\u00f7^!%%"
  const MULTI = ["\u207b\u00b9", "\u221a"] // superscript -1 (1/x), square root sign
  const FUNCTIONS = ["asin", "acos", "atan", "sin", "cos", "tan", "ln", "log", "sqrt"]

  function tokenize(input) {
    const tokens = []
    let i = 0
    while (i < input.length) {
      const c = input[i]
      if (c === " " || c === "\t") {
        i++
        continue
      }
      if ((c >= "0" && c <= "9") || c === ".") {
        let j = i
        while (j < input.length && ((input[j] >= "0" && input[j] <= "9") || input[j] === ".")) j++
        const text = input.slice(i, j)
        if ((text.match(/\./g) || []).length > 1) throw new Error("malformed number")
        tokens.push({ type: "number", value: parseFloat(text) })
        i = j
        continue
      }
      if (c === "\u03c0") {
        tokens.push({ type: "number", value: Math.PI })
        i++
        continue
      }
      if (c === "e") {
        tokens.push({ type: "number", value: Math.E })
        i++
        continue
      }
      if (input.startsWith("\u207b\u00b9", i)) {
        tokens.push({ type: "post", value: "inv" })
        i += 2
        continue
      }
      if (c === "\u221a") {
        tokens.push({ type: "func", value: "sqrt" })
        i++
        continue
      }
      if (OPERATORS.includes(c)) {
        const map = { "\u2212": "-", "\u00d7": "*", "\u00f7": "/" }
        tokens.push({ type: "op", value: map[c] || c })
        i++
        continue
      }
      if (c === "(" || c === ")") {
        tokens.push({ type: "op", value: c })
        i++
        continue
      }
      const fn = FUNCTIONS.find((name) => input.startsWith(name, i))
      if (fn) {
        tokens.push({ type: "func", value: fn })
        i += fn.length
        continue
      }
      throw new Error("unexpected character " + c)
    }
    return tokens
  }

  function factorial(value) {
    if (!Number.isInteger(value) || value < 0) return NaN
    if (value > 170) return Infinity
    let result = 1
    for (let i = 2; i <= value; i++) result *= i
    return result
  }

  function applyFunction(name, value, degrees) {
    const toRadians = (x) => (degrees ? (x * Math.PI) / 180 : x)
    const fromRadians = (x) => (degrees ? (x * 180) / Math.PI : x)
    switch (name) {
      case "sin":
        return Math.sin(toRadians(value))
      case "cos":
        return Math.cos(toRadians(value))
      case "tan":
        return Math.tan(toRadians(value))
      case "asin":
        return fromRadians(Math.asin(value))
      case "acos":
        return fromRadians(Math.acos(value))
      case "atan":
        return fromRadians(Math.atan(value))
      case "ln":
        return Math.log(value)
      case "log":
        return Math.log10(value)
      case "sqrt":
        return Math.sqrt(value)
      default:
        throw new Error("unknown function " + name)
    }
  }

  function evaluate(tokens, degrees) {
    let position = 0
    const peek = () => tokens[position]
    const next = () => tokens[position++]
    const isOperator = (token, value) => token && token.type === "op" && token.value === value

    function startsFactor(token) {
      if (!token) return false
      if (token.type === "number" || token.type === "func") return true
      return isOperator(token, "(")
    }

    function expression() {
      let value = term()
      while (peek() && peek().type === "op" && (peek().value === "+" || peek().value === "-")) {
        const operator = next().value
        value = operator === "+" ? value + term() : value - term()
      }
      return value
    }

    function term() {
      let value = unary()
      for (;;) {
        const token = peek()
        if (token && token.type === "op" && (token.value === "*" || token.value === "/")) {
          next()
          const right = unary()
          value = token.value === "*" ? value * right : value / right
          continue
        }
        // Implicit multiplication: 2π, 2(3), (2)(3), 2sin(30)
        if (startsFactor(token)) {
          value = value * unary()
          continue
        }
        return value
      }
    }

    function unary() {
      const token = peek()
      if (isOperator(token, "-")) {
        next()
        return -unary()
      }
      if (isOperator(token, "+")) {
        next()
        return unary()
      }
      return power()
    }

    function power() {
      const base = postfix()
      if (isOperator(peek(), "^")) {
        next()
        return Math.pow(base, unary())
      }
      return base
    }

    function postfix() {
      let value = primary()
      for (;;) {
        const token = peek()
        if (isOperator(token, "!")) {
          next()
          value = factorial(value)
          continue
        }
        if (isOperator(token, "%")) {
          next()
          value = value / 100
          continue
        }
        if (token && token.type === "post" && token.value === "inv") {
          next()
          value = 1 / value
          continue
        }
        return value
      }
    }

    function primary() {
      const token = next()
      if (!token) throw new Error("unexpected end of expression")
      if (token.type === "number") return token.value
      if (isOperator(token, "(")) {
        const value = expression()
        if (!isOperator(peek(), ")")) throw new Error("missing closing parenthesis")
        next()
        return value
      }
      if (token.type === "func") {
        let argument
        if (isOperator(peek(), "(")) {
          next()
          argument = expression()
          if (!isOperator(peek(), ")")) throw new Error("missing closing parenthesis")
          next()
        } else {
          argument = primary()
        }
        return applyFunction(token.value, argument, degrees)
      }
      throw new Error("unexpected token")
    }

    const value = expression()
    if (position < tokens.length) throw new Error("unexpected trailing input")
    return value
  }

  function format(value) {
    if (!Number.isFinite(value)) return "\u9519\u8bef"
    if (Object.is(value, -0)) return "0"
    if (Number.isInteger(value) && Math.abs(value) < 1e15) return String(value)
    const magnitude = Math.abs(value)
    if (magnitude !== 0 && (magnitude >= 1e12 || magnitude < 1e-9)) {
      return value
        .toExponential(8)
        .replace(/(\.\d*?)0+e/, "$1e")
        .replace(/\.e/, "e")
        .replace("e+", "e")
    }
    return value.toPrecision(12).replace(/(\.\d*?)0+$/, "$1").replace(/\.$/, "")
  }

  root.Calc = { tokenize, evaluate, format, factorial, applyFunction, MULTI }
})(globalThis)
