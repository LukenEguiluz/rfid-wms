package com.example.sdksamples;

import com.impinj.octane.*;

/**
 * Script de prueba de conexión con el lector RFID
 * IP: 192.168.0.108
 */
public class TestConexionLector {

    public static void main(String[] args) {
        String hostname = "192.168.0.108";
        
        System.out.println("=== Test de Conexión con Lector RFID ===");
        System.out.println("IP: " + hostname);
        System.out.println();
        
        ImpinjReader reader = new ImpinjReader();
        
        try {
            // 1. Intentar conexión
            System.out.println("1. Conectando al lector...");
            reader.connect(hostname);
            System.out.println("   ✓ Conexión exitosa!");
            System.out.println();
            
            // 2. Consultar características del lector
            System.out.println("2. Consultando características del lector...");
            FeatureSet features = reader.queryFeatureSet();
            System.out.println("   Modelo: " + features.getModelName());
            System.out.println("   Número de modelo: " + features.getModelNumber());
            System.out.println("   Versión de firmware: " + features.getFirmwareVersion());
            System.out.println("   Número de antenas: " + features.getAntennaCount());
            System.out.println();
            
            // 3. Consultar estado actual
            System.out.println("3. Consultando estado del lector...");
            Status status = reader.queryStatus();
            System.out.println("   Conectado: " + status.getIsConnected());
            System.out.println("   Leyendo tags: " + status.getIsSingulating());
            System.out.println("   Temperatura: " + status.getTemperatureCelsius() + "°C");
            System.out.println();
            
            // 4. Consultar configuración actual
            System.out.println("4. Consultando configuración actual...");
            Settings settings = reader.querySettings();
            System.out.println("   Modo de lector: " + settings.getReaderMode());
            System.out.println("   Modo de búsqueda: " + settings.getSearchMode());
            System.out.println("   Sesión: " + settings.getSession());
            
            // Antenas habilitadas
            AntennaConfigGroup antennas = settings.getAntennas();
            System.out.println("   Antenas configuradas:");
            for (AntennaConfig antenna : antennas.getAntennaConfigs()) {
                if (antenna.isEnabled()) {
                    System.out.println("     - Antena " + antenna.getPortNumber() + 
                                     " (Potencia: " + 
                                     (antenna.getIsMaxTxPower() ? "Máxima" : 
                                      antenna.getTxPowerinDbm() + " dBm") + ")");
                }
            }
            System.out.println();
            
            // 5. Probar lectura básica de tags (5 segundos)
            System.out.println("5. Iniciando lectura de tags por 5 segundos...");
            System.out.println("   (Pase tags cerca del lector)");
            
            Settings testSettings = reader.queryDefaultSettings();
            testSettings.getReport().setMode(ReportMode.Individual);
            testSettings.getReport().setIncludeAntennaPortNumber(true);
            testSettings.getReport().setIncludeSeenCount(true);
            
            final int[] tagCount = {0};
            
            reader.setTagReportListener(new TagReportListener() {
                @Override
                public void onTagReported(ImpinjReader reader, TagReport report) {
                    for (Tag tag : report.getTags()) {
                        tagCount[0]++;
                        String epc = tag.getEpc().toHexString();
                        short antenna = tag.getAntennaPortNumber();
                        int count = tag.getTagSeenCount();
                        
                        System.out.println("   ✓ Tag detectado:");
                        System.out.println("     EPC: " + epc);
                        System.out.println("     Antena: " + antenna);
                        System.out.println("     Lecturas: " + count);
                    }
                }
            });
            
            reader.applySettings(testSettings);
            reader.start();
            
            // Esperar 5 segundos
            Thread.sleep(5000);
            
            reader.stop();
            System.out.println();
            System.out.println("   Total de tags detectados: " + tagCount[0]);
            System.out.println();
            
            // 6. Desconectar
            System.out.println("6. Desconectando...");
            reader.disconnect();
            System.out.println("   ✓ Desconexión exitosa!");
            System.out.println();
            
            System.out.println("=== Test completado exitosamente ===");
            
        } catch (OctaneSdkException ex) {
            System.err.println("Error del SDK: " + ex.getMessage());
            ex.printStackTrace();
        } catch (Exception ex) {
            System.err.println("Error: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}


