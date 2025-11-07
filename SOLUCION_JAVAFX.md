# Solución: Incompatibilidad JavaFX 25.0.1 con Java 11

## Problema

El error indica:
```
class file has wrong version 67.0, should be 55.0
```

**JavaFX 25.0.1** requiere **Java 23** (versión de clase 67.0)
**Tu sistema** tiene **Java 11** (versión de clase 55.0)

## Soluciones

### Opción 1: Descargar JavaFX 17 (Recomendado - Compatible con Java 11)

JavaFX 17 es compatible con Java 11. Sigue estos pasos:

1. **Descargar JavaFX 17** desde: https://openjfx.io/
   - Busca "OpenJFX 17" en la sección de releases
   - Descarga la versión para Windows x64
   - Extrae a: `C:\javafx-sdk-17`

2. **Actualizar scripts**:
   - Cambiar `JAVAFX_LIB=C:\javafx-sdk-25.0.1\lib` 
   - Por: `JAVAFX_LIB=C:\javafx-sdk-17\lib`
   - En: `compile_warehouse.bat` y `run_backend.bat`

3. **Compilar nuevamente**:
   ```powershell
   .\compile_warehouse.bat
   ```

### Opción 2: Actualizar Java a versión 17 o superior

1. **Descargar Java 17 LTS** desde:
   - https://adoptium.net/ (Temurin 17 LTS)
   - O https://www.oracle.com/java/technologies/downloads/#java17

2. **Instalar Java 17**

3. **Verificar versión**:
   ```powershell
   java -version
   ```
   Debe mostrar: `openjdk version "17.x.x"` o similar

4. **Compilar nuevamente**:
   ```powershell
   .\compile_warehouse.bat
   ```

### Opción 3: Usar Java 17 desde Docker (Ya está configurado)

Si prefieres usar Docker, el Dockerfile ya tiene Java 17 configurado:

```powershell
docker-compose build warehouse-manager
docker-compose up warehouse-manager
```

## Verificación rápida

```powershell
# Ver versión de Java
java -version

# Ver versión del compilador
javac -version
```

## Tabla de compatibilidad

| Java Version | Class File Version | JavaFX Compatible |
|--------------|-------------------|-------------------|
| Java 11      | 55.0               | JavaFX 17         |
| Java 17      | 61.0               | JavaFX 17, 21     |
| Java 21      | 65.0               | JavaFX 21         |
| Java 23      | 67.0               | JavaFX 25         |

## Recomendación

Para tu caso (Java 11), la **Opción 1** es la más rápida:
- Descargar JavaFX 17
- Actualizar las rutas en los scripts
- Compilar

¿Necesitas ayuda para actualizar los scripts después de descargar JavaFX 17?

