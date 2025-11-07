package com.example.sdksamples;

import com.impinj.octane.*;

import java.util.*;
import java.util.Arrays;

/**
 * Sistema básico de inventario con el lector en 192.168.0.108
 * Detecta y registra todos los tags presentes en el área de lectura
 */
public class InventarioBasico implements TagReportListener {

    private ImpinjReader reader;
    private Map<String, TagInfo> inventario;
    private String hostname = "192.168.0.108";

    public InventarioBasico() {
        this.inventario = new HashMap<>();
        this.reader = new ImpinjReader();
        reader.setName("Lector_Inventario");
    }

    public void iniciar() throws OctaneSdkException {
        System.out.println("=== Sistema de Inventario RFID ===");
        System.out.println("Conectando a: " + hostname);
        System.out.println();
        
        // Primero intentar desconectar cualquier conexión existente
        System.out.println("1. Verificando y liberando conexiones existentes...");
        desconectarConexionesExistentes();
        
        // Conectar al lector
        System.out.println("2. Conectando al lector...");
        reader.connect(hostname);
        System.out.println("   ✓ Conectado exitosamente");
        
        // Configurar settings para inventario
        System.out.println("3. Configurando lector...");
        Settings settings = reader.queryDefaultSettings();
        
        // Configurar reporte completo
        ReportConfig report = settings.getReport();
        report.setMode(ReportMode.Individual);
        report.setIncludeAntennaPortNumber(true);
        report.setIncludeFirstSeenTime(true);
        report.setIncludeLastSeenTime(true);
        report.setIncludeSeenCount(true);
        report.setIncludePeakRssi(true);
        
        // Configurar modo de lector optimizado
        settings.setReaderMode(ReaderMode.AutoSetDenseReader);
        settings.setSession((short) 2);
        
        // Habilitar todas las antenas disponibles
        AntennaConfigGroup antennas = settings.getAntennas();
        antennas.disableAll();
        
        // Obtener número de antenas del lector
        FeatureSet features = reader.queryFeatureSet();
        long antennaCount = features.getAntennaCount();
        short[] antennaIds = new short[(int)antennaCount];
        for (int i = 0; i < antennaCount; i++) {
            antennaIds[i] = (short)(i + 1);
        }
        antennas.enableById(antennaIds);
        
        System.out.println("Antenas habilitadas: " + Arrays.toString(antennaIds));
        
        // Configurar listener
        reader.setTagReportListener(this);
        
        // Aplicar configuración
        reader.applySettings(settings);
        
        // Iniciar lectura
        System.out.println("4. Iniciando lectura...");
        reader.start();
        System.out.println("   ✓ Lectura iniciada. Presione Enter para detener...");
        System.out.println();
    }

    /**
     * Intenta desconectar cualquier conexión existente en el lector
     */
    private void desconectarConexionesExistentes() {
        // Intentar conectar para luego desconectar
        ImpinjReader tempReader = new ImpinjReader();
        tempReader.setName("TempDisconnect");
        
        try {
            // Intentar conectar
            tempReader.connect(hostname);
            System.out.println("   Conexión encontrada, desconectando...");
            
            try {
                tempReader.stop();
            } catch (Exception e) {
                // No había lectura activa, continuar
            }
            
            tempReader.disconnect();
            System.out.println("   ✓ Conexión anterior desconectada");
            
        } catch (OctaneSdkException ex) {
            if (ex.getMessage().contains("Failed_A_Client_Initiated_Connection_Already_Exists")) {
                System.out.println("   ⚠ Hay una conexión activa desde otro cliente");
                System.out.println("   Intentando liberar usando RShell...");
                
                // Intentar usar RShell para verificar
                if (intentarLiberarViaRShell()) {
                    System.out.println("   ✓ Conexión liberada vía RShell");
                    // Esperar un momento para que el lector procese
                    try {
                        Thread.sleep(2000);
                    } catch (InterruptedException e) {
                        // Ignorar
                    }
                } else {
                    System.out.println("   ✗ No se pudo liberar la conexión automáticamente");
                    System.out.println("   Por favor, cierre la otra aplicación o reinicie el lector");
                    System.out.println("   Puede usar: java DesconectarLector reboot");
                    throw new RuntimeException("Conexión ocupada. No se pudo liberar automáticamente.");
                }
            } else {
                // Otro tipo de error, probablemente no hay conexión o el lector no está disponible
                System.out.println("   ℹ No hay conexión activa o lector no disponible");
                System.out.println("   Continuando con conexión normal...");
            }
        } catch (Exception e) {
            if (e instanceof RuntimeException) {
                throw e; // Re-lanzar RuntimeException
            }
            System.out.println("   ℹ Error al verificar conexiones: " + e.getMessage());
            System.out.println("   Continuando con conexión normal...");
        }
    }

