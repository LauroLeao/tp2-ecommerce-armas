import { CurrencyPipe, isPlatformBrowser } from '@angular/common';
import { Component, DestroyRef, PLATFORM_ID, afterNextRender, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subject, catchError, combineLatest, finalize, of, startWith, switchMap } from 'rxjs';
import { LojaProduto } from '../../../models/loja.model';
import { LojaService } from '../../../services/loja.service';

@Component({
  selector: 'app-loja-catalogo',
  imports: [CurrencyPipe, RouterLink],
  templateUrl: './loja-catalogo.html',
})
export class LojaCatalogo {
  readonly loja = inject(LojaService);
  private readonly rota = inject(ActivatedRoute);
  private readonly navegador = isPlatformBrowser(inject(PLATFORM_ID));
  private readonly destruidor = inject(DestroyRef);
  private readonly parametros = toSignal(this.rota.queryParamMap, { initialValue: this.rota.snapshot.queryParamMap });
  private readonly atualizar = new Subject<void>();
  private readonly filtrados = signal<LojaProduto[] | null>(null);
  readonly inicio = this.rota.snapshot.routeConfig?.path === '';
  readonly rotaCatalogo = this.inicio ? '/' : '/loja';
  readonly categoria = computed(() => this.parametros().get('categoria') ?? '');
  readonly consulta = computed(() => (this.parametros().get('q') ?? '').slice(0, 80).trim());
  readonly ordem = computed(() => this.parametros().get('ordem') ?? '');
  readonly categorias = signal<string[]>([]);
  readonly carregandoCategorias = signal(false);
  readonly erroCategorias = signal(false);
  readonly resultados = computed(() => this.filtrados() ?? this.loja.produtos());
  readonly buscaCarregando = signal(false);
  readonly erroBusca = signal('');
  readonly filtrosAbertos = signal(true);

  constructor() {
    if (!this.navegador) return;
    this.carregarCategorias();
    afterNextRender(() => this.filtrosAbertos.set(!window.matchMedia('(max-width: 680px)').matches));
    combineLatest([this.rota.queryParamMap, this.atualizar.pipe(startWith(undefined))]).pipe(
      switchMap(([parametros]) => {
        this.erroBusca.set('');
        const busca = (parametros.get('q') ?? '').slice(0, 80).trim();
        const categoria = parametros.get('categoria') ?? '';
        const ordem = parametros.get('ordem') ?? '';
        if (!busca && !categoria && !ordem) return of(null);
        this.buscaCarregando.set(true);
        return this.loja.buscar(busca, categoria, ordem).pipe(
          catchError(() => {
            this.erroBusca.set('Não foi possível aplicar o filtro. Tente novamente.');
            return of([]);
          }),
          finalize(() => this.buscaCarregando.set(false)),
        );
      }),
      takeUntilDestroyed(this.destruidor),
    ).subscribe(resultados => this.filtrados.set(resultados));
  }

  carregarCategorias(): void {
    this.carregandoCategorias.set(true);
    this.erroCategorias.set(false);
    this.loja.listarCategorias().pipe(
      takeUntilDestroyed(this.destruidor),
      finalize(() => this.carregandoCategorias.set(false)),
    ).subscribe({
      next: categorias => this.categorias.set(categorias),
      error: () => this.erroCategorias.set(true),
    });
  }

  recarregar(): void {
    if (this.loja.erro()) this.loja.carregar();
    this.atualizar.next();
  }
}