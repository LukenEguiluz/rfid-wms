package com.warehouse.rfid;

/**
 * Modelo de datos para movimientos (entradas y salidas)
 */
public class Movimiento {
    private String tipo; // ENTRADA o SALIDA
    private String epc;
    private String lector;
    private int antena;
    private String fecha;
    
    public Movimiento(String tipo, String epc, String lector, int antena, String fecha) {
        this.tipo = tipo;
        this.epc = epc;
        this.lector = lector;
        this.antena = antena;
        this.fecha = fecha;
    }
    
    // Getters y setters
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    
    public String getEpc() { return epc; }
    public void setEpc(String epc) { this.epc = epc; }
    
    public String getLector() { return lector; }
    public void setLector(String lector) { this.lector = lector; }
    
    public int getAntena() { return antena; }
    public void setAntena(int antena) { this.antena = antena; }
    
    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }
}

