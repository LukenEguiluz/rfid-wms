@echo off
echo ========================================
echo Iniciando Frontend Angular
echo ========================================
echo.

cd angular-app

if not exist "node_modules" (
    echo Instalando dependencias de Angular...
    call npm install
    echo.
)

echo Iniciando servidor de desarrollo...
echo Frontend disponible en: http://localhost:4200
echo Backend debe estar en: http://localhost:8080
echo.
echo Presiona Ctrl+C para detener
echo ========================================
echo.

call npm start

