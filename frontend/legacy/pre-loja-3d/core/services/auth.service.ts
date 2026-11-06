import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { TokenStorageService } from './token-storage.service';
import { LoginDTO, RegisterDTO, TokenDTO, CurrentUser } from '../models/auth.model';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http    = inject(HttpClient);
  private readonly router  = inject(Router);
  private readonly storage = inject(TokenStorageService);

  private readonly apiUrl = `${environment.apiUrl}/auth`;

  private _currentUser$ = new BehaviorSubject<CurrentUser | null>(
    this.storage.getUser()
  );

  /** Observable com o usuário logado (null = não autenticado) */
  currentUser$ = this._currentUser$.asObservable();

  constructor() {
    // Ao inicializar a app, invalida sessão se token já expirou
    if (this.storage.isTokenExpired()) {
      this.storage.clear();
      this._currentUser$.next(null);
    }
  }

  login(dto: LoginDTO): Observable<TokenDTO> {
    return this.http.post<TokenDTO>(`${this.apiUrl}/login`, dto).pipe(
      tap(res => this._saveSession(res))
    );
  }

  register(dto: RegisterDTO): Observable<TokenDTO> {
    return this.http.post<TokenDTO>(`${this.apiUrl}/register`, dto).pipe(
      tap(res => this._saveSession(res))
    );
  }

  logout(expired = false): void {
    this.storage.clear();
    this._currentUser$.next(null);
    this.router.navigate(['/auth/login'], {
      queryParams: expired ? { expired: '1' } : {}
    });
  }

  isAuthenticated(): boolean {
    return !!this.storage.getToken() && !this.storage.isTokenExpired();
  }

  get currentUser(): CurrentUser | null {
    return this._currentUser$.value;
  }

  isAdmin(): boolean {
    return this.currentUser?.role === 'ADMIN';
  }

  private _saveSession(res: TokenDTO): void {
    this.storage.saveToken(res.accessToken);
    const user: CurrentUser = {
      username: this._decodeUsername(res.accessToken),
      role: res.role as 'ADMIN' | 'USER',
      clienteId: res.clienteId
    };
    this.storage.saveUser(user);
    this._currentUser$.next(user);
  }

  private _decodeUsername(token: string): string {
    try {
      return JSON.parse(atob(token.split('.')[1])).sub;
    } catch {
      return '';
    }
  }
}

