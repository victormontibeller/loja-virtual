import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ErrorResponse } from '../models/api.model';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const snack = inject(MatSnackBar);

  return next(req).pipe(
    catchError(err => {
      // 401 é tratado pelo authInterceptor
      if (err.status === 401) return throwError(() => err);

      const body = err.error as ErrorResponse;
      const message = body?.message || 'Ocorreu um erro inesperado.';

      if (err.status === 403) {
        snack.open('Acesso negado: você não tem permissão para esta ação.', 'Fechar', {
          duration: 4000, panelClass: 'snack-error'
        });
      } else if (err.status === 409) {
        snack.open(message, 'Fechar', { duration: 4000, panelClass: 'snack-warn' });
      } else if (err.status >= 400 && err.status < 500) {
        snack.open(message, 'Fechar', { duration: 4000, panelClass: 'snack-warn' });
      } else if (err.status >= 500) {
        snack.open('Erro interno no servidor. Tente novamente.', 'Fechar', {
          duration: 5000, panelClass: 'snack-error'
        });
      }

      return throwError(() => err);
    })
  );
};

