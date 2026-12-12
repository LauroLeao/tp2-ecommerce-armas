import { Component, inject, signal } from '@angular/core';
import { DOCUMENT } from '@angular/common';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map, startWith } from 'rxjs';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule, MatIconRegistry } from '@angular/material/icon';
import { DomSanitizer } from '@angular/platform-browser';
import { ARSENAL_ICONS } from './icons';
import { Acessibilidade } from './components/acessibilidade/acessibilidade';
import { AuthService } from './services/auth.service';
import { TemaService } from './services/tema.service';

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive, MatButtonModule, MatIconModule, Acessibilidade],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly document = inject(DOCUMENT);
  private readonly temas = inject(TemaService);
  readonly lojaAtiva = toSignal(this.router.events.pipe(
    filter(event => event instanceof NavigationEnd),
    map(() => this.ehLoja()),
    startWith(this.ehLoja()),
  ), { initialValue: false });
  constructor(icons: MatIconRegistry, sanitizer: DomSanitizer) {
    icons.addSvgIconSetLiteral(sanitizer.bypassSecurityTrustHtml(ARSENAL_ICONS));
  }
  readonly tema = this.temas.tema;
  readonly menuAberto = signal(false);
  alternarTema(): void {
    this.temas.alternar();
  }
  private ehLoja(): boolean {
    return this.router.routerState.snapshot.root.firstChild?.data['layout'] === 'loja';
  }
  fecharMenu(): void {
    this.menuAberto.set(false);
  }
  sair(): void {
    this.auth.sair().subscribe({
      next: () => {
        this.fecharMenu();
        this.router.navigate(['/login']);
      },
      error: () => {
        if (!this.auth.usuario()) {
          this.fecharMenu();
          void this.router.navigate(['/login']);
          this.document.defaultView?.alert('Sessão local encerrada. Não foi possível confirmar o logout no servidor.');
        } else this.document.defaultView?.alert('Não foi possível sair agora. Tente novamente.');
      },
    });
  }
}
