# Guía de Inicio Rápido - SDK Octane para Almacén

## Configuración Inicial del Proyecto

### 1. Dependencias Maven/Gradle

**Maven (pom.xml)**:
```xml
<dependency>
    <groupId>com.impinj</groupId>
    <artifactId>octane-sdk-java</artifactId>
    <version>3.0.0.0</version>
    <scope>system</scope>
    <systemPath>${project.basedir}/lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar</systemPath>
</dependency>
```

**Gradle (build.gradle)**:
```gradle
dependencies {
    implementation files('lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar')
}
```

### 2. Imports Básicos
```java
import com.impinj.octane.*;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;
```

---

## Ejemplo Mínimo - Lectura de Tags

```java
public class LecturaBasica {
    public static void main(String[] args) {
        try {
            // 1. Crear lector
            ImpinjReader reader = new ImpinjReader();
            
            // 2. Conectar (IP o hostname)
            reader.connect("192.168.1.100");
            
            // 3. Obtener y aplicar configuración
            Settings settings = reader.queryDefaultSettings();
            reader.applySettings(settings);
            
            // 4. Configurar listener
            reader.setTagReportListener(new TagReportListener() {
                @Override
                public void onTagReported(ImpinjReader reader, TagReport report) {
                    for (Tag tag : report.getTags()) {
                        System.out.println("EPC: " + tag.getEpc().toHexString());
                    }
                }
            });
            
            // 5. Iniciar lectura
            reader.start();
            
            // 6. Mantener programa corriendo
            Thread.sleep(60000); // 60 segundos
            
            // 7. Detener y desconectar
            reader.stop();
            reader.disconnect();
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
```

---

## Configuraciones Comunes

### Configuración para Inventario
```java
Settings settings = reader.queryDefaultSettings();

// Reporte individual con toda la información
ReportConfig report = settings.getReport();
report.setMode(ReportMode.Individual);
report.setIncludeAntennaPortNumber(true);
report.setIncludeFirstSeenTime(true);
report.setIncludeLastSeenTime(true);
report.setIncludeSeenCount(true);
report.setIncludePeakRssi(true);
report.setIncludePcBits(true);

// Modo optimizado para ambientes con múltiples lectores
settings.setReaderMode(ReaderMode.AutoSetDenseReader);

// Sesión 2, dual target para mejor detección
settings.setSession((short) 2);
settings.setSearchMode(SearchMode.DualTarget);

reader.applySettings(settings);
```

### Configuración de Antenas Específicas
```java
AntennaConfigGroup antennas = settings.getAntennas();
antennas.disableAll();

// Habilitar solo antenas 1 y 2
antennas.enableById(new short[]{1, 2});

// Configurar potencia (dBm)
antennas.getAntenna((short) 1).setTxPowerinDbm(30.0);
antennas.getAntenna((short) 1).setIsMaxTxPower(false);

// Configurar sensibilidad (dBm)
antennas.getAntenna((short) 1).setRxSensitivityinDbm(-70);
antennas.getAntenna((short) 1).setIsMaxRxSensitivity(false);
```

### Filtro por EPC
```java
// Filtrar tags que empiecen con "A100"
String prefijo = "A100";

TagFilter filter = settings.getFilters().getTagFilter1();
filter.setBitCount(16); // Primeros 16 bits
filter.setBitPointer(BitPointers.Epc);
filter.setMemoryBank(MemoryBank.Epc);
filter.setFilterOp(TagFilterOp.Match);
filter.setTagMask(prefijo);

settings.getFilters().setMode(TagFilterMode.OnlyFilter1);
```

---

## Clase Helper para Inventario

