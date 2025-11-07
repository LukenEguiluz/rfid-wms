package com.warehouse.rfid;

import java.util.List;
import java.util.Map;

/**
 * Punto de entrada para modo servidor (sin GUI)
 * Evita la dependencia de JavaFX Application
 */
public class WarehouseServerMain {
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("Iniciando Warehouse Manager (modo servidor)");
        System.out.println("========================================");
        System.out.println("No hay display disponible - iniciando solo servidor API");
        
        WarehouseManager manager = new WarehouseManager();
        manager.database = new WarehouseDatabase();
        manager.database.initialize();
        
        manager.server = new WarehouseServer(manager, manager.database);
        manager.server.start();
        
        // Iniciar limpieza automática del portal (60 segundos)
        manager.iniciarLimpiezaPortal();
        
        // Reconectar lectores activos automáticamente
        System.out.println("========================================");
        System.out.println("Reconectando lectores configurados...");
        System.out.println("========================================");
        List<Map<String, Object>> lectoresConfig = manager.database.obtenerTodosLectoresConfig();
        System.out.println("Lectores encontrados en BD: " + lectoresConfig.size());
        
        for (Map<String, Object> config : lectoresConfig) {
            String ip = (String)config.get("ip");
            String nombre = (String)config.get("nombre");
            String tipo = (String)config.get("tipo");
            String inventarioId = (String)config.get("inventario_id");
            Boolean activo = (Boolean)config.get("activo");
            
            if (nombre == null || nombre.isEmpty()) {
                nombre = ip;
            }
            
            System.out.println("Lector encontrado: " + nombre + " (" + ip + ") - Tipo: " + tipo + ", Activo: " + activo);
            
            if (activo != null && activo) {
                System.out.println("  → Reconectando lector activo: " + nombre + " (" + ip + ")");
                try {
                    manager.conectarLectorDesdeAPI(ip, nombre);
                    // Esperar un poco para que se establezca la conexión antes de continuar
                    Thread.sleep(2000);
                } catch (Exception e) {
                    System.err.println("  ✗ Error reconectando lector " + ip + ": " + e.getMessage());
                }
            } else {
                System.out.println("  → Lector inactivo, no se reconecta");
            }
        }
        
        System.out.println("========================================");
        System.out.println("Reconexión de lectores completada");
        System.out.println("========================================");
        
        System.out.println("Servidor API iniciado en http://0.0.0.0:8080");
        System.out.println("Presiona Ctrl+C para detener");
        
        // Mantener el proceso vivo
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Deteniendo servidor...");
            if (manager.server != null) {
                manager.server.stop();
            }
            if (manager.database != null) {
                manager.database.close();
            }
            manager.detenerTodo();
        }));
        
        // Esperar indefinidamente
        try {
            Thread.sleep(Long.MAX_VALUE);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

