import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, Movimiento } from '../../services/api.service';

@Component({
  selector: 'app-movimientos',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './movimientos.component.html',
  styleUrl: './movimientos.component.css'
})
export class MovimientosComponent implements OnInit {
  movimientos: Movimiento[] = [];
  loading = true;
  filterTipo = '';

  constructor(private apiService: ApiService) {}

  ngOnInit() {
    this.loadMovimientos();
    setInterval(() => this.loadMovimientos(), 5000);
  }

  loadMovimientos() {
    this.apiService.getMovimientos().subscribe({
      next: (data) => {
        // El backend ya devuelve movimientos sin duplicados, pero por seguridad eliminamos duplicados también en frontend
        const movimientosUnicos = new Map<string, Movimiento>();
        data.forEach(m => {
          // Si no existe o esta es más reciente, actualizar
          if (!movimientosUnicos.has(m.epc)) {
            movimientosUnicos.set(m.epc, m);
          } else {
            const existente = movimientosUnicos.get(m.epc)!;
            if (m.fecha && existente.fecha && new Date(m.fecha) > new Date(existente.fecha)) {
              movimientosUnicos.set(m.epc, m);
            }
          }
        });
        this.movimientos = Array.from(movimientosUnicos.values()).sort((a, b) => 
          new Date(b.fecha).getTime() - new Date(a.fecha).getTime()
        );
        console.log(`[MOVIMIENTOS] Cargados ${this.movimientos.length} movimientos únicos de ${data.length} totales`);
        this.loading = false;
      },
      error: (err) => {
        console.error('Error cargando movimientos:', err);
        this.loading = false;
      }
    });
  }

  get filteredMovimientos() {
    if (!this.filterTipo) return this.movimientos;
    return this.movimientos.filter(m => m.tipo === this.filterTipo);
  }

  get totalEntradas() {
    return this.movimientos.filter(m => m.tipo === 'ENTRADA').length;
  }

  get totalSalidas() {
    return this.movimientos.filter(m => m.tipo === 'SALIDA').length;
  }
}
