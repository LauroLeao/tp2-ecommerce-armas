import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { API_BASE_URL } from '../config/api-base';
import { EnderecoCliente, EnderecoClienteDados } from '../models/endereco-cliente.model';

@Injectable({ providedIn: 'root' })
export class EnderecoClienteService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_BASE_URL}/auth/me/enderecos`;

  listar() {
    return this.http.get<EnderecoCliente[]>(this.url);
  }

  salvar(dados: EnderecoClienteDados, id: number | null) {
    return id === null
      ? this.http.post<EnderecoCliente>(this.url, dados)
      : this.http.put<EnderecoCliente>(`${this.url}/${id}`, dados);
  }

  tornarPrincipal(id: number) {
    return this.http.put<EnderecoCliente>(`${this.url}/${id}/principal`, {});
  }
}
