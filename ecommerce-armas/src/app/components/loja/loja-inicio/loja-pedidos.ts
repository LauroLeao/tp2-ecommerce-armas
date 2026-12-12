import { CurrencyPipe, DatePipe, isPlatformBrowser } from '@angular/common';
import { Component, OnInit, PLATFORM_ID, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';
import { Pedido, StatusPedido } from '../../../models/pedido.model';
import { LojaService } from '../../../services/loja.service';

@Component({
  selector: 'app-loja-pedidos',
  imports: [CurrencyPipe, DatePipe, RouterLink],
  templateUrl: './loja-pedidos.html',
})
export class LojaPedidos implements OnInit {
  private readonly navegador = isPlatformBrowser(inject(PLATFORM_ID));
  private readonly loja = inject(LojaService);
  private readonly rota = inject(ActivatedRoute);
  readonly criado = Number(this.rota.snapshot.queryParamMap.get('confirmado'));
  readonly pedidos = signal<Pedido[]>([]);
  readonly carregando = signal(false);
  readonly erro = signal('');
  readonly status: Record<StatusPedido, string> = { PENDENTE: 'Pendente', CONFIRMADO: 'Confirmado', CANCELADO: 'Cancelado' };

  ngOnInit(): void {
    if (this.navegador) this.carregar();
  }

  carregar(): void {
    this.erro.set('');
    this.carregando.set(true);
    this.loja.meusPedidos().pipe(finalize(() => this.carregando.set(false))).subscribe({
      next: pedidos => this.pedidos.set(pedidos),
      error: erro => this.erro.set(this.loja.mensagem(erro)),
    });
  }
}
