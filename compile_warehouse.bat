@echo off
REM Script de compilación para Warehouse Manager
REM Ajusta las rutas según tu instalación

echo ========================================
echo Compilando Warehouse Manager
echo ========================================

REM Configurar variables (AJUSTA ESTAS RUTAS)
set JAVAFX_LIB=C:\javafx-sdk-25.0.1\lib
set POSTGRES_JAR=lib\postgresql-*.jar
set OCTANE_JAR=lib\OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar

REM Crear directorio de salida
if not exist "out" mkdir out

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

REM Compilar
echo Compilando clases...
echo Verificando versión de Java...
java -version
echo.
echo NOTA: JavaFX 25.0.1 requiere Java 23+
echo Si tienes Java 11, necesitas JavaFX 17 o Java 17+
echo.

REM Verificar versión de Java antes de compilar
javac -version
echo.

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
    echo .\run_backend.bat
    echo.
) else (
    echo.
    echo ========================================
    echo Error en la compilación
    echo ========================================
    echo.
    echo Verifica:
    echo 1. JavaFX SDK instalado y ruta correcta en JAVAFX_LIB
    echo 2. PostgreSQL JDBC en lib/postgresql-*.jar
    echo 3. Octane SDK en lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar
    echo.
)

pause

