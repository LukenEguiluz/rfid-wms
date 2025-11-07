#!/bin/bash
# Script para construir y ejecutar Warehouse Manager en Docker

set -e

echo "========================================"
echo "🏭 Warehouse Manager - Docker Build"
echo "========================================"
echo ""

# Verificar que Docker está instalado
if ! command -v docker &> /dev/null; then
    echo "❌ Error: Docker no está instalado"
    echo "Por favor, instala Docker desde https://www.docker.com/"
    exit 1
fi

# Verificar dependencias
echo "📦 Verificando dependencias..."
if [ ! -f "lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar" ]; then
    echo "❌ Error: Octane SDK no encontrado en lib/"
    exit 1
fi

if ! ls lib/sqlite-jdbc-*.jar 1> /dev/null 2>&1; then
    echo "⚠️  Advertencia: SQLite JDBC no encontrado"
    echo "   Descarga desde: https://github.com/xerial/sqlite-jdbc/releases"
    echo "   Y copia a lib/"
    exit 1
fi

# Compilar código si no está compilado
if [ ! -d "com/warehouse/rfid" ] || [ -z "$(ls -A com/warehouse/rfid/*.class 2>/dev/null)" ]; then
    echo "🔨 Compilando código Java..."
    mkdir -p out
    javac -cp "lib/*" -d out com/warehouse/rfid/*.java 2>/dev/null || {
        echo "❌ Error: No se pudo compilar el código"
        echo "   Verifica que las clases Java estén en com/warehouse/rfid/"
        exit 1
    }
    
    echo "📋 Copiando clases compiladas..."
    cp -r out/com . 2>/dev/null || {
        echo "⚠️  Advertencia: No se pudieron copiar las clases"
        echo "   Asegúrate de que las clases estén compiladas"
    }
fi

# Construir imagen Docker
echo ""
echo "🐳 Construyendo imagen Docker..."
docker-compose build

echo ""
echo "✅ Build completado exitosamente!"
echo ""
echo "Para ejecutar:"
echo "  docker-compose up -d"
echo ""
echo "Para ver logs:"
echo "  docker-compose logs -f"
echo ""

