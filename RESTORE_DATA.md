# Guía de Persistencia de Datos

## ⚠️ IMPORTANTE: Cómo NO perder datos

### Comandos SEGUROS (NO eliminan datos):
```bash
# Reiniciar servicios (mantiene datos)
docker-compose restart

# Detener servicios (mantiene datos)
docker-compose stop

# Iniciar servicios (mantiene datos)
docker-compose start
# o
docker-compose up -d
```

### Comandos PELIGROSOS (ELIMINAN datos):
```bash
# ❌ NO usar si quieres mantener datos:
docker-compose down -v     # Elimina volúmenes (incluye BD)
docker volume prune        # Elimina volúmenes no usados
docker-compose down        # Elimina contenedores pero mantiene volúmenes (OK)
```

## 🔄 Reinicio sin perder datos

### Opción 1: Reinicio simple (recomendado)
```bash
docker-compose restart
```

### Opción 2: Reconstruir sin eliminar datos
```bash
# Detener servicios
docker-compose stop

# Reconstruir imágenes
docker-compose build --no-cache

# Iniciar servicios (mantiene volúmenes)
docker-compose up -d
```

## 💾 Backup de Base de Datos

### Crear backup:
```bash
docker-compose exec warehouse-postgres pg_dump -U warehouse_user warehouse > backup_$(date +%Y%m%d_%H%M%S).sql
```

### Restaurar backup:
```bash
docker-compose exec -T warehouse-postgres psql -U warehouse_user warehouse < backup_YYYYMMDD_HHMMSS.sql
```

## 📊 Verificar datos existentes

### Ver tags en BD:
```bash
docker-compose exec warehouse-postgres psql -U warehouse_user -d warehouse -c "SELECT COUNT(*) FROM tags;"
```

### Ver lectores configurados:
```bash
docker-compose exec warehouse-postgres psql -U warehouse_user -d warehouse -c "SELECT * FROM lectores_config;"
```

### Ver historial:
```bash
docker-compose exec warehouse-postgres psql -U warehouse_user -d warehouse -c "SELECT COUNT(*) FROM historial;"
```

## 🔍 Verificar volúmenes persistentes

### Listar volúmenes:
```bash
docker volume ls | grep warehouse
```

### Ver detalles del volumen:
```bash
docker volume inspect warehouse-postgres-data
```

## ⚡ Si perdiste datos accidentalmente

Si usaste `docker-compose down -v` y perdiste datos:

1. **Revisa si hay backups** en la carpeta del proyecto
2. **Verifica volúmenes huérfanos**:
   ```bash
   docker volume ls -f dangling=true
   ```
3. **Si no hay backup**, los datos se perdieron permanentemente

## ✅ Configuración actual

El `docker-compose.yml` está configurado con:
- Volumen persistente: `warehouse-postgres-data`
- Ubicación: `/var/lib/postgresql/data` en el contenedor
- Persistencia: Los datos se mantienen entre reinicios

**Siempre usa `docker-compose restart` para reiniciar sin perder datos.**


