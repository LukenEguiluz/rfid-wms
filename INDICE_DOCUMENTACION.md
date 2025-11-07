# Índice de Documentación - SDK Octane Java para Sistema de Almacén

## 📚 Documentos Disponibles

### 1. Resumen Completo del SDK
**Archivo**: `RESUMEN_SDK_ALMACEN.md`

**Contenido**:
- Información general del SDK
- Funcionalidades clave para almacén
- Clases principales y su uso
- Flujo de trabajo completo
- Casos de uso específicos
- Mejores prácticas
- Ejemplos de código completos

**Ideal para**: Entender el SDK completo y planificar el desarrollo

---

### 2. Guía de Inicio Rápido
**Archivo**: `GUIA_INICIO_RAPIDO.md`

**Contenido**:
- Configuración inicial del proyecto
- Ejemplo mínimo funcional
- Configuraciones comunes
- Clases helper reutilizables
- Solución de problemas comunes
- Checklist de implementación

**Ideal para**: Empezar a desarrollar rápidamente

---

### 3. Documentación JavaDoc
**Ubicación**: `documentation/javadoc/index.html`

**Contenido**:
- API completa del SDK
- Referencia de todas las clases
- Métodos y propiedades
- Ejemplos de uso

**Ideal para**: Consulta técnica detallada durante desarrollo

---

### 4. Ejemplos de Código
**Ubicación**: `samples/com/example/sdksamples/`

**Ejemplos Relevantes para Almacén**:

#### Lectura de Tags
- `HelloOctaneSdk.java` - Ejemplo más básico
- `ReadTags.java` - Lectura básica de tags
- `ReadTagsFiltered.java` - Lectura con filtros
- `SoftwareFiltering.java` - Filtrado por software
- `ReadTagsPeriodicTrigger.java` - Lectura periódica
- `ReadTagsGpiTrigger.java` - Lectura activada por GPI

#### Escritura de Tags
- `WriteEpc.java` - Escribir EPC en tags
- `WriteUserMemory.java` - Escribir memoria de usuario
- `BulkReadWrite.java` - Operaciones masivas

#### Configuración
- `QueryReaderSettings.java` - Consultar configuración
- `QueryStatus.java` - Consultar estado
- `ConfigureManyAntennas.java` - Configurar múltiples antenas
- `SetTxFrequencies.java` - Configurar frecuencias
- `SetReaderModes.java` - Configurar modos

#### Operaciones Avanzadas
- `MultipleReaders.java` - Múltiples lectores
- `ReadUserMemory.java` - Leer memoria de usuario
- `LockUserMemory.java` - Bloquear memoria
- `KillTags.java` - Desactivar tags
- `OptimizedRead.java` - Lectura optimizada

#### Eventos y Listeners
- `ReaderEvents.java` - Todos los eventos
- `TagReportListenerImplementation.java` - Implementación de listener
- `ConnectionLostListenerImplementation.java` - Manejo de desconexión

**Ideal para**: Ver implementaciones reales y aprender patrones

---

### 5. Documentos PDF
**Ubicación**: Directorio raíz

- `Impinj Octane SDK and LTK Release Notes.pdf` - Notas de lanzamiento
- `Impinj-Standard EULA (Final Version 1 2 10-17-08).pdf` - Licencia

---

## 🎯 Guía de Navegación por Objetivo

### Quiero entender el SDK completo
1. Leer `RESUMEN_SDK_ALMACEN.md` (secciones 1-3)
2. Revisar `documentation/javadoc/com/impinj/octane/package-summary.html`

### Quiero empezar a programar rápido
1. Leer `GUIA_INICIO_RAPIDO.md`
2. Revisar `samples/com/example/sdksamples/HelloOctaneSdk.java`
3. Revisar `samples/com/example/sdksamples/ReadTags.java`

### Quiero implementar inventario
1. Leer `RESUMEN_SDK_ALMACEN.md` (sección 2.1 y 4.4)
2. Revisar `samples/com/example/sdksamples/ReadTags.java`
3. Revisar `samples/com/example/sdksamples/TagReportListenerImplementation.java`
4. Usar clase helper de `GUIA_INICIO_RAPIDO.md`

### Quiero implementar entradas/salidas
1. Leer `RESUMEN_SDK_ALMACEN.md` (sección 5.2 y 5.3)
2. Revisar `samples/com/example/sdksamples/ReadTagsFiltered.java`
3. Revisar `samples/com/example/sdksamples/ConfigureManyAntennas.java`
4. Usar ejemplo de `GUIA_INICIO_RAPIDO.md` (múltiples lectores)

### Quiero codificar tags
1. Leer `RESUMEN_SDK_ALMACEN.md` (sección 2.2 y 3.5)
2. Revisar `samples/com/example/sdksamples/WriteEpc.java`
3. Revisar `samples/com/example/sdksamples/WriteUserMemory.java`
4. Usar ejemplo de escritura de `GUIA_INICIO_RAPIDO.md`

### Quiero usar múltiples lectores
1. Leer `RESUMEN_SDK_ALMACEN.md` (sección 2.3 y 6.5)
2. Revisar `samples/com/example/sdksamples/MultipleReaders.java`
3. Usar `GestorMultiLectores` de `GUIA_INICIO_RAPIDO.md`

### Necesito consultar una clase específica
1. Abrir `documentation/javadoc/index.html`
2. Buscar clase en el índice
3. Revisar métodos y propiedades

