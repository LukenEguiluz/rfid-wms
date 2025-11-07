# Script seguro para reiniciar Docker sin perder datos

Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "Reinicio Seguro de Docker (SIN perder datos)" -ForegroundColor Cyan
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""

# Verificar datos antes de reiniciar
Write-Host "Verificando datos existentes..." -ForegroundColor Yellow
docker-compose exec -T warehouse-postgres psql -U warehouse_user -d warehouse -c "SELECT COUNT(*) as tags FROM tags; SELECT COUNT(*) as lectores FROM lectores_config; SELECT COUNT(*) as movimientos FROM movimientos;" 2>&1 | Select-String -Pattern "tags|lectores|movimientos|row" -Context 0,1

Write-Host ""
Write-Host "Reiniciando servicios (mantiene datos)..." -ForegroundColor Green
docker-compose restart

Write-Host ""
Write-Host "Esperando 15 segundos para que los servicios inicien..." -ForegroundColor Yellow
Start-Sleep -Seconds 15

Write-Host ""
Write-Host "Verificando datos después del reinicio..." -ForegroundColor Yellow
docker-compose exec -T warehouse-postgres psql -U warehouse_user -d warehouse -c "SELECT COUNT(*) as tags FROM tags; SELECT COUNT(*) as lectores FROM lectores_config; SELECT COUNT(*) as movimientos FROM movimientos;" 2>&1 | Select-String -Pattern "tags|lectores|movimientos|row" -Context 0,1

Write-Host ""
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host "Reinicio completado" -ForegroundColor Green
Write-Host "==========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "IMPORTANTE:" -ForegroundColor Red
Write-Host "  - NUNCA uses 'docker-compose down -v' (elimina datos)" -ForegroundColor Red
Write-Host "  - Usa 'docker-compose restart' para reiniciar sin perder datos" -ForegroundColor Green
Write-Host "  - Usa 'docker-compose stop' para detener" -ForegroundColor Green
Write-Host "  - Usa 'docker-compose up -d' para iniciar" -ForegroundColor Green


