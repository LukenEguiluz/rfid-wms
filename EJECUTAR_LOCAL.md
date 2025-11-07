# Ejecutar Sistema Localmente (Sin Docker)

Esta guía te ayudará a ejecutar el Warehouse Manager en tu máquina local para pruebas y desarrollo.

## Requisitos Previos

1. **Java 17** o superior instalado
2. **PostgreSQL** instalado y corriendo (o usar Docker solo para PostgreSQL)
3. **Node.js 18+** y **npm** para Angular
4. **JavaFX SDK** (se puede descargar automáticamente o usar el del Docker)

## Opción 1: PostgreSQL Local

### 1. Instalar PostgreSQL

Si no tienes PostgreSQL instalado:
- Windows: Descargar desde https://www.postgresql.org/download/windows/
- O usar Docker solo para PostgreSQL: `docker run -d -p 5432:5432 -e POSTGRES_PASSWORD=warehouse_pass -e POSTGRES_USER=warehouse_user -e POSTGRES_DB=warehouse postgres:15-alpine`

### 2. Crear la base de datos

```sql
CREATE DATABASE warehouse;
CREATE USER warehouse_user WITH PASSWORD 'warehouse_pass';
GRANT ALL PRIVILEGES ON DATABASE warehouse TO warehouse_user;
```

## Opción 2: Usar Docker Solo para PostgreSQL

Si prefieres usar Docker solo para la base de datos:

```bash
docker run -d --name postgres-warehouse \
  -p 5432:5432 \
  -e POSTGRES_PASSWORD=warehouse_pass \
  -e POSTGRES_USER=warehouse_user \
  -e POSTGRES_DB=warehouse \
  postgres:15-alpine
```

## Paso 1: Configurar Variables de Entorno

Crea un archivo `.env` o configura estas variables en tu sistema:

**Windows (PowerShell):**
```powershell
$env:DB_HOST="localhost"
$env:DB_PORT="5432"
$env:DB_NAME="warehouse"
$env:DB_USER="warehouse_user"
$env:DB_PASSWORD="warehouse_pass"
```

**Windows (CMD):**
```cmd
set DB_HOST=localhost
set DB_PORT=5432
set DB_NAME=warehouse
set DB_USER=warehouse_user
set DB_PASSWORD=warehouse_pass
```

**Linux/Mac:**
```bash
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=warehouse
export DB_USER=warehouse_user
export DB_PASSWORD=warehouse_pass
```

## Paso 2: Preparar Dependencias Java

### Descargar JavaFX SDK (si no lo tienes)

1. Descargar JavaFX SDK desde: https://openjfx.io/
2. Extraer en una carpeta, por ejemplo: `C:\javafx-sdk-25.0.1` o `~/javafx-sdk-25.0.1`

### Verificar que tienes las librerías necesarias

En la carpeta `lib/` debes tener:
- `OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar`
- `postgresql-*.jar` (JDBC driver de PostgreSQL)

Si no tienes el driver de PostgreSQL:
- Descargar desde: https://jdbc.postgresql.org/download/
- Copiar a `lib/postgresql-*.jar`

## Paso 3: Compilar el Backend Java

### Windows (PowerShell o CMD):

```powershell
# Compilar
javac -cp "lib/*" -d out com/warehouse/rfid/*.java

# Si hay errores, verificar que las clases estén en el package correcto
```

O usar el script existente:
```powershell
.\compile_warehouse.bat
```

## Paso 4: Ejecutar el Backend

### Windows (PowerShell):

```powershell
# Configurar JavaFX (ajustar ruta según tu instalación)
$JAVAFX_LIB = "C:\javafx-sdk-25.0.1\lib"  # Ajustar según tu instalación

# Ejecutar
java --module-path $JAVAFX_LIB --add-modules javafx.controls,javafx.fxml `
     -cp "out;lib\OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar;lib\postgresql-*.jar" `
     -Dfile.encoding=UTF-8 `
     com.warehouse.rfid.WarehouseServerMain
```

### Crear script de ejecución (Windows):

Crea `run_backend.bat`:

```batch
@echo off
setlocal

REM Ajustar estas variables según tu instalación
set JAVAFX_LIB=C:\javafx-sdk-25.0.1\lib
set POSTGRES_JAR=lib\postgresql-*.jar
set OCTANE_JAR=lib\OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar

