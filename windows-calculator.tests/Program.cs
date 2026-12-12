using OpenCodeCalculator;

var cases = new (string Expression, bool Degrees, double Expected)[]
{
    ("2+3*4", true, 14),
    ("(2+3)^2", true, 25),
    ("2^3^2", true, 512),
    ("sin(30)", true, 0.5),
    ("sin(pi/2)", false, 1),
    ("sqrt(81)+log(100)", true, 11),
    ("5!", true, 120),
    ("17mod5", true, 2),
    ("ans*2", true, 14),
};

foreach (var (expression, degrees, expected) in cases)
{
    var actual = CalculatorEngine.Evaluate(expression, degrees, answer: 7);
    if (Math.Abs(actual - expected) > 1e-10)
        throw new Exception($"{expression}: expected {expected}, got {actual}");
}

try
{
    CalculatorEngine.Evaluate("1/0", true);
    throw new Exception("Division by zero should fail");
}
catch (DivideByZeroException)
{
}

Console.WriteLine($"Passed {cases.Length + 1} calculator engine checks.");
