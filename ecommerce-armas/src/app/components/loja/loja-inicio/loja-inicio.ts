import { Component, OnInit, ViewEncapsulation, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from '../../../services/auth.service';
import { LojaService } from '../../../services/loja.service';
import { TemaService } from '../../../services/tema.service';

@Component({
  selector: 'app-loja-inicio',
  imports: [FormsModule, RouterLink, RouterOutlet],
  templateUrl: './loja-inicio.html',
  styleUrls: ['./loja-inicio.css', './loja-inicio-secoes.css', './loja-checkout.css'],
  encapsulation: ViewEncapsulation.None,
})
export class LojaInicio implements OnInit {
  readonly auth = inject(AuthService);
  readonly temas = inject(TemaService);
  readonly loja = inject(LojaService);
  readonly busca = signal('');
  private readonly router = inject(Router);
  private readonly rota = inject(ActivatedRoute);

  ngOnInit(): void {
    this.busca.set(this.rota.snapshot.queryParamMap.get('q') ?? '');
    this.rota.queryParamMap.subscribe(parametros => this.busca.set(parametros.get('q') ?? ''));
    if (!this.auth.usuario()) this.auth.carregar().subscribe();
    this.loja.carregar();
  }

  rotaCatalogo(): '/' | '/loja' {
    return this.rota.firstChild?.snapshot.routeConfig?.path === 'loja' ? '/loja' : '/';
  }

  pesquisar(): void {
    const q = this.busca().trim();
    void this.router.navigate(['/loja'], { queryParams: { q: q || null }, fragment: 'produtos' });
  }
}
