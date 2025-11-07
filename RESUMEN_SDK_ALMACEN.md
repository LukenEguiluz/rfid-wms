# Resumen del SDK Octane Java 3.0.0 para Sistema de Administración de Almacén

## 1. Información General del SDK

### Versión
- **SDK**: OctaneSDKJava 3.0.0.0
- **Proveedor**: Impinj
- **Tipo**: SDK Java para lectores RFID Impinj

### Estructura del SDK
```
Octane_SDK_Java_3_0_0/
├── lib/                          # Bibliotecas JAR
│   ├── OctaneSDKJava-3.0.0.0.jar
│   └── OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar
├── samples/                      # Ejemplos de código
│   └── com/example/sdksamples/  # 50+ ejemplos funcionales
├── documentation/
│   └── javadoc/                 # Documentación completa de API
└── PDFs/                        # Documentos adicionales
```

---

## 2. Funcionalidades Clave para Administración de Almacén

### 2.1 Lectura de Tags RFID (Inventario)
**Clase Principal**: `ImpinjReader`, `TagReportListener`

**Funcionalidades**:
- Lectura continua de tags RFID
- Lectura filtrada por EPC o memoria de usuario
- Lectura de múltiples antenas simultáneamente
- Reportes de tags con información detallada:
  - EPC (código único del tag)
  - Puerto de antena
  - Timestamp de primera y última lectura
  - Contador de lecturas
  - RSSI (potencia de señal)
  - Fase de RF
  - Canal de frecuencia

**Ejemplos Relevantes**:
- `ReadTags.java` - Lectura básica de tags
- `ReadTagsFiltered.java` - Lectura con filtros
- `SoftwareFiltering.java` - Filtrado por software
- `ReadTagsPeriodicTrigger.java` - Lectura periódica

### 2.2 Escritura de Tags (Codificación)
**Clase Principal**: `TagWriteOp`, `TagOpSequence`

**Funcionalidades**:
- Escribir EPC en tags
- Escribir en memoria de usuario
- Escribir bits PC (Protocol Control)
- Operaciones secuenciales de escritura

**Ejemplos Relevantes**:
- `WriteEpc.java` - Escribir EPC en tags
- `WriteUserMemory.java` - Escribir memoria de usuario
- `BulkReadWrite.java` - Operaciones masivas

### 2.3 Gestión de Múltiples Lectores
**Clase Principal**: `ImpinjReader` (múltiples instancias)

**Funcionalidades**:
- Conectar múltiples lectores simultáneamente
- Gestionar lectores independientes
- Configurar diferentes antenas por lector

**Ejemplo Relevante**:
- `MultipleReaders.java` - Gestión de múltiples lectores

### 2.4 Configuración de Antenas
**Clase Principal**: `AntennaConfig`, `AntennaConfigGroup`

**Funcionalidades**:
- Habilitar/deshabilitar antenas específicas
- Configurar potencia de transmisión (Tx Power)
- Configurar sensibilidad de recepción (Rx Sensitivity)
- Detección automática de antenas conectadas

**Ejemplo Relevante**:
- `ConfigureManyAntennas.java` - Configuración avanzada de antenas

### 2.5 Filtros de Inventario
**Clase Principal**: `TagFilter`, `FilterSettings`

**Funcionalidades**:
- Filtrar tags por EPC (bits específicos)
- Filtrar por memoria de usuario
- Combinar múltiples filtros (AND/OR)
- Filtrado por hardware (eficiente) o software

**Casos de Uso para Almacén**:
- Filtrar productos por categoría (primeros bits del EPC)
- Filtrar por ubicación (memoria de usuario)
- Filtrar por proveedor o lote

### 2.6 Operaciones en Tags
**Clases Principales**: `TagReadOp`, `TagWriteOp`, `TagLockOp`, `TagKillOp`

**Operaciones Disponibles**:
- **Lectura**: Leer memoria EPC, TID, User, Reserved
- **Escritura**: Escribir en diferentes bancos de memoria
- **Bloqueo**: Bloquear memoria para prevenir escritura
- **Kill**: Desactivar tags permanentemente
- **Permalock**: Bloquear permanentemente bloques de memoria

**Ejemplos Relevantes**:
- `ReadUserMemory.java` - Leer memoria de usuario
- `LockUserMemory.java` - Bloquear memoria
- `KillTags.java` - Desactivar tags

