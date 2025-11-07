package com.warehouse.rfid;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Base de datos para almacenar información del warehouse
 * Usa PostgreSQL
 */
public class WarehouseDatabase {
    private Connection connection;
    private String dbUrl;
    private String dbUser;
    private String dbPassword;
    
    public WarehouseDatabase() {
        // Obtener configuración de variables de entorno o usar valores por defecto
        String dbHost = System.getenv().getOrDefault("DB_HOST", "postgres");
        String dbPort = System.getenv().getOrDefault("DB_PORT", "5432");
        String dbName = System.getenv().getOrDefault("DB_NAME", "warehouse");
        dbUser = System.getenv().getOrDefault("DB_USER", "warehouse_user");
        dbPassword = System.getenv().getOrDefault("DB_PASSWORD", "warehouse_pass");
        
        dbUrl = "jdbc:postgresql://" + dbHost + ":" + dbPort + "/" + dbName;
    }
    
    public void initialize() {
        try {
            // Cargar driver PostgreSQL
            Class.forName("org.postgresql.Driver");
            
            // Intentar conexión con reintentos
            int maxRetries = 5;
            int retryDelay = 2000; // 2 segundos
            
            for (int i = 0; i < maxRetries; i++) {
                try {
                    connection = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
                    System.out.println("Conectado a PostgreSQL: " + dbUrl);
                    break;
                } catch (SQLException e) {
                    if (i < maxRetries - 1) {
                        System.out.println("Esperando conexión a PostgreSQL... (intento " + (i + 1) + "/" + maxRetries + ")");
                        Thread.sleep(retryDelay);
                    } else {
                        throw e;
                    }
                }
            }
            
            // Crear tablas
            crearTablas();
            
            System.out.println("Base de datos inicializada correctamente");
        } catch (Exception e) {
            System.err.println("Error inicializando base de datos: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void crearTablas() throws SQLException {
        String sqlTags = "CREATE TABLE IF NOT EXISTS tags (" +
                "epc VARCHAR(255) PRIMARY KEY, " +
                "lector VARCHAR(255), " +
                "antena INTEGER, " +
                "lecturas INTEGER DEFAULT 0, " +
                "primera_vez TIMESTAMP, " +
                "ultima_vez TIMESTAMP, " +
                "rssi DOUBLE PRECISION, " +
                "inventario_id VARCHAR(255), " +
                "estado_perdido BOOLEAN DEFAULT false, " +
                "fecha_perdido TIMESTAMP, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        
        String sqlMovimientos = "CREATE TABLE IF NOT EXISTS movimientos (" +
                "id SERIAL PRIMARY KEY, " +
                "tipo VARCHAR(50) NOT NULL, " +
                "epc VARCHAR(255) NOT NULL, " +
                "lector VARCHAR(255), " +
                "antena INTEGER, " +
                "inventario_id VARCHAR(255), " +
                "fecha TIMESTAMP NOT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        
        String sqlMaletas = "CREATE TABLE IF NOT EXISTS maletas (" +
                "id SERIAL PRIMARY KEY, " +
                "epc VARCHAR(255) NOT NULL, " +
                "estado VARCHAR(50), " +
                "lector VARCHAR(255), " +
                "inventario_id VARCHAR(255), " +
                "fecha TIMESTAMP, " +
                "observaciones TEXT, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        
        String sqlLectoresConfig = "CREATE TABLE IF NOT EXISTS lectores_config (" +
                "id SERIAL PRIMARY KEY, " +
                "ip VARCHAR(255) NOT NULL UNIQUE, " +
                "nombre VARCHAR(255), " +
                "tipo VARCHAR(50) NOT NULL, " +
                "inventario_id VARCHAR(255), " +
                "activo BOOLEAN DEFAULT false, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        
        String sqlInventarios = "CREATE TABLE IF NOT EXISTS inventarios (" +
                "id SERIAL PRIMARY KEY, " +
                "nombre VARCHAR(255) NOT NULL UNIQUE, " +
                "descripcion TEXT, " +
                "activo BOOLEAN DEFAULT true, " +
                "tiempo_perdido_minutos INTEGER DEFAULT 30, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        
        String sqlHistorial = "CREATE TABLE IF NOT EXISTS historial (" +
                "id SERIAL PRIMARY KEY, " +
                "tipo_evento VARCHAR(50) NOT NULL, " +
                "epc VARCHAR(255) NOT NULL, " +
                "inventario_id VARCHAR(255), " +
                "lector VARCHAR(255), " +
                "antena INTEGER, " +
                "estado_anterior VARCHAR(255), " +
                "estado_nuevo VARCHAR(255), " +
                "observaciones TEXT, " +
                "fecha TIMESTAMP NOT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sqlTags);
            stmt.execute(sqlMovimientos);
            stmt.execute(sqlMaletas);
            stmt.execute(sqlLectoresConfig);
            stmt.execute(sqlInventarios);
            stmt.execute(sqlHistorial);
            
            // Agregar columna tiempo_perdido_minutos si no existe (para tablas ya creadas)
            try {
                stmt.execute("ALTER TABLE inventarios ADD COLUMN tiempo_perdido_minutos INTEGER DEFAULT 30");
                System.out.println("Columna tiempo_perdido_minutos agregada a inventarios");
            } catch (SQLException e) {
                // Columna ya existe, continuar
            }
            
            // Agregar columnas a tags si no existen (para tablas ya creadas)
            try {
                stmt.execute("ALTER TABLE tags ADD COLUMN inventario_id VARCHAR(255)");
                System.out.println("Columna inventario_id agregada a tags");
            } catch (SQLException e) {
                // Columna ya existe, continuar
            }
            
            // Agregar columna inventario_id a movimientos si no existe
            try {
                stmt.execute("ALTER TABLE movimientos ADD COLUMN inventario_id VARCHAR(255)");
                System.out.println("Columna inventario_id agregada a movimientos");
            } catch (SQLException e) {
                // Columna ya existe, continuar
            }
            
            // Agregar columna inventario_id a maletas si no existe
            try {
                stmt.execute("ALTER TABLE maletas ADD COLUMN inventario_id VARCHAR(255)");
                System.out.println("Columna inventario_id agregada a maletas");
            } catch (SQLException e) {
                // Columna ya existe, continuar
            }
            try {
                stmt.execute("ALTER TABLE tags ADD COLUMN estado_perdido BOOLEAN DEFAULT false");
                System.out.println("Columna estado_perdido agregada a tags");
            } catch (SQLException e) {
                // Columna ya existe, continuar
            }
            try {
                stmt.execute("ALTER TABLE tags ADD COLUMN fecha_perdido TIMESTAMP");
                System.out.println("Columna fecha_perdido agregada a tags");
            } catch (SQLException e) {
                // Columna ya existe, continuar
            }
            
            // Crear índice para historial por fecha y EPC
            try {
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_historial_fecha ON historial(fecha DESC)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_historial_epc ON historial(epc)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_historial_tipo ON historial(tipo_evento)");
            } catch (SQLException e) {
                // Índices ya existen, continuar
            }
            
            System.out.println("Tablas creadas/verificadas correctamente");
        }
    }
    
    public void guardarTag(TagInfo tag) {
        String sql = "INSERT INTO tags (epc, lector, antena, lecturas, primera_vez, ultima_vez, rssi, inventario_id, estado_perdido) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, false) " +
                "ON CONFLICT (epc) DO UPDATE SET " +
                "lector = EXCLUDED.lector, " +
                "antena = EXCLUDED.antena, " +
                "lecturas = EXCLUDED.lecturas, " +
                "ultima_vez = EXCLUDED.ultima_vez, " +
                "rssi = EXCLUDED.rssi, " +
                "inventario_id = COALESCE(EXCLUDED.inventario_id, tags.inventario_id), " +
                "estado_perdido = false, " +
                "fecha_perdido = NULL";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, tag.getEpc());
            pstmt.setString(2, tag.getLector());
            pstmt.setInt(3, tag.getAntena());
            pstmt.setInt(4, tag.getLecturas());
            // Convertir timestamps
            if (tag.getPrimeraVez() != null && !tag.getPrimeraVez().isEmpty()) {
                pstmt.setTimestamp(5, java.sql.Timestamp.valueOf(tag.getPrimeraVez()));
            } else {
                pstmt.setTimestamp(5, new java.sql.Timestamp(System.currentTimeMillis()));
            }
            if (tag.getUltimaVez() != null && !tag.getUltimaVez().isEmpty()) {
                pstmt.setTimestamp(6, java.sql.Timestamp.valueOf(tag.getUltimaVez()));
            } else {
                pstmt.setTimestamp(6, new java.sql.Timestamp(System.currentTimeMillis()));
            }
            pstmt.setDouble(7, tag.getRssi());
            pstmt.setString(8, tag.getInventarioId());
            int rows = pstmt.executeUpdate();
            System.out.println("[DB] Tag guardado/actualizado en BD: " + tag.getEpc() + " (filas afectadas: " + rows + ")");
        } catch (SQLException e) {
            System.err.println("[DB] Error guardando tag " + tag.getEpc() + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Obtener tags de un inventario específico (sin duplicados)
    public List<TagInfo> obtenerTagsInventario(String inventarioId) {
        List<TagInfo> tags = new ArrayList<>();
        
        try {
            // Primero marcar tags como perdidos si aplica
            int tiempoPerdido = obtenerTiempoPerdidoInventario(inventarioId);
            marcarTagsPerdidos(inventarioId, tiempoPerdido);
            
            // Luego obtener tags únicos (DISTINCT ON solo funciona en PostgreSQL)
            // Usar COALESCE para manejar NULL en inventario_id
            String sql = "SELECT DISTINCT ON (epc) epc, lector, antena, lecturas, primera_vez, ultima_vez, rssi, inventario_id, estado_perdido " +
                    "FROM tags " +
                    "WHERE inventario_id = ? " +
                    "ORDER BY epc, ultima_vez DESC NULLS LAST";
            
            System.out.println("[DB] Consultando tags para inventario_id: " + inventarioId);
            
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setString(1, inventarioId);
                ResultSet rs = pstmt.executeQuery();
                
                int count = 0;
                while (rs.next()) {
                    TagInfo tag = new TagInfo(
                        rs.getString("epc"),
                        rs.getString("lector"),
                        rs.getInt("antena"),
                        rs.getInt("lecturas"),
                        rs.getTimestamp("primera_vez") != null ? rs.getTimestamp("primera_vez").toString() : null,
                        rs.getTimestamp("ultima_vez") != null ? rs.getTimestamp("ultima_vez").toString() : null,
                        rs.getDouble("rssi"),
                        rs.getString("inventario_id"),
                        rs.getBoolean("estado_perdido")
                    );
                    tags.add(tag);
                    count++;
                }
                System.out.println("[DB] Tags encontrados para inventario " + inventarioId + ": " + count);
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error obteniendo tags del inventario " + inventarioId + ": " + e.getMessage());
            e.printStackTrace();
        }
        return tags;
    }
    
    // Obtener todos los tags (sin filtrar por inventario)
    public List<TagInfo> obtenerTodosLosTags() {
        List<TagInfo> tags = new ArrayList<>();
        
        try {
            // Obtener todos los tags únicos (DISTINCT ON solo funciona en PostgreSQL)
            String sql = "SELECT DISTINCT ON (epc) epc, lector, antena, lecturas, primera_vez, ultima_vez, rssi, inventario_id, estado_perdido " +
                    "FROM tags " +
                    "ORDER BY epc, ultima_vez DESC NULLS LAST";
            
            System.out.println("[DB] Consultando todos los tags");
            
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                ResultSet rs = pstmt.executeQuery();
                
                int count = 0;
                while (rs.next()) {
                    TagInfo tag = new TagInfo(
                        rs.getString("epc"),
                        rs.getString("lector"),
                        rs.getInt("antena"),
                        rs.getInt("lecturas"),
                        rs.getTimestamp("primera_vez") != null ? rs.getTimestamp("primera_vez").toString() : null,
                        rs.getTimestamp("ultima_vez") != null ? rs.getTimestamp("ultima_vez").toString() : null,
                        rs.getDouble("rssi"),
                        rs.getString("inventario_id"),
                        rs.getBoolean("estado_perdido")
                    );
                    tags.add(tag);
                    count++;
                }
                System.out.println("[DB] Total de tags encontrados: " + count);
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error obteniendo todos los tags: " + e.getMessage());
            e.printStackTrace();
        }
        return tags;
    }
    
    // Marcar tags como perdidos después de X minutos sin detectar
    public void marcarTagsPerdidos(String inventarioId, int minutosSinDetectar) {
        String sql = "UPDATE tags " +
                "SET estado_perdido = true, fecha_perdido = CURRENT_TIMESTAMP " +
                "WHERE inventario_id = ? " +
                "AND estado_perdido = false " +
                "AND (ultima_vez < NOW() - INTERVAL '" + minutosSinDetectar + " minutes' OR ultima_vez IS NULL)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, inventarioId);
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                System.out.println("[DB] " + rows + " tags marcados como perdidos para inventario " + inventarioId);
            }
        } catch (SQLException e) {
            // Ignorar errores si no hay tags con ese inventario_id
            if (!e.getMessage().contains("does not exist")) {
                System.err.println("[DB] Error marcando tags como perdidos: " + e.getMessage());
            }
        }
    }
    
