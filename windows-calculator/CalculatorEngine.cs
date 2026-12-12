using System.Globalization;

namespace OpenCodeCalculator;

internal sealed class CalculatorEngine(string expression, bool degrees, double answer)
{
    private int position;
    private double value;

    public static double Evaluate(string expression, bool degrees, double answer = 0)
    {
        var parser = new CalculatorEngine(expression, degrees, answer);
        parser.value = parser.ParseExpression();
        parser.SkipWhitespace();
        if (parser.position != expression.Length)
            throw new FormatException("Unexpected input");
        if (!double.IsFinite(parser.value))
            throw new ArithmeticException("Result is outside the real number range");
        return parser.value;
    }

    private double ParseExpression()
    {
        var value = ParseTerm();
        while (true)
        {
            if (Take('+'))
            {
                value += ParseTerm();
                continue;
            }
            if (Take('-'))
            {
                value -= ParseTerm();
                continue;
            }
            return value;
        }
    }

    private double ParseTerm()
    {
        var value = ParseUnary();
        while (true)
        {
            if (Take('*'))
            {
                value *= ParseUnary();
                continue;
            }
            if (Take('/'))
            {
                var divisor = ParseUnary();
                if (divisor == 0) throw new DivideByZeroException();
                value /= divisor;
                continue;
            }
            if (TakeWord("mod"))
            {
                var divisor = ParseUnary();
                if (divisor == 0) throw new DivideByZeroException();
                value %= divisor;
                continue;
            }
            if (StartsPrimary())
            {
                value *= ParseUnary();
                continue;
            }
            return value;
        }
    }

    private double ParseUnary()
    {
        if (Take('+')) return ParseUnary();
        if (Take('-')) return -ParseUnary();
        return ParsePower();
    }

    private double ParsePower()
    {
        var value = ParsePostfix();
        if (Take('^')) value = Math.Pow(value, ParseUnary());
        return value;
    }

    private double ParsePostfix()
    {
        var value = ParsePrimary();
        while (true)
        {
            if (Take('!'))
            {
                if (value < 0 || value != Math.Truncate(value) || value > 170)
                    throw new ArithmeticException("Factorial requires a whole number from 0 to 170");
                var factorial = (int)value;
                value = 1;
                for (var i = 2; i <= factorial; i++) value *= i;
                continue;
            }
            if (Take('%'))
            {
                value /= 100;
                continue;
            }
            return value;
        }
    }

    private double ParsePrimary()
    {
        SkipWhitespace();
        if (Take('('))
        {
            var value = ParseExpression();
            if (!Take(')')) throw new FormatException("Missing closing parenthesis");
            return value;
        }

        if (position < expression.Length && (char.IsDigit(expression[position]) || expression[position] == '.'))
        {
            var start = position;
            while (position < expression.Length && (char.IsDigit(expression[position]) || expression[position] == '.'))
                position++;
            if (position < expression.Length && expression[position] is 'e' or 'E')
            {
                var exponent = position++;
                if (position < expression.Length && expression[position] is '+' or '-') position++;
                var digits = position;
                while (position < expression.Length && char.IsDigit(expression[position])) position++;
                if (digits == position) position = exponent;
            }
            if (!double.TryParse(expression[start..position], NumberStyles.Float, CultureInfo.InvariantCulture, out var number))
                throw new FormatException("Invalid number");
            return number;
        }

        var name = ParseName();
        if (name.Length == 0) throw new FormatException("Enter a number or function");
        if (name == "pi") return Math.PI;
        if (name == "e") return Math.E;
        if (name == "ans") return answer;

        if (!Take('(')) throw new FormatException($"Expected '(' after {name}");
        var argument = ParseExpression();
        if (!Take(')')) throw new FormatException("Missing closing parenthesis");
        var angle = degrees ? argument * Math.PI / 180 : argument;
        var result = name switch
        {
            "sin" => Math.Sin(angle),
            "cos" => Math.Cos(angle),
            "tan" => Math.Tan(angle),
            "asin" => AngleResult(Math.Asin(argument)),
            "acos" => AngleResult(Math.Acos(argument)),
            "atan" => AngleResult(Math.Atan(argument)),
            "sqrt" => Math.Sqrt(argument),
            "ln" => Math.Log(argument),
            "log" => Math.Log10(argument),
            "log2" => Math.Log2(argument),
            "abs" => Math.Abs(argument),
            "exp" => Math.Exp(argument),
            _ => throw new FormatException($"Unknown function: {name}"),
        };
        return result;
    }

    private double AngleResult(double value) => degrees ? value * 180 / Math.PI : value;

    private string ParseName()
    {
        SkipWhitespace();
        var start = position;
        while (position < expression.Length && char.IsLetter(expression[position])) position++;
        return expression[start..position].ToLowerInvariant();
    }

    private bool StartsPrimary()
    {
        SkipWhitespace();
        return position < expression.Length &&
            (char.IsDigit(expression[position]) || expression[position] is '.' or '(' || char.IsLetter(expression[position]));
    }

    private bool Take(char expected)
    {
        SkipWhitespace();
        if (position >= expression.Length || expression[position] != expected) return false;
        position++;
        return true;
    }

    private bool TakeWord(string expected)
    {
        SkipWhitespace();
        if (!expression.AsSpan(position).StartsWith(expected, StringComparison.OrdinalIgnoreCase)) return false;
        position += expected.Length;
        return true;
    }

    private void SkipWhitespace()
    {
        while (position < expression.Length && char.IsWhiteSpace(expression[position])) position++;
    }
}
