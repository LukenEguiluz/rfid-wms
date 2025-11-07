# 🐳 Docker - Warehouse Manager

Guía para ejecutar Warehouse Manager en Docker.

## 📋 Requisitos Previos

1. **Docker** instalado (versión 20.10+)
2. **Docker Compose** (opcional, pero recomendado)
3. **SQLite JDBC** descargado en `lib/sqlite-jdbc-*.jar`
4. **Octane SDK** en `lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar`

## 🔧 Preparación

### 1. Verificar estructura de archivos

```
Octane_SDK_Java_3_0_0/
├── Dockerfile
├── docker-compose.yml
├── docker-entrypoint.sh
├── lib/
│   ├── OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar
│   └── sqlite-jdbc-3.xx.x.jar  ← IMPORTANTE: Debe estar aquí
├── com/
│   └── warehouse/
│       └── rfid/
│           └── *.class  ← Clases compiladas
└── webapp_example.html
```

### 2. Compilar el código

Antes de crear la imagen Docker, necesitas compilar el código Java:

```bash
# Windows
javac -cp "lib\OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar;lib\sqlite-jdbc-*.jar" ^
     -d out com\warehouse\rfid\*.java

# Linux/Mac
javac -cp "lib/*" -d out com/warehouse/rfid/*.java
```

Luego copia las clases compiladas:
```bash
# Windows
xcopy /E /I out\com com

# Linux/Mac
cp -r out/com .
```

## 🏗️ Construir la Imagen Docker

### Opción 1: Usando Docker Compose (Recomendado)

```bash
docker-compose build
```

### Opción 2: Usando Docker directamente

```bash
docker build -t warehouse-manager:latest .
```

## 🚀 Ejecutar el Contenedor

### Opción 1: Docker Compose

```bash
# Iniciar
docker-compose up -d

# Ver logs
docker-compose logs -f

# Detener
docker-compose down

# Reiniciar
docker-compose restart
```

### Opción 2: Docker directamente

```bash
# Ejecutar con red host (para acceso a lectores RFID en la red local)
docker run -d \
  --name warehouse-manager \
  --network host \
  -v warehouse-data:/data \
  warehouse-manager:latest

# Ver logs
docker logs -f warehouse-manager

# Detener
docker stop warehouse-manager
docker rm warehouse-manager
```

## 🌐 Configuración de Red

### Opción A: Network Host (Recomendado para RFID)

Permite que el contenedor acceda directamente a los lectores RFID en la red local:

```yaml
# En docker-compose.yml
network_mode: "host"
```

**Ventajas:**
- Acceso directo a lectores RFID en la red local
- Sin configuración de puertos adicional

**Desventajas:**
- Solo funciona en Linux
- En Windows/Mac necesitas usar `network_mode: "bridge"`

### Opción B: Network Bridge

Para Windows/Mac o cuando necesites aislar la red:

```yaml
# En docker-compose.yml
network_mode: "bridge"
ports:
  - "8080:8080"
```

**Ventajas:**
- Funciona en todos los sistemas
- Aislamiento de red

**Desventajas:**
- Los lectores RFID deben ser accesibles desde el contenedor
- Puede requerir configuración de red adicional

## 📊 Acceso a la Aplicación

Una vez ejecutándose:

- **API REST**: http://localhost:8080/api
- **Health Check**: http://localhost:8080/api/health
- **WebApp**: Abrir `webapp_example.html` en el navegador

## 💾 Persistencia de Datos

La base de datos se guarda en un volumen Docker:

```bash
# Ver volumen
docker volume ls

# Inspeccionar volumen
docker volume inspect warehouse-data

# Backup de la base de datos
docker run --rm \
  -v warehouse-data:/data \
  -v $(pwd):/backup \
  alpine tar czf /backup/warehouse-backup.tar.gz /data

# Restaurar backup
docker run --rm \
  -v warehouse-data:/data \
  -v $(pwd):/backup \
  alpine tar xzf /backup/warehouse-backup.tar.gz -C /
```

## 🔍 Monitoreo y Logs

### Ver logs en tiempo real

