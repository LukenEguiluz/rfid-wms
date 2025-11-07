package com.example.sdksamples;

import com.impinj.octane.*;

import java.util.Scanner;

/**
 * Lectura continua de tags - Muestra todos los tags detectados en tiempo real
 * IP del lector: 192.168.0.108
 */
public class LecturaContinua implements TagReportListener {

    private ImpinjReader reader;
    private String hostname = "192.168.0.108";
    private boolean ejecutando = false;

    public void iniciar() throws OctaneSdkException {
        System.out.println("=== Lectura Continua de Tags RFID ===");
        System.out.println("Lector: " + hostname);
        System.out.println();
        
        // Primero intentar desconectar cualquier conexión existente
        System.out.println("1. Verificando y liberando conexiones existentes...");
        desconectarConexionesExistentes();
        
        reader = new ImpinjReader();
        reader.setName("LecturaContinua");
        
        // Conectar
        System.out.println("2. Conectando al lector...");
        reader.connect(hostname);
        System.out.println("   ✓ Conectado");
        
        // Configurar
        System.out.println("3. Configurando lector...");
        Settings settings = reader.queryDefaultSettings();
        
        // Configurar reporte detallado
        ReportConfig report = settings.getReport();
        report.setMode(ReportMode.Individual);
        report.setIncludeAntennaPortNumber(true);
        report.setIncludeFirstSeenTime(true);
        report.setIncludeLastSeenTime(true);
        report.setIncludeSeenCount(true);
        report.setIncludePeakRssi(true);
        
        // Configurar modo de lector
        settings.setReaderMode(ReaderMode.AutoSetDenseReader);
        settings.setSession((short) 2);
        
        // Habilitar todas las antenas
        AntennaConfigGroup antennas = settings.getAntennas();
        FeatureSet features = reader.queryFeatureSet();
        long antennaCount = features.getAntennaCount();
        short[] antennaIds = new short[(int)antennaCount];
        for (int i = 0; i < antennaCount; i++) {
            antennaIds[i] = (short)(i + 1);
        }
        antennas.enableById(antennaIds);
        
        // Configurar listener
        reader.setTagReportListener(this);
        
        // Aplicar configuración
        reader.applySettings(settings);
        
        // Iniciar lectura
        System.out.println("4. Iniciando lectura...");
        ejecutando = true;
        reader.start();
        
        System.out.println("   ✓ Lectura iniciada");
        System.out.println();
        System.out.println("Pase tags cerca del lector para detectarlos");
        System.out.println("Presione Enter para detener...");
        System.out.println();
        System.out.println("----------------------------------------");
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
                
                // Intentar usar RShell para hacer un soft reset o reboot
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
            // Nota: No haremos reboot automático, solo intentaremos cerrar sesiones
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
        if (!ejecutando) return;
        
        for (Tag tag : report.getTags()) {
            String epc = tag.getEpc().toHexString();
            
            System.out.print("[TAG] EPC: " + epc);
            
            if (tag.isAntennaPortNumberPresent()) {
                System.out.print(" | Antena: " + tag.getAntennaPortNumber());
            }
            
            if (tag.isSeenCountPresent()) {
                System.out.print(" | Lecturas: " + tag.getTagSeenCount());
            }
            
            if (tag.isPeakRssiInDbmPresent()) {
                System.out.print(" | RSSI: " + 
                               String.format("%.1f", tag.getPeakRssiInDbm()) + " dBm");
            }
            
            if (tag.isChannelInMhzPresent()) {
                System.out.print(" | Canal: " + 
                               String.format("%.1f", tag.getChannelInMhz()) + " MHz");
            }
            
            if (tag.isLastSeenTimePresent()) {
                System.out.print(" | Última: " + tag.getLastSeenTime().ToString());
            }
            
            System.out.println();
        }
    }

    public void detener() throws OctaneSdkException {
        ejecutando = false;
        reader.stop();
        reader.disconnect();
        System.out.println();
        System.out.println("✓ Lectura detenida");
    }

    public static void main(String[] args) {
        LecturaContinua lectura = new LecturaContinua();
        
        try {
            lectura.iniciar();
            
            // Esperar entrada del usuario
            Scanner scanner = new Scanner(System.in);
            scanner.nextLine();
            
            lectura.detener();
            
        } catch (OctaneSdkException ex) {
            System.err.println("Error del SDK: " + ex.getMessage());
            ex.printStackTrace();
        } catch (Exception ex) {
            System.err.println("Error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}