    /**
     * Intenta liberar la conexión usando RShell
     */
    private boolean intentarLiberarViaRShell() {
        RshellEngine rshell = null;
        
        try {
            rshell = new RshellEngine();
            // Intentar conectar vía SSH
            rshell.openSecureSession(hostname, "root", "impinj", 5000);
            
            // Intentar enviar un comando que pueda ayudar a liberar conexiones
            try {
                String reply = rshell.send("show llrp");
                // Si el comando funciona, la conexión RShell está disponible
                // pero no podemos forzar el cierre de conexiones LLRP desde aquí
                // sin hacer reboot, así que informamos al usuario
                rshell.close();
                return false; // No podemos liberar sin reboot
            } catch (Exception e) {
                rshell.close();
                return false;
            }
            
        } catch (Exception e) {
            // RShell no disponible o credenciales incorrectas
            return false;
        }
    }

    @Override
    public void onTagReported(ImpinjReader reader, TagReport report) {
        List<Tag> tags = report.getTags();
        
        for (Tag tag : tags) {
            String epc = tag.getEpc().toHexString();
            
            // Obtener o crear información del tag
            TagInfo info = inventario.getOrDefault(epc, new TagInfo(epc));
            
            // Actualizar información
            if (tag.isAntennaPortNumberPresent()) {
                info.actualizarAntena(tag.getAntennaPortNumber());
            }
            if (tag.isFirstSeenTimePresent()) {
                info.actualizarPrimeraLectura(tag.getFirstSeenTime());
            }
            if (tag.isLastSeenTimePresent()) {
                info.actualizarUltimaLectura(tag.getLastSeenTime());
            }
            if (tag.isSeenCountPresent()) {
                info.actualizarContador(tag.getTagSeenCount());
            }
            if (tag.isPeakRssiInDbmPresent()) {
                info.actualizarRSSI(tag.getPeakRssiInDbm());
            }
            
            inventario.put(epc, info);
            
            // Mostrar información del tag
            System.out.println("Tag detectado: " + epc);
            System.out.println("  Antena: " + info.getAntena() + 
                             " | Lecturas: " + info.getContador() + 
                             " | RSSI: " + String.format("%.1f", info.getRssi()) + " dBm");
        }
    }

    public void detener() throws OctaneSdkException {
        reader.stop();
        reader.disconnect();
        
        System.out.println();
        System.out.println("=== Resumen del Inventario ===");
        System.out.println("Total de tags únicos detectados: " + inventario.size());
        System.out.println();
        System.out.println("Detalle de tags:");
        System.out.println("----------------------------------------");
        
        for (TagInfo info : inventario.values()) {
            System.out.println("EPC: " + info.getEpc());
            System.out.println("  Antena: " + info.getAntena());
            System.out.println("  Total de lecturas: " + info.getContador());
            System.out.println("  Primera lectura: " + 
                             (info.getPrimeraLectura() != null ? 
                              info.getPrimeraLectura().ToString() : "N/A"));
            System.out.println("  Última lectura: " + 
                             (info.getUltimaLectura() != null ? 
                              info.getUltimaLectura().ToString() : "N/A"));
            System.out.println("  RSSI promedio: " + 
                             String.format("%.1f", info.getRssi()) + " dBm");
            System.out.println();
        }
    }

    public Map<String, TagInfo> getInventario() {
        return new HashMap<>(inventario);
    }

    public void limpiarInventario() {
        inventario.clear();
        System.out.println("Inventario limpiado");
    }

    // Clase auxiliar para información del tag
    static class TagInfo {
        private String epc;
        private short antena = 0;
        private ImpinjTimestamp primeraLectura;
        private ImpinjTimestamp ultimaLectura;
        private int contador = 0;
        private double rssi = 0.0;
        private int rssiCount = 0;

        public TagInfo(String epc) {
            this.epc = epc;
        }

        public void actualizarAntena(short antena) {
            this.antena = antena;
        }

        public void actualizarPrimeraLectura(ImpinjTimestamp timestamp) {
            // Guardar el primer timestamp que llegue
            if (primeraLectura == null) {
                this.primeraLectura = timestamp;
            }
            // Nota: En un sistema real, podrías comparar timestamps aquí
            // pero para simplificar, guardamos el primero que llegue
        }

        public void actualizarUltimaLectura(ImpinjTimestamp timestamp) {
            // Siempre actualizar con el último timestamp recibido
            this.ultimaLectura = timestamp;
        }

        public void actualizarContador(int contador) {
            this.contador = Math.max(this.contador, contador);
        }

        public void actualizarRSSI(double rssi) {
            this.rssi = (this.rssi * rssiCount + rssi) / (rssiCount + 1);
            this.rssiCount++;
        }

        // Getters
        public String getEpc() { return epc; }
        public short getAntena() { return antena; }
        public ImpinjTimestamp getPrimeraLectura() { return primeraLectura; }
        public ImpinjTimestamp getUltimaLectura() { return ultimaLectura; }
        public int getContador() { return contador; }
        public double getRssi() { return rssi; }
    }

    public static void main(String[] args) {
        InventarioBasico inventario = new InventarioBasico();
        
        try {
            inventario.iniciar();
            
            // Esperar entrada del usuario
            Scanner scanner = new Scanner(System.in);
            scanner.nextLine();
            
            inventario.detener();
            
        } catch (OctaneSdkException ex) {
            System.err.println("Error del SDK: " + ex.getMessage());
            ex.printStackTrace();
        } catch (Exception ex) {
            System.err.println("Error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}

