import { API_BASE_URL } from '../config/api-base';
import { HttpClient } from '@angular/common/http';
import { Injectable, PLATFORM_ID, inject, signal } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { Observable, catchError, finalize, of, shareReplay, switchMap, tap, throwError } from 'rxjs';
import { Cliente, ClienteRequest } from '../models/cliente.model';

export interface Sessao {
  email: string;
  perfil: 'ADMIN' | 'CLIENTE';
  clienteId: number | null;
  nome: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly browser = isPlatformBrowser(inject(PLATFORM_ID));
  private readonly api = `${API_BASE_URL}/auth`;
  private renovacao?: Observable<void>;
  readonly usuario = signal<Sessao | null>(null);

  carregar(): Observable<Sessao | null> {
    if (!this.browser) return of(null);
    return this.http.get<Sessao>(`${this.api}/me`).pipe(
      tap((usuario) => this.usuario.set(usuario)),
      catchError(() => {
        this.usuario.set(null);
        return of(null);
      }),
    );
  }

  entrar(email: string, senha: string): Observable<Sessao | null> {
    return this.http.post<void>(`${this.api}/login`, {
      email: email.trim().toLowerCase(), senha,
    }).pipe(switchMap(() => this.carregar()));
  }

  solicitarRedefinicao(email: string): Observable<void> {
    return this.http.post<void>(`${this.api}/recuperar-senha`, { email });
  }

  renovarSessao(): Observable<void> {
    // Requisições concorrentes compartilham uma única renovação do cookie.
    if (!this.renovacao) {
      this.renovacao = this.http.post<void>(`${this.api}/refresh`, {}).pipe(
        finalize(() => { this.renovacao = undefined; }),
        shareReplay({ bufferSize: 1, refCount: false }),
      );
    }
    return this.renovacao;
  }

  cadastrar(cliente: ClienteRequest, senha: string): Observable<Cliente> {
    return this.http.post<Cliente>(`${this.api}/cadastro`, { cliente, senha });
  }

  meuCadastro(): Observable<Cliente> {
    return this.http.get<Cliente>(`${this.api}/me/cliente`);
  }

  atualizarMeuCadastro(cliente: ClienteRequest): Observable<Cliente> {
    return this.http.put<Cliente>(`${this.api}/me/cliente`, cliente).pipe(
      tap((atualizado) => {
        const atual = this.usuario();
        if (atual) this.usuario.set({ ...atual, nome: atualizado.nome, email: atualizado.email });
      }),
    );
  }

  sair(): Observable<void> {
    return this.http.post<void>(`${this.api}/logout`, {}).pipe(
      tap(() => this.usuario.set(null)),
      catchError((erro) => {
        // A resposta 503 do backend também remove os cookies locais.
        if (erro.status === 503) this.usuario.set(null);
        return throwError(() => erro);
      }),
    );
  }
}
