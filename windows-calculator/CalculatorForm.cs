using System.Drawing;
using System.Globalization;

namespace OpenCodeCalculator;

internal sealed class CalculatorForm : Form
{
    private readonly TextBox expression = new();
    private readonly Label result = new();
    private readonly TableLayoutPanel keypad = new();
    private readonly Button angleMode = new();
    private string currentExpression = "";
    private string lastAnswer = "0";
    private bool degrees = true;
    private bool justEvaluated;

    private static readonly string[,] KeyLabels =
    {
        { "MC", "MR", "MS", "M+", "M-", "⌫" },
        { "sin", "cos", "tan", "√", "ln", "log" },
        { "asin", "acos", "atan", "xʸ", "x²", "1/x" },
        { "(", ")", "π", "e", "n!", "%" },
        { "7", "8", "9", "÷", "Ans", "C" },
        { "4", "5", "6", "×", "±", "CE" },
        { "1", "2", "3", "−", "+", "exp" },
        { "0", ".", "=", "mod", "10ˣ", "log₂" },
    };

    private double memory;

    public CalculatorForm()
    {
        Text = "Scientific Calculator";
        MinimumSize = new Size(420, 590);
        Size = new Size(470, 680);
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Color.FromArgb(20, 25, 36);
        ForeColor = Color.White;
        Font = new Font("Segoe UI", 10);
        KeyPreview = true;
        KeyDown += HandleKeyboard;

        var layout = new TableLayoutPanel
        {
            Dock = DockStyle.Fill,
            Padding = new Padding(16),
            ColumnCount = 1,
            RowCount = 3,
            BackColor = BackColor,
        };
        layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 48));
        layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 126));
        layout.RowStyles.Add(new RowStyle(SizeType.Percent, 100));
        Controls.Add(layout);

        var header = new Panel { Dock = DockStyle.Fill };
        var title = new Label
        {
            Text = "Scientific Calculator",
            AutoSize = true,
            Font = new Font("Segoe UI Semibold", 13, FontStyle.Bold),
            Location = new Point(2, 8),
        };
        angleMode.Text = "DEG";
        angleMode.Size = new Size(64, 32);
        angleMode.Anchor = AnchorStyles.Top | AnchorStyles.Right;
        angleMode.Location = new Point(header.Width - angleMode.Width, 4);
        angleMode.Click += (_, _) =>
        {
            degrees = !degrees;
            angleMode.Text = degrees ? "DEG" : "RAD";
        };
        header.Resize += (_, _) => angleMode.Left = header.ClientSize.Width - angleMode.Width;
        StyleButton(angleMode, accent: true);
        header.Controls.Add(title);
        header.Controls.Add(angleMode);
        layout.Controls.Add(header, 0, 0);

        var display = new Panel { Dock = DockStyle.Fill, Padding = new Padding(14, 8, 14, 8), BackColor = Color.FromArgb(29, 36, 50) };
        expression.Dock = DockStyle.Top;
        expression.BorderStyle = BorderStyle.None;
        expression.BackColor = display.BackColor;
        expression.ForeColor = Color.FromArgb(177, 190, 208);
        expression.Font = new Font("Segoe UI", 12);
        expression.TextAlign = HorizontalAlignment.Right;
        expression.ReadOnly = true;
        result.Dock = DockStyle.Bottom;
        result.Height = 66;
        result.Text = "0";
        result.TextAlign = ContentAlignment.MiddleRight;
        result.Font = new Font("Segoe UI Light", 30);
        result.AutoEllipsis = true;
        display.Controls.Add(expression);
        display.Controls.Add(result);
        layout.Controls.Add(display, 0, 1);

        keypad.Dock = DockStyle.Fill;
        keypad.Padding = new Padding(0, 12, 0, 0);
        keypad.ColumnCount = 6;
        keypad.RowCount = KeyLabels.GetLength(0);
        keypad.BackColor = BackColor;
        for (var column = 0; column < keypad.ColumnCount; column++)
            keypad.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100f / keypad.ColumnCount));
        for (var row = 0; row < keypad.RowCount; row++)
            keypad.RowStyles.Add(new RowStyle(SizeType.Percent, 100f / keypad.RowCount));

        for (var row = 0; row < KeyLabels.GetLength(0); row++)
        for (var column = 0; column < KeyLabels.GetLength(1); column++)
        {
            var key = KeyLabels[row, column];
            var button = new Button
            {
                Text = key,
                Dock = DockStyle.Fill,
                Margin = new Padding(4),
                Tag = key,
                FlatStyle = FlatStyle.Flat,
                Font = new Font("Segoe UI", key.Length > 3 ? 9 : 11, FontStyle.Regular),
            };
            StyleButton(button, key is "=" or "C" or "CE");
            button.Click += (_, _) => Press((string)button.Tag!);
            keypad.Controls.Add(button, column, row);
        }
        layout.Controls.Add(keypad, 0, 2);
    }

    private static void StyleButton(Button button, bool accent = false)
    {
        button.BackColor = accent ? Color.FromArgb(50, 125, 246) : Color.FromArgb(38, 47, 64);
        button.ForeColor = Color.White;
        button.FlatAppearance.BorderSize = 0;
        button.FlatAppearance.MouseOverBackColor = accent ? Color.FromArgb(70, 141, 255) : Color.FromArgb(52, 64, 84);
        button.FlatAppearance.MouseDownBackColor = Color.FromArgb(70, 105, 165);
        button.Cursor = Cursors.Hand;
    }

    private void Press(string key)
    {
        switch (key)
        {
            case "=":
                Evaluate();
                return;
            case "C":
                currentExpression = "";
                justEvaluated = false;
                SetResult("0");
                UpdateExpression();
                return;
            case "CE":
                currentExpression = "";
                break;
            case "⌫":
                if (!justEvaluated && currentExpression.Length > 0) currentExpression = currentExpression[..^1];
                justEvaluated = false;
                break;
            case "MC":
                memory = 0;
                break;
            case "MR":
                Append(memory.ToString("G15", CultureInfo.InvariantCulture));
                break;
            case "MS":
                ChangeMemory("store");
                break;
            case "M+":
                ChangeMemory("add");
                break;
            case "M-":
                ChangeMemory("subtract");
                break;
            case "±":
                if (justEvaluated && double.TryParse(lastAnswer, CultureInfo.InvariantCulture, out var answer))
                    currentExpression = answer < 0 ? $"({Math.Abs(answer).ToString("G15", CultureInfo.InvariantCulture)})" : $"-({answer.ToString("G15", CultureInfo.InvariantCulture)})";
                else if (currentExpression.Length > 0)
                    currentExpression = $"-({currentExpression})";
                break;
            case "Ans":
                Append($"({lastAnswer})");
                break;
            case "π":
                Append("pi");
                break;
            case "√":
                Append("sqrt(");
                break;
            case "xʸ":
                Append("^");
                break;
            case "x²":
                currentExpression = currentExpression.Length == 0 ? "^2" : $"({currentExpression})^2";
                justEvaluated = false;
                break;
            case "1/x":
                currentExpression = currentExpression.Length == 0 ? "1/(" : $"1/({currentExpression})";
                justEvaluated = false;
                break;
            case "n!":
                Append("!");
                break;
            case "÷":
                Append("/");
                break;
            case "×":
                Append("*");
                break;
            case "−":
                Append("-");
                break;
            case "sin":
            case "cos":
            case "tan":
            case "asin":
            case "acos":
            case "atan":
            case "ln":
            case "log":
                Append($"{key}(");
                break;
            case "exp":
                Append("exp(");
                break;
            case "10ˣ":
                Append("10^");
                break;
            case "log₂":
                Append("log2(");
                break;
            case "mod":
                Append("%");
                break;
            default:
                Append(key == "e" ? "e" : key);
                break;
        }
        UpdateExpression();
    }

    private void Append(string value)
    {
        if (justEvaluated && (char.IsDigit(value[0]) || value[0] == '.' || value[0] == '(' || char.IsLetter(value[0])))
            currentExpression = "";
        justEvaluated = false;
        currentExpression += value;
    }

    private void Evaluate()
    {
        if (string.IsNullOrWhiteSpace(currentExpression)) return;
        try
        {
            var value = CalculatorEngine.Evaluate(currentExpression, degrees, double.Parse(lastAnswer, CultureInfo.InvariantCulture));
            lastAnswer = value.ToString("G15", CultureInfo.InvariantCulture);
            currentExpression = lastAnswer;
            justEvaluated = true;
            SetResult(Format(value));
            UpdateExpression();
        }
        catch (Exception error) when (error is FormatException or ArithmeticException)
        {
            SetResult(error is DivideByZeroException ? "Cannot divide by zero" : error.Message);
        }
    }

    private double GetCurrentValue()
    {
        if (!string.IsNullOrWhiteSpace(currentExpression))
            return CalculatorEngine.Evaluate(currentExpression, degrees, double.Parse(lastAnswer, CultureInfo.InvariantCulture));
        return double.Parse(lastAnswer, CultureInfo.InvariantCulture);
    }

    private void ChangeMemory(string operation)
    {
        try
        {
            var value = GetCurrentValue();
            memory = operation switch
            {
                "store" => value,
                "add" => memory + value,
                "subtract" => memory - value,
                _ => throw new InvalidOperationException($"Unknown memory operation: {operation}"),
            };
        }
        catch (Exception error) when (error is FormatException or ArithmeticException)
        {
            SetResult(error is DivideByZeroException ? "Cannot divide by zero" : error.Message);
        }
    }

    private void HandleKeyboard(object? sender, KeyEventArgs eventArgs)
    {
        if (eventArgs.KeyCode == Keys.Enter)
        {
            Evaluate();
            eventArgs.Handled = true;
            return;
        }
        if (eventArgs.KeyCode == Keys.Back)
        {
            Press("⌫");
            eventArgs.Handled = true;
            return;
        }
        if (eventArgs.KeyCode == Keys.Escape)
        {
            Press("C");
            eventArgs.Handled = true;
            return;
        }
        var key = eventArgs.KeyCode switch
        {
            Keys.Add => "+",
            Keys.Subtract => "−",
            Keys.Multiply => "×",
            Keys.Divide => "÷",
            Keys.Decimal or Keys.OemPeriod => ".",
            Keys.D0 or Keys.NumPad0 => "0",
            Keys.D1 or Keys.NumPad1 => "1",
            Keys.D2 or Keys.NumPad2 => "2",
            Keys.D3 or Keys.NumPad3 => "3",
            Keys.D4 or Keys.NumPad4 => "4",
            Keys.D5 or Keys.NumPad5 => "5",
            Keys.D6 or Keys.NumPad6 => "6",
            Keys.D7 or Keys.NumPad7 => "7",
            Keys.D8 or Keys.NumPad8 => "8",
            Keys.D9 or Keys.NumPad9 => "9",
            _ => eventArgs.KeyCode.ToString(),
        };
        if (key.Length == 1 && (char.IsDigit(key[0]) || key is "." or "+" or "−" or "×" or "÷" or "(" or ")"))
        {
            Press(key);
            eventArgs.Handled = true;
        }
    }

    private void UpdateExpression() => expression.Text = currentExpression;

    private void SetResult(string text) => result.Text = text;

    private static string Format(double value) => value.ToString("G15", CultureInfo.InvariantCulture);
}
