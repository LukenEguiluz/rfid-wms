# Cómo Descargar JavaFX 17 para Java 11

## Opción 1: Descarga Directa (Recomendado)

### Paso 1: Ir al sitio de OpenJFX
1. Abre tu navegador
2. Ve a: **https://openjfx.io/**
3. En la sección "Releases", busca **"OpenJFX 17"**

### Paso 2: Descargar el SDK
1. Busca la versión **17.0.x** (la más reciente de la serie 17)
2. Descarga **"Windows x64 SDK"** (archivo .zip)
3. Ejemplo de nombre: `openjfx-17.0.x_windows-x64_bin-sdk.zip`

### Paso 3: Extraer
1. Extrae el archivo ZIP
2. Dentro encontrarás una carpeta como `javafx-sdk-17.0.x`
3. **Renombra** o **mueve** el contenido a: `C:\javafx-sdk-17`
4. La estructura debe ser: `C:\javafx-sdk-17\lib\javafx.controls.jar`

### Paso 4: Verificar
```powershell
Test-Path "C:\javafx-sdk-17\lib\javafx.controls.jar"
```
Debería retornar `True`

## Opción 2: Usar Docker (Más Rápido - Sin Descargar JavaFX)

Si prefieres no descargar JavaFX, puedes usar Docker que ya tiene todo configurado:

```powershell
# Iniciar solo PostgreSQL
docker run -d --name postgres-warehouse -p 5432:5432 -e POSTGRES_PASSWORD=warehouse_pass -e POSTGRES_USER=warehouse_user -e POSTGRES_DB=warehouse postgres:15-alpine

# Iniciar el backend completo (con Java 17 y JavaFX)
docker-compose build warehouse-manager
docker-compose up warehouse-manager
```

## Opción 3: Actualizar Java a versión 17

Si prefieres actualizar Java en lugar de descargar JavaFX:

1. **Descargar Java 17 LTS**:
   - https://adoptium.net/temurin/releases/?version=17
   - O https://www.oracle.com/java/technologies/downloads/#java17

2. **Instalar Java 17**

3. **Verificar**:
   ```powershell
   java -version
   ```
   Debe mostrar: `openjdk version "17.x.x"`

4. **Usar los scripts originales** con JavaFX 25.0.1:
   ```powershell
   .\compile_warehouse.bat
   .\run_backend.bat
   ```

## Enlaces Directos (Última versión de JavaFX 17)

- **GitHub Releases**: https://github.com/openjfx/javafx-sdk/releases/tag/17.0.12
- **OpenJFX.io**: https://openjfx.io/

## Verificación Final

Después de descargar JavaFX 17:

```powershell
# Verificar que existe
Test-Path "C:\javafx-sdk-17\lib"

# Compilar
.\compile_warehouse_java11.bat

# Ejecutar
.\run_backend_java11.bat
```

## Recomendación

**Para desarrollo rápido**: Usa Docker (Opción 2)
**Para desarrollo local**: Descarga JavaFX 17 (Opción 1)

