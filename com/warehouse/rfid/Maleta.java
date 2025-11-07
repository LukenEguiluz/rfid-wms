package com.warehouse.rfid;

/**
 * Modelo de datos para maletas/equipaje escaneado
 */
public class Maleta {
    private String epc;
    private String estado; // "Escaneada", "En tránsito", "Entregada"
    private String lector;
    private String fecha;
    private String observaciones;
    private String inventarioId;
    
    public Maleta(String epc, String estado, String lector, String fecha, String observaciones) {
        this.epc = epc;
        this.estado = estado;
        this.lector = lector;
        this.fecha = fecha;
        this.observaciones = observaciones;
        this.inventarioId = null;
    }
    
    public Maleta(String epc, String estado, String lector, String fecha, String observaciones, String inventarioId) {
        this.epc = epc;
        this.estado = estado;
        this.lector = lector;
        this.fecha = fecha;
        this.observaciones = observaciones;
        this.inventarioId = inventarioId;
    }
    
    // Getters y setters
    public String getEpc() { return epc; }
    public void setEpc(String epc) { this.epc = epc; }
    
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    
    public String getLector() { return lector; }
    public void setLector(String lector) { this.lector = lector; }
    
    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
    
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    
    public String getInventarioId() { return inventarioId; }
    public void setInventarioId(String inventarioId) { this.inventarioId = inventarioId; }
}

