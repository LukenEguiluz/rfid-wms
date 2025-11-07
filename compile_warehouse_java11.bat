@echo off
REM Script de compilación para Warehouse Manager
REM Versión para Java 11 con JavaFX 17

echo ========================================
echo Compilando Warehouse Manager
echo (Java 11 + JavaFX 17)
echo ========================================

REM Configurar variables - JavaFX 17 para Java 11
set JAVAFX_LIB=C:\javafx-sdk-17\lib
set POSTGRES_JAR=lib\postgresql-*.jar
set OCTANE_JAR=lib\OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar

REM Crear directorio de salida
if not exist "out" mkdir out

REM Verificar Java
echo Verificando versión de Java...
java -version
echo.

REM Verificar que existen las librerías
if not exist lib\postgresql*.jar (
    echo ERROR: PostgreSQL JDBC driver no encontrado en lib/
    echo Por favor descarga desde https://jdbc.postgresql.org/download/
    pause
    exit /b 1
)

if not exist %OCTANE_JAR% (
    echo ERROR: Octane SDK no encontrado: %OCTANE_JAR%
    pause
    exit /b 1
)

REM Verificar JavaFX 17
if not exist "%JAVAFX_LIB%" (
    echo ERROR: JavaFX 17 no encontrado en %JAVAFX_LIB%
    echo.
    echo Por favor descarga JavaFX 17 desde: https://openjfx.io/
    echo Extrae a: C:\javafx-sdk-17
    echo.
    echo O si tienes JavaFX en otra ubicación, ajusta JAVAFX_LIB en este script
    pause
    exit /b 1
)

REM Compilar
echo Compilando clases...
javac --module-path %JAVAFX_LIB% --add-modules javafx.controls,javafx.fxml ^
     -cp "%OCTANE_JAR%;lib\postgresql-*.jar" ^
     -d out ^
     -source 11 ^
     -target 11 ^
     com\warehouse\rfid\*.java

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================
    echo Compilación exitosa!
    echo ========================================
    echo.
    echo Para ejecutar el backend:
    echo .\run_backend_java11.bat
    echo.
) else (
    echo.
    echo ========================================
    echo Error en la compilación
    echo ========================================
    echo.
    echo Verifica:
    echo 1. JavaFX 17 instalado en C:\javafx-sdk-17\lib
    echo 2. PostgreSQL JDBC en lib/postgresql-*.jar
    echo 3. Octane SDK en lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar
    echo 4. Java 11 instalado
    echo.
)

pause