### Tengo un error o problema
1. Revisar `GUIA_INICIO_RAPIDO.md` (sección Solución de Problemas)
2. Revisar `RESUMEN_SDK_ALMACEN.md` (sección 6.2)
3. Buscar ejemplos similares en `samples/`

---

## 📋 Clases Principales del SDK

### Conexión y Control
- **ImpinjReader** - Clase principal para interactuar con lectores
- **Settings** - Configuración del lector
- **Status** - Estado del lector
- **FeatureSet** - Características del lector

### Tags y Reportes
- **Tag** - Información de un tag detectado
- **TagReport** - Reporte de tags
- **TagReportListener** - Interfaz para recibir reportes
- **TagData** - Datos del tag (EPC, memoria, etc.)

### Configuración
- **AntennaConfig** - Configuración de antena individual
- **AntennaConfigGroup** - Grupo de configuraciones de antenas
- **ReportConfig** - Configuración de reportes
- **FilterSettings** - Configuración de filtros
- **TagFilter** - Filtro individual

### Operaciones en Tags
- **TagOpSequence** - Secuencia de operaciones
- **TagWriteOp** - Operación de escritura
- **TagReadOp** - Operación de lectura
- **TagLockOp** - Operación de bloqueo
- **TagKillOp** - Operación de desactivación
- **TagOpCompleteListener** - Interfaz para confirmación de operaciones

### Eventos
- **ConnectionLostListener** - Desconexión
- **ReaderStartListener** - Inicio de lectura
- **ReaderStopListener** - Detención de lectura
- **GpiChangeListener** - Cambio en entrada GPI

---

## 🔍 Búsqueda Rápida

### Por Funcionalidad

| Funcionalidad | Clase Principal | Ejemplo |
|--------------|----------------|---------|
| Lectura de tags | `ImpinjReader`, `TagReportListener` | `ReadTags.java` |
| Escritura de tags | `TagWriteOp`, `TagOpSequence` | `WriteEpc.java` |
| Filtrado | `TagFilter`, `FilterSettings` | `ReadTagsFiltered.java` |
| Múltiples lectores | `ImpinjReader` (múltiples instancias) | `MultipleReaders.java` |
| Configuración de antenas | `AntennaConfig` | `ConfigureManyAntennas.java` |
| Lectura de memoria | `TagReadOp` | `ReadUserMemory.java` |
| Escritura de memoria | `TagWriteOp` | `WriteUserMemory.java` |
| Bloqueo de tags | `TagLockOp` | `LockUserMemory.java` |
| Eventos del lector | Varios listeners | `ReaderEvents.java` |

### Por Caso de Uso de Almacén

| Caso de Uso | Documentación | Ejemplos |
|------------|--------------|----------|
| Inventario completo | `RESUMEN_SDK_ALMACEN.md` sección 5.1 | `ReadTags.java`, `InventarioHelper` |
| Entrada de mercancía | `RESUMEN_SDK_ALMACEN.md` sección 5.2 | `ReadTagsFiltered.java`, `MultipleReaders.java` |
| Salida de mercancía | `RESUMEN_SDK_ALMACEN.md` sección 5.3 | `ReadTagsFiltered.java`, `MultipleReaders.java` |
| Búsqueda de producto | `RESUMEN_SDK_ALMACEN.md` sección 5.4 | `ReadTagsFiltered.java` |
| Codificación | `RESUMEN_SDK_ALMACEN.md` sección 5.5 | `WriteEpc.java`, `WriteUserMemory.java` |

---

## 📖 Estructura Recomendada de Lectura

### Para Desarrolladores Nuevos
1. **Día 1**: Leer `RESUMEN_SDK_ALMACEN.md` (secciones 1-3)
2. **Día 2**: Revisar `GUIA_INICIO_RAPIDO.md` y ejecutar ejemplo básico
3. **Día 3**: Estudiar `ReadTags.java` y `TagReportListenerImplementation.java`
4. **Día 4**: Implementar lectura básica de inventario
5. **Día 5**: Explorar filtros y múltiples lectores

### Para Desarrolladores con Experiencia
1. Revisar `GUIA_INICIO_RAPIDO.md` (referencia rápida)
2. Consultar JavaDoc según necesidad
3. Revisar ejemplos específicos en `samples/`

---

## 🛠️ Recursos de Desarrollo

### Archivos de Biblioteca
- `lib/OctaneSDKJava-3.0.0.0-jar-with-dependencies.jar` - **Usar este** (incluye dependencias)
- `lib/OctaneSDKJava-3.0.0.0.jar` - SDK base (requiere dependencias adicionales)

### Configuración de Ejemplos
- `samples/com/example/sdksamples/SampleProperties.java` - Propiedades de ejemplo

### Referencias Técnicas
- JavaDoc: `documentation/javadoc/index.html`
- Package Summary: `documentation/javadoc/com/impinj/octane/package-summary.html`

---

## 📝 Notas Importantes

1. **Versión del SDK**: 3.0.0.0
2. **Requisito Java**: Java 8 o superior
3. **Protocolo**: El SDK usa LLRP (Low Level Reader Protocol) sobre TCP/IP
4. **Puerto**: Por defecto los lectores usan puerto 5084
5. **Conectividad**: Los lectores deben estar en la misma red o accesibles por IP

---

## 🔄 Actualización de Documentación

Este índice se actualiza cuando se agregan nuevos documentos o ejemplos. Para sugerencias o correcciones, revisar la estructura de archivos del SDK.

---

**Versión del Índice**: 1.0
**Fecha**: 2024
**SDK Versión**: 3.0.0.0


