# OpenCode Scientific Calculator

A standalone Windows scientific calculator built with .NET Windows Forms. It supports arithmetic expressions, parentheses, memory, DEG/RAD modes, trigonometric and inverse trigonometric functions, powers, roots, logarithms, factorials, and keyboard input.

## Build a downloadable Windows executable

From this directory, run:

```powershell
dotnet publish WindowsCalculator.csproj -c Release -r win-x64 --self-contained true -p:PublishSingleFile=true
```

The standalone executable is written to:

```text
bin/Release/net11.0-windows/win-x64/publish/OpenCodeCalculator.exe
```