---

## 3. Clases Principales del SDK

### 3.1 ImpinjReader
**Descripción**: Clase principal para interactuar con un lector RFID

**Métodos Importantes**:
```java
// Conexión
void connect(String hostname)
void disconnect()

// Configuración
Settings queryDefaultSettings()
Settings querySettings()
void applySettings(Settings settings)
void applyDefaultSettings()

// Control de lectura
void start()
void stop()

// Estado
Status queryStatus()
FeatureSet queryFeatureSet()

// Operaciones en tags
void addOpSequence(TagOpSequence sequence)

// Listeners (eventos)
void setTagReportListener(TagReportListener listener)
void setTagOpCompleteListener(TagOpCompleteListener listener)
void setReaderStartListener(ReaderStartListener listener)
void setReaderStopListener(ReaderStopListener listener)
void setConnectionLostListener(ConnectionLostListener listener)
```

### 3.2 Settings
**Descripción**: Contenedor de todas las configuraciones del lector

**Componentes Principales**:
- `AntennaConfigGroup` - Configuración de antenas
- `ReportConfig` - Configuración de reportes
- `FilterSettings` - Configuración de filtros
- `AutoStartConfig` - Inicio automático
- `AutoStopConfig` - Detención automática
- `ReaderMode` - Modo de operación del lector
- `SearchMode` - Modo de búsqueda
- `Session` - Sesión de inventario

**Configuraciones Útiles para Almacén**:
```java
Settings settings = reader.queryDefaultSettings();

// Configurar reporte
ReportConfig report = settings.getReport();
report.setMode(ReportMode.Individual);  // Reporte individual
report.setIncludeAntennaPortNumber(true);
report.setIncludeFirstSeenTime(true);
report.setIncludeLastSeenTime(true);
report.setIncludeSeenCount(true);
report.setIncludePcBits(true);

// Configurar modo de lector
settings.setReaderMode(ReaderMode.AutoSetDenseReader);

// Configurar antenas
AntennaConfigGroup antennas = settings.getAntennas();
antennas.disableAll();
antennas.enableById(new short[]{1, 2, 3, 4});  // Habilitar antenas 1-4
```

### 3.3 Tag
**Descripción**: Contenedor de información sobre un tag detectado

**Propiedades Importantes**:
```java
TagData getEpc()                    // EPC del tag
short getAntennaPortNumber()        // Puerto de antena
ImpinjTimestamp getFirstSeenTime()  // Primera vez detectado
ImpinjTimestamp getLastSeenTime()   // Última vez detectado
int getTagSeenCount()               // Contador de lecturas
double getPeakRssiInDbm()           // Potencia de señal
double getChannelInMhz()            // Canal de frecuencia
double getPhaseAngleInRadians()     // Ángulo de fase
TagData getTid()                    // TID (Tag ID)
TagModelDetails getModelDetails()   // Detalles del modelo
```

### 3.4 TagReportListener
**Interfaz**: Implementar para recibir reportes de tags

**Método Principal**:
```java
void onTagReported(ImpinjReader reader, TagReport report)
```

**Uso Típico**:
```java
public class AlmacenTagListener implements TagReportListener {
    @Override
    public void onTagReported(ImpinjReader reader, TagReport report) {
        List<Tag> tags = report.getTags();
        for (Tag tag : tags) {
            String epc = tag.getEpc().toHexString();
            short antenna = tag.getAntennaPortNumber();
            int count = tag.getTagSeenCount();
            
            // Procesar tag para inventario
            procesarTagInventario(epc, antenna, count);
        }
    }
}
```

### 3.5 TagOpSequence
**Descripción**: Secuencia de operaciones a realizar en tags

**Operaciones Disponibles**:
- `TagReadOp` - Leer memoria
- `TagWriteOp` - Escribir memoria
- `TagLockOp` - Bloquear memoria
- `TagKillOp` - Desactivar tag
- `TagBlockPermalockOp` - Bloqueo permanente
- `TagMarginReadOp` - Lectura de margen

