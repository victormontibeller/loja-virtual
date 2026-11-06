import { Component, EventEmitter, Output, inject } from '@angular/core';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatIconModule } from '@angular/material/icon';
import { MatButtonModule } from '@angular/material/button';
import { MatMenuModule } from '@angular/material/menu';
import { MatDividerModule } from '@angular/material/divider';
import { AsyncPipe } from '@angular/common';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [MatToolbarModule, MatIconModule, MatButtonModule, MatMenuModule, MatDividerModule, AsyncPipe],
  template: `
    <mat-toolbar color="primary">
      <button mat-icon-button (click)="toggleSidenav.emit()">
        <mat-icon>menu</mat-icon>
      </button>
      <span class="title">Loja Virtual</span>
      <span class="spacer"></span>

      @if (user$ | async; as user) {
        <button mat-button [matMenuTriggerFor]="userMenu">
          <mat-icon>account_circle</mat-icon>
          {{ user.username }}
          <mat-icon>arrow_drop_down</mat-icon>
        </button>
        <mat-menu #userMenu>
          <button mat-menu-item disabled>
            <mat-icon>badge</mat-icon> {{ user.role }}
          </button>
          <mat-divider />
          <button mat-menu-item (click)="logout()">
            <mat-icon>logout</mat-icon> Sair
          </button>
        </mat-menu>
      }
    </mat-toolbar>
  `,
  styles: [`
    .spacer { flex: 1; }
    .title  { font-size: 1.1rem; margin-left: 8px; }
  `]
})
export class NavbarComponent {
  @Output() toggleSidenav = new EventEmitter<void>();

  private auth = inject(AuthService);
  user$ = this.auth.currentUser$;

  logout(): void {
    this.auth.logout();
  }
}