```java
public class InventarioHelper {
    private ImpinjReader reader;
    private Map<String, TagInfo> inventario;
    
    public InventarioHelper(String hostname) throws OctaneSdkException {
        this.inventario = new HashMap<>();
        this.reader = new ImpinjReader();
        reader.connect(hostname);
        configurarLector();
    }
    
    private void configurarLector() throws OctaneSdkException {
        Settings settings = reader.queryDefaultSettings();
        
        // Configurar reporte completo
        ReportConfig report = settings.getReport();
        report.setMode(ReportMode.Individual);
        report.setIncludeAntennaPortNumber(true);
        report.setIncludeFirstSeenTime(true);
        report.setIncludeLastSeenTime(true);
        report.setIncludeSeenCount(true);
        
        settings.setReaderMode(ReaderMode.AutoSetDenseReader);
        
        reader.setTagReportListener(new TagReportListener() {
            @Override
            public void onTagReported(ImpinjReader reader, TagReport report) {
                procesarTags(report.getTags());
            }
        });
        
        reader.applySettings(settings);
    }
    
    private void procesarTags(List<Tag> tags) {
        for (Tag tag : tags) {
            String epc = tag.getEpc().toHexString();
            
            TagInfo info = inventario.getOrDefault(epc, new TagInfo(epc));
            info.actualizar(
                tag.getAntennaPortNumber(),
                tag.getFirstSeenTime(),
                tag.getLastSeenTime(),
                tag.getTagSeenCount()
            );
            
            inventario.put(epc, info);
        }
    }
    
    public void iniciar() throws OctaneSdkException {
        reader.start();
    }
    
    public void detener() throws OctaneSdkException {
        reader.stop();
    }
    
    public void desconectar() throws OctaneSdkException {
        reader.disconnect();
    }
    
    public Map<String, TagInfo> getInventario() {
        return new HashMap<>(inventario);
    }
    
    public int getCantidadTags() {
        return inventario.size();
    }
    
    public void limpiarInventario() {
        inventario.clear();
    }
}

// Clase auxiliar para información de tag
class TagInfo {
    private String epc;
    private short antena;
    private ImpinjTimestamp primeraLectura;
    private ImpinjTimestamp ultimaLectura;
    private int contadorLecturas;
    
    public TagInfo(String epc) {
        this.epc = epc;
        this.contadorLecturas = 0;
    }
    
    public void actualizar(short antena, ImpinjTimestamp primera, 
                          ImpinjTimestamp ultima, int contador) {
        this.antena = antena;
        if (primeraLectura == null || primera.isBefore(primeraLectura)) {
            this.primeraLectura = primera;
        }
        if (ultimaLectura == null || ultima.isAfter(ultimaLectura)) {
            this.ultimaLectura = ultima;
        }
        this.contadorLecturas = Math.max(this.contadorLecturas, contador);
    }
    
    // Getters...
}
```

---

## Escritura de Tags

```java
public void escribirTag(String epcActual, String nuevoEpc) 
        throws OctaneSdkException {
    
    TagOpSequence sequence = new TagOpSequence();
    sequence.setTargetTag(new TargetTag());
    sequence.getTargetTag().setData(epcActual);
    sequence.getTargetTag().setMemoryBank(MemoryBank.Epc);
    sequence.setExecutionCount((short) 1);
    sequence.setState(SequenceState.Active);
    
    // Operación de escritura
    TagWriteOp writeOp = new TagWriteOp();
    writeOp.setMemoryBank(MemoryBank.Epc);
    writeOp.setWordPointer(WordPointers.Epc);
    writeOp.setData(TagData.fromHexString(nuevoEpc));
    
    sequence.getOps().add(writeOp);
    
    // Agregar secuencia al lector
    reader.addOpSequence(sequence);
}

// Con listener para confirmar escritura
public void escribirTagConConfirmacion(String epcActual, String nuevoEpc) 
        throws OctaneSdkException {
    
    reader.setTagOpCompleteListener(new TagOpCompleteListener() {
        @Override
        public void onTagOpComplete(ImpinjReader reader, TagOpReport results) {
            for (TagOpResult result : results.getResults()) {
                if (result instanceof TagWriteOpResult) {
                    TagWriteOpResult writeResult = (TagWriteOpResult) result;
                    if (writeResult.getResult() == WriteResultStatus.Success) {
                        System.out.println("Escritura exitosa: " + 
                                         result.getTag().getEpc().toHexString());
                    } else {
                        System.out.println("Error en escritura: " + 
                                         writeResult.getResult());
                    }
                }
            }
        }
    });
    
    escribirTag(epcActual, nuevoEpc);
}
```

---

## Múltiples Lectores

```java
public class GestorMultiLectores {
    private List<ImpinjReader> lectores;
    
    public GestorMultiLectores(String[] ips) {
        this.lectores = new ArrayList<>();
        
        for (String ip : ips) {
            try {
                ImpinjReader reader = new ImpinjReader();
                reader.setName("Lector_" + ip);
                reader.connect(ip);
                
                Settings settings = reader.queryDefaultSettings();
                reader.applySettings(settings);
                
                reader.setTagReportListener(new TagReportListener() {
                    @Override
                    public void onTagReported(ImpinjReader reader, TagReport report) {
                        String nombreLector = reader.getName();
                        for (Tag tag : report.getTags()) {
                            System.out.println(nombreLector + ": " + 
                                             tag.getEpc().toHexString());
                        }
                    }
                });
                
                lectores.add(reader);
                
            } catch (OctaneSdkException e) {
                System.err.println("Error conectando " + ip + ": " + e.getMessage());
            }
        }
    }
    
    public void iniciarTodos() throws OctaneSdkException {
        for (ImpinjReader reader : lectores) {
            reader.start();
        }
    }
    
    public void detenerTodos() throws OctaneSdkException {
        for (ImpinjReader reader : lectores) {
            reader.stop();
        }
    }
    
    public void desconectarTodos() throws OctaneSdkException {
        for (ImpinjReader reader : lectores) {
            reader.disconnect();
        }
    }
}
```

