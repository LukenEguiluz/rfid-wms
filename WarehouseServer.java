package com.warehouse.rfid;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Servidor HTTP embebido para API REST
 * Expone endpoints para que la webapp acceda a los datos
 */
public class WarehouseServer {
    private HttpServer server;
    private WarehouseManager manager;
    private WarehouseDatabase database;
    private int port = 8080;
    
    public WarehouseServer(WarehouseManager manager, WarehouseDatabase database) {
        this.manager = manager;
        this.database = database;
    }
    
    public void start() {
        try {
            server = HttpServer.create(new InetSocketAddress(port), 0);
            
            // Endpoints
            server.createContext("/api/inventario", new InventarioHandler());
            server.createContext("/api/movimientos", new MovimientosHandler());
            server.createContext("/api/maletas", new MaletasHandler());
            server.createContext("/api/estadisticas", new EstadisticasHandler());
            server.createContext("/api/health", new HealthHandler());
            
            // Habilitar CORS
            server.createContext("/", new CORSHandler());
            
            server.setExecutor(null);
            server.start();
            
            System.out.println("🌐 Servidor API iniciado en http://localhost:" + port);
            System.out.println("   Endpoints disponibles:");
            System.out.println("   - GET /api/inventario");
            System.out.println("   - GET /api/movimientos");
            System.out.println("   - GET /api/maletas");
            System.out.println("   - GET /api/estadisticas");
            System.out.println("   - GET /api/health");
            
        } catch (IOException e) {
            System.err.println("Error iniciando servidor: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public void stop() {
        if (server != null) {
            server.stop(0);
            System.out.println("Servidor API detenido");
        }
    }
    
    private void sendResponse(HttpExchange exchange, String response, int statusCode) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        
        byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, responseBytes.length);
        
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(responseBytes);
        }
    }
    
    private class InventarioHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                List<TagInfo> inventario = manager.getInventario();
                
                String json = inventario.stream()
                    .map(tag -> String.format(
                        "{\"epc\":\"%s\",\"lector\":\"%s\",\"antena\":%d,\"lecturas\":%d,\"primeraVez\":\"%s\",\"ultimaVez\":\"%s\",\"rssi\":%.2f}",
                        tag.getEpc(), tag.getLector(), tag.getAntena(), tag.getLecturas(),
                        tag.getPrimeraVez(), tag.getUltimaVez(), tag.getRssi()
                    ))
                    .collect(Collectors.joining(",", "[", "]"));
                
                sendResponse(exchange, json, 200);
            } else {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class MovimientosHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                List<Movimiento> movimientos = manager.getMovimientos();
                
                String json = movimientos.stream()
                    .map(mov -> String.format(
                        "{\"tipo\":\"%s\",\"epc\":\"%s\",\"lector\":\"%s\",\"antena\":%d,\"fecha\":\"%s\"}",
                        mov.getTipo(), mov.getEpc(), mov.getLector(), mov.getAntena(), mov.getFecha()
                    ))
                    .collect(Collectors.joining(",", "[", "]"));
                
                sendResponse(exchange, json, 200);
            } else {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class MaletasHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                List<Maleta> maletas = manager.getMaletas();
                
                String json = maletas.stream()
                    .map(mal -> String.format(
                        "{\"epc\":\"%s\",\"estado\":\"%s\",\"lector\":\"%s\",\"fecha\":\"%s\",\"observaciones\":\"%s\"}",
                        mal.getEpc(), mal.getEstado(), mal.getLector(), mal.getFecha(), mal.getObservaciones()
                    ))
                    .collect(Collectors.joining(",", "[", "]"));
                
                sendResponse(exchange, json, 200);
            } else {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class EstadisticasHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                String json = String.format(
                    "{\"totalTags\":%d,\"totalEntradas\":%d,\"totalSalidas\":%d,\"inventario\":%d,\"movimientos\":%d}",
                    manager.getTotalTags(),
                    manager.getTotalEntradas(),
                    manager.getTotalSalidas(),
                    manager.getInventario().size(),
                    manager.getMovimientos().size()
                );
                
                sendResponse(exchange, json, 200);
            } else {
                sendResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class HealthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String json = "{\"status\":\"ok\",\"service\":\"Warehouse Manager API\"}";
            sendResponse(exchange, json, 200);
        }
    }
    
    private class CORSHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
                exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
                exchange.sendResponseHeaders(200, -1);
            } else {
                sendResponse(exchange, "{\"message\":\"Warehouse Manager API\"}", 200);
            }
        }
    }
}

