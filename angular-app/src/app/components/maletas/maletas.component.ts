import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService, Maleta } from '../../services/api.service';

@Component({
  selector: 'app-maletas',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './maletas.component.html',
  styleUrl: './maletas.component.css'
})
export class MaletasComponent implements OnInit {
  maletas: Maleta[] = [];
  tagsDetectados: {epc: string, lector: string}[] = [];
  loading = true;
  procesando = false;

  constructor(private apiService: ApiService) {}

  ngOnInit() {
    // Iniciar nuevo escaneo al entrar a la página
    this.iniciarNuevoEscaneo();
    
    this.loadMaletas();
    this.loadTagsDetectados();
    setInterval(() => {
      this.loadMaletas();
      this.loadTagsDetectados();
    }, 3000); // Actualizar cada 3 segundos
  }

  loadMaletas() {
    this.apiService.getMaletas().subscribe({
      next: (data) => {
        // El backend ya devuelve maletas sin duplicados, pero por seguridad eliminamos duplicados también en frontend
        const maletasUnicas = new Map<string, Maleta>();
        data.forEach(m => {
          // Si no existe o esta es más reciente, actualizar
          if (!maletasUnicas.has(m.epc)) {
            maletasUnicas.set(m.epc, m);
          } else {
            const existente = maletasUnicas.get(m.epc)!;
            if (m.fecha && existente.fecha && new Date(m.fecha) > new Date(existente.fecha)) {
              maletasUnicas.set(m.epc, m);
            }
          }
        });
        this.maletas = Array.from(maletasUnicas.values());
        console.log(`[MALETAS] Cargadas ${this.maletas.length} maletas únicas de ${data.length} totales`);
        this.loading = false;
      },
      error: (err) => {
        console.error('Error cargando maletas:', err);
        this.loading = false;
      }
    });
  }

  loadTagsDetectados() {
    this.apiService.getMaletasDetectadas().subscribe({
      next: (data) => {
        this.tagsDetectados = data;
      },
      error: (err) => {
        console.error('Error cargando tags detectados:', err);
      }
    });
  }

  marcarEntradaMasivo() {
    if (this.procesando || this.tagsDetectados.length === 0) return;
    
    this.procesando = true;
    this.apiService.marcarMaletasMasivo('ENTRADA').subscribe({
      next: (response: any) => {
        console.log('Maletas marcadas como ENTRADA:', response.procesados);
        this.loadMaletas();
        this.loadTagsDetectados();
        this.procesando = false;
        alert(`${response.procesados} maletas marcadas como ENTRADA`);
      },
      error: (err) => {
        console.error('Error marcando entrada masiva:', err);
        this.procesando = false;
        alert('Error al marcar entrada: ' + (err.error?.error || err.message));
      }
    });
  }

  marcarSalidaMasivo() {
    if (this.procesando || this.tagsDetectados.length === 0) return;
    
    this.procesando = true;
    this.apiService.marcarMaletasMasivo('SALIDA').subscribe({
      next: (response: any) => {
        console.log('Maletas marcadas como SALIDA:', response.procesados);
        this.loadMaletas();
        this.loadTagsDetectados();
        this.procesando = false;
        alert(`${response.procesados} maletas marcadas como SALIDA`);
      },
      error: (err) => {
        console.error('Error marcando salida masiva:', err);
        this.procesando = false;
        alert('Error al marcar salida: ' + (err.error?.error || err.message));
      }
    });
  }

  iniciarNuevoEscaneo() {
    if (this.procesando) return;
    
    this.procesando = true;
    this.apiService.iniciarNuevoEscaneo().subscribe({
      next: () => {
        console.log('Nuevo escaneo iniciado');
        this.loadTagsDetectados();
        this.procesando = false;
      },
      error: (err) => {
        console.error('Error iniciando nuevo escaneo:', err);
        this.procesando = false;
      }
    });
  }
}

