# Warehouse Manager - Sistema RFID con Angular y PostgreSQL

Sistema completo de gestión de almacén RFID con interfaz web moderna en Angular y base de datos PostgreSQL.

## 🚀 Características

- **Interfaz Web Moderna**: Aplicación Angular 17 con diseño responsivo
- **Base de Datos PostgreSQL**: Persistencia robusta de datos
- **API REST**: Backend Java con servidor HTTP embebido
- **Tiempo Real**: Actualización automática de datos
- **Docker**: Todo containerizado para fácil despliegue

## 📋 Requisitos Previos

- Docker y Docker Compose
- Node.js 20+ (solo para desarrollo local)
- Angular CLI 17+ (solo para desarrollo local)

## 🛠️ Instalación y Uso

### 1. Preparar dependencias

```bash
# Asegúrate de tener PostgreSQL JDBC en lib/
# Descargar desde: https://jdbc.postgresql.org/download/
# O usar el comando en Windows:
Invoke-WebRequest -Uri "https://jdbc.postgresql.org/download/postgresql-42.7.4.jar" -OutFile "lib/postgresql-42.7.4.jar"
```

### 2. Construir y ejecutar con Docker

```bash
# Construir todas las imágenes
docker-compose build

# Iniciar todos los servicios
docker-compose up -d

# Ver logs
docker-compose logs -f
```

### 3. Acceder a la aplicación

- **Interfaz Angular**: http://localhost:4200
- **API REST**: http://localhost:8080/api
- **PostgreSQL**: localhost:5432

### 4. Endpoints de la API

- `GET /api/health` - Estado del servicio
- `GET /api/inventario` - Lista de tags detectados
- `GET /api/movimientos` - Historial de entradas/salidas
- `GET /api/maletas` - Gestión de maletas
- `GET /api/estadisticas` - Estadísticas del sistema

## 📁 Estructura del Proyecto

```
.
├── angular-app/          # Aplicación Angular
│   ├── src/
│   │   ├── app/
│   │   │   ├── components/
│   │   │   │   ├── dashboard/
│   │   │   │   ├── inventario/
│   │   │   │   ├── movimientos/
│   │   │   │   ├── maletas/
│   │   │   │   └── lectores/
│   │   │   └── services/
│   │   └── styles.css
│   └── Dockerfile
├── com/warehouse/rfid/   # Código Java backend
├── lib/                  # JARs necesarios
├── docker-compose.yml    # Configuración Docker
└── Dockerfile           # Dockerfile del backend
```

## 🔧 Desarrollo Local (sin Docker)

### Backend

```bash
# Compilar
javac -cp "lib/*" -d out com/warehouse/rfid/*.java

# Ejecutar
java -cp "out:lib/*" com.warehouse.rfid.WarehouseServerMain
```

### Frontend

```bash
cd angular-app
npm install
ng serve
```

## 🐳 Servicios Docker

1. **postgres**: Base de datos PostgreSQL
2. **warehouse-manager**: Backend Java con API REST
3. **angular-ui**: Frontend Angular servido con Nginx

## 📊 Componentes de la Interfaz

- **Dashboard**: Vista general con estadísticas
- **Inventario**: Lista de todos los tags detectados
- **Movimientos**: Historial de entradas y salidas
- **Maletas**: Gestión de maletas/parcels
- **Lectores**: Información sobre lectores RFID

## 🔒 Variables de Entorno

### Backend (warehouse-manager)

- `DB_HOST`: Host de PostgreSQL (default: postgres)
- `DB_PORT`: Puerto de PostgreSQL (default: 5432)
- `DB_NAME`: Nombre de la base de datos (default: warehouse)
- `DB_USER`: Usuario de PostgreSQL (default: warehouse_user)
- `DB_PASSWORD`: Contraseña de PostgreSQL (default: warehouse_pass)

### PostgreSQL

- `POSTGRES_DB`: Nombre de la base de datos
- `POSTGRES_USER`: Usuario
- `POSTGRES_PASSWORD`: Contraseña

## 🛑 Detener Servicios

```bash
docker-compose down
```

Para eliminar también los volúmenes (incluyendo datos):

```bash
docker-compose down -v
```

## 📝 Notas

- La aplicación Angular se actualiza automáticamente cada 3-5 segundos
- Los datos se persisten en el volumen de PostgreSQL
- La gestión de lectores RFID se realiza desde la aplicación JavaFX (si está disponible)

## 🐛 Troubleshooting

### Error de conexión a PostgreSQL

Verificar que el servicio PostgreSQL esté corriendo:
```bash
docker-compose ps
docker-compose logs postgres
```

### Error de CORS en Angular

La API ya tiene CORS habilitado, pero si hay problemas, verificar que el proxy en `nginx.conf` esté correcto.

### La aplicación Angular no carga

Verificar logs:
```bash
docker-compose logs angular-ui
```

## 📄 Licencia

Este proyecto es parte del sistema Warehouse Manager para gestión RFID.

