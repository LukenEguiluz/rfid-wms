package com.warehouse.rfid;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Base de datos para almacenar información del warehouse
 * Usa SQLite embebido
 */
public class WarehouseDatabase {
    private Connection connection;
    private static final String DB_URL = "jdbc:sqlite:warehouse.db";
    
    public void initialize() {
        try {
            // Cargar driver SQLite
            Class.forName("org.sqlite.JDBC");
            connection = DriverManager.getConnection(DB_URL);
            
            // Crear tablas
            crearTablas();
            
            System.out.println("Base de datos inicializada correctamente");
        } catch (Exception e) {
            System.err.println("Error inicializando base de datos: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void crearTablas() throws SQLException {
        String sqlTags = """
            CREATE TABLE IF NOT EXISTS tags (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                epc TEXT NOT NULL,
                lector TEXT,
                antena INTEGER,
                lecturas INTEGER DEFAULT 0,
                primera_vez TEXT,
                ultima_vez TEXT,
                rssi REAL,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                UNIQUE(epc)
            )
            """;
        
        String sqlMovimientos = """
            CREATE TABLE IF NOT EXISTS movimientos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                tipo TEXT NOT NULL,
                epc TEXT NOT NULL,
                lector TEXT,
                antena INTEGER,
                fecha TEXT NOT NULL,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            )
            """;
        
        String sqlMaletas = """
            CREATE TABLE IF NOT EXISTS maletas (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                epc TEXT NOT NULL,
                estado TEXT,
                lector TEXT,
                fecha TEXT,
                observaciones TEXT,
                created_at TEXT DEFAULT CURRENT_TIMESTAMP
            )
            """;
        
        try (Statement stmt = connection.createStatement()) {
            stmt.execute(sqlTags);
            stmt.execute(sqlMovimientos);
            stmt.execute(sqlMaletas);
        }
    }
    
    public void guardarTag(TagInfo tag) {
        String sql = """
            INSERT OR REPLACE INTO tags (epc, lector, antena, lecturas, primera_vez, ultima_vez, rssi)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, tag.getEpc());
            pstmt.setString(2, tag.getLector());
            pstmt.setInt(3, tag.getAntena());
            pstmt.setInt(4, tag.getLecturas());
            pstmt.setString(5, tag.getPrimeraVez());
            pstmt.setString(6, tag.getUltimaVez());
            pstmt.setDouble(7, tag.getRssi());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error guardando tag: " + e.getMessage());
        }
    }
    
    public void guardarMovimiento(Movimiento movimiento) {
        String sql = """
            INSERT INTO movimientos (tipo, epc, lector, antena, fecha)
            VALUES (?, ?, ?, ?, ?)
            """;
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, movimiento.getTipo());
            pstmt.setString(2, movimiento.getEpc());
            pstmt.setString(3, movimiento.getLector());
            pstmt.setInt(4, movimiento.getAntena());
            pstmt.setString(5, movimiento.getFecha());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error guardando movimiento: " + e.getMessage());
        }
    }
    
    public void guardarMaleta(Maleta maleta) {
        String sql = """
            INSERT INTO maletas (epc, estado, lector, fecha, observaciones)
            VALUES (?, ?, ?, ?, ?)
            """;
        
        try (PreparedStatement pstmt = connection.prepareStatement(sql)) {
            pstmt.setString(1, maleta.getEpc());
            pstmt.setString(2, maleta.getEstado());
            pstmt.setString(3, maleta.getLector());
            pstmt.setString(4, maleta.getFecha());
            pstmt.setString(5, maleta.getObservaciones());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Error guardando maleta: " + e.getMessage());
        }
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

