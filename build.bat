@echo off
chcp 65001 >nul
echo ============================================
echo  Word Counter - Compilando...
echo ============================================

if not exist out\classes mkdir out\classes

javac -encoding UTF-8 ^
  -cp "lib\jocl-2.0.4.jar" ^
  -d out\classes ^
  src\wordcounter\Main.java ^
  src\wordcounter\WordCountResult.java ^
  src\wordcounter\algorithms\SerialCPU.java ^
  src\wordcounter\algorithms\ParallelCPU.java ^
  src\wordcounter\algorithms\ParallelGPU.java ^
  src\wordcounter\util\CSVExporter.java ^
  src\wordcounter\gui\ResultTableModel.java ^
  src\wordcounter\gui\BarChartPanel.java ^
  src\wordcounter\gui\MainFrame.java

if %errorlevel% neq 0 (
    echo.
    echo [ERRO] Compilacao falhou! Verifique o Java JDK instalado.
    echo Requisito: Java JDK 11 ou superior
    pause
    exit /b 1
)

echo.
echo [OK] Compilacao concluida com sucesso!
echo Execute run.bat para iniciar a aplicacao.
pause
