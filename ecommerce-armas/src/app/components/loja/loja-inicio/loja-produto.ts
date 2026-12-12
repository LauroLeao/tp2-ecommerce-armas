import { CurrencyPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { LojaService } from '../../../services/loja.service';
import { LojaFrete } from './loja-frete';

@Component({
  selector: 'app-loja-produto',
  imports: [CurrencyPipe, RouterLink, LojaFrete],
  templateUrl: './loja-produto.html',
})
export class LojaDetalheProduto {
  readonly loja = inject(LojaService);
  private readonly rota = inject(ActivatedRoute);
  private readonly parametros = toSignal(this.rota.paramMap, { initialValue: this.rota.snapshot.paramMap });
  readonly produto = computed(() => this.loja.produtos().find(item => item.codigo === this.parametros().get('codigo')));
  readonly selecao = signal<{ codigo: string; indice: number } | null>(null);
  readonly aviso = signal<{ codigo: string; texto: string; sucesso: boolean } | null>(null);
  readonly relacionados = computed(() => this.loja.produtos().filter(item => item.codigo !== this.produto()?.codigo).slice(0, 3));

  get imagemAtual(): number {
    const selecao = this.selecao();
    return selecao && selecao.codigo === this.produto()?.codigo ? selecao.indice : 0;
  }

  adicionar(): void {
    const item = this.produto();
    if (!item) return;
    const sucesso = this.loja.adicionar(item);
    this.aviso.set({ codigo: item.codigo, texto: this.loja.aviso(), sucesso });
  }
}
