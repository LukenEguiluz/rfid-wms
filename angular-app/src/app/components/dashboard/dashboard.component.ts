import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService, Estadisticas } from '../../services/api.service';
import { RouterModule } from '@angular/router';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css'
})
export class DashboardComponent implements OnInit {
  estadisticas: Estadisticas = {
    totalTags: 0,
    totalEntradas: 0,
    totalSalidas: 0,
    lectoresActivos: 0
  };
  loading = true;

  constructor(private apiService: ApiService) {}

  ngOnInit() {
    this.loadEstadisticas();
    // Actualizar cada 5 segundos
    setInterval(() => this.loadEstadisticas(), 5000);
  }

  loadEstadisticas() {
    this.apiService.getEstadisticas().subscribe({
      next: (data) => {
        this.estadisticas = data;
        this.loading = false;
      },
      error: (err) => {
        console.error('Error cargando estadísticas:', err);
        this.loading = false;
      }
    });
  }
}

