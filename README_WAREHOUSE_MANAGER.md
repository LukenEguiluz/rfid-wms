# Warehouse Manager - Sistema RFID Central

Sistema moderno de gestión de almacén con múltiples lectores RFID, interfaz gráfica y API REST para webapp.

## 🚀 Características

- ✅ Interfaz gráfica moderna con JavaFX
- ✅ Gestión de múltiples lectores RFID por IP
- ✅ Inventario en tiempo real
- ✅ Sistema de entradas y salidas
- ✅ Escaneo de maletas/equipaje
- ✅ Servidor HTTP embebido con API REST
- ✅ Base de datos SQLite para persistencia
- ✅ Actualizaciones en tiempo real

## 📋 Requisitos

- Java 11 o superior
- JavaFX SDK
- SQLite JDBC Driver
- Octane SDK Java 3.0.0.0

## 🔧 Instalación

### 1. Descargar dependencias

#### JavaFX SDK
- Descargar desde: https://openjfx.io/
- Extraer y guardar la ruta

#### SQLite JDBC
- Descargar desde: https://github.com/xerial/sqlite-jdbc/releases
- Copiar `sqlite-jdbc-x.x.x.jar` a la carpeta `lib/`

### 2. Estructura de proyecto

```
Octane_SDK_Java_3_0_0/
├── lib/
│   ├── OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar
│   └── sqlite-jdbc-3.xx.x.jar
├── javafx-sdk/ (extraído de OpenJFX)
├── com/
│   └── warehouse/
│       └── rfid/
│           ├── WarehouseManager.java
│           ├── TagInfo.java
│           ├── Movimiento.java
│           ├── Maleta.java
│           ├── WarehouseDatabase.java
│           └── WarehouseServer.java
```

## 🏃 Compilación y Ejecución

### Windows (PowerShell)

