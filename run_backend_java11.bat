@echo off
setlocal

REM ========================================
REM Script para ejecutar Warehouse Manager localmente
REM Versión para Java 11 con JavaFX 17
REM ========================================

REM Ajustar estas variables según tu instalación
set JAVAFX_LIB=C:\javafx-sdk-17\lib
set POSTGRES_JAR=lib\postgresql-*.jar
set OCTANE_JAR=lib\OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar

REM Variables de entorno de base de datos
set DB_HOST=localhost
set DB_PORT=5432
set DB_NAME=warehouse
set DB_USER=warehouse_user
set DB_PASSWORD=warehouse_pass

REM Verificar que existe out/com/warehouse/rfid
if not exist "out\com\warehouse\rfid" (
    echo ERROR: No se encuentra el codigo compilado en out/
    echo Por favor ejecuta primero: compile_warehouse_java11.bat
    pause
    exit /b 1
)

REM Verificar JavaFX 17
if not exist "%JAVAFX_LIB%" (
    echo ERROR: JavaFX 17 no encontrado en %JAVAFX_LIB%
    echo Por favor descarga JavaFX 17 desde https://openjfx.io/
    echo Extrae a: C:\javafx-sdk-17
    pause
    exit /b 1
)

REM Verificar PostgreSQL JDBC
if not exist lib\postgresql*.jar (
    echo ERROR: PostgreSQL JDBC driver no encontrado en lib/
    echo Por favor descarga desde https://jdbc.postgresql.org/download/
    pause
    exit /b 1
)

echo ========================================
echo Iniciando Warehouse Manager (Backend)
echo (Java 11 + JavaFX 17)
echo ========================================
echo JavaFX: %JAVAFX_LIB%
echo PostgreSQL: %POSTGRES_JAR%
echo Octane: %OCTANE_JAR%
echo Database: %DB_HOST%:%DB_PORT%/%DB_NAME%
echo ========================================
echo.

java --module-path %JAVAFX_LIB% --add-modules javafx.controls,javafx.fxml ^
     -cp "out;%OCTANE_JAR%;%POSTGRES_JAR%" ^
     -Dfile.encoding=UTF-8 ^
     com.warehouse.rfid.WarehouseServerMain

if errorlevel 1 (
    echo.
    echo ERROR: El backend no pudo iniciar correctamente
    echo Revisa los mensajes de error arriba
    pause
    exit /b 1
)

pause

