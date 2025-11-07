# 🚀 Guía Rápida - Docker y Reconexión Automática

## ✅ Funcionalidades Agregadas

### 1. 🔄 Reconexión Automática con Reinicio

El sistema ahora:
- ✅ Detecta automáticamente cuando se pierde la conexión
- ✅ Intenta reconectar cada 5 segundos
- ✅ Después de 3 intentos fallidos, **reinicia el lector automáticamente**
- ✅ Continúa intentando hasta lograr la conexión
- ✅ Muestra el estado en tiempo real en la interfaz

### 2. 🐳 Dockerización Completa

El sistema está dockerizado con:
- ✅ Dockerfile optimizado
- ✅ Docker Compose para fácil gestión
- ✅ Persistencia de datos en volumen
- ✅ Health checks automáticos
- ✅ Restart automático

## 🏃 Inicio Rápido

### Paso 1: Preparar Dependencias

```bash
# Asegúrate de tener SQLite JDBC en lib/
# Descargar desde: https://github.com/xerial/sqlite-jdbc/releases
# Copiar a: lib/sqlite-jdbc-3.xx.x.jar
```

### Paso 2: Compilar Código

```bash
# Windows
javac -cp "lib\*" -d out com\warehouse\rfid\*.java
xcopy /E /I out\com com

# Linux/Mac
javac -cp "lib/*" -d out com/warehouse/rfid/*.java
cp -r out/com .
```

### Paso 3: Construir Docker

```bash
# Opción A: Usar script (Linux/Mac)
chmod +x build-docker.sh
./build-docker.sh

# Opción B: Manual
docker-compose build
```

### Paso 4: Ejecutar

```bash
docker-compose up -d
```

### Paso 5: Verificar

```bash
# Ver logs
docker-compose logs -f

# Probar API
curl http://localhost:8080/api/health
```

## 🔄 Cómo Funciona la Reconexión

```
1. Conectas un lector → Sistema crea gestor de reconexión
   ↓
2. Si se pierde conexión → Se detecta automáticamente
   ↓
3. Intento 1 (5s) → Intento 2 (5s) → Intento 3 (5s)
   ↓
4. Si fallan los 3 → REINICIO del lector vía RShell
   ↓
5. Espera 30s después del reinicio
   ↓
6. Vuelve a intentar conexión
   ↓
7. Si conecta → ✅ Continúa normal
   Si falla → Vuelve al paso 3 (ciclo hasta lograrlo)
```

## 📡 Uso Normal

1. **Iniciar contenedor**: `docker-compose up -d`
2. **Conectar lectores**: Usar la interfaz gráfica (si accedes) o API
3. **El sistema maneja todo automáticamente**:
   - Detecta tags
   - Se reconecta si hay problemas
   - Reinicia lectores cuando es necesario
   - Guarda todo en la base de datos

## 🌐 Acceso desde WebApp

Abrir `webapp_example.html` en navegador y conectará a:
- `http://localhost:8080/api` (si Docker está en la misma máquina)
- `http://IP_DEL_CONTENEDOR:8080/api` (si accedes desde otra máquina)

## 🔧 Configuración Rápida

### Cambiar puerto API

En `docker-compose.yml`:
```yaml
ports:
  - "8081:8080"  # Cambiar 8081 por el puerto que quieras
```

### Ver datos persistentes

```bash
# Ver volumen
docker volume ls

# Acceder a datos
docker run --rm -it -v warehouse-data:/data alpine sh
ls -la /data
```

## 📊 Monitoreo

```bash
# Logs en tiempo real
docker-compose logs -f warehouse-manager

# Estado del contenedor
docker-compose ps

# Estadísticas
docker stats warehouse-manager
```

## 🐛 Problemas Comunes

### No se puede conectar a lectores desde Docker

**Solución**: Usar `network_mode: "host"` en docker-compose.yml (solo Linux)

### Error: SQLite JDBC no encontrado

**Solución**: 
```bash
# Descargar y copiar
wget https://github.com/xerial/sqlite-jdbc/releases/download/3.42.0.0/sqlite-jdbc-3.42.0.0.jar
cp sqlite-jdbc-3.42.0.0.jar lib/
docker-compose build --no-cache
```

### La reconexión no funciona

**Verificar**:
1. RShell habilitado en el lector
2. Credenciales correctas (root/impinj por defecto)
3. Conectividad de red desde el contenedor al lector

## 📝 Archivos Importantes

- `Dockerfile` - Configuración de la imagen
- `docker-compose.yml` - Configuración del servicio
- `docker-entrypoint.sh` - Script de inicio
- `LectorReconexion.java` - Lógica de reconexión automática
- `README_DOCKER.md` - Documentación completa

---

**¡Listo para usar!** 🎉

El sistema ahora:
- ✅ Se reconecta automáticamente
- ✅ Reinicia lectores cuando es necesario
- ✅ Funciona en Docker
- ✅ Persiste datos automáticamente

