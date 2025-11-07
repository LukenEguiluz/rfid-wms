package com.warehouse.rfid;

// Nota: Si no tienes JavaFX, necesitarás descargarlo desde https://openjfx.io/

import com.impinj.octane.*;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sistema de Gestión de Almacén RFID - Warehouse Manager
 * Interfaz moderna para gestionar múltiples lectores RFID
 * Funciona como servidor central para webapp
 */
public class WarehouseManager extends Application {

    // Modelos de datos
    private ObservableList<LectorInfo> lectores = FXCollections.observableArrayList();
    private ObservableList<TagInfo> inventario = FXCollections.observableArrayList();
    private ObservableList<Movimiento> movimientos = FXCollections.observableArrayList();
    private ObservableList<Maleta> maletas = FXCollections.observableArrayList();
    
    // Mapa de lectores activos
    private Map<String, LectorActivo> lectoresActivos = new ConcurrentHashMap<>();
    
    // Componentes de UI
    private TableView<LectorInfo> tablaLectores;
    private TableView<TagInfo> tablaInventario;
    private TableView<Movimiento> tablaMovimientos;
    private TableView<Maleta> tablaMaletas;
    
    // Servidor HTTP
    private WarehouseServer server;
    
    // Base de datos
    private WarehouseDatabase database;
    
    private Label statusLabel;
    private int totalTags = 0;
    private int totalEntradas = 0;
    private int totalSalidas = 0;
    
    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Warehouse Manager - Sistema RFID Central");
        primaryStage.setMinWidth(1400);
        primaryStage.setMinHeight(800);
        
        // Inicializar base de datos
        database = new WarehouseDatabase();
        database.initialize();
        
        // Inicializar servidor HTTP
        server = new WarehouseServer(this, database);
        server.start();
        
        // Crear UI
        BorderPane root = crearInterfaz();
        
        Scene scene = new Scene(root, 1400, 800);
        // scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm()); // Opcional
        
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(e -> {
            detenerTodo();
            Platform.exit();
            System.exit(0);
        });
        
        primaryStage.show();
        
