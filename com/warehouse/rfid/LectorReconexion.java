package com.warehouse.rfid;

import com.impinj.octane.*;
import javafx.application.Platform;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Gestor de reconexión automática para lectores RFID
 * Maneja desconexiones, reinicios del lector y reconexión automática
 */
public class LectorReconexion {
    private ImpinjReader reader;
    private String ip;
    private String nombre;
    private AtomicBoolean conectado = new AtomicBoolean(false);
    private AtomicBoolean reconectando = new AtomicBoolean(false);
    private AtomicInteger intentosReconexion = new AtomicInteger(0);
    private Thread hiloReconexion;
    private static final int MAX_INTENTOS_SIN_REBOOT = 3;
    private static final int DELAY_ENTRE_INTENTOS = 5000; // 5 segundos
    private static final int DELAY_DESPUES_REBOOT = 120000; // 2 minutos después de reboot (120 segundos)
    private static final int DELAY_DESPUES_CONEXION = 60000; // 1 minuto después de intentar conectar
    
    // Credenciales RShell
    private String rshellUser = "root";
    private String rshellPassword = "impinj";
    
    // Callback para notificar cambios de estado
    private ReconexionCallback callback;
    
    public interface ReconexionCallback {
        void onEstadoCambiado(String ip, String estado, String mensaje);
        void onTagReportado(ImpinjReader reader, TagReport report);
    }
    
    public LectorReconexion(String ip, String nombre, ReconexionCallback callback) {
        this.ip = ip;
        this.nombre = nombre;
        this.callback = callback;
        this.reader = new ImpinjReader();
        this.reader.setName(nombre);
        
        configurarListeners();
    }
    
    private void configurarListeners() {
        // Listener para pérdida de conexión
        reader.setConnectionLostListener(new ConnectionLostListener() {
            @Override
            public void onConnectionLost(ImpinjReader reader) {
                conectado.set(false);
                // Compatible con modo headless
                try {
                    if (javafx.application.Platform.isFxApplicationThread()) {
                        javafx.application.Platform.runLater(() -> {
                            callback.onEstadoCambiado(ip, "Desconectado", "Conexión perdida con " + ip);
                        });
                    } else {
                        callback.onEstadoCambiado(ip, "Desconectado", "Conexión perdida con " + ip);
                    }
                } catch (Exception e) {
                    // Si no hay JavaFX disponible, llamar directamente
                    callback.onEstadoCambiado(ip, "Desconectado", "Conexión perdida con " + ip);
                }
                iniciarReconexion();
            }
        });
    }
    
    public void conectar() {
        new Thread(() -> {
            try {
                conectado.set(false);
                reconectando.set(false);
                intentosReconexion.set(0);
                
                // Compatible con modo headless
                safeCallback("Conectando...", "Conectando a " + ip);
                
                // Intentar desconectar conexiones existentes
                desconectarConexionesExistentes();
                
                // Conectar
                reader.connect(ip);
                
                // Configurar settings
                Settings settings = reader.queryDefaultSettings();
                settings.getReport().setMode(ReportMode.Individual);
                settings.getReport().setIncludeAntennaPortNumber(true);
                settings.getReport().setIncludeFirstSeenTime(true);
                settings.getReport().setIncludeLastSeenTime(true);
                settings.getReport().setIncludeSeenCount(true);
                settings.getReport().setIncludePeakRssi(true);
                settings.setReaderMode(ReaderMode.AutoSetDenseReader);
                
                // Configurar listener de tags
                reader.setTagReportListener(new TagReportListener() {
                    @Override
                    public void onTagReported(ImpinjReader reader, TagReport report) {
                        if (report.getTags() != null && report.getTags().size() > 0) {
                            System.out.println("[LECTOR] " + ip + " recibió " + report.getTags().size() + " tags");
                        }
                        callback.onTagReportado(reader, report);
                    }
                });
                
                reader.applySettings(settings);
                reader.start();
                
                conectado.set(true);
                reconectando.set(false);
                intentosReconexion.set(0);
                
                safeCallback("Conectado", "Lector conectado: " + nombre);
                
            } catch (Exception e) {
                conectado.set(false);
                safeCallback("Error", "Error conectando: " + e.getMessage());
                e.printStackTrace();
                iniciarReconexion();
            }
        }).start();
    }
    
    // Método helper para llamar al callback de forma segura (headless o con JavaFX)
    private void safeCallback(String estado, String mensaje) {
        try {
            if (javafx.application.Platform.isFxApplicationThread()) {
                javafx.application.Platform.runLater(() -> {
                    callback.onEstadoCambiado(ip, estado, mensaje);
                });
            } else {
                callback.onEstadoCambiado(ip, estado, mensaje);
            }
        } catch (Exception e) {
            // Si no hay JavaFX disponible, llamar directamente
            callback.onEstadoCambiado(ip, estado, mensaje);
        }
    }
    
