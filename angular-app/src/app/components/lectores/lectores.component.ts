import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService, Lector, Inventario } from '../../services/api.service';

@Component({
  selector: 'app-lectores',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './lectores.component.html',
  styleUrl: './lectores.component.css'
})
export class LectoresComponent implements OnInit {
  lectores: Lector[] = [];
  inventarios: Inventario[] = [];
  loading = true;
  showForm = false;
  showConfigForm = false;
  selectedLector: Lector | null = null;
  
  // Formulario nuevo lector
  nuevoLector = {
    ip: '',
    nombre: ''
  };
  
  // Formulario configuración
  configLector = {
    tipo: '',
    inventarioId: '',
    activo: false
  };
  
  message = '';
  messageType: 'success' | 'error' | '' = '';
  
  tiposLector = [
    { value: 'INVENTARIO', label: 'Inventario' },
    { value: 'PORTAL_ENTRADA', label: 'Portal de Entrada' },
    { value: 'PORTAL_SALIDA', label: 'Portal de Salida' },
    { value: 'PORTAL_MALETAS', label: 'Portal de Maletas' }
  ];

  constructor(private apiService: ApiService) {}

  ngOnInit() {
    this.loadLectores();
    this.loadInventarios();
    setInterval(() => this.loadLectores(), 3000);
  }

  loadLectores() {
    this.apiService.getLectores().subscribe({
      next: (data) => {
        this.lectores = data;
        this.loading = false;
      },
      error: (err) => {
        console.error('Error cargando lectores:', err);
        this.loading = false;
      }
    });
  }

  loadInventarios() {
    this.apiService.getInventarios().subscribe({
      next: (data) => {
        this.inventarios = data;
      },
      error: (err) => {
        console.error('Error cargando inventarios:', err);
      }
    });
  }

  conectarLector() {
    if (!this.nuevoLector.ip.trim()) {
      this.showMessage('Por favor ingresa una IP', 'error');
      return;
    }

    const nombre = this.nuevoLector.nombre.trim() || this.nuevoLector.ip;
    
    this.apiService.conectarLector(this.nuevoLector.ip, nombre).subscribe({
      next: (response: any) => {
        this.showMessage('Lector conectado exitosamente', 'success');
        this.nuevoLector = { ip: '', nombre: '' };
        this.showForm = false;
        setTimeout(() => this.loadLectores(), 1000);
      },
      error: (err) => {
        this.showMessage('Error al conectar lector: ' + (err.error?.error || err.message), 'error');
      }
    });
  }

  desconectarLector(ip: string) {
    if (!confirm(`¿Desconectar el lector ${ip}?`)) {
      return;
    }

    this.apiService.desconectarLector(ip).subscribe({
      next: (response: any) => {
        this.showMessage('Lector desconectado exitosamente', 'success');
        setTimeout(() => this.loadLectores(), 1000);
      },
      error: (err) => {
        this.showMessage('Error al desconectar lector', 'error');
      }
    });
  }

  toggleForm() {
    this.showForm = !this.showForm;
    this.message = '';
  }

  showMessage(text: string, type: 'success' | 'error') {
    this.message = text;
    this.messageType = type;
    setTimeout(() => {
      this.message = '';
      this.messageType = '';
    }, 5000);
  }

  getEstadoClass(estado: string): string {
    if (estado === 'Conectado') return 'badge-success';
    if (estado === 'Desconectado') return 'badge-danger';
    return 'badge-warning';
  }

  abrirConfiguracion(lector: Lector) {
    this.selectedLector = lector;
    this.configLector = {
      tipo: lector.tipo || '',
      inventarioId: lector.inventarioId || '',
      activo: lector.activo || false
    };
    this.showConfigForm = true;
  }

  cerrarConfiguracion() {
    this.showConfigForm = false;
    this.selectedLector = null;
    this.configLector = {
      tipo: '',
      inventarioId: '',
      activo: false
    };
  }

  guardarConfiguracion() {
    if (!this.selectedLector) return;
    
    if (!this.configLector.tipo) {
      this.showMessage('Por favor selecciona un tipo de lector', 'error');
      return;
    }

    if (this.configLector.tipo === 'INVENTARIO' && !this.configLector.inventarioId) {
      this.showMessage('Por favor selecciona un inventario', 'error');
      return;
    }

    this.apiService.configurarLector(
      this.selectedLector.ip,
      this.configLector.tipo,
      this.configLector.inventarioId || null,
      this.configLector.activo
    ).subscribe({
      next: (response: any) => {
        this.showMessage('Configuración guardada exitosamente', 'success');
        this.cerrarConfiguracion();
        setTimeout(() => this.loadLectores(), 1000);
      },
      error: (err) => {
        this.showMessage('Error al guardar configuración: ' + (err.error?.error || err.message), 'error');
      }
    });
  }

  crearInventario() {
    const nombre = prompt('Nombre del inventario:');
    if (!nombre || !nombre.trim()) {
      return;
    }
    const descripcion = prompt('Descripción (opcional):') || '';

    this.apiService.crearInventario(nombre.trim(), descripcion).subscribe({
      next: (response: any) => {
        this.showMessage('Inventario creado exitosamente', 'success');
        this.loadInventarios();
      },
      error: (err) => {
        this.showMessage('Error al crear inventario: ' + (err.error?.error || err.message), 'error');
      }
    });
  }

  getTipoLabel(tipo: string | undefined): string {
    if (!tipo) return 'Sin configurar';
    const tipoObj = this.tiposLector.find(t => t.value === tipo);
    return tipoObj ? tipoObj.label : tipo;
  }

  getInventarioNombre(inventarioId: string | undefined): string {
    if (!inventarioId) return '';
    const inv = this.inventarios.find(i => i.id.toString() === inventarioId);
    return inv ? inv.nombre : inventarioId;
  }

  requiereInventario(): boolean {
    return this.configLector.tipo === 'INVENTARIO';
  }

  hayLectoresSinConfigurar(): boolean {
    return this.lectores.some(l => !l.tipo || !l.activo);
  }
}

