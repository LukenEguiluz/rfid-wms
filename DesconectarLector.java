package com.example.sdksamples;

import com.impinj.octane.*;

/**
 * Script simple para desconectar o reiniciar el lector
 * Uso:
 *   java DesconectarLector disconnect    - Desconecta conexión LLRP
 *   java DesconectarLector reboot         - Reinicia el lector
 *   java DesconectarLector status         - Verifica estado
 */
public class DesconectarLector {

    private static String hostname = "192.168.0.108";
    private static String username = "root";
    private static String password = "impinj";

    public static void main(String[] args) {
        if (args.length == 0) {
            mostrarAyuda();
            return;
        }

        String comando = args[0].toLowerCase();

        try {
            switch (comando) {
                case "disconnect":
                case "dc":
                    desconectarLLRP();
                    break;
                case "reboot":
                case "restart":
                    reiniciarLector();
                    break;
                case "status":
                case "st":
                    verificarEstado();
                    break;
                default:
                    System.out.println("Comando desconocido: " + comando);
                    mostrarAyuda();
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void mostrarAyuda() {
        System.out.println("=== Gestión de Conexión del Lector RFID ===");
        System.out.println("IP: " + hostname);
        System.out.println();
        System.out.println("Uso:");
        System.out.println("  java DesconectarLector disconnect    - Desconecta conexión LLRP");
        System.out.println("  java DesconectarLector reboot       - Reinicia el lector");
        System.out.println("  java DesconectarLector status       - Verifica estado");
        System.out.println();
        System.out.println("Comandos cortos:");
        System.out.println("  dc      = disconnect");
        System.out.println("  restart = reboot");
        System.out.println("  st      = status");
    }

    /**
     * Desconecta una conexión LLRP activa
     */
    private static void desconectarLLRP() {
        System.out.println("--- Desconectando conexión LLRP ---");
        
        ImpinjReader reader = new ImpinjReader();
        
        try {
            System.out.println("Conectando a " + hostname + "...");
            reader.connect(hostname);
            System.out.println("✓ Conexión establecida");
            
            try {
                reader.stop();
                System.out.println("✓ Lectura detenida");
            } catch (Exception e) {
                // No había lectura activa
            }
            
            reader.disconnect();
            System.out.println("✓ Desconexión exitosa");
            System.out.println("La conexión LLRP ha sido cerrada correctamente.");
            
        } catch (OctaneSdkException ex) {
            if (ex.getMessage().contains("Failed_A_Client_Initiated_Connection_Already_Exists")) {
                System.out.println("⚠ Error: Ya existe una conexión activa desde otro cliente.");
                System.out.println("  Otra aplicación está usando el lector.");
                System.out.println("  Solución: Cierre la otra aplicación o reinicie el lector con: reboot");
            } else {
                System.out.println("Error: " + ex.getMessage());
            }
            System.exit(1);
        }
    }

    /**
     * Reinicia el lector usando RShell
     */
    private static void reiniciarLector() {
        System.out.println("--- Reiniciando Lector ---");
        System.out.println("⚠ ADVERTENCIA: El lector se reiniciará físicamente.");
        System.out.println("   Esto puede tomar 30-60 segundos.");
        System.out.println();
        
        RshellEngine rshell = null;
        
        try {
            System.out.println("Conectando vía RShell (SSH)...");
            rshell = new RshellEngine();
            rshell.openSecureSession(hostname, username, password, 10000);
            System.out.println("✓ Conexión RShell establecida");
            
            System.out.println("Enviando comando de reinicio...");
            String reply = rshell.send("reboot");
            System.out.println("Respuesta: " + reply);
            
            System.out.println("✓ Comando de reinicio enviado exitosamente");
            System.out.println();
            System.out.println("El lector se está reiniciando...");
            System.out.println("Espere 30-60 segundos antes de intentar conectarse nuevamente.");
            
        } catch (OctaneSdkException ex) {
            System.err.println("✗ Error del SDK: " + ex.getMessage());
            System.out.println();
            System.out.println("Posibles causas:");
            System.out.println("  - Credenciales incorrectas (usuario: " + username + ", contraseña: " + password + ")");
            System.out.println("  - RShell deshabilitado en el lector");
            System.out.println("  - Problema de conectividad de red");
            System.exit(1);
        } catch (Exception e) {
            System.err.println("✗ Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        } finally {
            if (rshell != null) {
                try {
                    rshell.close();
                } catch (Exception e) {
                    // Ignorar errores al cerrar
                }
            }
        }
    }

    /**
     * Verifica el estado del lector
     */
    private static void verificarEstado() {
        System.out.println("--- Verificando Estado del Lector ---");
        System.out.println("IP: " + hostname);
        System.out.println();
        
        // Verificar LLRP
        System.out.println("1. Conexión LLRP:");
        ImpinjReader reader = new ImpinjReader();
        
        try {
            reader.connect(hostname);
            System.out.println("   ✓ Disponible y conectado");
            
            Status status = reader.queryStatus();
            System.out.println("   Estado:");
            System.out.println("     - Conectado: " + status.getIsConnected());
            System.out.println("     - Leyendo tags: " + status.getIsSingulating());
            System.out.println("     - Temperatura: " + status.getTemperatureCelsius() + "°C");
            
            FeatureSet features = reader.queryFeatureSet();
            System.out.println("   Información:");
            System.out.println("     - Modelo: " + features.getModelName());
            System.out.println("     - Firmware: " + features.getFirmwareVersion());
            System.out.println("     - Antenas: " + features.getAntennaCount());
            
            reader.disconnect();
            
        } catch (OctaneSdkException ex) {
            if (ex.getMessage().contains("Failed_A_Client_Initiated_Connection_Already_Exists")) {
                System.out.println("   ⚠ Ocupada por otro cliente");
            } else {
                System.out.println("   ✗ Error: " + ex.getMessage());
            }
        }
        
        // Verificar RShell
        System.out.println("\n2. Conexión RShell:");
        RshellEngine rshell = null;
        
        try {
            rshell = new RshellEngine();
            rshell.openSecureSession(hostname, username, password, 5000);
            System.out.println("   ✓ Disponible");
            
            String reply = rshell.send("show system platform");
            System.out.println("   Respuesta recibida del lector");
            
            rshell.close();
            
        } catch (Exception e) {
            System.out.println("   ✗ Error: " + e.getMessage());
        } finally {
            if (rshell != null) {
                try {
                    rshell.close();
                } catch (Exception e) {
                    // Ignorar
                }
            }
        }
        
        System.out.println();
    }
}