REM Variables de entorno de base de datos
set DB_HOST=localhost
set DB_PORT=5432
set DB_NAME=warehouse
set DB_USER=warehouse_user
set DB_PASSWORD=warehouse_pass

echo ========================================
echo Iniciando Warehouse Manager (Backend)
echo ========================================
echo JavaFX: %JAVAFX_LIB%
echo PostgreSQL: %POSTGRES_JAR%
echo Octane: %OCTANE_JAR%
echo ========================================

java --module-path %JAVAFX_LIB% --add-modules javafx.controls,javafx.fxml ^
     -cp "out;%OCTANE_JAR%;%POSTGRES_JAR%" ^
     -Dfile.encoding=UTF-8 ^
     com.warehouse.rfid.WarehouseServerMain

pause
```

### Linux/Mac:

Crea `run_backend.sh`:

```bash
#!/bin/bash

# Ajustar estas variables según tu instalación
JAVAFX_LIB=~/javafx-sdk-25.0.1/lib
POSTGRES_JAR=$(find lib -name "postgresql*.jar" | head -1)
OCTANE_JAR=lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar

# Variables de entorno de base de datos
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=warehouse
export DB_USER=warehouse_user
export DB_PASSWORD=warehouse_pass

echo "========================================"
echo "Iniciando Warehouse Manager (Backend)"
echo "========================================"
echo "JavaFX: $JAVAFX_LIB"
echo "PostgreSQL: $POSTGRES_JAR"
echo "Octane: $OCTANE_JAR"
echo "========================================"

java --module-path $JAVAFX_LIB --add-modules javafx.controls,javafx.fxml \
     -cp "out:$OCTANE_JAR:$POSTGRES_JAR" \
     -Dfile.encoding=UTF-8 \
     com.warehouse.rfid.WarehouseServerMain
```

## Paso 5: Ejecutar el Frontend Angular

### Instalar dependencias (solo la primera vez):

```bash
cd angular-app
npm install
```

### Ejecutar en modo desarrollo:

```bash
cd angular-app
npm start
# O
ng serve
```

Esto iniciará el servidor de desarrollo en `http://localhost:4200`

**Nota:** El frontend está configurado para conectarse a `http://localhost:8080` (el backend).

## Paso 6: Verificar que Todo Funciona

1. **Backend**: Deberías ver en la consola:
   ```
   Servidor API iniciado en http://0.0.0.0:8080
   Conectado a PostgreSQL: jdbc:postgresql://localhost:5432/warehouse
   Tablas creadas/verificadas correctamente
   ```

2. **Frontend**: Abre tu navegador en `http://localhost:4200`

3. **Probar API**: 
   ```bash
   curl http://localhost:8080/api/health
   ```

## Solución de Problemas

### Error: "JavaFX module not found"
- Verifica que JavaFX SDK esté descargado
- Ajusta la ruta `JAVAFX_LIB` en el script
- Asegúrate de usar `--module-path` y `--add-modules`

### Error: "PostgreSQL connection failed"
- Verifica que PostgreSQL esté corriendo
- Revisa las credenciales en las variables de entorno
- Prueba conectarte con: `psql -h localhost -U warehouse_user -d warehouse`

### Error: "No se encuentra el driver PostgreSQL"
- Descarga el JDBC driver desde https://jdbc.postgresql.org/download/
- Colócalo en `lib/postgresql-*.jar`

### Error: "Port 8080 already in use"
- Cambia el puerto en `WarehouseServer.java` o detén el proceso que usa el puerto 8080

### Frontend no se conecta al backend
- Verifica que el backend esté corriendo en `http://localhost:8080`
- Revisa `angular-app/src/app/services/api.service.ts` y ajusta `API_URL` si es necesario

## Scripts Útiles

### Detener todos los servicios:
- **Backend**: `Ctrl+C` en la terminal donde corre
- **Frontend**: `Ctrl+C` en la terminal donde corre
- **PostgreSQL (Docker)**: `docker stop postgres-warehouse`

### Ver logs del backend:
Los logs se muestran directamente en la consola donde ejecutas el backend.

### Ver logs de PostgreSQL:
```bash
docker logs postgres-warehouse
```

## Próximos Pasos

Una vez que todo funcione localmente:
1. Prueba conectar un lector RFID
2. Configura el tipo de lector y activa las lecturas
3. Verifica que las lecturas se procesen correctamente
4. Haz pruebas y pide cambios según necesites

