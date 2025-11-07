# Dockerfile para Warehouse Manager
# Sistema RFID con interfaz gráfica y API REST

FROM eclipse-temurin:17-jdk

# Metadatos
LABEL maintainer="Warehouse Manager"
LABEL description="Sistema de gestión de almacén RFID con reconexión automática"

# Variables de entorno
ENV JAVA_OPTS="-Xmx512m -Xms256m"
ENV WAREHOUSE_HOME=/app

# Crear directorios
WORKDIR $WAREHOUSE_HOME
RUN mkdir -p /data /app/lib /app/com/warehouse/rfid

# Instalar dependencias del sistema (incluyendo GTK para JavaFX)
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
    wget \
    unzip \
    libgtk-3-0 \
    libgtk-3-dev \
    libx11-dev \
    libxext-dev \
    libxrender-dev \
    libxtst6 \
    libxi6 \
    && rm -rf /var/lib/apt/lists/*

# Descargar JavaFX (OpenJFX)
RUN wget -q https://download2.gluonhq.com/openjfx/17.0.2/openjfx-17.0.2_linux-x64_bin-sdk.zip && \
    unzip -q openjfx-17.0.2_linux-x64_bin-sdk.zip && \
    mv javafx-sdk-17.0.2 /opt/javafx && \
    rm openjfx-17.0.2_linux-x64_bin-sdk.zip

# Copiar archivos JAR necesarios
COPY lib/*.jar /app/lib/

# Copiar código fuente (compilaremos dentro del contenedor)
COPY com/warehouse/rfid/*.java /app/com/warehouse/rfid/

# Copiar archivos de configuración y webapp
COPY webapp_example.html /app/

# Compilar código dentro del contenedor
RUN mkdir -p /app/out && \
    POSTGRES_JAR=$(find /app/lib -name 'postgresql*.jar' | head -1) && \
    javac --module-path /opt/javafx/lib --add-modules javafx.controls,javafx.fxml \
          -cp "/app/lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar:$POSTGRES_JAR" \
          -d /app/out \
          /app/com/warehouse/rfid/*.java && \
    echo "Compilación exitosa. Archivos compilados:" && \
    find /app/out -name "*.class" | head -10 && \
    ls -la /app/out/com/warehouse/rfid/ | head -10

# Crear script de inicio
RUN echo '#!/bin/bash\n\
set -e\n\
\n\
JAVAFX_LIB=/opt/javafx/lib\n\
POSTGRES_JAR=$(find /app/lib -name "postgresql*.jar" | head -1)\n\
OCTANE_JAR=/app/lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar\n\
\n\
if [ ! -f "$POSTGRES_JAR" ]; then\n\
    echo "Error: PostgreSQL JDBC no encontrado en /app/lib/"\n\
    echo "Por favor, copia postgresql-*.jar a lib/"\n\
    exit 1\n\
fi\n\
\n\
echo "========================================"\n\
echo "Iniciando Warehouse Manager"\n\
echo "========================================"\n\
echo "JavaFX: $JAVAFX_LIB"\n\
echo "PostgreSQL: $POSTGRES_JAR"\n\
echo "Octane: $OCTANE_JAR"\n\
echo "========================================"\n\
\n\
echo "Verificando clases compiladas..."\n\
ls -la /app/out/com/warehouse/rfid/ | grep -E "\.class$" || echo "ADVERTENCIA: No se encontraron clases compiladas"\n\
echo ""\n\
echo "Classpath completo: /app/out:$OCTANE_JAR:$POSTGRES_JAR"\n\
echo ""\n\
java --module-path $JAVAFX_LIB --add-modules javafx.controls,javafx.fxml \\\n\
     -cp "/app/out:$OCTANE_JAR:$POSTGRES_JAR" \\\n\
     -Dfile.encoding=UTF-8 \\\n\
     -Djava.awt.headless=true \\\n\
     $JAVA_OPTS \\\n\
     com.warehouse.rfid.WarehouseServerMain\n\
' > /app/start.sh && chmod +x /app/start.sh

# Exponer puerto de la API
EXPOSE 8080

# Comando de inicio
CMD ["/app/start.sh"]