    // Guardar configuración de tiempo de pérdida para un inventario
    public void guardarTiempoPerdidoInventario(String inventarioId, int minutos) {
        // Actualizar tabla inventarios para agregar campo tiempo_perdido_minutos
        String alterSql = "ALTER TABLE inventarios ADD COLUMN IF NOT EXISTS tiempo_perdido_minutos INTEGER DEFAULT 30";
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(alterSql);
        } catch (SQLException e) {
            // Columna ya existe, continuar
        }
        
        String sql = "UPDATE inventarios SET tiempo_perdido_minutos = ? WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, minutos);
            // Convertir string a integer para la comparación
            try {
                int id = Integer.parseInt(inventarioId);
                pstmt.setInt(2, id);
            } catch (NumberFormatException e) {
                System.err.println("[DB] Error: inventarioId no es un número válido: " + inventarioId);
                return;
            }
            int rows = pstmt.executeUpdate();
            System.out.println("[DB] Tiempo de pérdida actualizado para inventario " + inventarioId + ": " + minutos + " minutos (filas afectadas: " + rows + ")");
        } catch (SQLException e) {
            System.err.println("[DB] Error guardando tiempo de pérdida: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Obtener tiempo de pérdida configurado para un inventario
    public int obtenerTiempoPerdidoInventario(String inventarioId) {
        String sql = "SELECT tiempo_perdido_minutos FROM inventarios WHERE id = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            // Convertir string a integer para la comparación
            try {
                int id = Integer.parseInt(inventarioId);
                pstmt.setInt(1, id);
            } catch (NumberFormatException e) {
                System.err.println("[DB] Error: inventarioId no es un número válido: " + inventarioId);
                return 30;
            }
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                int tiempo = rs.getInt("tiempo_perdido_minutos");
                return tiempo > 0 ? tiempo : 30; // Si es 0 o NULL, usar default
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error obteniendo tiempo de pérdida para inventario " + inventarioId + ": " + e.getMessage());
            // Si la columna no existe, retornar default
            if (e.getMessage().contains("does not exist")) {
                return 30;
            }
        }
        return 30; // Default: 30 minutos
    }
    
    public void guardarMovimiento(Movimiento movimiento) {
        // Validaciones
        if (movimiento == null) {
            System.err.println("[DB] Error: Movimiento es null");
            return;
        }
        if (movimiento.getEpc() == null || movimiento.getEpc().trim().isEmpty()) {
            System.err.println("[DB] Error: EPC vacío o nulo en movimiento");
            return;
        }
        if (movimiento.getTipo() == null || (!movimiento.getTipo().equals("ENTRADA") && !movimiento.getTipo().equals("SALIDA"))) {
            System.err.println("[DB] Error: Tipo de movimiento inválido: " + movimiento.getTipo());
            return;
        }
        // Validar inventario_id si está presente
        String inventarioId = movimiento.getInventarioId();
        if (inventarioId != null && !inventarioId.trim().isEmpty() && !existeInventario(inventarioId)) {
            System.err.println("[DB] Error: Inventario " + inventarioId + " no existe para movimiento EPC " + movimiento.getEpc());
            // Limpiar inventario_id inválido
            inventarioId = null;
            movimiento.setInventarioId(null);
        }
        
        String sql = "INSERT INTO movimientos (tipo, epc, lector, antena, inventario_id, fecha) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, movimiento.getTipo());
            pstmt.setString(2, movimiento.getEpc());
            pstmt.setString(3, movimiento.getLector());
            pstmt.setInt(4, movimiento.getAntena());
            pstmt.setString(5, inventarioId);
            // Convertir fecha string a timestamp
            if (movimiento.getFecha() != null && !movimiento.getFecha().isEmpty()) {
                try {
                    pstmt.setTimestamp(6, java.sql.Timestamp.valueOf(movimiento.getFecha()));
                } catch (IllegalArgumentException e) {
                    pstmt.setTimestamp(6, new java.sql.Timestamp(System.currentTimeMillis()));
                }
            } else {
                pstmt.setTimestamp(6, new java.sql.Timestamp(System.currentTimeMillis()));
            }
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error guardando movimiento: " + e.getMessage());
        }
    }
    
    // Obtener movimientos únicos (sin duplicados por EPC, solo el más reciente)
    public List<Movimiento> obtenerMovimientosUnicos() {
        List<Movimiento> movimientos = new ArrayList<>();
        // Usar DISTINCT ON para PostgreSQL - obtener solo la más reciente por EPC
        String sql = "SELECT DISTINCT ON (epc) tipo, epc, lector, antena, inventario_id, fecha " +
                "FROM movimientos " +
                "ORDER BY epc, fecha DESC NULLS LAST, created_at DESC NULLS LAST";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Movimiento movimiento = new Movimiento(
                    rs.getString("tipo"),
                    rs.getString("epc"),
                    rs.getString("lector"),
                    rs.getInt("antena"),
                    rs.getTimestamp("fecha") != null ? rs.getTimestamp("fecha").toString() : null,
                    rs.getString("inventario_id")
                );
                movimientos.add(movimiento);
            }
            System.out.println("[DB] Movimientos únicos obtenidos: " + movimientos.size());
        } catch (SQLException e) {
            System.err.println("[DB] Error obteniendo movimientos únicos: " + e.getMessage());
            e.printStackTrace();
        }
        return movimientos;
    }
    
    public void guardarMaleta(Maleta maleta) {
        // Validaciones
        if (maleta == null) {
            System.err.println("[DB] Error: Maleta es null");
            return;
        }
        if (maleta.getEpc() == null || maleta.getEpc().trim().isEmpty()) {
            System.err.println("[DB] Error: EPC vacío o nulo en maleta");
            return;
        }
        // Validar inventario_id si está presente
        String inventarioId = maleta.getInventarioId();
        if (inventarioId != null && !inventarioId.trim().isEmpty() && !existeInventario(inventarioId)) {
            System.err.println("[DB] Error: Inventario " + inventarioId + " no existe para maleta EPC " + maleta.getEpc());
            // Limpiar inventario_id inválido
            inventarioId = null;
            maleta.setInventarioId(null);
        }
        
        String sql = "INSERT INTO maletas (epc, estado, lector, inventario_id, fecha, observaciones) " +
                "VALUES (?, ?, ?, ?, ?, ?)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, maleta.getEpc());
            pstmt.setString(2, maleta.getEstado());
            pstmt.setString(3, maleta.getLector());
            pstmt.setString(4, inventarioId);
            // Convertir fecha string a timestamp
            if (maleta.getFecha() != null && !maleta.getFecha().isEmpty()) {
                try {
                    pstmt.setTimestamp(5, java.sql.Timestamp.valueOf(maleta.getFecha()));
                } catch (IllegalArgumentException e) {
                    pstmt.setTimestamp(5, new java.sql.Timestamp(System.currentTimeMillis()));
                }
            } else {
                pstmt.setTimestamp(5, new java.sql.Timestamp(System.currentTimeMillis()));
            }
            pstmt.setString(6, maleta.getObservaciones());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error guardando maleta: " + e.getMessage());
        }
    }
    
    // Obtener maletas únicas (sin duplicados por EPC, solo la más reciente)
    public List<Maleta> obtenerMaletasUnicas() {
        List<Maleta> maletas = new ArrayList<>();
        // Usar DISTINCT ON para PostgreSQL - obtener solo la más reciente por EPC
        String sql = "SELECT DISTINCT ON (epc) epc, estado, lector, inventario_id, fecha, observaciones " +
                "FROM maletas " +
                "ORDER BY epc, fecha DESC NULLS LAST, created_at DESC NULLS LAST";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Maleta maleta = new Maleta(
                    rs.getString("epc"),
                    rs.getString("estado"),
                    rs.getString("lector"),
                    rs.getTimestamp("fecha") != null ? rs.getTimestamp("fecha").toString() : null,
                    rs.getString("observaciones"),
                    rs.getString("inventario_id")
                );
                maletas.add(maleta);
            }
            System.out.println("[DB] Maletas únicas obtenidas: " + maletas.size());
        } catch (SQLException e) {
            System.err.println("[DB] Error obteniendo maletas únicas: " + e.getMessage());
            e.printStackTrace();
        }
        return maletas;
    }
    
    // Guardar evento en historial
    public void guardarHistorial(String tipoEvento, String epc, String inventarioId, String lector, 
                                 Integer antena, String estadoAnterior, String estadoNuevo, String observaciones) {
        String sql = "INSERT INTO historial (tipo_evento, epc, inventario_id, lector, antena, estado_anterior, estado_nuevo, observaciones, fecha) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, tipoEvento);
            pstmt.setString(2, epc);
            pstmt.setString(3, inventarioId);
            pstmt.setString(4, lector);
            if (antena != null) {
                pstmt.setInt(5, antena);
            } else {
                pstmt.setNull(5, java.sql.Types.INTEGER);
            }
            pstmt.setString(6, estadoAnterior);
            pstmt.setString(7, estadoNuevo);
            pstmt.setString(8, observaciones);
            pstmt.executeUpdate();
            System.out.println("[DB] Historial guardado: " + tipoEvento + " - EPC: " + epc);
        } catch (SQLException e) {
            System.err.println("[DB] Error guardando historial: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Verificar si un inventario existe
    public boolean existeInventario(String inventarioId) {
        if (inventarioId == null || inventarioId.trim().isEmpty()) {
            return false;
        }
        try {
            int id = Integer.parseInt(inventarioId);
            String sql = "SELECT COUNT(*) FROM inventarios WHERE id = ?";
            try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
                pstmt.setInt(1, id);
                ResultSet rs = pstmt.executeQuery();
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        } catch (NumberFormatException e) {
            System.err.println("[DB] Error: inventarioId no es un número válido: " + inventarioId);
            return false;
        } catch (SQLException e) {
            System.err.println("[DB] Error verificando existencia de inventario " + inventarioId + ": " + e.getMessage());
        }
        return false;
    }
    
    // Verificar si un tag existe en algún inventario (activo o perdido)
    public String obtenerInventarioDelTag(String epc) {
        if (epc == null || epc.trim().isEmpty()) {
            System.err.println("[DB] Error: EPC vacío o nulo");
            return null;
        }
        String sql = "SELECT inventario_id FROM tags WHERE epc = ? AND inventario_id IS NOT NULL LIMIT 1";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, epc);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                String inventarioId = rs.getString("inventario_id");
                // Validar que el inventario todavía existe
                if (inventarioId != null && existeInventario(inventarioId)) {
                    return inventarioId;
                } else if (inventarioId != null) {
                    // Si el inventario ya no existe, limpiar la referencia
                    System.out.println("[DB] Inventario " + inventarioId + " ya no existe, limpiando referencia del tag " + epc);
                    removerTagDeInventario(epc);
                }
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error verificando inventario del tag " + epc + ": " + e.getMessage());
        }
        return null;
    }
    
    // Remover tag de inventario (marcar como salida)
    public void removerTagDeInventario(String epc) {
        String sql = "UPDATE tags SET inventario_id = NULL, estado_perdido = false, fecha_perdido = NULL WHERE epc = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, epc);
            int rows = pstmt.executeUpdate();
            if (rows > 0) {
                System.out.println("[DB] Tag " + epc + " removido del inventario");
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error removiendo tag del inventario: " + e.getMessage());
        }
    }
    
    // Obtener historial
    public List<Map<String, Object>> obtenerHistorial(int limite) {
        List<Map<String, Object>> historial = new ArrayList<>();
        String sql = "SELECT * FROM historial ORDER BY fecha DESC LIMIT ?";
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setInt(1, limite);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Map<String, Object> evento = new HashMap<>();
                evento.put("id", rs.getInt("id"));
                evento.put("tipo_evento", rs.getString("tipo_evento"));
                evento.put("epc", rs.getString("epc"));
                evento.put("inventario_id", rs.getString("inventario_id"));
                evento.put("lector", rs.getString("lector"));
                evento.put("antena", rs.getObject("antena"));
                evento.put("estado_anterior", rs.getString("estado_anterior"));
                evento.put("estado_nuevo", rs.getString("estado_nuevo"));
                evento.put("observaciones", rs.getString("observaciones"));
                evento.put("fecha", rs.getTimestamp("fecha").toString());
                historial.add(evento);
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error obteniendo historial: " + e.getMessage());
        }
        return historial;
    }
    
    // Métodos para gestión de configuración de lectores
    public void guardarConfiguracionLector(String ip, String nombre, String tipo, String inventarioId, boolean activo) {
        String sql = "INSERT INTO lectores_config (ip, nombre, tipo, inventario_id, activo, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP) " +
                "ON CONFLICT (ip) DO UPDATE SET " +
                "nombre = EXCLUDED.nombre, " +
                "tipo = EXCLUDED.tipo, " +
                "inventario_id = EXCLUDED.inventario_id, " +
                "activo = EXCLUDED.activo, " +
                "updated_at = CURRENT_TIMESTAMP";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, ip);
            pstmt.setString(2, nombre);
            pstmt.setString(3, tipo);
            pstmt.setString(4, inventarioId);
            pstmt.setBoolean(5, activo);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error guardando configuración de lector: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public Map<String, Object> obtenerConfiguracionLector(String ip) {
        String sql = "SELECT nombre, tipo, inventario_id, activo FROM lectores_config WHERE ip = ?";
        Map<String, Object> config = new HashMap<>();
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, ip);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                config.put("nombre", rs.getString("nombre"));
                config.put("tipo", rs.getString("tipo"));
                config.put("inventario_id", rs.getString("inventario_id"));
                config.put("activo", rs.getBoolean("activo"));
            }
        } catch (SQLException e) {
            System.err.println("Error obteniendo configuración de lector: " + e.getMessage());
        }
        return config;
    }
    
    public List<Map<String, Object>> obtenerTodosLectoresConfig() {
        List<Map<String, Object>> lectores = new ArrayList<>();
        String sql = "SELECT ip, nombre, tipo, inventario_id, activo FROM lectores_config ORDER BY nombre";
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, Object> lector = new HashMap<>();
                lector.put("ip", rs.getString("ip"));
                lector.put("nombre", rs.getString("nombre"));
                lector.put("tipo", rs.getString("tipo"));
                lector.put("inventario_id", rs.getString("inventario_id"));
                lector.put("activo", rs.getBoolean("activo"));
                lectores.add(lector);
            }
        } catch (SQLException e) {
            System.err.println("Error obteniendo lectores config: " + e.getMessage());
        }
        return lectores;
    }
    
    // Métodos para gestión de inventarios
    public void crearInventario(String nombre, String descripcion) {
        String sql = "INSERT INTO inventarios (nombre, descripcion) VALUES (?, ?) " +
                "ON CONFLICT (nombre) DO NOTHING";
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, nombre);
            pstmt.setString(2, descripcion);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error creando inventario: " + e.getMessage());
        }
    }
    
    public List<Map<String, Object>> obtenerInventarios() {
        List<Map<String, Object>> inventarios = new ArrayList<>();
        String sql = "SELECT id, nombre, descripcion, activo FROM inventarios ORDER BY nombre";
        
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, Object> inv = new HashMap<>();
                inv.put("id", rs.getInt("id"));
                inv.put("nombre", rs.getString("nombre"));
                inv.put("descripcion", rs.getString("descripcion"));
                inv.put("activo", rs.getBoolean("activo"));
                inventarios.add(inv);
            }
        } catch (SQLException e) {
            System.err.println("Error obteniendo inventarios: " + e.getMessage());
        }
        return inventarios;
    }
    
    public void close() {
        try {
            if (connection != null) {
                connection.close();
            }
        } catch (SQLException e) {
            System.err.println("Error cerrando conexión: " + e.getMessage());
        }
    }
}

