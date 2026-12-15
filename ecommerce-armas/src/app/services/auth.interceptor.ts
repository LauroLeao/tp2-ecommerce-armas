import { API_BASE_URL } from '../config/api-base';
import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { isPlatformBrowser } from '@angular/common';
import { PLATFORM_ID, inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

const api = `${API_BASE_URL}/`;
const semRenovacao = new Set(['auth/login', 'auth/cadastro', 'auth/refresh', 'auth/logout', 'auth/recuperar-senha']);

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith(api)) return next(request);
  const req = request.clone({ withCredentials: true });
  const rota = request.url.slice(api.length).split('?')[0];
  if (!isPlatformBrowser(inject(PLATFORM_ID)) || semRenovacao.has(rota)) return next(req);
  const auth = inject(AuthService);
  const router = inject(Router);
  return next(req).pipe(catchError((erro: HttpErrorResponse) => {
    if (erro.status !== 401) return throwError(() => erro);
    return auth.renovarSessao().pipe(
      switchMap(() => next(req)),
      catchError((falha: HttpErrorResponse) => {
        if (falha.status === 401) {
          const tinhaSessao = auth.usuario() !== null;
          auth.usuario.set(null);
          if (tinhaSessao) void router.navigate(['/login']);
        }
        return throwError(() => falha);
      }),
    );
  }));
};