---

## Manejo de Errores y Reconexión

```java
public class LectorConReconexion {
    private ImpinjReader reader;
    private String hostname;
    private boolean conectado = false;
    
    public LectorConReconexion(String hostname) {
        this.hostname = hostname;
        configurarListeners();
    }
    
    private void configurarListeners() {
        reader = new ImpinjReader();
        
        reader.setConnectionLostListener(new ConnectionLostListener() {
            @Override
            public void onConnectionLost(ImpinjReader reader) {
                conectado = false;
                System.out.println("Conexión perdida. Intentando reconectar...");
                reconectar();
            }
        });
        
        reader.setConnectionAttemptListener(new ConnectionAttemptListener() {
            @Override
            public void onConnectionAttempt(ImpinjReader reader, 
                                          ConnectionAttemptEvent event) {
                if (event.getResult() == ConnectAsyncResult.Success) {
                    conectado = true;
                    System.out.println("Reconectado exitosamente");
                    try {
                        iniciarLectura();
                    } catch (OctaneSdkException e) {
                        e.printStackTrace();
                    }
                }
            }
        });
    }
    
    public void conectar() throws OctaneSdkException {
        reader.connect(hostname);
        conectado = true;
    }
    
    private void reconectar() {
        new Thread(() -> {
            while (!conectado) {
                try {
                    Thread.sleep(5000); // Esperar 5 segundos
                    reader.connect(hostname);
                } catch (Exception e) {
                    System.err.println("Error en reconexión: " + e.getMessage());
                }
            }
        }).start();
    }
    
    private void iniciarLectura() throws OctaneSdkException {
        Settings settings = reader.queryDefaultSettings();
        reader.applySettings(settings);
        reader.start();
    }
}
```

---

## Checklist de Implementación

### Fase 1: Configuración Básica
- [ ] Configurar proyecto Java con dependencias del SDK
- [ ] Crear clase de conexión básica
- [ ] Implementar listener básico de tags
- [ ] Probar conexión con lector real

### Fase 2: Inventario
- [ ] Implementar almacenamiento de tags detectados
- [ ] Agregar timestamps y contadores
- [ ] Implementar deduplicación
- [ ] Crear interfaz para visualizar inventario

### Fase 3: Entradas/Salidas
- [ ] Configurar lectores por zona (entrada/salida)
- [ ] Implementar filtrado por antena
- [ ] Crear registro de movimientos
- [ ] Validar contra base de datos

### Fase 4: Codificación
- [ ] Implementar escritura de EPC
- [ ] Implementar escritura de memoria de usuario
- [ ] Agregar validación de escritura
- [ ] Crear interfaz de codificación

### Fase 5: Base de Datos
- [ ] Diseñar esquema de base de datos
- [ ] Implementar persistencia de inventario
- [ ] Implementar registro de movimientos
- [ ] Crear reportes y consultas

### Fase 6: Interfaz de Usuario
- [ ] Dashboard de inventario
- [ ] Interfaz de entradas/salidas
- [ ] Herramienta de codificación
- [ ] Reportes y estadísticas

---

## Solución de Problemas Comunes

### Error: No se puede conectar al lector
- Verificar IP/hostname correcto
- Verificar que el lector esté encendido
- Verificar conectividad de red (ping)
- Verificar firewall no bloquea puerto

### No se detectan tags
- Verificar que las antenas estén conectadas
- Verificar configuración de antenas (habilitadas)
- Ajustar potencia de transmisión
- Verificar que los tags estén en rango

### Tags se detectan múltiples veces
- Implementar deduplicación por EPC
- Usar timestamp para determinar última lectura
- Configurar filtros apropiados
- Ajustar modo de reporte

### Error al escribir tags
- Verificar que el tag esté en el campo
- Verificar permisos de escritura del tag
- Verificar formato de datos (hex)
- Verificar que el tag no esté bloqueado

---

## Recursos de Referencia

- **JavaDoc**: `documentation/javadoc/index.html`
- **Ejemplos**: `samples/com/example/sdksamples/`
- **Clase Principal**: `ImpinjReader`
- **Configuración**: `Settings`
- **Tags**: `Tag`, `TagReport`
- **Operaciones**: `TagOpSequence`, `TagWriteOp`, `TagReadOp`

---

**Última actualización**: 2024
**Versión SDK**: 3.0.0.0