**Ejemplo de Secuencia**:
```java
TagOpSequence sequence = new TagOpSequence();
sequence.setTargetTag(new TargetTag());
sequence.getTargetTag().setData(epcDelTag);
sequence.getTargetTag().setMemoryBank(MemoryBank.Epc);

TagWriteOp writeOp = new TagWriteOp();
writeOp.setMemoryBank(MemoryBank.User);
writeOp.setWordPointer(0);
writeOp.setData(TagData.fromHexString("12345678"));

sequence.getOps().add(writeOp);
reader.addOpSequence(sequence);
```

---

## 4. Flujo de Trabajo para Sistema de Almacén

### 4.1 Inicialización y Conexión
```java
// 1. Crear instancia del lector
ImpinjReader reader = new ImpinjReader();
reader.setName("Lector_Almacen_Principal");

// 2. Conectar al lector
reader.connect("192.168.1.100");  // IP o hostname

// 3. Configurar listeners
reader.setTagReportListener(new AlmacenTagListener());
reader.setConnectionLostListener(new ConnectionLostListener() {
    @Override
    public void onConnectionLost(ImpinjReader reader) {
        System.out.println("Conexión perdida con " + reader.getAddress());
        // Implementar reconexión automática
    }
});
```

### 4.2 Configuración para Inventario
```java
// 1. Obtener configuración por defecto
Settings settings = reader.queryDefaultSettings();

// 2. Configurar reportes
ReportConfig report = settings.getReport();
report.setMode(ReportMode.Individual);
report.setIncludeAntennaPortNumber(true);
report.setIncludeFirstSeenTime(true);
report.setIncludeLastSeenTime(true);
report.setIncludeSeenCount(true);
report.setIncludePeakRssi(true);

// 3. Configurar antenas
AntennaConfigGroup antennas = settings.getAntennas();
antennas.disableAll();
antennas.enableById(new short[]{1, 2, 3, 4});

// 4. Configurar modo de lectura
settings.setReaderMode(ReaderMode.AutoSetDenseReader);
settings.setSearchMode(SearchMode.SingleTarget);
settings.setSession((short) 2);

// 5. Aplicar configuración
reader.applySettings(settings);
```

### 4.3 Inicio de Lectura
```java
// Iniciar lectura continua
reader.start();

// El listener onTagReported será llamado automáticamente
// cada vez que se detecten tags
```

### 4.4 Procesamiento de Tags para Inventario
```java
public class InventarioTagListener implements TagReportListener {
    private Map<String, TagInfo> inventario = new HashMap<>();
    
    @Override
    public void onTagReported(ImpinjReader reader, TagReport report) {
        List<Tag> tags = report.getTags();
        
        for (Tag tag : tags) {
            String epc = tag.getEpc().toHexString();
            
            // Actualizar inventario
            TagInfo info = inventario.getOrDefault(epc, new TagInfo(epc));
            info.actualizarLectura(
                tag.getAntennaPortNumber(),
                tag.getFirstSeenTime(),
                tag.getLastSeenTime(),
                tag.getTagSeenCount()
            );
            
            inventario.put(epc, info);
            
            // Guardar en base de datos
            guardarEnBaseDatos(info);
        }
    }
}
```

### 4.5 Filtrado para Entradas/Salidas
```java
// Filtrar tags por categoría (primeros 16 bits del EPC)
String categoria = "A100";  // Categoría A, producto 100

TagFilter filter = settings.getFilters().getTagFilter1();
filter.setBitCount(16);
filter.setBitPointer(BitPointers.Epc);
filter.setMemoryBank(MemoryBank.Epc);
filter.setFilterOp(TagFilterOp.Match);
filter.setTagMask(categoria);
settings.getFilters().setMode(TagFilterMode.OnlyFilter1);

reader.applySettings(settings);
```

### 4.6 Escritura de Tags (Codificación)
```java
public void codificarTag(String epcActual, String nuevoEpc, String datosUsuario) {
    TagOpSequence sequence = new TagOpSequence();
    sequence.setTargetTag(new TargetTag());
    sequence.getTargetTag().setData(epcActual);
    sequence.getTargetTag().setMemoryBank(MemoryBank.Epc);
    
    // Escribir nuevo EPC
    TagWriteOp writeEpc = new TagWriteOp();
    writeEpc.setMemoryBank(MemoryBank.Epc);
    writeEpc.setWordPointer(WordPointers.Epc);
    writeEpc.setData(TagData.fromHexString(nuevoEpc));
    sequence.getOps().add(writeEpc);
    
    // Escribir datos en memoria de usuario
    TagWriteOp writeUser = new TagWriteOp();
    writeUser.setMemoryBank(MemoryBank.User);
    writeUser.setWordPointer(0);
    writeUser.setData(TagData.fromHexString(datosUsuario));
    sequence.getOps().add(writeUser);
    
    reader.addOpSequence(sequence);
}
```

