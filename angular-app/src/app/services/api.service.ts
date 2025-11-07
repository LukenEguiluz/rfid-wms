import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

const API_URL = 'http://localhost:8080/api';

export interface Tag {
  id?: number;
  epc: string;
  lector?: string;
  antena?: number;
  lecturas: number;
  primera_vez?: string;
  ultima_vez?: string;
  rssi?: number;
  inventario_id?: string;
  perdido?: boolean;
  created_at?: string;
}

export interface Movimiento {
  id?: number;
  tipo: string;
  epc: string;
  lector?: string;
  antena?: number;
  fecha: string;
  inventario_id?: string | null;
  created_at?: string;
}

export interface Maleta {
  id?: number;
  epc: string;
  estado?: string;
  lector?: string;
  fecha?: string;
  observaciones?: string;
  inventario_id?: string | null;
  created_at?: string;
}

export interface Estadisticas {
  totalTags: number;
  totalEntradas: number;
  totalSalidas: number;
  lectoresActivos: number;
}

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  constructor(private http: HttpClient) {}

  getInventario(inventarioId?: string): Observable<Tag[]> {
    const url = inventarioId 
      ? `${API_URL}/inventario?inventario_id=${inventarioId}`
      : `${API_URL}/inventario`;
    return this.http.get<Tag[]>(url);
  }

  getMovimientos(): Observable<Movimiento[]> {
    return this.http.get<Movimiento[]>(`${API_URL}/movimientos`);
  }

  getMaletas(): Observable<Maleta[]> {
    return this.http.get<Maleta[]>(`${API_URL}/maletas`);
  }

  marcarMaleta(epc: string, tipo: 'ENTRADA' | 'SALIDA', lector?: string): Observable<any> {
    return this.http.post(`${API_URL}/maletas/marcar`, {
      epc,
      tipo,
      lector
    });
  }

  getHistorial(limite?: number): Observable<any[]> {
    const url = limite ? `${API_URL}/historial?limite=${limite}` : `${API_URL}/historial`;
    return this.http.get<any[]>(url);
  }

  getMaletasDetectadas(): Observable<{epc: string, lector: string}[]> {
    return this.http.get<{epc: string, lector: string}[]>(`${API_URL}/maletas/detectados`);
  }

  marcarMaletasMasivo(tipo: 'ENTRADA' | 'SALIDA', lector?: string): Observable<any> {
    return this.http.post(`${API_URL}/maletas/marcar-masivo`, {
      tipo,
      lector
    });
  }

  iniciarNuevoEscaneo(): Observable<any> {
    return this.http.post(`${API_URL}/maletas/nuevo-escaneo`, {});
  }

  getEstadisticas(): Observable<Estadisticas> {
    return this.http.get<Estadisticas>(`${API_URL}/estadisticas`);
  }

  getHealth(): Observable<any> {
    return this.http.get(`${API_URL}/health`);
  }

  getLectores(): Observable<Lector[]> {
    return this.http.get<Lector[]>(`${API_URL}/lectores`);
  }

  conectarLector(ip: string, nombre: string): Observable<any> {
    return this.http.post(`${API_URL}/lectores/conectar`, { ip, nombre }, {
      headers: { 'Content-Type': 'application/json' }
    });
  }

  desconectarLector(ip: string): Observable<any> {
    return this.http.post(`${API_URL}/lectores/desconectar`, { ip });
  }

  configurarLector(ip: string, tipo: string, inventarioId: string | null, activo: boolean): Observable<any> {
    return this.http.post(`${API_URL}/lectores/configurar`, { 
      ip, 
      tipo, 
      inventarioId, 
      activo 
    }, {
      headers: { 'Content-Type': 'application/json' }
    });
  }

  getInventarios(): Observable<Inventario[]> {
    return this.http.get<Inventario[]>(`${API_URL}/inventarios`);
  }

  crearInventario(nombre: string, descripcion: string): Observable<any> {
    return this.http.post(`${API_URL}/inventarios`, { nombre, descripcion }, {
      headers: { 'Content-Type': 'application/json' }
    });
  }

  configurarTiempoPerdido(inventarioId: string, minutos: number): Observable<any> {
    return this.http.post(`${API_URL}/inventarios/configurar-tiempo-perdido`, { 
      inventario_id: inventarioId,
      minutos: minutos
    }, {
      headers: { 'Content-Type': 'application/json' }
    });
  }
}

export interface Lector {
  nombre: string;
  ip: string;
  estado: string;
  tagsDetectados: number;
  tipo?: string;
  inventarioId?: string;
  activo?: boolean;
}

export interface Inventario {
  id: number;
  nombre: string;
  descripcion: string;
  activo: boolean;
  tiempo_perdido_minutos?: number;
}