```powershell
# Variables de entorno
$JAVAFX_LIB = "C:\ruta\a\javafx-sdk\lib"
$SQLITE_JAR = "lib\sqlite-jdbc-3.xx.x.jar"
$OCTANE_JAR = "lib\OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar"

# Compilar
javac --module-path $JAVAFX_LIB --add-modules javafx.controls,javafx.fxml `
     -cp "$OCTANE_JAR;$SQLITE_JAR" `
     -d out `
     com/warehouse/rfid/*.java

# Ejecutar
java --module-path $JAVAFX_LIB --add-modules javafx.controls,javafx.fxml `
     -cp "out;$OCTANE_JAR;$SQLITE_JAR" `
     com.warehouse.rfid.WarehouseManager
```

### Linux/Mac

```bash
# Variables de entorno
export JAVAFX_LIB=/ruta/a/javafx-sdk/lib
export SQLITE_JAR=lib/sqlite-jdbc-3.xx.x.jar
export OCTANE_JAR=lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar

# Compilar
javac --module-path $JAVAFX_LIB --add-modules javafx.controls,javafx.fxml \
     -cp "$OCTANE_JAR:$SQLITE_JAR" \
     -d out \
     com/warehouse/rfid/*.java

# Ejecutar
java --module-path $JAVAFX_LIB --add-modules javafx.controls,javafx.fxml \
     -cp "out:$OCTANE_JAR:$SQLITE_JAR" \
     com.warehouse.rfid.WarehouseManager
```

## 📡 Uso del Sistema

### 1. Conectar Lectores RFID

1. Abrir la aplicación
2. Ir a la pestaña "📡 Lectores RFID"
3. Ingresar la IP del lector (ej: 192.168.0.108)
4. Ingresar un nombre descriptivo (opcional)
5. Click en "🔌 Conectar"

El sistema automáticamente:
- Desconecta conexiones existentes
- Conecta al lector
- Inicia la lectura de tags

### 2. Ver Inventario en Tiempo Real

- Ir a la pestaña "📦 Inventario"
- Ver todos los tags detectados en tiempo real
- Información mostrada:
  - EPC del tag
  - Lector que lo detectó
  - Antena
  - Número de lecturas
  - Primera y última vez detectado
  - RSSI (potencia de señal)

### 3. Entradas y Salidas

- Ir a la pestaña "🚚 Entradas/Salidas"
- Ver movimientos en tiempo real
- Filtros disponibles:
  - Todos
  - Solo Entradas
  - Solo Salidas

**Lógica de Entrada/Salida:**
- Antenas pares = ENTRADA
- Antenas impares = SALIDA

*(Puedes personalizar esta lógica según tu configuración)*

### 4. Escaneo de Maletas

- Ir a la pestaña "🧳 Maletas"
- Click en "▶ Iniciar Escaneo"
- Pasar tags cerca del lector
- Los tags detectados se registrarán como maletas

## 🌐 API REST

El sistema expone una API REST en `http://localhost:8080`

### Endpoints Disponibles

#### GET /api/inventario
Obtiene todos los tags en inventario

**Respuesta:**
```json
[
  {
    "epc": "E2001234567890",
    "lector": "Lector Principal",
    "antena": 1,
    "lecturas": 15,
    "primeraVez": "2024-01-15 10:30:00",
    "ultimaVez": "2024-01-15 11:45:00",
    "rssi": -45.5
  }
]
```

#### GET /api/movimientos
Obtiene todos los movimientos (entradas/salidas)

**Respuesta:**
```json
[
  {
    "tipo": "ENTRADA",
    "epc": "E2001234567890",
    "lector": "Lector Principal",
    "antena": 2,
    "fecha": "2024-01-15 11:45:00"
  }
]
```

#### GET /api/maletas
Obtiene todas las maletas escaneadas

**Respuesta:**
```json
[
  {
    "epc": "E2001234567890",
    "estado": "Escaneada",
    "lector": "Lector Principal",
    "fecha": "2024-01-15 11:45:00",
    "observaciones": ""
  }
]
```

#### GET /api/estadisticas
Obtiene estadísticas generales

**Respuesta:**
```json
{
  "totalTags": 150,
  "totalEntradas": 75,
  "totalSalidas": 50,
  "inventario": 25,
  "movimientos": 125
}
```

#### GET /api/health
Verifica estado del servidor

**Respuesta:**
```json
{
  "status": "ok",
  "service": "Warehouse Manager API"
}
```

## 🌍 WebApp

Para crear una webapp que consuma esta API, puedes usar:

### Ejemplo con JavaScript/Fetch

```javascript
// Obtener inventario
fetch('http://localhost:8080/api/inventario')
  .then(response => response.json())
  .then(data => {
    console.log('Inventario:', data);
    // Actualizar UI
  });

// Obtener estadísticas
fetch('http://localhost:8080/api/estadisticas')
  .then(response => response.json())
  .then(stats => {
    console.log('Estadísticas:', stats);
  });
```

### Ejemplo con React

```jsx
import React, { useState, useEffect } from 'react';

function WarehouseDashboard() {
  const [inventario, setInventario] = useState([]);
  const [stats, setStats] = useState({});

  useEffect(() => {
    // Cargar inventario
    fetch('http://localhost:8080/api/inventario')
      .then(res => res.json())
      .then(data => setInventario(data));

    // Cargar estadísticas
    fetch('http://localhost:8080/api/estadisticas')
      .then(res => res.json())
      .then(data => setStats(data));

    // Actualizar cada 5 segundos
    const interval = setInterval(() => {
      fetch('http://localhost:8080/api/inventario')
        .then(res => res.json())
        .then(data => setInventario(data));
    }, 5000);

    return () => clearInterval(interval);
  }, []);

  return (
    <div>
      <h1>Warehouse Dashboard</h1>
      <div>
        <p>Total Tags: {stats.totalTags}</p>
        <p>Entradas: {stats.totalEntradas}</p>
        <p>Salidas: {stats.totalSalidas}</p>
      </div>
      <table>
        <thead>
          <tr>
            <th>EPC</th>
            <th>Lector</th>
            <th>Antena</th>
            <th>Lecturas</th>
          </tr>
        </thead>
        <tbody>
          {inventario.map(tag => (
            <tr key={tag.epc}>
              <td>{tag.epc}</td>
              <td>{tag.lector}</td>
              <td>{tag.antena}</td>
              <td>{tag.lecturas}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
```

## 💾 Base de Datos

La base de datos SQLite se crea automáticamente como `warehouse.db` en el directorio actual.

### Tablas

- **tags**: Almacena información de tags detectados
- **movimientos**: Registra entradas y salidas
- **maletas**: Almacena información de maletas escaneadas

## 🔒 Seguridad

- El servidor API está configurado para aceptar conexiones desde cualquier origen (CORS habilitado)
- Para producción, considera:
  - Autenticación en la API
  - HTTPS
  - Restricción de IPs
  - Rate limiting

## 🐛 Solución de Problemas

### Error: "JavaFX runtime components are missing"
- Instalar JavaFX SDK
- Configurar correctamente `--module-path` y `--add-modules`

### Error: "No se puede conectar al lector"
- Verificar que el lector esté encendido
- Verificar conectividad de red (ping)
- Verificar que no haya otra conexión activa

### Error: "No se puede iniciar el servidor en puerto 8080"
- Verificar que el puerto 8080 esté libre
- Cambiar el puerto en `WarehouseServer.java`

## 📝 Notas

- El sistema guarda automáticamente todos los datos en la base de datos
- Los datos se persisten entre sesiones
- La API está disponible mientras la aplicación esté corriendo
- Múltiples lectores pueden conectarse simultáneamente

## 🎨 Personalización

### Cambiar lógica de Entrada/Salida

En `WarehouseManager.java`, método `determinarTipoMovimiento()`:

```java
private String determinarTipoMovimiento(String ipLector, short antena) {
    // Personalizar según tu configuración
    // Ejemplo: lectores específicos para entrada/salida
    if (ipLector.equals("192.168.0.108")) {
        return "ENTRADA";
    } else if (ipLector.equals("192.168.0.109")) {
        return "SALIDA";
    }
    // O por antena
    return antena % 2 == 0 ? "ENTRADA" : "SALIDA";
}
```

### Cambiar puerto del servidor

En `WarehouseServer.java`:

```java
private int port = 8080; // Cambiar aquí
```

## 📞 Soporte

Para más información sobre el SDK Octane, consulta:
- `RESUMEN_SDK_ALMACEN.md`
- `GUIA_INICIO_RAPIDO.md`
- Documentación JavaDoc en `documentation/javadoc/`

---

**Desarrollado para**: Sistema de Gestión de Almacén RFID  
**Versión**: 1.0  
**Fecha**: 2024

