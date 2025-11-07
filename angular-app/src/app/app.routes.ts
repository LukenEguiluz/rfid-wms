import { Routes } from '@angular/router';
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { InventarioComponent } from './components/inventario/inventario.component';
import { MovimientosComponent } from './components/movimientos/movimientos.component';
import { MaletasComponent } from './components/maletas/maletas.component';
import { LectoresComponent } from './components/lectores/lectores.component';

export const routes: Routes = [
  { path: '', redirectTo: '/dashboard', pathMatch: 'full' },
  { path: 'dashboard', component: DashboardComponent },
  { path: 'inventario', component: InventarioComponent },
  { path: 'movimientos', component: MovimientosComponent },
  { path: 'maletas', component: MaletasComponent },
  { path: 'lectores', component: LectoresComponent }
];