        // Actualizar estado
        actualizarEstado("Sistema iniciado. Servidor API en puerto 8080");
    }
    
    private BorderPane crearInterfaz() {
        BorderPane root = new BorderPane();
        
        // Barra superior con título y estadísticas
        HBox topBar = crearTopBar();
        root.setTop(topBar);
        
        // Panel central con tabs
        TabPane tabPane = crearTabs();
        root.setCenter(tabPane);
        
        // Barra de estado inferior
        root.setBottom(crearStatusBar());
        
        return root;
    }
    
    private HBox crearTopBar() {
        HBox topBar = new HBox(20);
        topBar.setPadding(new Insets(15));
        topBar.setStyle("-fx-background-color: #2c3e50;");
        topBar.setAlignment(Pos.CENTER_LEFT);
        
        Label title = new Label("🏭 Warehouse Manager");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        title.setTextFill(Color.WHITE);
        
        // Estadísticas
        HBox stats = new HBox(30);
        stats.setAlignment(Pos.CENTER);
        
        VBox statBox1 = crearStatBox("Tags Detectados", String.valueOf(totalTags), "#3498db");
        VBox statBox2 = crearStatBox("Entradas", String.valueOf(totalEntradas), "#2ecc71");
        VBox statBox3 = crearStatBox("Salidas", String.valueOf(totalSalidas), "#e74c3c");
        VBox statBox4 = crearStatBox("Lectores Activos", "0", "#f39c12");
        
        stats.getChildren().addAll(statBox1, statBox2, statBox3, statBox4);
        
        topBar.getChildren().addAll(title, new Region(), stats);
        HBox.setHgrow(topBar.getChildren().get(1), Priority.ALWAYS);
        
        return topBar;
    }
    
    private VBox crearStatBox(String label, String value, String color) {
        VBox box = new VBox(5);
        box.setAlignment(Pos.CENTER);
        
        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        valueLabel.setTextFill(Color.WHITE);
        
        Label nameLabel = new Label(label);
        nameLabel.setFont(Font.font("Arial", 12));
        nameLabel.setTextFill(Color.LIGHTGRAY);
        
        box.getChildren().addAll(valueLabel, nameLabel);
        
        // Actualizar dinámicamente
        if (label.equals("Tags Detectados")) {
            Platform.runLater(() -> {
                inventario.sizeProperty().addListener((obs, oldVal, newVal) -> 
                    valueLabel.setText(String.valueOf(newVal.intValue())));
            });
        }
        
        return box;
    }
    
    private TabPane crearTabs() {
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        
        // Tab 1: Gestión de Lectores
        Tab tabLectores = new Tab("📡 Lectores RFID");
        tabLectores.setContent(crearPanelLectores());
        
        // Tab 2: Inventario en Tiempo Real
        Tab tabInventario = new Tab("📦 Inventario");
        tabInventario.setContent(crearPanelInventario());
        
        // Tab 3: Entradas y Salidas
        Tab tabMovimientos = new Tab("🚚 Entradas/Salidas");
        tabMovimientos.setContent(crearPanelMovimientos());
        
        // Tab 4: Escaneo de Maletas
        Tab tabMaletas = new Tab("🧳 Maletas");
        tabMaletas.setContent(crearPanelMaletas());
        
        tabPane.getTabs().addAll(tabLectores, tabInventario, tabMovimientos, tabMaletas);
        
        return tabPane;
    }
    
    private VBox crearPanelLectores() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(15));
        
        // Panel de conexión
        HBox conexionBox = new HBox(10);
        conexionBox.setAlignment(Pos.CENTER_LEFT);
        
        Label ipLabel = new Label("IP del Lector:");
        TextField ipField = new TextField();
        ipField.setPromptText("192.168.0.108");
        ipField.setPrefWidth(200);
        
        Label nombreLabel = new Label("Nombre:");
        TextField nombreField = new TextField();
        nombreField.setPromptText("Lector Principal");
        nombreField.setPrefWidth(150);
        
        Button conectarBtn = new Button("🔌 Conectar");
        conectarBtn.setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-font-weight: bold;");
        conectarBtn.setOnAction(e -> {
            String ip = ipField.getText().trim();
            String nombre = nombreField.getText().trim();
            if (!ip.isEmpty()) {
                conectarLector(ip, nombre.isEmpty() ? ip : nombre);
                ipField.clear();
                nombreField.clear();
            }
        });
        
        Button desconectarTodosBtn = new Button("🔌 Desconectar Todos");
        desconectarTodosBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
        desconectarTodosBtn.setOnAction(e -> desconectarTodos());
        
        conexionBox.getChildren().addAll(ipLabel, ipField, nombreLabel, nombreField, conectarBtn, desconectarTodosBtn);
        
        // Tabla de lectores
        tablaLectores = new TableView<>();
        tablaLectores.setItems(lectores);
        
        TableColumn<LectorInfo, String> colNombre = new TableColumn<>("Nombre");
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colNombre.setPrefWidth(150);
        
        TableColumn<LectorInfo, String> colIP = new TableColumn<>("IP");
        colIP.setCellValueFactory(new PropertyValueFactory<>("ip"));
        colIP.setPrefWidth(150);
        
        TableColumn<LectorInfo, String> colEstado = new TableColumn<>("Estado");
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colEstado.setPrefWidth(100);
        colEstado.setCellFactory(column -> new TableCell<LectorInfo, String>() {
            @Override
            protected void updateItem(String estado, boolean empty) {
                super.updateItem(estado, empty);
                if (empty || estado == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(estado);
                    if (estado.equals("Conectado")) {
                        setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white;");
                    } else if (estado.equals("Desconectado")) {
                        setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
                    } else {
                        setStyle("-fx-background-color: #f39c12; -fx-text-fill: white;");
                    }
                }
            }
        });
        
        TableColumn<LectorInfo, Integer> colTags = new TableColumn<>("Tags Detectados");
        colTags.setCellValueFactory(new PropertyValueFactory<>("tagsDetectados"));
        colTags.setPrefWidth(120);
        
        TableColumn<LectorInfo, String> colAccion = new TableColumn<>("Acción");
        colAccion.setPrefWidth(150);
        colAccion.setCellFactory(column -> new TableCell<LectorInfo, String>() {
            private final Button btn = new Button("Desconectar");
            
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    LectorInfo lector = getTableView().getItems().get(getIndex());
                    btn.setOnAction(e -> desconectarLector(lector.getIp()));
                    setGraphic(btn);
                }
            }
        });
        
        tablaLectores.getColumns().addAll(colNombre, colIP, colEstado, colTags, colAccion);
        
        panel.getChildren().addAll(conexionBox, tablaLectores);
        VBox.setVgrow(tablaLectores, Priority.ALWAYS);
        
        return panel;
    }
    
    private VBox crearPanelInventario() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(15));
        
        // Barra de herramientas
        HBox toolbar = new HBox(10);
        Button limpiarBtn = new Button("🗑️ Limpiar Inventario");
        limpiarBtn.setOnAction(e -> limpiarInventario());
        
        Button exportarBtn = new Button("📥 Exportar CSV");
        exportarBtn.setOnAction(e -> exportarInventario());
        
        toolbar.getChildren().addAll(limpiarBtn, exportarBtn);
        
        // Tabla de inventario
        tablaInventario = new TableView<>();
        tablaInventario.setItems(inventario);
        
        TableColumn<TagInfo, String> colEPC = new TableColumn<>("EPC");
        colEPC.setCellValueFactory(new PropertyValueFactory<>("epc"));
        colEPC.setPrefWidth(200);
        
        TableColumn<TagInfo, String> colLector = new TableColumn<>("Lector");
        colLector.setCellValueFactory(new PropertyValueFactory<>("lector"));
        colLector.setPrefWidth(150);
        
        TableColumn<TagInfo, Integer> colAntena = new TableColumn<>("Antena");
        colAntena.setCellValueFactory(new PropertyValueFactory<>("antena"));
        colAntena.setPrefWidth(80);
        
        TableColumn<TagInfo, Integer> colLecturas = new TableColumn<>("Lecturas");
        colLecturas.setCellValueFactory(new PropertyValueFactory<>("lecturas"));
        colLecturas.setPrefWidth(100);
        
        TableColumn<TagInfo, String> colPrimeraVez = new TableColumn<>("Primera Vez");
        colPrimeraVez.setCellValueFactory(new PropertyValueFactory<>("primeraVez"));
        colPrimeraVez.setPrefWidth(150);
        
        TableColumn<TagInfo, String> colUltimaVez = new TableColumn<>("Última Vez");
        colUltimaVez.setCellValueFactory(new PropertyValueFactory<>("ultimaVez"));
        colUltimaVez.setPrefWidth(150);
        
        TableColumn<TagInfo, Double> colRSSI = new TableColumn<>("RSSI (dBm)");
        colRSSI.setCellValueFactory(new PropertyValueFactory<>("rssi"));
        colRSSI.setPrefWidth(100);
        
        tablaInventario.getColumns().addAll(colEPC, colLector, colAntena, colLecturas, colPrimeraVez, colUltimaVez, colRSSI);
        
        panel.getChildren().addAll(toolbar, tablaInventario);
        VBox.setVgrow(tablaInventario, Priority.ALWAYS);
        
        return panel;
    }
    
    private VBox crearPanelMovimientos() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(15));
        
        // Filtros
        HBox filtros = new HBox(10);
        filtros.setAlignment(Pos.CENTER_LEFT);
        
        Label tipoLabel = new Label("Filtrar por:");
        ComboBox<String> tipoFilter = new ComboBox<>(FXCollections.observableArrayList("Todos", "Entradas", "Salidas"));
        tipoFilter.setValue("Todos");
        tipoFilter.setOnAction(e -> filtrarMovimientos(tipoFilter.getValue()));
        
        filtros.getChildren().addAll(tipoLabel, tipoFilter);
        
        // Tabla de movimientos
        tablaMovimientos = new TableView<>();
        tablaMovimientos.setItems(movimientos);
        
        TableColumn<Movimiento, String> colTipo = new TableColumn<>("Tipo");
        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        colTipo.setPrefWidth(100);
        colTipo.setCellFactory(column -> new TableCell<Movimiento, String>() {
            @Override
            protected void updateItem(String tipo, boolean empty) {
                super.updateItem(tipo, empty);
                if (empty || tipo == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(tipo);
                    if (tipo.equals("ENTRADA")) {
                        setStyle("-fx-background-color: #2ecc71; -fx-text-fill: white; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white; -fx-font-weight: bold;");
                    }
                }
            }
        });
        
        TableColumn<Movimiento, String> colEPC = new TableColumn<>("EPC");
        colEPC.setCellValueFactory(new PropertyValueFactory<>("epc"));
        colEPC.setPrefWidth(200);
        
        TableColumn<Movimiento, String> colLector = new TableColumn<>("Lector");
        colLector.setCellValueFactory(new PropertyValueFactory<>("lector"));
        colLector.setPrefWidth(150);
        
        TableColumn<Movimiento, Integer> colAntena = new TableColumn<>("Antena");
        colAntena.setCellValueFactory(new PropertyValueFactory<>("antena"));
        colAntena.setPrefWidth(80);
        
        TableColumn<Movimiento, String> colFecha = new TableColumn<>("Fecha/Hora");
        colFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colFecha.setPrefWidth(180);
        
        tablaMovimientos.getColumns().addAll(colTipo, colEPC, colLector, colAntena, colFecha);
        
        panel.getChildren().addAll(filtros, tablaMovimientos);
        VBox.setVgrow(tablaMovimientos, Priority.ALWAYS);
        
        return panel;
    }
    
    private VBox crearPanelMaletas() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(15));
        
        // Panel de escaneo
        HBox scanBox = new HBox(10);
        scanBox.setAlignment(Pos.CENTER_LEFT);
        
        Label scanLabel = new Label("Escaneo de Maletas - Pase tags cerca del lector");
        scanLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        
        Button iniciarEscaneoBtn = new Button("▶ Iniciar Escaneo");
        iniciarEscaneoBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold;");
        iniciarEscaneoBtn.setOnAction(e -> iniciarEscaneoMaletas());
        
        Button detenerEscaneoBtn = new Button("⏹ Detener Escaneo");
        detenerEscaneoBtn.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
        detenerEscaneoBtn.setOnAction(e -> detenerEscaneoMaletas());
        
        scanBox.getChildren().addAll(scanLabel, iniciarEscaneoBtn, detenerEscaneoBtn);
        
        // Tabla de maletas
        tablaMaletas = new TableView<>();
        tablaMaletas.setItems(maletas);
        
        TableColumn<Maleta, String> colEPC = new TableColumn<>("EPC");
        colEPC.setCellValueFactory(new PropertyValueFactory<>("epc"));
        colEPC.setPrefWidth(200);
        
        TableColumn<Maleta, String> colEstado = new TableColumn<>("Estado");
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colEstado.setPrefWidth(120);
        
        TableColumn<Maleta, String> colLector = new TableColumn<>("Lector");
        colLector.setCellValueFactory(new PropertyValueFactory<>("lector"));
        colLector.setPrefWidth(150);
        
        TableColumn<Maleta, String> colFecha = new TableColumn<>("Fecha/Hora");
        colFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colFecha.setPrefWidth(180);
        
        TableColumn<Maleta, String> colObservaciones = new TableColumn<>("Observaciones");
        colObservaciones.setCellValueFactory(new PropertyValueFactory<>("observaciones"));
        colObservaciones.setPrefWidth(300);
        
        tablaMaletas.getColumns().addAll(colEPC, colEstado, colLector, colFecha, colObservaciones);
        
        panel.getChildren().addAll(scanBox, tablaMaletas);
        VBox.setVgrow(tablaMaletas, Priority.ALWAYS);
        
        return panel;
    }
    
    private HBox crearStatusBar() {
        HBox statusBar = new HBox(10);
        statusBar.setPadding(new Insets(10));
        statusBar.setStyle("-fx-background-color: #34495e;");
        
        statusLabel = new Label("Sistema iniciado");
        statusLabel.setTextFill(Color.WHITE);
        statusLabel.setFont(Font.font("Arial", 12));
        
        Label serverLabel = new Label("🌐 API Server: http://localhost:8080");
        serverLabel.setTextFill(Color.LIGHTGRAY);
        serverLabel.setFont(Font.font("Arial", 11));
        
        statusBar.getChildren().addAll(statusLabel, new Region(), serverLabel);
        HBox.setHgrow(statusBar.getChildren().get(1), Priority.ALWAYS);
        
        return statusBar;
    }
    
    // Métodos de gestión de lectores
    private void conectarLector(String ip, String nombre) {
        Platform.runLater(() -> {
            LectorInfo lectorInfo = new LectorInfo(nombre, ip, "Conectando...", 0);
            lectores.add(lectorInfo);
            actualizarEstado("Conectando a lector: " + ip);
        });
        
        new Thread(() -> {
            try {
                ImpinjReader reader = new ImpinjReader();
                reader.setName(nombre);
                
                // Intentar desconectar conexiones existentes
                desconectarConexionesExistentes(ip);
                
                reader.connect(ip);
                
                Settings settings = reader.queryDefaultSettings();
                settings.getReport().setMode(ReportMode.Individual);
                settings.getReport().setIncludeAntennaPortNumber(true);
                settings.getReport().setIncludeFirstSeenTime(true);
                settings.getReport().setIncludeLastSeenTime(true);
                settings.getReport().setIncludeSeenCount(true);
                settings.getReport().setIncludePeakRssi(true);
                
                settings.setReaderMode(ReaderMode.AutoSetDenseReader);
                
                reader.setTagReportListener(new TagReportListener() {
                    @Override
                    public void onTagReported(ImpinjReader reader, TagReport report) {
                        procesarTagReport(reader, report);
                    }
                });
                
                reader.applySettings(settings);
                reader.start();
                
                LectorActivo lectorActivo = new LectorActivo(reader, nombre, ip);
                lectoresActivos.put(ip, lectorActivo);
                
                Platform.runLater(() -> {
                    lectorInfo.setEstado("Conectado");
                    actualizarEstado("Lector conectado: " + nombre + " (" + ip + ")");
                });
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    lectorInfo.setEstado("Error: " + e.getMessage());
                    actualizarEstado("Error conectando " + ip + ": " + e.getMessage());
                });
            }
        }).start();
    }
    
    private void desconectarConexionesExistentes(String ip) {
        ImpinjReader tempReader = new ImpinjReader();
        try {
            tempReader.connect(ip);
            tempReader.stop();
            tempReader.disconnect();
        } catch (Exception e) {
            // No había conexión o error al desconectar
        }
    }
    
    private void desconectarLector(String ip) {
        LectorActivo lector = lectoresActivos.remove(ip);
        if (lector != null) {
            try {
                lector.reader.stop();
                lector.reader.disconnect();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        
        Platform.runLater(() -> {
            lectores.removeIf(l -> l.getIp().equals(ip));
            actualizarEstado("Lector desconectado: " + ip);
        });
    }
    
    private void desconectarTodos() {
        for (LectorActivo lector : lectoresActivos.values()) {
            try {
                lector.reader.stop();
                lector.reader.disconnect();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        lectoresActivos.clear();
        
        Platform.runLater(() -> {
            lectores.clear();
            actualizarEstado("Todos los lectores desconectados");
        });
    }
    
    private void procesarTagReport(ImpinjReader reader, TagReport report) {
        String nombreLector = reader.getName();
        String ipLector = reader.getAddress();
        
        for (Tag tag : report.getTags()) {
            String epc = tag.getEpc().toHexString();
            short antena = tag.isAntennaPortNumberPresent() ? tag.getAntennaPortNumber() : 0;
            int lecturas = tag.isSeenCountPresent() ? tag.getTagSeenCount() : 1;
            double rssi = tag.isPeakRssiInDbmPresent() ? tag.getPeakRssiInDbm() : 0.0;
            String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            
            // Actualizar inventario
            Platform.runLater(() -> {
                TagInfo tagInfo = buscarTagEnInventario(epc);
                if (tagInfo == null) {
                    tagInfo = new TagInfo(epc, nombreLector, antena, lecturas, fecha, fecha, rssi);
                    inventario.add(tagInfo);
                    totalTags++;
                } else {
                    tagInfo.setLecturas(lecturas);
                    tagInfo.setUltimaVez(fecha);
                    tagInfo.setRssi(rssi);
                }
                
                // Guardar en base de datos
                database.guardarTag(tagInfo);
                
                // Determinar si es entrada o salida (basado en antena o lógica de negocio)
                String tipo = determinarTipoMovimiento(ipLector, antena);
                
                // Registrar movimiento
                Movimiento movimiento = new Movimiento(tipo, epc, nombreLector, antena, fecha);
                movimientos.add(0, movimiento); // Agregar al inicio
                if (movimientos.size() > 1000) {
                    movimientos.remove(movimientos.size() - 1); // Limitar a 1000
                }
                
                if (tipo.equals("ENTRADA")) {
                    totalEntradas++;
                } else if (tipo.equals("SALIDA")) {
                    totalSalidas++;
                }
                
                // Actualizar contador de lectores
                LectorInfo lectorInfo = buscarLector(ipLector);
                if (lectorInfo != null) {
                    lectorInfo.setTagsDetectados(lectorInfo.getTagsDetectados() + 1);
                }
            });
        }
    }
    
    private String determinarTipoMovimiento(String ipLector, short antena) {
        // Lógica simple: antenas pares = entrada, impares = salida
        // Puedes personalizar esto según tu configuración
        if (antena % 2 == 0) {
            return "ENTRADA";
        } else {
            return "SALIDA";
        }
    }
    
    private TagInfo buscarTagEnInventario(String epc) {
        return inventario.stream()
            .filter(t -> t.getEpc().equals(epc))
            .findFirst()
            .orElse(null);
    }
    
    private LectorInfo buscarLector(String ip) {
        return lectores.stream()
            .filter(l -> l.getIp().equals(ip))
            .findFirst()
            .orElse(null);
    }
    
    private void iniciarEscaneoMaletas() {
        actualizarEstado("Escaneo de maletas iniciado");
        // La lógica de escaneo se maneja automáticamente con los tags detectados
    }
    
    private void detenerEscaneoMaletas() {
        actualizarEstado("Escaneo de maletas detenido");
    }
    
    private void limpiarInventario() {
        inventario.clear();
        totalTags = 0;
        actualizarEstado("Inventario limpiado");
    }
    
    private void exportarInventario() {
        // Implementar exportación CSV
        actualizarEstado("Exportando inventario...");
    }
    
    private void filtrarMovimientos(String tipo) {
        // Implementar filtrado
    }
    
    private void actualizarEstado(String mensaje) {
        Platform.runLater(() -> {
            statusLabel.setText(mensaje + " | " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        });
    }
    
    private void detenerTodo() {
        desconectarTodos();
        if (server != null) {
            server.stop();
        }
        if (database != null) {
            database.close();
        }
    }
    
    // Getters para el servidor
    public ObservableList<TagInfo> getInventario() { return inventario; }
    public ObservableList<Movimiento> getMovimientos() { return movimientos; }
    public ObservableList<Maleta> getMaletas() { return maletas; }
    public int getTotalTags() { return totalTags; }
    public int getTotalEntradas() { return totalEntradas; }
    public int getTotalSalidas() { return totalSalidas; }
    
    public static void main(String[] args) {
        launch(args);
    }
    
    // Clases de datos
    public static class LectorInfo {
        private String nombre, ip, estado;
        private int tagsDetectados;
        
        public LectorInfo(String nombre, String ip, String estado, int tagsDetectados) {
            this.nombre = nombre;
            this.ip = ip;
            this.estado = estado;
            this.tagsDetectados = tagsDetectados;
        }
        
        // Getters y setters
        public String getNombre() { return nombre; }
        public void setNombre(String nombre) { this.nombre = nombre; }
        public String getIp() { return ip; }
        public void setIp(String ip) { this.ip = ip; }
        public String getEstado() { return estado; }
        public void setEstado(String estado) { this.estado = estado; }
        public int getTagsDetectados() { return tagsDetectados; }
        public void setTagsDetectados(int tagsDetectados) { this.tagsDetectados = tagsDetectados; }
    }
    
    public static class LectorActivo {
        ImpinjReader reader;
        String nombre;
        String ip;
        
        public LectorActivo(ImpinjReader reader, String nombre, String ip) {
            this.reader = reader;
            this.nombre = nombre;
            this.ip = ip;
        }
    }
}

