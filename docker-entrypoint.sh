#!/bin/bash
set -e

JAVAFX_LIB=/opt/javafx/lib
SQLITE_JAR=$(find /app/lib -name "sqlite-jdbc*.jar" | head -1)
OCTANE_JAR=/app/lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar

# Verificar dependencias
if [ ! -f "$SQLITE_JAR" ]; then
    echo "ERROR: SQLite JDBC no encontrado en /app/lib/"
    echo "Por favor, copia sqlite-jdbc-*.jar a lib/"
    exit 1
fi

if [ ! -f "$OCTANE_JAR" ]; then
    echo "ERROR: Octane SDK no encontrado"
    exit 1
fi

# Verificar que JavaFX esté disponible
if [ ! -d "$JAVAFX_LIB" ]; then
    echo "ERROR: JavaFX no encontrado en $JAVAFX_LIB"
    exit 1
fi

echo "========================================"
echo "🏭 Warehouse Manager - Docker Container"
echo "========================================"
echo "JavaFX: $JAVAFX_LIB"
echo "SQLite: $SQLITE_JAR"
echo "Octane: $OCTANE_JAR"
echo "Base de datos: $WAREHOUSE_DB"
echo "========================================"
echo ""

# Ejecutar aplicación
exec java --module-path $JAVAFX_LIB --add-modules javafx.controls,javafx.fxml \
     -cp "/app:$OCTANE_JAR:$SQLITE_JAR" \
     -Dfile.encoding=UTF-8 \
     ${JAVA_OPTS:-"-Xmx512m -Xms256m"} \
     com.warehouse.rfid.WarehouseManager

