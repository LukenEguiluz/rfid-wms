#!/bin/bash

echo "========================================"
echo "Iniciando Frontend Angular"
echo "========================================"
echo ""

cd angular-app

if [ ! -d "node_modules" ]; then
    echo "Instalando dependencias de Angular..."
    npm install
    echo ""
fi

echo "Iniciando servidor de desarrollo..."
echo "Frontend disponible en: http://localhost:4200"
echo "Backend debe estar en: http://localhost:8080"
echo ""
echo "Presiona Ctrl+C para detener"
echo "========================================"
echo ""

npm start

