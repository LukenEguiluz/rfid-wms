import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, Tag, Inventario } from '../../services/api.service';

@Component({
  selector: 'app-inventario',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './inventario.component.html',
  styleUrl: './inventario.component.css'
})
export class InventarioComponent implements OnInit {
  tags: Tag[] = [];
  inventarios: Inventario[] = [];
  inventarioSeleccionado: string = '';
  loading = true;
  searchTerm = '';
  lastUpdate: Date = new Date();
  showTiempoPerdidoModal = false;
  inventarioParaConfigurar: Inventario | null = null;
  minutosTiempoPerdido: number = 30;

  constructor(private apiService: ApiService) {}

  ngOnInit() {
    this.loadInventarios();
    this.loadInventario();
    setInterval(() => this.loadInventario(), 3000);
  }

  loadInventarios() {
    this.apiService.getInventarios().subscribe({
      next: (data) => {
        this.inventarios = data || [];
        if (this.inventarios.length > 0 && !this.inventarioSeleccionado) {
          this.inventarioSeleccionado = this.inventarios[0].id.toString();
        }
      },
      error: (err) => {
        console.error('Error cargando inventarios:', err);
      }
    });
  }

  loadInventario() {
    const inventarioId = this.inventarioSeleccionado && this.inventarioSeleccionado !== '' ? this.inventarioSeleccionado : undefined;
    console.log('Cargando inventario con inventarioId:', inventarioId || 'todos');
    this.apiService.getInventario(inventarioId).subscribe({
      next: (data) => {
        console.log('Datos recibidos de API:', data?.length || 0, 'tags');
        console.log('Primeros 3 tags:', data?.slice(0, 3));
        
        if (!data || data.length === 0) {
          console.warn('No se recibieron tags de la API');
          this.tags = [];
          this.loading = false;
          return;
        }
        
        // Eliminar duplicados por EPC (mantener el más reciente)
        const tagsUnicos = new Map<string, Tag>();
        (data || []).forEach(tag => {
          if (!tag || !tag.epc) {
            console.warn('Tag inválido recibido:', tag);
            return;
          }
          const existing = tagsUnicos.get(tag.epc);
          if (!existing || (tag.ultima_vez && existing.ultima_vez && tag.ultima_vez > existing.ultima_vez)) {
            tagsUnicos.set(tag.epc, tag);
          }
        });
        this.tags = Array.from(tagsUnicos.values());
        this.lastUpdate = new Date();
        this.loading = false;
        console.log('Inventario cargado:', this.tags.length, 'tags únicos después de eliminar duplicados');
        console.log('Ejemplo de tag:', this.tags[0]);
      },
      error: (err) => {
        console.error('Error cargando inventario:', err);
        this.loading = false;
      }
    });
  }

  onInventarioChange() {
    this.loadInventario();
  }

  abrirTiempoPerdidoModal(inventario: Inventario) {
    this.inventarioParaConfigurar = inventario;
    this.minutosTiempoPerdido = inventario.tiempo_perdido_minutos || 30;
    this.showTiempoPerdidoModal = true;
  }

  cerrarTiempoPerdidoModal() {
    this.showTiempoPerdidoModal = false;
    this.inventarioParaConfigurar = null;
  }

  guardarTiempoPerdido() {
    if (this.inventarioParaConfigurar) {
      this.apiService.configurarTiempoPerdido(
        this.inventarioParaConfigurar.id.toString(),
        this.minutosTiempoPerdido
      ).subscribe({
        next: () => {
          alert('Tiempo de pérdida configurado correctamente');
          this.cerrarTiempoPerdidoModal();
          this.loadInventarios();
        },
        error: (err: any) => {
          console.error('Error configurando tiempo de pérdida:', err);
          alert('Error al configurar el tiempo de pérdida');
        }
      });
    }
  }

  get filteredTags() {
    if (!this.searchTerm) return this.tags;
    return this.tags.filter(tag => 
      tag.epc.toLowerCase().includes(this.searchTerm.toLowerCase()) ||
      tag.lector?.toLowerCase().includes(this.searchTerm.toLowerCase())
    );
  }

  get uniqueLectores(): number {
    const lectores = new Set(this.tags.map(t => t.lector).filter(l => l));
    return lectores.size;
  }

  formatDate(dateStr: string | null | undefined): string {
    if (!dateStr || dateStr === null || dateStr === undefined) return '-';
    try {
      const date = new Date(dateStr);
      return date.toLocaleString('es-ES', { 
        day: '2-digit', 
        month: '2-digit', 
        year: 'numeric',
        hour: '2-digit', 
        minute: '2-digit', 
        second: '2-digit' 
      });
    } catch {
      return dateStr;
    }
  }

  getRssiClass(rssi: number | null | undefined): string {
    if (!rssi || rssi === null || rssi === undefined) return '';
    if (rssi >= -50) return 'rssi-excellent';
    if (rssi >= -70) return 'rssi-good';
    return 'rssi-weak';
  }
}
