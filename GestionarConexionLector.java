package com.example.sdksamples;

import com.impinj.octane.*;

import java.util.Scanner;

/**
 * Script para gestionar conexiones del lector RFID
 * Permite desconectar conexiones LLRP y hacer reboot del lector
 * IP: 192.168.0.108
 */
public class GestionarConexionLector {

    private static String hostname = "192.168.0.108";
    private static String username = "root";
    private static String password = "impinj";

    public static void main(String[] args) {
        System.out.println("=== Gestión de Conexión del Lector RFID ===");
        System.out.println("IP: " + hostname);
        System.out.println();

        Scanner scanner = new Scanner(System.in);
        
        while (true) {
            System.out.println("Opciones disponibles:");
            System.out.println("1. Desconectar conexión LLRP (si está conectada)");
            System.out.println("2. Reiniciar el lector (reboot)");
            System.out.println("3. Verificar estado del lector");
            System.out.println("4. Cerrar todas las conexiones y salir");
            System.out.println("0. Salir");
            System.out.print("\nSeleccione una opción: ");
            
            int opcion = scanner.nextInt();
            scanner.nextLine(); // Consumir el salto de línea
            
            try {
                switch (opcion) {
                    case 1:
                        desconectarLLRP();
                        break;
                    case 2:
                        reiniciarLector();
                        break;
                    case 3:
                        verificarEstado();
                        break;
                    case 4:
                        cerrarTodo();
                        return;
                    case 0:
                        System.out.println("Saliendo...");
                        return;
                    default:
                        System.out.println("Opción inválida. Intente nuevamente.");
                }
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                e.printStackTrace();
            }
            
            System.out.println();
        }
    }

    /**
     * Intenta desconectar una conexión LLRP activa
     */
    private static void desconectarLLRP() {
        System.out.println("\n--- Desconectando conexión LLRP ---");
        
        ImpinjReader reader = new ImpinjReader();
        
        try {
            // Intentar conectar primero
            System.out.println("Intentando conectar para luego desconectar...");
            reader.connect(hostname);
            System.out.println("✓ Conexión establecida");
            
            // Detener lectura si está activa
            try {
                reader.stop();
                System.out.println("✓ Lectura detenida");
            } catch (Exception e) {
                System.out.println("  (No había lectura activa)");
            }
            
            // Desconectar
            reader.disconnect();
            System.out.println("✓ Desconexión exitosa");
            System.out.println("La conexión LLRP ha sido cerrada.");
            
        } catch (OctaneSdkException ex) {
            if (ex.getMessage().contains("Failed_A_Client_Initiated_Connection_Already_Exists")) {
                System.out.println("⚠ Error: Ya existe una conexión activa desde otro cliente.");
                System.out.println("  Esto significa que otra aplicación está usando el lector.");
                System.out.println("  Solución:");
                System.out.println("    - Cierre la otra aplicación");
                System.out.println("    - O use la opción 2 para reiniciar el lector");
            } else {
                System.out.println("Error al desconectar: " + ex.getMessage());
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /**
     * Reinicia el lector usando RShell
     */
    private static void reiniciarLector() {
        System.out.println("\n--- Reiniciando Lector ---");
        System.out.println("⚠ ADVERTENCIA: Esto reiniciará el lector físicamente.");
        System.out.print("¿Está seguro? (s/n): ");
        
        Scanner scanner = new Scanner(System.in);
        String confirmacion = scanner.nextLine().toLowerCase();
        
        if (!confirmacion.equals("s") && !confirmacion.equals("si")) {
            System.out.println("Operación cancelada.");
            return;
        }
        
        RshellEngine rshell = null;
        
        try {
            System.out.println("Conectando vía RShell (SSH)...");
            rshell = new RshellEngine();
            rshell.openSecureSession(hostname, username, password, 10000);
            System.out.println("✓ Conexión RShell establecida");
            
            System.out.println("Enviando comando de reinicio...");
            String reply = rshell.send("reboot");
            System.out.println("Respuesta del lector:");
            System.out.println(reply);
            
            System.out.println("✓ Comando de reinicio enviado");
            System.out.println("El lector se reiniciará en unos segundos...");
            System.out.println("Espere aproximadamente 30-60 segundos antes de intentar conectarse nuevamente.");
            
        } catch (OctaneSdkException ex) {
            System.err.println("Error del SDK: " + ex.getMessage());
            System.out.println("\nPosibles causas:");
            System.out.println("  - Credenciales incorrectas (usuario: " + username + ", contraseña: " + password + ")");
            System.out.println("  - RShell deshabilitado en el lector");
            System.out.println("  - Problema de conectividad");
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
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
        System.out.println("\n--- Verificando Estado del Lector ---");
        
        // Intentar conexión LLRP
        System.out.println("1. Verificando conexión LLRP...");
        ImpinjReader reader = new ImpinjReader();
        
        try {
            reader.connect(hostname);
            System.out.println("   ✓ Conexión LLRP: Disponible");
            
            Status status = reader.queryStatus();
            System.out.println("   Estado:");
            System.out.println("     - Conectado: " + status.getIsConnected());
            System.out.println("     - Leyendo tags: " + status.getIsSingulating());
            System.out.println("     - Temperatura: " + status.getTemperatureCelsius() + "°C");
            
            FeatureSet features = reader.queryFeatureSet();
            System.out.println("   Información del lector:");
            System.out.println("     - Modelo: " + features.getModelName());
            System.out.println("     - Firmware: " + features.getFirmwareVersion());
            System.out.println("     - Antenas: " + features.getAntennaCount());
            
            reader.disconnect();
            
        } catch (OctaneSdkException ex) {
            if (ex.getMessage().contains("Failed_A_Client_Initiated_Connection_Already_Exists")) {
                System.out.println("   ⚠ Conexión LLRP: Ocupada por otro cliente");
            } else {
                System.out.println("   ✗ Conexión LLRP: Error - " + ex.getMessage());
            }
        }
        
        // Verificar RShell
        System.out.println("\n2. Verificando conexión RShell...");
        RshellEngine rshell = null;
        
        try {
            rshell = new RshellEngine();
            rshell.openSecureSession(hostname, username, password, 5000);
            System.out.println("   ✓ Conexión RShell: Disponible");
            
            String reply = rshell.send("show system platform");
            System.out.println("   Respuesta del lector recibida");
            
            rshell.close();
            
        } catch (OctaneSdkException ex) {
            System.out.println("   ✗ Conexión RShell: Error - " + ex.getMessage());
        } catch (Exception e) {
            System.out.println("   ✗ Conexión RShell: Error - " + e.getMessage());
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

    /**
     * Cierra todas las conexiones
     */
    private static void cerrarTodo() {
        System.out.println("\n--- Cerrando Todas las Conexiones ---");
        
        ImpinjReader reader = new ImpinjReader();
        
        try {
            reader.connect(hostname);
            reader.stop();
            reader.disconnect();
            System.out.println("✓ Conexiones cerradas");
        } catch (Exception e) {
            System.out.println("No había conexiones activas para cerrar");
        }
    }
}