```bash
docker-compose logs -f warehouse-manager
```

### Ver estado del contenedor

```bash
docker-compose ps
docker stats warehouse-manager
```

### Health Check

```bash
# Verificar salud del contenedor
docker inspect --format='{{.State.Health.Status}}' warehouse-manager

# Probar API manualmente
curl http://localhost:8080/api/health
```

## 🐛 Solución de Problemas

### Error: "SQLite JDBC no encontrado"

**Solución:**
1. Descargar SQLite JDBC desde: https://github.com/xerial/sqlite-jdbc/releases
2. Copiar `sqlite-jdbc-*.jar` a `lib/`
3. Reconstruir la imagen: `docker-compose build`

### Error: "No se puede conectar a lectores RFID"

**Solución:**
- Verificar que uses `network_mode: "host"` (solo Linux)
- O configurar red bridge correctamente
- Verificar que los lectores estén en la misma red

### Error: "JavaFX no encontrado"

**Solución:**
- El Dockerfile descarga JavaFX automáticamente
- Si falla, verificar conexión a internet durante el build
- O descargar manualmente y copiar a `/opt/javafx` en el Dockerfile

### Error: "Puerto 8080 en uso"

**Solución:**
```bash
# Cambiar puerto en docker-compose.yml
ports:
  - "8081:8080"  # Mapear puerto externo 8081 a interno 8080
```

### Error: "Permisos denegados"

**Solución:**
```bash
# Linux: Dar permisos al script
chmod +x docker-entrypoint.sh

# Windows: Usar Git Bash o WSL
```

## 🔄 Actualización

```bash
# Reconstruir imagen
docker-compose build --no-cache

# Reiniciar contenedor
docker-compose up -d --force-recreate
```

## 📝 Variables de Entorno

Puedes configurar variables en `docker-compose.yml`:

```yaml
environment:
  - JAVA_OPTS=-Xmx1024m -Xms512m  # Más memoria
  - WAREHOUSE_DB=/data/warehouse.db
  - TZ=America/Mexico_City
```

## 🔒 Seguridad

Para producción, considera:

1. **Usar usuario no-root**:
```dockerfile
RUN useradd -m warehouse
USER warehouse
```

2. **Limitar recursos**:
```yaml
deploy:
  resources:
    limits:
      cpus: '1'
      memory: 1G
```

3. **HTTPS/TLS** para la API
4. **Autenticación** en los endpoints
5. **Firewall** para limitar acceso

## 📦 Backup y Restore

### Backup automático

Crear script `backup.sh`:

```bash
#!/bin/bash
DATE=$(date +%Y%m%d_%H%M%S)
docker run --rm \
  -v warehouse-data:/data \
  -v $(pwd)/backups:/backup \
  alpine tar czf /backup/warehouse-$DATE.tar.gz /data
```

### Restore

```bash
docker run --rm \
  -v warehouse-data:/data \
  -v $(pwd)/backups:/backup \
  alpine tar xzf /backup/warehouse-YYYYMMDD_HHMMSS.tar.gz -C /
```

## 🎯 Ejemplo Completo

```bash
# 1. Preparar archivos
cd Octane_SDK_Java_3_0_0
cp sqlite-jdbc-*.jar lib/

# 2. Compilar
javac -cp "lib/*" -d out com/warehouse/rfid/*.java
cp -r out/com .

# 3. Construir imagen
docker-compose build

# 4. Ejecutar
docker-compose up -d

# 5. Verificar
curl http://localhost:8080/api/health

# 6. Ver logs
docker-compose logs -f
```

## 📞 Notas Importantes

1. **JavaFX en Docker**: JavaFX requiere acceso a display, pero como la aplicación también tiene API REST, puede funcionar en modo headless
2. **Red Host**: Solo funciona en Linux. En Windows/Mac usa bridge mode
3. **Volúmenes**: Los datos persisten entre reinicios del contenedor
4. **Reconexión Automática**: La funcionalidad de reconexión automática funciona dentro del contenedor

---

**Última actualización**: 2024  
**Docker versión requerida**: 20.10+

