@echo off
setlocal
pushd "%~dp0"

where javac >nul 2>nul
if errorlevel 1 (
    echo ERRO: JDK nao encontrado. Instale o JDK 17 ou superior e adicione java e javac ao PATH.
    popd
    exit /b 1
)

if not exist "lib\h2-2.5.252.jar" (
    echo ERRO: Dependencia lib\h2-2.5.252.jar nao encontrada.
    popd
    exit /b 1
)

if not exist ".build" mkdir ".build"
javac -encoding UTF-8 -cp "lib\h2-2.5.252.jar" -sourcepath "src" -d ".build" "src\bibliotecaLeMais\Program.java"
if errorlevel 1 (
    echo ERRO: A compilacao falhou. Confira se o JDK 17 ou superior esta instalado.
    popd
    exit /b 1
)

if /I "%~1"=="--build-only" (
    echo Compilacao concluida. Classes em .build.
    popd
    exit /b 0
)

java -cp ".build;lib\h2-2.5.252.jar" bibliotecaLeMais.Program %*
set "EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %EXIT_CODE%