#!/bin/bash

# ========================================
# Script para ejecutar Warehouse Manager localmente
# ========================================

# Ajustar estas variables según tu instalación
# Para Windows: C:\javafx-sdk-25.0.1\lib
JAVAFX_LIB=~/javafx-sdk-25.0.1/lib
POSTGRES_JAR=$(find lib -name "postgresql*.jar" | head -1)
OCTANE_JAR=lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar

# Variables de entorno de base de datos
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=warehouse
export DB_USER=warehouse_user
export DB_PASSWORD=warehouse_pass

# Verificar que existe out/com/warehouse/rfid
if [ ! -d "out/com/warehouse/rfid" ]; then
    echo "ERROR: No se encuentra el código compilado en out/"
    echo "Por favor ejecuta primero: javac -cp 'lib/*' -d out com/warehouse/rfid/*.java"
    exit 1
fi

# Verificar JavaFX
if [ ! -d "$JAVAFX_LIB" ]; then
    echo "ERROR: JavaFX no encontrado en $JAVAFX_LIB"
    echo "Por favor descarga JavaFX SDK desde https://openjfx.io/"
    echo "y ajusta JAVAFX_LIB en este script"
    exit 1
fi

# Verificar PostgreSQL JDBC
if [ -z "$POSTGRES_JAR" ] || [ ! -f "$POSTGRES_JAR" ]; then
    echo "ERROR: PostgreSQL JDBC driver no encontrado en lib/"
    echo "Por favor descarga desde https://jdbc.postgresql.org/download/"
    exit 1
fi

echo "========================================"
echo "Iniciando Warehouse Manager (Backend)"
echo "========================================"
echo "JavaFX: $JAVAFX_LIB"
echo "PostgreSQL: $POSTGRES_JAR"
echo "Octane: $OCTANE_JAR"
echo "Database: $DB_HOST:$DB_PORT/$DB_NAME"
echo "========================================"
echo ""

java --module-path "$JAVAFX_LIB" --add-modules javafx.controls,javafx.fxml \
     -cp "out:$OCTANE_JAR:$POSTGRES_JAR" \
     -Dfile.encoding=UTF-8 \
     com.warehouse.rfid.WarehouseServerMain

if [ $? -ne 0 ]; then
    echo ""
    echo "ERROR: El backend no pudo iniciar correctamente"
    echo "Revisa los mensajes de error arriba"
    exit 1
fi

