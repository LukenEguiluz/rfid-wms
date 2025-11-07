package com.warehouse.rfid;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.stream.Collectors;
import java.util.Scanner;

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
            server.createContext("/api/lectores", new LectoresHandler());
            server.createContext("/api/lectores/conectar", new ConectarLectorHandler());
            server.createContext("/api/lectores/desconectar", new DesconectarLectorHandler());
            server.createContext("/api/lectores/configurar", new ConfigurarLectorHandler());
            server.createContext("/api/inventarios", new InventariosHandler());
            server.createContext("/api/inventarios/configurar-tiempo-perdido", new ConfigurarTiempoPerdidoHandler());
            server.createContext("/api/historial", new HistorialHandler());
            server.createContext("/api/maletas/marcar", new MarcarMaletaHandler());
            server.createContext("/api/maletas/detectados", new MaletasDetectadosHandler());
            server.createContext("/api/maletas/marcar-masivo", new MarcarMaletasMasivoHandler());
            server.createContext("/api/maletas/nuevo-escaneo", new NuevoEscaneoHandler());
            
            // Habilitar CORS
            server.createContext("/", new CORSHandler());
            
            server.setExecutor(null);
            server.start();
            
            System.out.println("Servidor API iniciado en http://localhost:" + port);
            System.out.println("   Endpoints disponibles:");
            System.out.println("   - GET /api/inventario");
            System.out.println("   - GET /api/movimientos");
            System.out.println("   - GET /api/maletas");
            System.out.println("   - GET /api/estadisticas");
            System.out.println("   - GET /api/health");
            System.out.println("   - GET /api/lectores");
            System.out.println("   - POST /api/lectores/conectar");
            System.out.println("   - POST /api/lectores/desconectar");
            System.out.println("   - POST /api/lectores/configurar");
            System.out.println("   - GET /api/inventarios");
            System.out.println("   - POST /api/inventarios");
            System.out.println("   - POST /api/inventarios/configurar-tiempo-perdido");
            System.out.println("   - GET /api/historial");
            System.out.println("   - POST /api/maletas/marcar");
            System.out.println("   - GET /api/maletas/detectados");
            System.out.println("   - POST /api/maletas/marcar-masivo");
            System.out.println("   - POST /api/maletas/nuevo-escaneo");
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
    
    private void sendJsonResponse(HttpExchange exchange, String json, int statusCode) throws IOException {
        try {
            System.out.println("[sendJsonResponse] Enviando respuesta: " + json.substring(0, Math.min(150, json.length())));
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            
            byte[] responseBytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(statusCode, responseBytes.length);
            
            OutputStream os = exchange.getResponseBody();
            os.write(responseBytes);
            os.flush();
            os.close();
            System.out.println("[sendJsonResponse] Respuesta enviada exitosamente");
        } catch (Exception e) {
            System.err.println("[sendJsonResponse] ERROR: " + e.getMessage());
            e.printStackTrace();
            throw new IOException("Error enviando respuesta", e);
        }
    }
    
    private class InventarioHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                // Obtener inventario_id de query parameter
                String query = exchange.getRequestURI().getQuery();
                String inventarioId = null;
                if (query != null && query.contains("inventario_id=")) {
                    String[] params = query.split("&");
                    for (String param : params) {
                        if (param.startsWith("inventario_id=")) {
                            inventarioId = param.substring("inventario_id=".length());
                            break;
                        }
                    }
                }
                
                List<TagInfo> tags;
                if (inventarioId != null && !inventarioId.isEmpty()) {
                    // Obtener tags desde BD filtrados por inventario_id (sin duplicados)
                    System.out.println("[API] Solicitando tags para inventario_id: " + inventarioId);
                    tags = database.obtenerTagsInventario(inventarioId);
                    System.out.println("[API] Obteniendo tags del inventario " + inventarioId + ": " + tags.size() + " tags");
                } else {
                    // Si no se especifica inventario, obtener todos los tags únicos desde BD (incluyendo los sin inventario_id)
                    System.out.println("[API] Solicitando todos los tags (sin filtro de inventario)");
                    tags = database.obtenerTodosLosTags();
                    System.out.println("[API] Total de tags obtenidos: " + tags.size());
                }
                
                String json = "[" + tags.stream()
                    .map(t -> String.format(
                        "{\"epc\":\"%s\",\"lector\":\"%s\",\"antena\":%d,\"lecturas\":%d,\"primera_vez\":\"%s\",\"ultima_vez\":\"%s\",\"rssi\":%.2f,\"inventario_id\":\"%s\",\"perdido\":%s}",
                        escapeJson(t.getEpc()),
                        escapeJson(t.getLector() != null ? t.getLector() : ""),
                        t.getAntena(),
                        t.getLecturas(),
                        escapeJson(t.getPrimeraVez() != null ? t.getPrimeraVez() : ""),
                        escapeJson(t.getUltimaVez() != null ? t.getUltimaVez() : ""),
                        t.getRssi(),
                        escapeJson(t.getInventarioId() != null ? t.getInventarioId() : ""),
                        t.isPerdido() ? "true" : "false"
                    ))
                    .collect(Collectors.joining(",")) + "]";
                System.out.println("[API] Enviando " + tags.size() + " tags. JSON tiene " + json.length() + " caracteres");
                sendJsonResponse(exchange, json, 200);
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class MovimientosHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                // Obtener movimientos únicos desde BD (sin duplicados)
                List<Movimiento> movimientos = manager.getMovimientosUnicos();
                String json = "[" + movimientos.stream()
                    .map(m -> String.format(
                        "{\"tipo\":\"%s\",\"epc\":\"%s\",\"lector\":\"%s\",\"antena\":%d,\"fecha\":\"%s\",\"inventario_id\":%s}",
                        escapeJson(m.getTipo()),
                        escapeJson(m.getEpc()),
                        escapeJson(m.getLector() != null ? m.getLector() : ""),
                        m.getAntena(),
                        escapeJson(m.getFecha() != null ? m.getFecha() : ""),
                        m.getInventarioId() != null ? "\"" + escapeJson(m.getInventarioId()) + "\"" : "null"
                    ))
                    .collect(Collectors.joining(",")) + "]";
                sendJsonResponse(exchange, json, 200);
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class MaletasHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                // Obtener solo maletas que ya fueron marcadas (sin duplicados)
                List<Maleta> maletas = manager.obtenerMaletasDetectadas();
                String json = "[" + maletas.stream()
                    .map(m -> String.format(
                        "{\"epc\":\"%s\",\"estado\":\"%s\",\"lector\":\"%s\",\"fecha\":\"%s\",\"observaciones\":\"%s\",\"inventario_id\":%s}",
                        escapeJson(m.getEpc()),
                        escapeJson(m.getEstado() != null ? m.getEstado() : ""),
                        escapeJson(m.getLector() != null ? m.getLector() : ""),
                        escapeJson(m.getFecha() != null ? m.getFecha() : ""),
                        escapeJson(m.getObservaciones() != null ? m.getObservaciones() : ""),
                        m.getInventarioId() != null ? "\"" + escapeJson(m.getInventarioId()) + "\"" : "null"
                    ))
                    .collect(Collectors.joining(",")) + "]";
                sendJsonResponse(exchange, json, 200);
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class EstadisticasHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                String json = String.format(
                    "{\"totalTags\":%d,\"totalEntradas\":%d,\"totalSalidas\":%d,\"lectoresActivos\":%d}",
                    manager.getTotalTags(),
                    manager.getTotalEntradas(),
                    manager.getTotalSalidas(),
                    manager.getLectoresActivos().size()
                );
                sendJsonResponse(exchange, json, 200);
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class HealthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, "{\"status\":\"ok\",\"service\":\"Warehouse Manager API\"}", 200);
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class LectoresHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                // Obtener lectores desde la base de datos (persistencia)
                List<Map<String, Object>> lectoresConfig = database.obtenerTodosLectoresConfig();
                
                // Obtener estado actual de lectores conectados
                List<WarehouseManager.LectorInfo> lectoresActivos = manager.getLectores();
                Map<String, WarehouseManager.LectorInfo> lectoresActivosMap = new HashMap<>();
                for (WarehouseManager.LectorInfo lector : lectoresActivos) {
                    lectoresActivosMap.put(lector.getIp(), lector);
                }
                
                // Combinar configuración de BD con estado actual
                String json = "[" + lectoresConfig.stream()
                    .map(config -> {
                        String ip = (String)config.get("ip");
                        String nombre = (String)config.get("nombre");
                        String tipo = (String)config.get("tipo");
                        String inventarioId = (String)config.get("inventario_id");
                        Boolean activo = (Boolean)config.get("activo");
                        
                        // Obtener estado actual si está conectado
                        WarehouseManager.LectorInfo lectorActivo = lectoresActivosMap.get(ip);
                        String estado = lectorActivo != null ? lectorActivo.getEstado() : "Desconectado";
                        int tagsDetectados = lectorActivo != null ? lectorActivo.getTagsDetectados() : 0;
                        
                        return String.format(
                            "{\"nombre\":\"%s\",\"ip\":\"%s\",\"estado\":\"%s\",\"tagsDetectados\":%d,\"tipo\":\"%s\",\"inventarioId\":\"%s\",\"activo\":%s}",
                            escapeJson(nombre != null ? nombre : ip),
                            escapeJson(ip),
                            escapeJson(estado),
                            tagsDetectados,
                            escapeJson(tipo != null ? tipo : ""),
                            escapeJson(inventarioId != null ? inventarioId : ""),
                            activo != null && activo ? "true" : "false"
                        );
                    })
                    .collect(Collectors.joining(",")) + "]";
                sendJsonResponse(exchange, json, 200);
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class ConectarLectorHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Agregar CORS headers primero
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
                return;
            }
            
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    // Leer body del request - leer todos los bytes
                    java.io.InputStream is = exchange.getRequestBody();
                    
                    // Leer todos los bytes disponibles
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    int totalBytes = 0;
                    
                    // Leer hasta que no haya más datos
                    while ((bytesRead = is.read(buffer)) != -1) {
                        baos.write(buffer, 0, bytesRead);
                        totalBytes += bytesRead;
                    }
                    
                    // Forzar flush
                    baos.flush();
                    String bodyStr = baos.toString("UTF-8");
                    baos.close();
                    
                    // Logs para debug
                    System.err.println("=== DEBUG POST /api/lectores/conectar ===");
                    System.err.println("Body length: " + bodyStr.length());
                    System.err.println("Body content: [" + bodyStr + "]");
                    System.err.println("Body bytes: " + java.util.Arrays.toString(bodyStr.getBytes("UTF-8")));
                    
                    // Si el body está vacío, intentar leer de otra manera
                    if (bodyStr == null || bodyStr.trim().isEmpty()) {
                        System.err.println("Body vacío, intentando leer de headers...");
                        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");
                        System.err.println("Content-Type: " + contentType);
                        // Intentar leer de nuevo
                        is = exchange.getRequestBody();
                        if (is.available() > 0) {
                            baos = new java.io.ByteArrayOutputStream();
                            buffer = new byte[1024];
                            while ((bytesRead = is.read(buffer)) != -1) {
                                baos.write(buffer, 0, bytesRead);
                            }
                            bodyStr = baos.toString("UTF-8");
                            System.err.println("Body después de segundo intento: [" + bodyStr + "]");
                        }
                    }
                    
                    // Parsear JSON simple: {"ip":"192.168.0.108","nombre":"Lector 1"}
                    String ip = null;
                    String nombre = null;
                    
                    if (bodyStr != null && !bodyStr.trim().isEmpty()) {
                        ip = extractJsonValue(bodyStr, "ip");
                        nombre = extractJsonValue(bodyStr, "nombre");
                        System.err.println("IP extraída: " + ip + ", Nombre: " + nombre);
                    } else {
                        System.err.println("ERROR: Body está vacío o nulo");
                    }
                    
                    if (ip != null && !ip.isEmpty()) {
                        try {
                            manager.conectarLectorDesdeAPI(ip, nombre != null ? nombre : ip);
                            sendJsonResponse(exchange, "{\"success\":true,\"message\":\"Lector conectado\"}", 200);
                        } catch (Exception e) {
                            System.err.println("Error conectando lector: " + e.getMessage());
                            e.printStackTrace();
                            sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                        }
                    } else {
                        System.err.println("ERROR: IP requerida - bodyStr era: '" + bodyStr + "'");
                        sendJsonResponse(exchange, "{\"success\":false,\"error\":\"IP requerida. Body recibido: '" + escapeJson(bodyStr != null ? bodyStr : "null") + "'\"}", 400);
                    }
                } else if ("OPTIONS".equals(exchange.getRequestMethod())) {
                    exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                    exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
                    exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
                    exchange.sendResponseHeaders(200, -1);
                    exchange.close();
                } else {
                    sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                }
            } catch (Exception e) {
                System.err.println("Error en ConectarLectorHandler: " + e.getMessage());
                e.printStackTrace();
                try {
                    sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                } catch (Exception ex) {
                    // Si falla la respuesta, cerrar la conexión
                    exchange.close();
                }
            }
        }
    }
    
    private class DesconectarLectorHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    // Leer body del request usando BufferedReader
                    StringBuilder requestBody = new StringBuilder();
                    try (java.io.InputStream is = exchange.getRequestBody();
                         java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(is, "UTF-8"))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            requestBody.append(line);
                        }
                    }
                    
                    String bodyStr = requestBody.toString();
                    System.out.println("Desconectar - Request body: " + bodyStr);
                    
                    String ip = extractJsonValue(bodyStr, "ip");
                    
                    if (ip != null && !ip.isEmpty()) {
                        try {
                            manager.desconectarLectorDesdeAPI(ip);
                            sendJsonResponse(exchange, "{\"success\":true,\"message\":\"Lector desconectado\"}", 200);
                        } catch (Exception e) {
                            System.err.println("Error desconectando lector: " + e.getMessage());
                            e.printStackTrace();
                            sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                        }
                    } else {
                        sendJsonResponse(exchange, "{\"success\":false,\"error\":\"IP requerida\"}", 400);
                    }
                } else if ("OPTIONS".equals(exchange.getRequestMethod())) {
                    exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                    exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
                    exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
                    exchange.sendResponseHeaders(200, -1);
                    exchange.close();
                } else {
                    sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                }
            } catch (Exception e) {
                System.err.println("Error en DesconectarLectorHandler: " + e.getMessage());
                e.printStackTrace();
                try {
                    sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                } catch (Exception ex) {
                    exchange.close();
                }
            }
        }
    }
    
    private class ConfigurarLectorHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Agregar CORS headers primero
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
                return;
            }
            
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    // Leer body del request
                    java.io.InputStream is = exchange.getRequestBody();
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = is.read(buffer)) != -1) {
                        baos.write(buffer, 0, bytesRead);
                    }
                    baos.flush();
                    String bodyStr = baos.toString("UTF-8");
                    baos.close();
                    
                    // Parsear JSON: {"ip":"192.168.0.108","tipo":"INVENTARIO","inventarioId":"1","activo":true}
                    String ip = extractJsonValue(bodyStr, "ip");
                    String tipo = extractJsonValue(bodyStr, "tipo");
                    String inventarioId = extractJsonValue(bodyStr, "inventarioId");
                    String activoStr = extractJsonValue(bodyStr, "activo");
                    boolean activo = activoStr != null && (activoStr.equals("true") || activoStr.equals("1"));
                    
                    if (ip != null && !ip.isEmpty() && tipo != null && !tipo.isEmpty()) {
                        try {
                            manager.configurarLectorDesdeAPI(ip, tipo, inventarioId, activo);
                            sendJsonResponse(exchange, "{\"success\":true,\"message\":\"Lector configurado correctamente\"}", 200);
                        } catch (Exception e) {
                            System.err.println("Error configurando lector: " + e.getMessage());
                            e.printStackTrace();
                            sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                        }
                    } else {
                        sendJsonResponse(exchange, "{\"success\":false,\"error\":\"IP y tipo requeridos\"}", 400);
                    }
                } else {
                    sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                }
            } catch (Exception e) {
                System.err.println("Error en ConfigurarLectorHandler: " + e.getMessage());
                e.printStackTrace();
                try {
                    sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                } catch (Exception ex) {
                    exchange.close();
                }
            }
        }
    }
    
    private class InventariosHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Agregar CORS headers primero
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
                return;
            }
            
            try {
                if ("GET".equals(exchange.getRequestMethod())) {
                    List<Map<String, Object>> inventarios = manager.obtenerInventariosDesdeAPI();
                    String json = "[" + inventarios.stream()
                        .map(inv -> {
                            int tiempoPerdido = database.obtenerTiempoPerdidoInventario(inv.get("id").toString());
                            return String.format(
                                "{\"id\":%d,\"nombre\":\"%s\",\"descripcion\":\"%s\",\"activo\":%s,\"tiempo_perdido_minutos\":%d}",
                                inv.get("id"),
                                escapeJson((String)inv.get("nombre")),
                                escapeJson((String)inv.get("descripcion")),
                                inv.get("activo"),
                                tiempoPerdido
                            );
                        })
                        .collect(Collectors.joining(",")) + "]";
                    sendJsonResponse(exchange, json, 200);
                } else if ("POST".equals(exchange.getRequestMethod())) {
                    // Leer body del request
                    java.io.InputStream is = exchange.getRequestBody();
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = is.read(buffer)) != -1) {
                        baos.write(buffer, 0, bytesRead);
                    }
                    baos.flush();
                    String bodyStr = baos.toString("UTF-8");
                    baos.close();
                    
                    // Parsear JSON: {"nombre":"Inventario Principal","descripcion":"Descripción"}
                    String nombre = extractJsonValue(bodyStr, "nombre");
                    String descripcion = extractJsonValue(bodyStr, "descripcion");
                    
                    if (nombre != null && !nombre.isEmpty()) {
                        try {
                            manager.crearInventarioDesdeAPI(nombre, descripcion != null ? descripcion : "");
                            sendJsonResponse(exchange, "{\"success\":true,\"message\":\"Inventario creado correctamente\"}", 200);
                        } catch (Exception e) {
                            System.err.println("Error creando inventario: " + e.getMessage());
                            e.printStackTrace();
                            sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                        }
                    } else {
                        sendJsonResponse(exchange, "{\"success\":false,\"error\":\"Nombre requerido\"}", 400);
                    }
                } else {
                    sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                }
            } catch (Exception e) {
                System.err.println("Error en InventariosHandler: " + e.getMessage());
                e.printStackTrace();
                try {
                    sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                } catch (Exception ex) {
                    exchange.close();
                }
            }
        }
    }
    
    private class ConfigurarTiempoPerdidoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // CORS headers
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
                return;
            }
            
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    // Leer body
                    java.io.InputStream is = exchange.getRequestBody();
                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                    byte[] buffer = new byte[8192];
                    int bytesRead;
                    while ((bytesRead = is.read(buffer)) != -1) {
                        baos.write(buffer, 0, bytesRead);
                    }
                    baos.flush();
                    String bodyStr = baos.toString("UTF-8");
                    baos.close();
                    
                    String inventarioId = extractJsonValue(bodyStr, "inventario_id");
                    String minutosStr = extractJsonValue(bodyStr, "minutos");
                    
                    if (inventarioId != null && minutosStr != null) {
                        try {
                            int minutos = Integer.parseInt(minutosStr);
                            database.guardarTiempoPerdidoInventario(inventarioId, minutos);
                            sendJsonResponse(exchange, "{\"success\":true,\"message\":\"Tiempo de pérdida configurado: " + minutos + " minutos\"}", 200);
                        } catch (NumberFormatException e) {
                            sendJsonResponse(exchange, "{\"error\":\"Minutos debe ser un número\"}", 400);
                        }
                    } else {
                        sendJsonResponse(exchange, "{\"error\":\"inventario_id y minutos requeridos\"}", 400);
                    }
                } else {
                    sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
                }
            } catch (Exception e) {
                sendJsonResponse(exchange, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                e.printStackTrace();
            }
        }
    }
    
    private class HistorialHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                String query = exchange.getRequestURI().getQuery();
                int limite = 1000; // Default
                if (query != null && query.contains("limite=")) {
                    try {
                        String limiteStr = query.substring(query.indexOf("limite=") + 7);
                        if (limiteStr.contains("&")) {
                            limiteStr = limiteStr.substring(0, limiteStr.indexOf("&"));
                        }
                        limite = Integer.parseInt(limiteStr);
                    } catch (NumberFormatException e) {
                        // Usar default
                    }
                }
                
                List<Map<String, Object>> historial = database.obtenerHistorial(limite);
                String json = "[" + historial.stream()
                    .map(h -> String.format(
                        "{\"id\":%d,\"tipo_evento\":\"%s\",\"epc\":\"%s\",\"inventario_id\":\"%s\",\"lector\":\"%s\",\"antena\":%s,\"estado_anterior\":\"%s\",\"estado_nuevo\":\"%s\",\"observaciones\":\"%s\",\"fecha\":\"%s\"}",
                        h.get("id"),
                        escapeJson((String)h.get("tipo_evento")),
                        escapeJson((String)h.get("epc")),
                        escapeJson(h.get("inventario_id") != null ? (String)h.get("inventario_id") : ""),
                        escapeJson(h.get("lector") != null ? (String)h.get("lector") : ""),
                        h.get("antena") != null ? h.get("antena").toString() : "null",
                        escapeJson(h.get("estado_anterior") != null ? (String)h.get("estado_anterior") : ""),
                        escapeJson(h.get("estado_nuevo") != null ? (String)h.get("estado_nuevo") : ""),
                        escapeJson(h.get("observaciones") != null ? (String)h.get("observaciones") : ""),
                        escapeJson((String)h.get("fecha"))
                    ))
                    .collect(Collectors.joining(",")) + "]";
                sendJsonResponse(exchange, json, 200);
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class MarcarMaletaHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
                return;
            }
            
            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    Scanner scanner = new Scanner(exchange.getRequestBody()).useDelimiter("\\A");
                    String requestBody = scanner.hasNext() ? scanner.next() : "";
                    scanner.close();
                    
                    String epc = extractJsonValue(requestBody, "epc");
                    String tipo = extractJsonValue(requestBody, "tipo"); // ENTRADA o SALIDA
                    String lector = extractJsonValue(requestBody, "lector");
                    
                    if (epc != null && tipo != null && (tipo.equals("ENTRADA") || tipo.equals("SALIDA"))) {
                        manager.marcarMaletaEntradaSalida(epc, tipo, lector);
                        sendJsonResponse(exchange, "{\"success\":true,\"message\":\"Maleta marcada como " + tipo + "\"}", 200);
                    } else {
                        sendJsonResponse(exchange, "{\"success\":false,\"error\":\"EPC y tipo (ENTRADA/SALIDA) requeridos\"}", 400);
                    }
                } catch (Exception e) {
                    System.err.println("Error marcando maleta: " + e.getMessage());
                    e.printStackTrace();
                    sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                }
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class MaletasDetectadosHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equals(exchange.getRequestMethod())) {
                List<Map<String, String>> tags = manager.obtenerTagsMaletasDetectados();
                String json = "[" + tags.stream()
                    .map(t -> String.format(
                        "{\"epc\":\"%s\",\"lector\":\"%s\"}",
                        escapeJson(t.get("epc")),
                        escapeJson(t.get("lector"))
                    ))
                    .collect(Collectors.joining(",")) + "]";
                sendJsonResponse(exchange, json, 200);
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class MarcarMaletasMasivoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
                return;
            }
            
            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    Scanner scanner = new Scanner(exchange.getRequestBody()).useDelimiter("\\A");
                    String requestBody = scanner.hasNext() ? scanner.next() : "";
                    scanner.close();
                    
                    String tipo = extractJsonValue(requestBody, "tipo"); // ENTRADA o SALIDA
                    String lector = extractJsonValue(requestBody, "lector");
                    
                    if (tipo != null && (tipo.equals("ENTRADA") || tipo.equals("SALIDA"))) {
                        int procesados = manager.marcarMaletasMasivamente(tipo, lector);
                        sendJsonResponse(exchange, "{\"success\":true,\"message\":\"" + procesados + " maletas marcadas como " + tipo + "\",\"procesados\":" + procesados + "}", 200);
                    } else {
                        sendJsonResponse(exchange, "{\"success\":false,\"error\":\"Tipo (ENTRADA/SALIDA) requerido\"}", 400);
                    }
                } catch (Exception e) {
                    System.err.println("Error marcando maletas masivamente: " + e.getMessage());
                    e.printStackTrace();
                    sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                }
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
        }
    }
    
    private class NuevoEscaneoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            
            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                exchange.close();
                return;
            }
            
            if ("POST".equals(exchange.getRequestMethod())) {
                try {
                    manager.limpiarTagsMaletasDetectados();
                    sendJsonResponse(exchange, "{\"success\":true,\"message\":\"Nuevo escaneo iniciado\"}", 200);
                } catch (Exception e) {
                    System.err.println("Error iniciando nuevo escaneo: " + e.getMessage());
                    e.printStackTrace();
                    sendJsonResponse(exchange, "{\"success\":false,\"error\":\"" + escapeJson(e.getMessage()) + "\"}", 500);
                }
            } else {
                sendJsonResponse(exchange, "{\"error\":\"Method not allowed\"}", 405);
            }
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
                exchange.sendResponseHeaders(404, -1);
            }
            exchange.close();
        }
    }
    
    private String escapeJson(String str) {
        if (str == null) return "";
        return str.replace("\\", "\\\\")
                 .replace("\"", "\\\"")
                 .replace("\n", "\\n")
                 .replace("\r", "\\r")
                 .replace("\t", "\\t");
    }
    
    private String extractJsonValue(String json, String key) {
        try {
            String searchKey = "\"" + key + "\"";
            int keyIndex = json.indexOf(searchKey);
            if (keyIndex == -1) return null;
            
            int valueStart = json.indexOf(":", keyIndex) + 1;
            while (valueStart < json.length() && Character.isWhitespace(json.charAt(valueStart))) {
                valueStart++;
            }
            
            if (valueStart >= json.length()) return null;
            
            char quote = json.charAt(valueStart);
            if (quote == '"') {
                int valueEnd = json.indexOf("\"", valueStart + 1);
                if (valueEnd == -1) return null;
                return json.substring(valueStart + 1, valueEnd);
            } else {
                int valueEnd = valueStart;
                while (valueEnd < json.length() && json.charAt(valueEnd) != ',' && json.charAt(valueEnd) != '}') {
                    valueEnd++;
                }
                return json.substring(valueStart, valueEnd).trim().replace("\"", "");
            }
        } catch (Exception e) {
            return null;
        }
    }
}