---

## 5. Casos de Uso para Almacén

### 5.1 Inventario Completo
**Objetivo**: Escanear todos los productos en el almacén

**Implementación**:
1. Configurar lector en modo continuo
2. Habilitar todas las antenas
3. Registrar todos los tags detectados
4. Almacenar en base de datos con timestamp

### 5.2 Entrada de Mercancía
**Objetivo**: Registrar productos nuevos que ingresan

**Implementación**:
1. Configurar filtro por zona de entrada (antena específica)
2. Detectar tags en zona de entrada
3. Validar EPC contra base de datos
4. Registrar entrada con timestamp y usuario

### 5.3 Salida de Mercancía
**Objetivo**: Registrar productos que salen del almacén

**Implementación**:
1. Configurar filtro por zona de salida (antena específica)
2. Detectar tags en zona de salida
3. Validar existencia en inventario
4. Registrar salida con timestamp y usuario

### 5.4 Búsqueda de Producto
**Objetivo**: Encontrar un producto específico

**Implementación**:
1. Filtrar por EPC específico
2. Leer en modo continuo
3. Reportar antena donde se detectó (ubicación)

### 5.5 Codificación de Nuevos Productos
**Objetivo**: Programar tags para productos nuevos

**Implementación**:
1. Leer tag vacío o sin programar
2. Escribir EPC único
3. Escribir información adicional en memoria de usuario
4. Verificar escritura correcta

---

## 6. Mejores Prácticas

### 6.1 Gestión de Conexiones
- Implementar reconexión automática en caso de pérdida de conexión
- Usar `ConnectionLostListener` para detectar desconexiones
- Implementar timeout para operaciones

### 6.2 Manejo de Errores
- Capturar `OctaneSdkException` en todas las operaciones
- Validar configuración antes de aplicar
- Verificar estado del lector antes de operaciones críticas

### 6.3 Optimización de Lectura
- Usar filtros de hardware cuando sea posible (más eficiente)
- Configurar potencia de transmisión según distancia
- Ajustar sensibilidad según ambiente
- Usar modo `AutoSetDenseReader` para ambientes con múltiples lectores

### 6.4 Gestión de Datos
- Procesar tags en listener asíncrono (no bloquear)
- Implementar deduplicación de tags (mismo tag múltiples veces)
- Usar timestamp para ordenar eventos
- Almacenar información de antena para ubicación

### 6.5 Múltiples Lectores
- Crear instancia separada de `ImpinjReader` por cada lector
- Usar nombres únicos para identificar lectores
- Implementar listener compartido o separado por lector
- Gestionar conexiones de forma independiente

---

## 7. Ejemplos de Código Completos

### 7.1 Lectura Básica de Inventario
```java
public class InventarioBasico {
    private ImpinjReader reader;
    private Set<String> tagsDetectados = new HashSet<>();
    
    public void iniciarInventario(String hostname) throws OctaneSdkException {
        reader = new ImpinjReader();
        reader.setName("Inventario");
        
        reader.connect(hostname);
        
        Settings settings = reader.queryDefaultSettings();
        settings.getReport().setMode(ReportMode.Individual);
        settings.getReport().setIncludeAntennaPortNumber(true);
        settings.getReport().setIncludeSeenCount(true);
        
        reader.setTagReportListener(new TagReportListener() {
            @Override
            public void onTagReported(ImpinjReader reader, TagReport report) {
                for (Tag tag : report.getTags()) {
                    String epc = tag.getEpc().toHexString();
                    tagsDetectados.add(epc);
                    System.out.println("Tag detectado: " + epc + 
                                     " en antena: " + tag.getAntennaPortNumber());
                }
            }
        });
        
        reader.applySettings(settings);
        reader.start();
    }
    
    public void detenerInventario() throws OctaneSdkException {
        reader.stop();
        reader.disconnect();
        System.out.println("Total tags detectados: " + tagsDetectados.size());
    }
}
```

