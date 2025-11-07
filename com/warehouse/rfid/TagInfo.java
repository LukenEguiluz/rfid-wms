package com.warehouse.rfid;

/**
 * Modelo de datos para información de tags RFID
 */
public class TagInfo {
    private String epc;
    private String lector;
    private int antena;
    private int lecturas;
    private String primeraVez;
    private String ultimaVez;
    private double rssi;
    private String inventarioId;
    private boolean perdido;
    
    public TagInfo(String epc, String lector, int antena, int lecturas, 
                   String primeraVez, String ultimaVez, double rssi) {
        this(epc, lector, antena, lecturas, primeraVez, ultimaVez, rssi, null, false);
    }
    
    public TagInfo(String epc, String lector, int antena, int lecturas, 
                   String primeraVez, String ultimaVez, double rssi, String inventarioId, boolean perdido) {
        this.epc = epc;
        this.lector = lector;
        this.antena = antena;
        this.lecturas = lecturas;
        this.primeraVez = primeraVez;
        this.ultimaVez = ultimaVez;
        this.rssi = rssi;
        this.inventarioId = inventarioId;
        this.perdido = perdido;
    }
    
    // Getters y setters
    public String getEpc() { return epc; }
    public void setEpc(String epc) { this.epc = epc; }
    
    public String getLector() { return lector; }
    public void setLector(String lector) { this.lector = lector; }
    
    public int getAntena() { return antena; }
    public void setAntena(int antena) { this.antena = antena; }
    
    public int getLecturas() { return lecturas; }
    public void setLecturas(int lecturas) { this.lecturas = lecturas; }
    
    public String getPrimeraVez() { return primeraVez; }
    public void setPrimeraVez(String primeraVez) { this.primeraVez = primeraVez; }
    
    public String getUltimaVez() { return ultimaVez; }
    public void setUltimaVez(String ultimaVez) { this.ultimaVez = ultimaVez; }
    
    public double getRssi() { return rssi; }
    public void setRssi(double rssi) { this.rssi = rssi; }
    
    public String getInventarioId() { return inventarioId; }
    public void setInventarioId(String inventarioId) { this.inventarioId = inventarioId; }
    
    public boolean isPerdido() { return perdido; }
    public void setPerdido(boolean perdido) { this.perdido = perdido; }
}

