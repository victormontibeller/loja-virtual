import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { MatSnackBar } from '@angular/material/snack-bar';
import { TokenStorageService } from '../services/token-storage.service';
import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const storage = inject(TokenStorageService);
  const auth    = inject(AuthService);
  const snack   = inject(MatSnackBar);

  const token = storage.getToken();
  const cloned = token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(cloned).pipe(
    catchError(err => {
      if (err.status === 401) {
        const expired = storage.isTokenExpired();
        if (expired) {
          snack.open(
            'Sua sessão expirou. Faça login novamente.',
            'Fechar',
            { duration: 4000, panelClass: 'snack-warn' }
          );
          setTimeout(() => auth.logout(true), 1500);
        } else {
          auth.logout();
        }
      }
      return throwError(() => err);
    })
  );
};

