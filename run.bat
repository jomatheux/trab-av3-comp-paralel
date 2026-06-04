@echo off
chcp 65001 >nul
echo ============================================
echo  Word Counter - Iniciando...
echo ============================================

if not exist out\classes\wordcounter\Main.class (
    echo [AVISO] Projeto nao compilado. Executando build.bat...
    call build.bat
    if %errorlevel% neq 0 exit /b 1
)

java -cp "out\classes;lib\jocl-2.0.4.jar" ^
     -Djava.library.path=lib ^
     wordcounter.Main

if %errorlevel% neq 0 (
    echo.
    echo [ERRO] Falha ao executar. Verifique se o Java 11+ esta instalado.
    pause
)