### 7.2 Sistema de Entradas/Salidas
```java
public class SistemaEntradasSalidas implements TagReportListener {
    private ImpinjReader readerEntrada;
    private ImpinjReader readerSalida;
    private BaseDatosInventario db;
    
    public void inicializar(String ipEntrada, String ipSalida) 
            throws OctaneSdkException {
        // Configurar lector de entrada
        readerEntrada = new ImpinjReader();
        readerEntrada.setName("Lector_Entrada");
        readerEntrada.connect(ipEntrada);
        configurarLector(readerEntrada, "ENTRADA");
        readerEntrada.setTagReportListener(this);
        
        // Configurar lector de salida
        readerSalida = new ImpinjReader();
        readerSalida.setName("Lector_Salida");
        readerSalida.connect(ipSalida);
        configurarLector(readerSalida, "SALIDA");
        readerSalida.setTagReportListener(this);
        
        db = new BaseDatosInventario();
    }
    
    private void configurarLector(ImpinjReader reader, String tipo) 
            throws OctaneSdkException {
        Settings settings = reader.queryDefaultSettings();
        settings.getReport().setMode(ReportMode.Individual);
        settings.getReport().setIncludeFirstSeenTime(true);
        settings.getReport().setIncludeAntennaPortNumber(true);
        
        // Configurar solo antena 1 para zona específica
        settings.getAntennas().disableAll();
        settings.getAntennas().enableById(new short[]{1});
        
        reader.applySettings(settings);
        reader.start();
    }
    
    @Override
    public void onTagReported(ImpinjReader reader, TagReport report) {
        String tipo = reader.getName().contains("Entrada") ? "ENTRADA" : "SALIDA";
        
        for (Tag tag : report.getTags()) {
            String epc = tag.getEpc().toHexString();
            Timestamp timestamp = new Timestamp(System.currentTimeMillis());
            
            if (tipo.equals("ENTRADA")) {
                db.registrarEntrada(epc, timestamp);
                System.out.println("ENTRADA: " + epc + " - " + timestamp);
            } else {
                db.registrarSalida(epc, timestamp);
                System.out.println("SALIDA: " + epc + " - " + timestamp);
            }
        }
    }
}
```

---

## 8. Recursos Adicionales

### 8.1 Documentación
- **JavaDoc**: `documentation/javadoc/index.html`
- **Ejemplos**: Directorio `samples/com/example/sdksamples/`
- **Notas de Lanzamiento**: `Impinj Octane SDK and LTK Release Notes.pdf`

### 8.2 Ejemplos Clave para Almacén
- `ReadTags.java` - Lectura básica
- `ReadTagsFiltered.java` - Lectura con filtros
- `MultipleReaders.java` - Múltiples lectores
- `WriteEpc.java` - Escritura de EPC
- `WriteUserMemory.java` - Escritura de memoria
- `QueryReaderSettings.java` - Consulta de configuración
- `SoftwareFiltering.java` - Filtrado por software

### 8.3 Bibliotecas
- `OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar` - Incluye todas las dependencias
- `OctaneSDKJava-3.0.0.0.jar` - SDK base (requiere dependencias adicionales)

---

## 9. Próximos Pasos

1. **Revisar ejemplos específicos** en `samples/`
2. **Explorar JavaDoc** para detalles de API
3. **Crear proyecto base** con estructura de almacén
4. **Implementar módulos**:
   - Gestión de conexión con lectores
   - Sistema de inventario
   - Entradas/Salidas
   - Codificación de tags
   - Base de datos para persistencia
5. **Pruebas** con lectores reales

---

## 10. Notas Importantes

- El SDK requiere Java 8 o superior
- Los lectores deben estar en la misma red o accesibles por IP
- La configuración se aplica al lector, no a la instancia del SDK
- Los listeners deben procesar rápidamente para no bloquear el SDK
- Las operaciones de escritura requieren que el tag esté en el campo de lectura
- El filtrado por hardware es más eficiente que el filtrado por software

---

**Documento creado**: Revisión completa del SDK Octane Java 3.0.0
**Fecha**: 2024
**Propósito**: Sistema de administración de almacén con RFID

