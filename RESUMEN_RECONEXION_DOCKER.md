# ✅ Funcionalidades Agregadas - Reconexión Automática y Docker

## 🔄 Sistema de Reconexión Automática

### Características Implementadas

1. **Detección de Desconexión**
   - Listener automático que detecta cuando se pierde la conexión
   - Notificación inmediata en la interfaz

2. **Reconexión Inteligente**
   - Intenta reconectar automáticamente cada 5 segundos
   - Desconecta conexiones existentes antes de reconectar
   - Configura automáticamente el lector al reconectar

3. **Reinicio Automático del Lector**
   - Después de 3 intentos fallidos, reinicia el lector vía RShell
   - Espera 30 segundos después del reinicio
   - Continúa intentando hasta lograr la conexión

4. **Gestión de Estado**
   - Muestra el estado actual en la interfaz
   - Indica cuando está reconectando
   - Indica cuando está reiniciando el lector
   - Actualiza automáticamente cuando se reconecta

### Cómo Funciona

```
1. Conexión inicial
   ↓
2. Si se pierde conexión → Listener detecta
   ↓
3. Intento 1 de reconexión (espera 5s)
   ↓
4. Si falla → Intento 2 (espera 5s)
   ↓
5. Si falla → Intento 3 (espera 5s)
   ↓
6. Si falla → REINICIO del lector vía RShell
   ↓
7. Espera 30s después del reinicio
   ↓
8. Vuelve a intentar conexión
   ↓
9. Si conecta → ✅ Continúa operación normal
   Si falla → Vuelve al paso 3 (ciclo infinito hasta lograrlo)
```

### Configuración

En `LectorReconexion.java`:

```java
private static final int MAX_INTENTOS_SIN_REBOOT = 3;  // Intentos antes de reboot
private static final int DELAY_ENTRE_INTENTOS = 5000;   // 5 segundos
private static final int DELAY_DESPUES_REBOOT = 30000; // 30 segundos

// Credenciales RShell
private String rshellUser = "root";
private String rshellPassword = "impinj";
```

## 🐳 Dockerización

### Archivos Creados

1. **Dockerfile**
   - Imagen basada en OpenJDK 17
   - JavaFX incluido automáticamente
   - SQLite JDBC requerido en build
   - Puerto 8080 expuesto
   - Volumen para base de datos persistente

2. **docker-compose.yml**
   - Configuración completa del servicio
   - Network host para acceso a lectores RFID
   - Volumen persistente
   - Health check
   - Restart automático

3. **docker-entrypoint.sh**
   - Script de inicio inteligente
   - Verifica dependencias
   - Configura rutas automáticamente
   - Manejo de errores

4. **.dockerignore**
   - Optimiza el build
   - Excluye archivos innecesarios

### Uso Rápido

```bash
# 1. Preparar (compilar y copiar dependencias)
./build-docker.sh

# 2. Construir imagen
docker-compose build

# 3. Ejecutar
docker-compose up -d

# 4. Ver logs
docker-compose logs -f

# 5. Detener
docker-compose down
```

### Configuración de Red

**Linux (Recomendado):**
```yaml
network_mode: "host"  # Acceso directo a lectores RFID
```

**Windows/Mac:**
```yaml
network_mode: "bridge"
ports:
  - "8080:8080"
```

## 📊 Flujo Completo

### Inicio del Sistema

1. Usuario inicia la aplicación
2. Usuario conecta lectores por IP
3. Sistema crea gestores de reconexión automática
4. Cada lector se conecta con reconexión automática habilitada

### Durante la Operación

1. Sistema detecta tags en tiempo real
2. Si se pierde conexión → Reconexión automática
3. Si falla 3 veces → Reinicio del lector
4. Continúa hasta lograr conexión
5. Una vez conectado → Continúa operación normal

### En Docker

1. Contenedor se inicia
2. Aplicación se ejecuta en modo servidor
3. API REST disponible en puerto 8080
4. Base de datos persiste en volumen Docker
5. Reconexión automática funciona igual que en modo local

## 🔧 Personalización

### Cambiar Intentos Antes de Reboot

En `LectorReconexion.java`:
```java
private static final int MAX_INTENTOS_SIN_REBOOT = 5; // Cambiar aquí
```

### Cambiar Delay de Reconexión

```java
private static final int DELAY_ENTRE_INTENTOS = 10000; // 10 segundos
```

### Cambiar Credenciales RShell

```java
private String rshellUser = "tu_usuario";
private String rshellPassword = "tu_contraseña";
```

## 📝 Notas Importantes

1. **RShell**: Requiere que RShell esté habilitado en los lectores
2. **Credenciales**: Por defecto usa `root/impinj` (estándar Impinj)
3. **Red**: En Docker, usar `host` mode para acceso directo a lectores
4. **Persistencia**: La base de datos se guarda en volumen Docker
5. **Logs**: Ver logs con `docker-compose logs -f`

## 🎯 Ventajas del Sistema

✅ **Alta Disponibilidad**: Reconexión automática sin intervención
✅ **Auto-recuperación**: Reinicia lectores cuando es necesario
✅ **Monitoreo**: Estado visible en tiempo real en la interfaz
✅ **Dockerizado**: Fácil despliegue y mantenimiento
✅ **Persistente**: Datos se guardan automáticamente
✅ **Escalable**: Múltiples lectores simultáneos

---

**Sistema completo**: Reconexión automática + Docker  
**Estado**: ✅ Implementado y listo para usar