    private void iniciarReconexion() {
        if (reconectando.get()) {
            return; // Ya hay un proceso de reconexión activo
        }
        
        reconectando.set(true);
        
        if (hiloReconexion != null && hiloReconexion.isAlive()) {
            return;
        }
        
        hiloReconexion = new Thread(() -> {
            while (!conectado.get()) {
                boolean fueReiniciado = false;
                try {
                    int intentos = intentosReconexion.incrementAndGet();
                    
                    safeCallback("Reconectando...", 
                        "Intento " + intentos + " de reconexión a " + ip);
                    
                    // Si hemos intentado varias veces sin éxito, reiniciar el lector
                    if (intentos >= MAX_INTENTOS_SIN_REBOOT && intentos % MAX_INTENTOS_SIN_REBOOT == 0) {
                        safeCallback("Reiniciando...", 
                            "Reiniciando lector " + ip + " (intentos: " + intentos + ")");
                        
                        reiniciarLector();
                        fueReiniciado = true;
                        
                        // Esperar 2 minutos después del reboot
                        safeCallback("Esperando...", 
                            "Esperando 2 minutos después del reinicio antes de conectar...");
                        Thread.sleep(DELAY_DESPUES_REBOOT);
                        safeCallback("Conectando...", 
                            "Intentando conectar después del reinicio...");
                    } else {
                        // Intentar reconectar normalmente
                        Thread.sleep(DELAY_ENTRE_INTENTOS);
                    }
                    
                    // Intentar conectar
                    desconectarConexionesExistentes();
                    
                    long tiempoInicioConexion = System.currentTimeMillis();
                    reader.connect(ip);
                    
                    // Configurar y iniciar
                    Settings settings = reader.queryDefaultSettings();
                    settings.getReport().setMode(ReportMode.Individual);
                    settings.getReport().setIncludeAntennaPortNumber(true);
                    settings.getReport().setIncludeFirstSeenTime(true);
                    settings.getReport().setIncludeLastSeenTime(true);
                    settings.getReport().setIncludeSeenCount(true);
                    settings.getReport().setIncludePeakRssi(true);
                    settings.setReaderMode(ReaderMode.AutoSetDenseReader);
                    
                    reader.setTagReportListener(new TagReportListener() {
                        @Override
                        public void onTagReported(ImpinjReader reader, TagReport report) {
                            if (report.getTags() != null && report.getTags().size() > 0) {
                                System.out.println("[LECTOR] " + ip + " recibió " + report.getTags().size() + " tags");
                            }
                            callback.onTagReportado(reader, report);
                        }
                    });
                    
                    reader.applySettings(settings);
                    reader.start();
                    
                    // Si fue reiniciado, esperar 1 minuto adicional después de conectar
                    if (fueReiniciado) {
                        safeCallback("Esperando...", 
                            "Esperando 1 minuto después de la conexión...");
                        Thread.sleep(DELAY_DESPUES_CONEXION);
                        
                        // Verificar que la conexión sigue activa
                        if (!reader.isConnected()) {
                            throw new Exception("Conexión perdida después del reinicio");
                        }
                    }
                    
                    // Conexión exitosa
                    conectado.set(true);
                    reconectando.set(false);
                    intentosReconexion.set(0);
                    
                    safeCallback("Conectado", 
                        "Reconexión exitosa: " + nombre);
                    
                } catch (Exception e) {
                    // Error en la reconexión
                    conectado.set(false);
                    
                    // Si fue reiniciado y falló la conexión, reiniciar nuevamente
                    if (fueReiniciado) {
                        safeCallback("Error", 
                            "Conexión falló después del reinicio. Reiniciando nuevamente...");
                        // El loop continuará y reiniciará de nuevo en el próximo intento
                        intentosReconexion.set(MAX_INTENTOS_SIN_REBOOT - 1); // Forzar reinicio en próximo intento
                    } else {
                        safeCallback("Error", 
                            "Error en reconexión: " + e.getMessage() + ". Reintentando...");
                    }
                    e.printStackTrace();
                    
                    // Continuar el loop para intentar de nuevo
                }
            }
        });
        
        hiloReconexion.setDaemon(true);
        hiloReconexion.start();
    }
    
    private void desconectarConexionesExistentes() {
        ImpinjReader tempReader = new ImpinjReader();
        try {
            tempReader.connect(ip);
            tempReader.stop();
            tempReader.disconnect();
        } catch (Exception e) {
            // No había conexión o error al desconectar, continuar
        }
    }
    
    private void reiniciarLector() {
        RshellEngine rshell = null;
        try {
            rshell = new RshellEngine();
            rshell.openSecureSession(ip, rshellUser, rshellPassword, 10000);
            rshell.send("reboot");
            rshell.close();
            
            safeCallback("Reiniciado", 
                "Comando de reinicio enviado a " + ip);
            
        } catch (Exception e) {
            safeCallback("Error", 
                "Error reiniciando lector: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (rshell != null) {
                try {
                    rshell.close();
                } catch (Exception e) {
                    // Ignorar
                }
            }
        }
    }
    
    public void desconectar() {
        reconectando.set(false);
        conectado.set(false);
        
        if (hiloReconexion != null && hiloReconexion.isAlive()) {
            hiloReconexion.interrupt();
        }
        
        try {
            if (reader != null) {
                reader.stop();
                reader.disconnect();
            }
        } catch (Exception e) {
            // Ignorar errores al desconectar
        }
    }
    
    public boolean estaConectado() {
        return conectado.get();
    }
    
    public String getIp() {
        return ip;
    }
    
    public String getNombre() {
        return nombre;
    }
    
    public ImpinjReader getReader() {
        return reader;
    }
}

