import { API_BASE_URL as API } from '../config/api-base';
import { DOCUMENT, isPlatformBrowser } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, PLATFORM_ID, computed, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { CheckoutLoja, EntregaLoja, LojaProduto } from '../models/loja.model';
import { Pedido } from '../models/pedido.model';

const CHAVE_CARRINHO = 'arsenal-loja-carrinho';

@Injectable({ providedIn: 'root' })
export class LojaService {
  private readonly http = inject(HttpClient);
  private readonly navegador = isPlatformBrowser(inject(PLATFORM_ID));
  private readonly documento = inject(DOCUMENT);
  private readonly quantidades = signal<Record<string, number>>(this.recuperar());
  readonly produtos = signal<LojaProduto[]>([]);
  readonly carregando = signal(false);
  readonly carregado = signal(false);
  readonly erro = signal('');
  readonly aviso = signal('');
  readonly entrega = signal<EntregaLoja>('PADRAO');
  readonly fretePadrao = 1290;
  readonly cepEntrega = signal('');

  readonly linhas = computed(() => Object.entries(this.quantidades()).map(([codigo, quantidade]) => ({
    codigo, quantidade,
    produto: this.produtos().find(item => item.codigo === codigo),
  })));
  readonly totalItens = computed(() => this.linhas().reduce((soma, linha) => soma + linha.quantidade, 0));
  readonly subtotal = computed(() => this.linhas().reduce(
    (soma, linha) => soma + Math.round((linha.produto?.preco ?? 0) * 100) * linha.quantidade, 0));
  readonly frete = computed(() => this.entrega() === 'PADRAO' ? this.fretePadrao : 0);
  readonly prontoParaComprar = computed(() => this.carregado() && !this.carregando() && !this.erro()
    && this.linhas().length > 0
    && this.linhas().every(linha => linha.produto && linha.quantidade <= linha.produto.estoque));

  carregar(): void {
    if (!this.navegador || this.carregando()) return;
    this.carregando.set(true);
    this.erro.set('');
    this.http.get<LojaProduto[]>(API + '/loja/catalogo')
      .pipe(finalize(() => this.carregando.set(false)))
      .subscribe({
        next: produtos => {
          this.produtos.set(produtos);
          this.carregado.set(true);
        },
        error: () => this.erro.set('Não foi possível carregar o catálogo. Tente novamente.'),
      });
  }

  listarCategorias() {
    return this.http.get<string[]>(API + '/loja/categorias');
  }

  buscar(busca: string, categoria: string, ordem: string) {
    return this.http.get<LojaProduto[]>(API + '/loja/catalogo', { params: { q: busca, categoria, ordem } });
  }

  foto(produto: LojaProduto, indice = 0): string {
    const imagem = produto.imagens[indice] ?? produto.imagens[0];
    return imagem.startsWith('/loja/catalogo/') ? API + imagem : imagem;
  }

  adicionar(produto: LojaProduto): boolean {
    const quantidade = (this.quantidades()[produto.codigo] ?? 0) + 1;
    const adicionado = this.definirQuantidade(produto.codigo, quantidade);
    if (adicionado) {
      this.aviso.set('Adicionado ao carrinho.');
    }
    return adicionado;
  }

  definirQuantidade(codigo: string, quantidade: number): boolean {
    if (quantidade === 0) {
      const novas = { ...this.quantidades() };
      delete novas[codigo];
      this.gravar(novas);
      this.aviso.set('Item removido do carrinho.');
      return true;
    }
    const produto = this.produtos().find(item => item.codigo === codigo);
    const atual = this.quantidades()[codigo] ?? 0;
    if (!produto || !Number.isInteger(quantidade) || quantidade < 1 ||
        (quantidade > atual && quantidade > Math.min(99, produto.estoque))) {
      this.aviso.set('Verifique a quantidade disponível.');
      return false;
    }
    this.gravar({ ...this.quantidades(), [codigo]: quantidade });
    this.aviso.set(produto.nome + ' · ' + quantidade + ' no carrinho.');
    return true;
  }

  limpar(): void {
    this.gravar({});
    this.aviso.set('');
  }

  finalizar(dados: CheckoutLoja) {
    return this.http.post<Pedido>(API + '/loja/pedidos', dados);
  }

  meusPedidos() {
    return this.http.get<Pedido[]>(API + '/loja/pedidos');
  }

  mensagem(erro: HttpErrorResponse): string {
    return erro.error?.mensagem ?? 'Não foi possível concluir a operação. Tente novamente.';
  }

  private recuperar(): Record<string, number> {
    if (!this.navegador) return {};
    try {
      const dados: unknown = JSON.parse(this.documento.defaultView?.localStorage.getItem(CHAVE_CARRINHO) ?? '{}');
      if (!dados || typeof dados !== 'object' || Array.isArray(dados)) return {};
      return Object.fromEntries(Object.entries(dados).filter(([codigo, quantidade]) =>
        /^[a-z0-9-]{1,40}$/.test(codigo) && Number.isInteger(quantidade) && quantidade > 0 && quantidade <= 99));
    } catch {
      return {};
    }
  }

  private gravar(dados: Record<string, number>): void {
    this.quantidades.set(dados);
    if (!this.navegador) return;
    try {
      this.documento.defaultView?.localStorage.setItem(CHAVE_CARRINHO, JSON.stringify(dados));
    } catch {
      // A sessão mantém o carrinho em memória quando o armazenamento está indisponível.
    }
  }
}
