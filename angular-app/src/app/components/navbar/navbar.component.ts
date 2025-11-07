import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './navbar.component.html',
  styleUrl: './navbar.component.css'
})
export class NavbarComponent {
  menuItems = [
    { path: '/dashboard', label: 'Dashboard', icon: '📊' },
    { path: '/inventario', label: 'Inventario', icon: '📦' },
    { path: '/movimientos', label: 'Movimientos', icon: '🚚' },
    { path: '/maletas', label: 'Maletas', icon: '🧳' },
    { path: '/lectores', label: 'Lectores RFID', icon: '📡' }
  ];
}

