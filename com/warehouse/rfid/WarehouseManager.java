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
    
    // Mapa de gestores de reconexión
    private Map<String, LectorReconexion> gestoresReconexion = new ConcurrentHashMap<>();
    
    // Tracking de tags en portal (para deduplicación y limpieza)
    private Map<String, Long> tagsPortalDetectados = new ConcurrentHashMap<>(); // EPC -> timestamp
    private Set<String> tagsEnLecturaActual = new HashSet<>(); // Para deduplicar en la misma lectura
    
    // Tracking de tags detectados en portal de maletas (sin duplicados)
    private Set<String> tagsMaletasDetectados = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>()); // EPC únicos
    private Map<String, String> tagsMaletasDetectadosInfo = new ConcurrentHashMap<>(); // EPC -> lector
    
    // Componentes de UI
    private TableView<LectorInfo> tablaLectores;
    private TableView<TagInfo> tablaInventario;
    private TableView<Movimiento> tablaMovimientos;
    private TableView<Maleta> tablaMaletas;
    
    // Servidor HTTP
    protected WarehouseServer server;
    
    // Base de datos
    protected WarehouseDatabase database;
    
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
        
        Label title = new Label("Warehouse Manager");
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
            inventario.addListener((javafx.collections.ListChangeListener.Change<? extends TagInfo> c) -> {
                Platform.runLater(() -> 
                    valueLabel.setText(String.valueOf(inventario.size())));
            });
        }
        
        return box;
    }
    
    private TabPane crearTabs() {
        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        
        // Tab 1: Gestión de Lectores
        Tab tabLectores = new Tab("Lectores RFID");
        tabLectores.setContent(crearPanelLectores());
        
        // Tab 2: Inventario en Tiempo Real
        Tab tabInventario = new Tab("Inventario");
        tabInventario.setContent(crearPanelInventario());
        
        // Tab 3: Entradas y Salidas
        Tab tabMovimientos = new Tab("Entradas/Salidas");
        tabMovimientos.setContent(crearPanelMovimientos());
        
        // Tab 4: Escaneo de Maletas
        Tab tabMaletas = new Tab("Maletas");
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
        
        Button conectarBtn = new Button("Conectar");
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
        
        Button desconectarTodosBtn = new Button("Desconectar Todos");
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
        Button limpiarBtn = new Button("Limpiar Inventario");
        limpiarBtn.setOnAction(e -> limpiarInventario());
        
        Button exportarBtn = new Button("Exportar CSV");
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
        
        Button iniciarEscaneoBtn = new Button("Iniciar Escaneo");
        iniciarEscaneoBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold;");
        iniciarEscaneoBtn.setOnAction(e -> iniciarEscaneoMaletas());
        
        Button detenerEscaneoBtn = new Button("Detener Escaneo");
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
        
        Label serverLabel = new Label("API Server: http://localhost:8080");
        serverLabel.setTextFill(Color.LIGHTGRAY);
        serverLabel.setFont(Font.font("Arial", 11));
        
        statusBar.getChildren().addAll(statusLabel, new Region(), serverLabel);
        HBox.setHgrow(statusBar.getChildren().get(1), Priority.ALWAYS);
        
        return statusBar;
    }
    
    // Métodos de gestión de lectores
    private void conectarLector(String ip, String nombre) {
        // Verificar si ya existe un gestor de reconexión para esta IP
        if (gestoresReconexion.containsKey(ip)) {
            actualizarEstado("Lector " + ip + " ya está siendo gestionado");
            return;
        }
        
        Platform.runLater(() -> {
            LectorInfo lectorInfo = new LectorInfo(nombre, ip, "Conectando...", 0);
            lectores.add(lectorInfo);
            actualizarEstado("Conectando a lector: " + ip);
        });
        
        // Crear gestor de reconexión
        LectorReconexion gestor = new LectorReconexion(ip, nombre, new LectorReconexion.ReconexionCallback() {
            @Override
            public void onEstadoCambiado(String ipLector, String estado, String mensaje) {
                Platform.runLater(() -> {
                    LectorInfo info = buscarLector(ipLector);
                    if (info != null) {
                        info.setEstado(estado);
                    }
                    actualizarEstado(mensaje);
                });
            }
            
            @Override
            public void onTagReportado(ImpinjReader reader, TagReport report) {
                procesarTagReport(reader, report);
            }
        });
        
        gestoresReconexion.put(ip, gestor);
        
        // Iniciar conexión (con reconexión automática)
        gestor.conectar();
        
        // Guardar referencia del reader cuando esté conectado
        new Thread(() -> {
            // Esperar a que se conecte
            int intentos = 0;
            while (!gestor.estaConectado() && intentos < 30) {
                try {
                    Thread.sleep(1000);
                    intentos++;
                } catch (InterruptedException e) {
                    break;
                }
            }
            
            if (gestor.estaConectado()) {
                LectorActivo lectorActivo = new LectorActivo(gestor.getReader(), nombre, ip);
                lectoresActivos.put(ip, lectorActivo);
            }
        }).start();
    }
    
    
    private void desconectarLector(String ip) {
        // Detener gestor de reconexión
        LectorReconexion gestor = gestoresReconexion.remove(ip);
        if (gestor != null) {
            gestor.desconectar();
        }
        
        // Desconectar lector activo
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
        // Detener todos los gestores de reconexión
        for (LectorReconexion gestor : gestoresReconexion.values()) {
            gestor.desconectar();
        }
        gestoresReconexion.clear();
        
        // Desconectar todos los lectores activos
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
        
        // Verificar configuración del lector
        LectorInfo lectorInfo = buscarLector(ipLector);
        if (lectorInfo == null) {
            System.err.println("[TAG REPORT] Lector " + ipLector + " no encontrado en la lista de lectores. Tags recibidos: " + report.getTags().size());
            return;
        }
        
        // Incrementar contador de tags detectados (independientemente de si está activo o no)
        // IMPORTANTE: Actualizar sin Platform.runLater() para funcionar en modo headless
        int nuevoContador = lectorInfo.getTagsDetectados() + report.getTags().size();
        lectorInfo.setTagsDetectados(nuevoContador);
        System.out.println("[TAG REPORT] Contador actualizado para " + ipLector + ": " + nuevoContador + " tags detectados");
        
        if (!lectorInfo.isActivo()) {
            System.err.println("[TAG REPORT] Lector " + ipLector + " no está activo. Tags recibidos pero no procesados: " + report.getTags().size());
            System.err.println("[TAG REPORT] Configura el lector y actívalo desde la interfaz web para procesar lecturas.");
            return;
        }
        
        String tipoLector = lectorInfo.getTipo();
        String inventarioId = lectorInfo.getInventarioId();
        
        if (tipoLector == null || tipoLector.isEmpty()) {
            System.err.println("[TAG REPORT] Lector " + ipLector + " no tiene tipo configurado. Tags recibidos pero no procesados: " + report.getTags().size());
            System.err.println("[TAG REPORT] Configura el tipo de lector desde la interfaz web (Inventario, Portal Entrada/Salida, o Portal Maletas).");
            return;
        }
        
        System.out.println("[TAG REPORT] Procesando " + report.getTags().size() + " tags del lector " + ipLector + " (Tipo: " + tipoLector + ", Activo: " + lectorInfo.isActivo() + ")");
        
        // Limpiar duplicados de la lectura anterior para portal
        if ("PORTAL".equals(tipoLector) || "PORTAL_ENTRADA".equals(tipoLector) || "PORTAL_SALIDA".equals(tipoLector)) {
            tagsEnLecturaActual.clear();
        }
        
        for (Tag tag : report.getTags()) {
            String epc = tag.getEpc().toHexString();
            short antena = tag.isAntennaPortNumberPresent() ? tag.getAntennaPortNumber() : 0;
            int lecturas = tag.isSeenCountPresent() ? tag.getTagSeenCount() : 1;
            double rssi = tag.isPeakRssiInDbmPresent() ? tag.getPeakRssiInDbm() : 0.0;
            String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            
            // Procesar según tipo de lector (sin Platform.runLater para funcionar en headless)
            System.out.println("[TAG REPORT] Procesando tag EPC: " + epc + ", Tipo: " + tipoLector + ", InventarioId: " + inventarioId);
            if ("INVENTARIO".equals(tipoLector)) {
                // Procesar como inventario
                if (inventarioId != null && !inventarioId.isEmpty()) {
                    // Validar que el inventario existe
                    if (database.existeInventario(inventarioId)) {
                        procesarTagInventario(epc, nombreLector, antena, lecturas, fecha, rssi, inventarioId);
                    } else {
                        System.err.println("[TAG REPORT] ERROR: Inventario " + inventarioId + " no existe para lector " + ipLector + ". Tag no procesado: " + epc);
                        System.err.println("[TAG REPORT] Configura un inventario válido en la configuración del lector.");
                    }
                } else {
                    System.err.println("[TAG REPORT] ERROR: Lector de tipo INVENTARIO no tiene inventario_id configurado. Tag no procesado: " + epc);
                    System.err.println("[TAG REPORT] Configura un inventario en la configuración del lector.");
                }
            } else if ("PORTAL".equals(tipoLector) || "PORTAL_ENTRADA".equals(tipoLector) || "PORTAL_SALIDA".equals(tipoLector)) {
                // Portal unificado: determina entrada/salida automáticamente
                procesarTagPortal(epc, nombreLector, antena, fecha);
            } else if ("PORTAL_MALETAS".equals(tipoLector)) {
                // Portal de maletas: detectar y guardar sin duplicados
                // Solo agregar si no está ya detectado
                if (!tagsMaletasDetectados.contains(epc)) {
                    tagsMaletasDetectados.add(epc);
                    tagsMaletasDetectadosInfo.put(epc, nombreLector);
                    System.out.println("[MALETAS] Tag detectado (nuevo): " + epc + " en lector " + nombreLector);
                } else {
                    // Actualizar info del lector si es diferente
                    tagsMaletasDetectadosInfo.put(epc, nombreLector);
                }
                // No guardamos en historial aquí para evitar duplicados
            }
            // El contador ya se incrementó arriba antes de verificar si está activo
        }
    }
    
    private void procesarTagInventario(String epc, String nombreLector, short antena, int lecturas, 
                                       String fecha, double rssi, String inventarioId) {
        // Validaciones básicas
        if (epc == null || epc.trim().isEmpty()) {
            System.err.println("[INVENTARIO] Error: EPC vacío o nulo");
            return;
        }
        if (inventarioId == null || inventarioId.trim().isEmpty()) {
            System.err.println("[INVENTARIO] Error: inventarioId vacío o nulo para tag " + epc);
            return;
        }
        // Validar que el inventario existe
        if (!database.existeInventario(inventarioId)) {
            System.err.println("[INVENTARIO] Error: Inventario " + inventarioId + " no existe para tag " + epc);
            return;
        }
        if (nombreLector == null || nombreLector.trim().isEmpty()) {
            nombreLector = "Desconocido";
        }
        
        System.out.println("[INVENTARIO] Procesando tag EPC: " + epc + " del lector " + nombreLector + " (antena " + antena + ", inventario: " + inventarioId + ")");
        
        TagInfo tagInfo = buscarTagEnInventario(epc);
        boolean esNuevo = (tagInfo == null);
        String estadoAnterior = esNuevo ? "No en inventario" : ("En inventario " + (tagInfo.getInventarioId() != null ? tagInfo.getInventarioId() : "sin asignar"));
        
        // Si el tag ya está en otro inventario, registrar transferencia
        if (tagInfo != null && tagInfo.getInventarioId() != null && !tagInfo.getInventarioId().equals(inventarioId)) {
            System.out.println("[INVENTARIO] Tag " + epc + " transferido de inventario " + tagInfo.getInventarioId() + " a " + inventarioId);
            estadoAnterior = "En inventario " + tagInfo.getInventarioId();
        }
        
        if (tagInfo == null) {
            tagInfo = new TagInfo(epc, nombreLector, antena, lecturas, fecha, fecha, rssi, inventarioId, false);
            inventario.add(tagInfo);
            totalTags++;
            System.out.println("[INVENTARIO] Nuevo tag agregado al inventario. Total: " + totalTags);
        } else {
            tagInfo.setLecturas(lecturas);
            tagInfo.setUltimaVez(fecha);
            tagInfo.setRssi(rssi);
            tagInfo.setInventarioId(inventarioId);
            tagInfo.setPerdido(false); // Si se detecta, ya no está perdido
            System.out.println("[INVENTARIO] Tag actualizado. Lecturas: " + lecturas);
        }
        
        // Guardar en base de datos
        try {
            database.guardarTag(tagInfo);
            System.out.println("[INVENTARIO] Tag guardado en base de datos: " + epc + " (inventario: " + inventarioId + ")");
            // Guardar en historial
            database.guardarHistorial(
                "INVENTARIO",
                epc,
                inventarioId,
                nombreLector,
                (int)antena,
                estadoAnterior,
                "En inventario " + inventarioId,
                "Lecturas: " + lecturas + ", RSSI: " + rssi
            );
        } catch (Exception e) {
            System.err.println("[INVENTARIO] Error guardando tag en BD: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void procesarTagPortal(String epc, String nombreLector, short antena, String fecha) {
        // Validaciones básicas
        if (epc == null || epc.trim().isEmpty()) {
            System.err.println("[PORTAL] Error: EPC vacío o nulo, ignorando tag");
            return;
        }
        if (nombreLector == null || nombreLector.trim().isEmpty()) {
            nombreLector = "Desconocido";
        }
        
        // Ignorar duplicados en la misma lectura
        if (tagsEnLecturaActual.contains(epc)) {
            // Si ya está en la lectura actual, solo actualizar timestamp
            tagsPortalDetectados.put(epc, System.currentTimeMillis());
            return; // Ya procesado en esta lectura
        }
        tagsEnLecturaActual.add(epc);
        
        // Registrar detección con timestamp (siempre actualizar si ya existe)
        long timestamp = System.currentTimeMillis();
        tagsPortalDetectados.put(epc, timestamp);
        
        // Verificar si el tag existe en algún inventario
        String inventarioId = database.obtenerInventarioDelTag(epc);
        String tipoMovimiento;
        String estadoAnterior = inventarioId != null && !inventarioId.isEmpty() ? ("En inventario " + inventarioId) : "No en inventario";
        String estadoNuevo;
        
        if (inventarioId == null || inventarioId.isEmpty()) {
            // Si NO existe en ningún inventario → es ENTRADA (pendiente a inventario, NO agregar automáticamente)
            tipoMovimiento = "ENTRADA";
            estadoNuevo = "Entrada detectada (pendiente a inventario)";
            totalEntradas++;
            System.out.println("[PORTAL] Tag " + epc + " no existe en inventario → ENTRADA (pendiente)");
        } else {
            // Validar que el inventario existe antes de procesar salida
            if (!database.existeInventario(inventarioId)) {
                System.err.println("[PORTAL] Error: Inventario " + inventarioId + " no existe para tag " + epc + ", tratando como ENTRADA");
                inventarioId = null;
                tipoMovimiento = "ENTRADA";
                estadoNuevo = "Entrada detectada (inventario anterior inválido)";
                totalEntradas++;
            } else {
                // Si existe en algún inventario → es SALIDA (remover del inventario)
                tipoMovimiento = "SALIDA";
                estadoNuevo = "Salida del inventario " + inventarioId;
                // Remover del inventario
                database.removerTagDeInventario(epc);
                // Remover de la lista en memoria también
                TagInfo tagInfo = buscarTagEnInventario(epc);
                if (tagInfo != null) {
                    inventario.remove(tagInfo);
                    totalTags--;
                }
                totalSalidas++;
                System.out.println("[PORTAL] Tag " + epc + " existe en inventario " + inventarioId + " → SALIDA (removido del inventario)");
                
                // Remover del tracking de portal (ya procesado como salida)
                tagsPortalDetectados.remove(epc);
            }
        }
        
        // Registrar movimiento con inventario_id (puede ser null si es entrada nueva)
        Movimiento movimiento = new Movimiento(tipoMovimiento, epc, nombreLector, antena, fecha, inventarioId);
        movimientos.add(0, movimiento); // Agregar al inicio
        if (movimientos.size() > 1000) {
            movimientos.remove(movimientos.size() - 1); // Limitar a 1000
        }
        
        database.guardarMovimiento(movimiento);
        
        // Guardar en historial
        database.guardarHistorial(
            tipoMovimiento, 
            epc, 
            inventarioId, 
            nombreLector, 
            (int)antena, 
            estadoAnterior, 
            estadoNuevo, 
            "Detectado en portal"
        );
    }
    
    // Limpiar tags del portal después de 60 segundos (marcar como salida)
    public void iniciarLimpiezaPortal() {
        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(60000); // 60 segundos
                    
                    long ahora = System.currentTimeMillis();
                    List<String> tagsParaEliminar = new ArrayList<>();
                    
                    // Encontrar tags que llevan más de 60 segundos sin detectarse
                    for (Map.Entry<String, Long> entry : tagsPortalDetectados.entrySet()) {
                        String epc = entry.getKey();
                        long timestamp = entry.getValue();
                        
                        if (ahora - timestamp >= 60000) {
                            tagsParaEliminar.add(epc);
                        }
                    }
                    
                    // Procesar tags que deben eliminarse (marcar como salida)
                    for (String epc : tagsParaEliminar) {
                        procesarSalidaPorTiempo(epc);
                        tagsPortalDetectados.remove(epc);
                    }
                    
                    // Limpiar set de duplicados
                    tagsEnLecturaActual.clear();
                    
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }).start();
    }
    
    private void procesarSalidaPorTiempo(String epc) {
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        
        // Verificar si está en inventario
        String inventarioId = database.obtenerInventarioDelTag(epc);
        
        if (inventarioId != null && !inventarioId.isEmpty()) {
            // Si está en inventario, removerlo
            database.removerTagDeInventario(epc);
            TagInfo tagInfo = buscarTagEnInventario(epc);
            if (tagInfo != null) {
                inventario.remove(tagInfo);
                totalTags--;
            }
            
            // Registrar como salida
            Movimiento movimiento = new Movimiento("SALIDA", epc, "Portal", 0, fecha);
            movimientos.add(0, movimiento);
            if (movimientos.size() > 1000) {
                movimientos.remove(movimientos.size() - 1);
            }
            
            database.guardarMovimiento(movimiento);
            database.guardarHistorial(
                "SALIDA",
                epc,
                inventarioId,
                "Portal",
                null,
                "En inventario " + inventarioId,
                "Salida por tiempo (60 segundos)",
                "Eliminado automáticamente después de 60 segundos sin detectar"
            );
            
            totalSalidas++;
            System.out.println("[PORTAL] Tag " + epc + " eliminado por tiempo (60 segundos) - marcado como SALIDA");
        }
    }
    
    // Obtener tags detectados en portal de maletas (sin duplicados)
    public List<Map<String, String>> obtenerTagsMaletasDetectados() {
        List<Map<String, String>> tags = new ArrayList<>();
        for (String epc : tagsMaletasDetectados) {
            Map<String, String> tagInfo = new HashMap<>();
            tagInfo.put("epc", epc);
            tagInfo.put("lector", tagsMaletasDetectadosInfo.getOrDefault(epc, "Desconocido"));
            tags.add(tagInfo);
        }
        return tags;
    }
    
    // Limpiar tags detectados (iniciar nuevo escaneo)
    public void limpiarTagsMaletasDetectados() {
        int cantidad = tagsMaletasDetectados.size();
        tagsMaletasDetectados.clear();
        tagsMaletasDetectadosInfo.clear();
        System.out.println("[MALETAS] Nuevo escaneo iniciado. Tags limpiados: " + cantidad);
    }
    
    // Marcar masivamente todos los tags detectados como entrada o salida
    public int marcarMaletasMasivamente(String tipo, String lector) {
        int procesados = 0;
        List<String> tagsParaProcesar = new ArrayList<>(tagsMaletasDetectados);
        
        for (String epc : tagsParaProcesar) {
            try {
                String lectorTag = tagsMaletasDetectadosInfo.getOrDefault(epc, lector != null ? lector : "Manual");
                marcarMaletaEntradaSalida(epc, tipo, lectorTag);
                // Remover del set de detectados después de procesar
                tagsMaletasDetectados.remove(epc);
                tagsMaletasDetectadosInfo.remove(epc);
                procesados++;
            } catch (Exception e) {
                System.err.println("[MALETAS] Error procesando tag " + epc + ": " + e.getMessage());
            }
        }
        
        System.out.println("[MALETAS] Procesados masivamente " + procesados + " tags como " + tipo);
        return procesados;
    }
    
    // Método público para marcar entrada/salida de maleta manualmente
    public void marcarMaletaEntradaSalida(String epc, String tipo, String lector) {
        // Validaciones básicas
        if (epc == null || epc.trim().isEmpty()) {
            System.err.println("[MALETAS] Error: EPC vacío o nulo");
            return;
        }
        if (tipo == null || (!tipo.equals("ENTRADA") && !tipo.equals("SALIDA"))) {
            System.err.println("[MALETAS] Error: Tipo inválido: " + tipo + ". Debe ser ENTRADA o SALIDA");
            return;
        }
        if (lector == null || lector.trim().isEmpty()) {
            lector = "Manual";
        }
        
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String estado = tipo.equals("ENTRADA") ? "Entrada" : "Salida";
        String observaciones = "Marcado manualmente como " + tipo.toLowerCase();
        
        // Aplicar lógica de inventario igual que el portal
        String inventarioId = database.obtenerInventarioDelTag(epc);
        
        if (tipo.equals("SALIDA")) {
            if (inventarioId != null && !inventarioId.isEmpty()) {
                // Validar que el inventario existe
                if (database.existeInventario(inventarioId)) {
                    // Si es SALIDA y está en inventario, removerlo
                    database.removerTagDeInventario(epc);
                    TagInfo tagInfo = buscarTagEnInventario(epc);
                    if (tagInfo != null) {
                        inventario.remove(tagInfo);
                        totalTags--;
                    }
                    observaciones += " - Removido del inventario " + inventarioId;
                } else {
                    System.err.println("[MALETAS] Error: Inventario " + inventarioId + " no existe para tag " + epc);
                    inventarioId = null;
                    observaciones += " - Inventario anterior inválido";
                }
            } else {
                observaciones += " - Tag no estaba en ningún inventario";
            }
        } else if (tipo.equals("ENTRADA")) {
            // Si es ENTRADA, no agregar automáticamente al inventario (pendiente)
            observaciones += " - Pendiente a inventario";
            // Limpiar inventario_id para entradas nuevas
            inventarioId = null;
        }
        
        // Crear registro de maleta con inventario_id
        Maleta maleta = new Maleta(epc, estado, lector, fecha, observaciones, inventarioId);
        maletas.add(0, maleta);
        if (maletas.size() > 1000) {
            maletas.remove(maletas.size() - 1);
        }
        
        database.guardarMaleta(maleta);
        
        // Guardar en historial
        database.guardarHistorial(
            "MALETA_" + tipo,
            epc,
            inventarioId,
            lector,
            null,
            inventarioId != null && !inventarioId.isEmpty() ? ("En inventario " + inventarioId) : "No en inventario",
            estado,
            observaciones
        );
        
        System.out.println("[MALETAS] Maleta " + epc + " marcada como " + tipo);
    }
    
    // Obtener maletas procesadas (sin duplicados) desde BD
    public List<Maleta> obtenerMaletasDetectadas() {
        // Obtener directamente desde BD con deduplicación SQL
        return database.obtenerMaletasUnicas();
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
    
    protected void detenerTodo() {
        desconectarTodos();
        if (server != null) {
            server.stop();
        }
        if (database != null) {
            database.close();
        }
        
        // Asegurar que todos los hilos de reconexión se detengan
        for (LectorReconexion gestor : gestoresReconexion.values()) {
            gestor.desconectar();
        }
    }
    
    // Getters para el servidor
    public ObservableList<TagInfo> getInventario() { return inventario; }
    public ObservableList<Movimiento> getMovimientos() { return movimientos; }
    public List<Movimiento> getMovimientosUnicos() {
        // Obtener directamente desde BD con deduplicación SQL
        return database.obtenerMovimientosUnicos();
    }
    public ObservableList<Maleta> getMaletas() { return maletas; }
    public ObservableList<LectorInfo> getLectores() { return lectores; }
    public Map<String, LectorActivo> getLectoresActivos() { return lectoresActivos; }
    public int getTotalTags() { return totalTags; }
    public int getTotalEntradas() { return totalEntradas; }
    public int getTotalSalidas() { return totalSalidas; }
    
    // Métodos públicos para API (sin Platform.runLater para modo headless)
    public void conectarLectorDesdeAPI(String ip, String nombre) {
        // Verificar si ya existe un gestor de reconexión para esta IP
        if (gestoresReconexion.containsKey(ip)) {
            System.out.println("Lector " + ip + " ya está siendo gestionado");
            return;
        }
        
        // Guardar o actualizar configuración en base de datos PRIMERO
        Map<String, Object> config = database.obtenerConfiguracionLector(ip);
        if (config.isEmpty()) {
            // Si no existe, crear nueva configuración
            database.guardarConfiguracionLector(ip, nombre, null, null, false);
            System.out.println("[DB] Nueva configuración de lector guardada: " + ip + " (" + nombre + ")");
        } else {
            // Si existe, actualizar el nombre si ha cambiado
            String nombreExistente = (String)config.get("nombre");
            if (nombreExistente == null || !nombreExistente.equals(nombre)) {
                String tipo = config.get("tipo") != null ? (String)config.get("tipo") : null;
                String inventarioId = config.get("inventario_id") != null ? (String)config.get("inventario_id") : null;
                boolean activo = config.get("activo") != null ? (Boolean)config.get("activo") : false;
                database.guardarConfiguracionLector(ip, nombre, tipo, inventarioId, activo);
                System.out.println("[DB] Configuración de lector actualizada: " + ip + " (nombre: " + nombre + ")");
            }
        }
        
        // Cargar configuración desde base de datos (después de guardar)
        config = database.obtenerConfiguracionLector(ip);
        String tipo = config.get("tipo") != null ? (String)config.get("tipo") : null;
        String inventarioId = config.get("inventario_id") != null ? (String)config.get("inventario_id") : null;
        boolean activo = config.get("activo") != null ? (Boolean)config.get("activo") : false;
        
        // Agregar lector a la lista (sin Platform.runLater)
        LectorInfo lectorInfo = new LectorInfo(nombre, ip, "Conectando...", 0, tipo, inventarioId, activo);
        lectores.add(lectorInfo);
        System.out.println("Conectando a lector: " + ip + " (Tipo: " + tipo + ", Activo: " + activo + ")");
        
        // Crear gestor de reconexión
        LectorReconexion gestor = new LectorReconexion(ip, nombre, new LectorReconexion.ReconexionCallback() {
            @Override
            public void onEstadoCambiado(String ipLector, String estado, String mensaje) {
                // Sin Platform.runLater para modo headless
                LectorInfo info = buscarLector(ipLector);
                if (info != null) {
                    info.setEstado(estado);
                }
                System.out.println(mensaje);
            }
            
            @Override
            public void onTagReportado(ImpinjReader reader, TagReport report) {
                procesarTagReport(reader, report);
            }
        });
        
        gestoresReconexion.put(ip, gestor);
        
        // Iniciar conexión (con reconexión automática)
        gestor.conectar();
        
        // Guardar referencia del reader cuando esté conectado
        new Thread(() -> {
            // Esperar a que se conecte
            int intentos = 0;
            while (!gestor.estaConectado() && intentos < 30) {
                try {
                    Thread.sleep(1000);
                    intentos++;
                } catch (InterruptedException e) {
                    break;
                }
            }
            
            if (gestor.estaConectado()) {
                LectorActivo lectorActivo = new LectorActivo(gestor.getReader(), nombre, ip);
                lectoresActivos.put(ip, lectorActivo);
                System.out.println("Lector conectado exitosamente: " + nombre + " (" + ip + ")");
            }
        }).start();
    }
    
    public void desconectarLectorDesdeAPI(String ip) {
        // Detener gestor de reconexión
        LectorReconexion gestor = gestoresReconexion.remove(ip);
        if (gestor != null) {
            gestor.desconectar();
        }
        
        // Desconectar lector activo
        LectorActivo lector = lectoresActivos.remove(ip);
        if (lector != null) {
            try {
                lector.reader.stop();
                lector.reader.disconnect();
            } catch (Exception e) {
                System.err.println("Error desconectando lector: " + e.getMessage());
            }
        }
        
        // Remover de la lista
        lectores.removeIf(l -> l.getIp().equals(ip));
        System.out.println("Lector desconectado: " + ip);
    }
    
    public void configurarLectorDesdeAPI(String ip, String tipo, String inventarioId, boolean activo) {
        // Validaciones básicas
        if (ip == null || ip.trim().isEmpty()) {
            System.err.println("[CONFIG] Error: IP vacía o nula");
            return;
        }
        if (tipo == null || tipo.trim().isEmpty()) {
            System.err.println("[CONFIG] Error: Tipo de lector vacío o nulo para IP " + ip);
            return;
        }
        
        // Validar que si es tipo INVENTARIO, tenga inventario_id válido
        if ("INVENTARIO".equals(tipo)) {
            if (inventarioId == null || inventarioId.trim().isEmpty()) {
                System.err.println("[CONFIG] Error: Lector tipo INVENTARIO requiere inventario_id. IP: " + ip);
                return;
            }
            if (!database.existeInventario(inventarioId)) {
                System.err.println("[CONFIG] Error: Inventario " + inventarioId + " no existe para lector " + ip);
                return;
            }
        }
        
        // Obtener configuración existente de BD para mantener el nombre
        Map<String, Object> configExistente = database.obtenerConfiguracionLector(ip);
        String nombre = configExistente.get("nombre") != null ? (String)configExistente.get("nombre") : ip;
        
        // SIEMPRE guardar en base de datos (incluso si el lector no está conectado)
        database.guardarConfiguracionLector(ip, nombre, tipo, inventarioId, activo);
        System.out.println("[CONFIG] Lector " + ip + " configurado en BD: Tipo=" + tipo + ", Inventario=" + inventarioId + ", Activo=" + activo);
        
        // Si el lector está en la lista en memoria, actualizar también
        LectorInfo lectorInfo = buscarLector(ip);
        if (lectorInfo != null) {
            lectorInfo.setTipo(tipo);
            lectorInfo.setInventarioId(inventarioId);
            lectorInfo.setActivo(activo);
            System.out.println("[CONFIG] Lector " + ip + " actualizado en memoria también");
        } else {
            System.out.println("[CONFIG] Lector " + ip + " no está conectado actualmente, pero configuración guardada en BD");
        }
        
        // Si se activa y no está conectado, intentar conectar
        if (activo && lectorInfo == null) {
            System.out.println("[CONFIG] Lector activado pero no conectado. Intentando conectar...");
            try {
                conectarLectorDesdeAPI(ip, nombre);
            } catch (Exception e) {
                System.err.println("[CONFIG] Error conectando lector activado: " + e.getMessage());
            }
        }
    }
    
    public List<Map<String, Object>> obtenerInventariosDesdeAPI() {
        return database.obtenerInventarios();
    }
    
    public void crearInventarioDesdeAPI(String nombre, String descripcion) {
        database.crearInventario(nombre, descripcion);
        System.out.println("Inventario creado: " + nombre);
    }
    
    public static void main(String[] args) {
        // Verificar si hay display disponible (para Docker/headless)
        String display = System.getenv("DISPLAY");
        boolean headless = System.getProperty("java.awt.headless", "false").equals("true");
        
        if (display == null || headless || args.length > 0 && args[0].equals("--headless")) {
            // Modo servidor sin GUI
            System.out.println("========================================");
            System.out.println("Iniciando Warehouse Manager (modo servidor)");
            System.out.println("========================================");
            System.out.println("No hay display disponible - iniciando solo servidor API");
            
            WarehouseManager manager = new WarehouseManager();
            manager.database = new WarehouseDatabase();
            manager.database.initialize();
            
            manager.server = new WarehouseServer(manager, manager.database);
            manager.server.start();
            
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
        } else {
            // Modo GUI normal
            launch(args);
        }
    }
    
    // Clases de datos
    public static class LectorInfo {
        private String nombre, ip, estado, tipo, inventarioId;
        private int tagsDetectados;
        private boolean activo;
        
        public LectorInfo(String nombre, String ip, String estado, int tagsDetectados) {
            this(nombre, ip, estado, tagsDetectados, null, null, false);
        }
        
        public LectorInfo(String nombre, String ip, String estado, int tagsDetectados, 
                         String tipo, String inventarioId, boolean activo) {
            this.nombre = nombre;
            this.ip = ip;
            this.estado = estado;
            this.tagsDetectados = tagsDetectados;
            this.tipo = tipo;
            this.inventarioId = inventarioId;
            this.activo = activo;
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
        public String getTipo() { return tipo; }
        public void setTipo(String tipo) { this.tipo = tipo; }
        public String getInventarioId() { return inventarioId; }
        public void setInventarioId(String inventarioId) { this.inventarioId = inventarioId; }
        public boolean isActivo() { return activo; }
        public void setActivo(boolean activo) { this.activo = activo; }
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

