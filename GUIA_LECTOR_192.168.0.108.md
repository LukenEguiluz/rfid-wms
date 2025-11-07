# Guía de Uso del Lector RFID - IP: 192.168.0.108

## 🎯 Funcionalidades Disponibles

Con el lector en **192.168.0.108** puedes realizar las siguientes operaciones:

### 1. ✅ **Prueba de Conexión**
Verificar que el lector está accesible y funcionando correctamente.

**Archivo**: `TestConexionLector.java`

**Qué hace**:
- Conecta al lector
- Muestra información del modelo y firmware
- Consulta el estado actual
- Muestra la configuración de antenas
- Realiza una lectura de prueba de 5 segundos

**Cómo ejecutar**:
```bash
java -cp "lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar;." TestConexionLector
```

---

### 2. 📊 **Inventario Básico**
Detectar y registrar todos los tags presentes en el área de lectura.

**Archivo**: `InventarioBasico.java`

**Qué hace**:
- Detecta todos los tags en el área
- Registra información detallada de cada tag:
  - EPC (código único)
  - Antena donde se detectó
  - Número de lecturas
  - Timestamp de primera y última lectura
  - Potencia de señal (RSSI)
- Genera un resumen al finalizar

**Cómo ejecutar**:
```bash
java -cp "lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar;." InventarioBasico
```

**Uso**:
1. Ejecuta el programa
2. Pasa tags cerca del lector
3. Presiona Enter para detener y ver el resumen

---

### 3. 🔄 **Lectura Continua en Tiempo Real**
Monitoreo continuo de tags detectados.

**Archivo**: `LecturaContinua.java`

**Qué hace**:
- Muestra cada tag detectado en tiempo real
- Muestra información detallada:
  - EPC
  - Antena
  - Contador de lecturas
  - RSSI (potencia de señal)
  - Canal de frecuencia
  - Timestamp

**Cómo ejecutar**:
```bash
java -cp "lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar;." LecturaContinua
```

**Uso**:
- Ejecuta el programa
- Verás los tags aparecer en tiempo real
- Presiona Enter para detener

---

## 🚀 Próximos Pasos - Funcionalidades Adicionales

### 4. **Filtrado de Tags**
Detectar solo tags específicos (por EPC, categoría, etc.)

**Ejemplo**: Modificar `ReadTagsFiltered.java` con la IP 192.168.0.108

### 5. **Escritura de Tags**
Programar EPC y datos en tags nuevos

**Ejemplo**: Modificar `WriteEpc.java` con la IP 192.168.0.108

### 6. **Lectura de Memoria de Usuario**
Leer datos adicionales almacenados en los tags

**Ejemplo**: Modificar `ReadUserMemory.java` con la IP 192.168.0.108

### 7. **Configuración de Antenas**
Ajustar potencia y sensibilidad por antena

**Ejemplo**: Modificar `ConfigureManyAntennas.java` con la IP 192.168.0.108

---

## 📋 Configuración del Proyecto

### Estructura de Carpetas
```
Octane_SDK_Java_3_0_0/
├── lib/
│   └── OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar
├── TestConexionLector.java
├── InventarioBasico.java
├── LecturaContinua.java
└── ...
```

### Compilación y Ejecución

**Windows (PowerShell)**:
```powershell
# Compilar
javac -cp "lib\OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar" TestConexionLector.java

# Ejecutar
java -cp "lib\OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar;." TestConexionLector
```

**Linux/Mac**:
```bash
# Compilar
javac -cp "lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar" TestConexionLector.java

# Ejecutar
java -cp "lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar:." TestConexionLector
```

---

## 🔧 Verificación de Conectividad

Antes de ejecutar los scripts, verifica la conectividad:

**Windows (PowerShell)**:
```powershell
Test-Connection -ComputerName 192.168.0.108 -Count 4
```

**Linux/Mac**:
```bash
ping -c 4 192.168.0.108
```

Si el ping funciona, el lector está accesible en la red.

---

## 📝 Modificar IP en Ejemplos Existentes

Para usar otros ejemplos del SDK con tu lector:

1. **Método 1**: Pasar IP como argumento
```java
String hostname = args.length > 0 ? args[0] : "192.168.0.108";
```

2. **Método 2**: Usar variable de sistema
```java
String hostname = System.getProperty("hostname", "192.168.0.108");
```

3. **Método 3**: Modificar directamente
```java
String hostname = "192.168.0.108";
```

---

## 🎯 Casos de Uso Prácticos

### Caso 1: Verificar Lector Funcionando
```bash
java -cp "lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar;." TestConexionLector
```

### Caso 2: Inventario Rápido
```bash
java -cp "lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar;." InventarioBasico
```

### Caso 3: Monitoreo Continuo
```bash
java -cp "lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar;." LecturaContinua
```

---

## ⚠️ Solución de Problemas

### Error: "Connection refused" o timeout
- Verificar que el lector esté encendido
- Verificar conectividad de red (ping)
- Verificar que no haya firewall bloqueando
- Verificar IP correcta: 192.168.0.108

### No se detectan tags
- Verificar que las antenas estén conectadas
- Verificar que los tags estén en el rango del lector
- Aumentar potencia de transmisión en configuración
- Verificar que los tags sean compatibles (Gen2 UHF)

### Error de compilación
- Verificar que Java 8+ esté instalado
- Verificar que el JAR esté en la ruta correcta
- Verificar que los archivos .java estén en el mismo paquete

---

## 📚 Recursos Adicionales

- **Resumen Completo**: `RESUMEN_SDK_ALMACEN.md`
- **Guía de Inicio Rápido**: `GUIA_INICIO_RAPIDO.md`
- **Ejemplos del SDK**: `samples/com/example/sdksamples/`
- **Documentación JavaDoc**: `documentation/javadoc/index.html`

---

**IP del Lector**: 192.168.0.108  
**Versión SDK**: 3.0.0.0  
**Última actualización**: 2024


