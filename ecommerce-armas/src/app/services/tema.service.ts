import { DOCUMENT, isPlatformBrowser } from '@angular/common';
import { Injectable, PLATFORM_ID, inject, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class TemaService {
  private readonly documento = inject(DOCUMENT);
  private readonly navegador = isPlatformBrowser(inject(PLATFORM_ID));
  readonly tema = signal<'escuro' | 'claro'>('escuro');

  constructor() {
    if (!this.navegador) return;
    try {
      if (this.documento.defaultView?.localStorage.getItem('arsenal-tema') === 'claro') {
        this.tema.set('claro');
      }
    } catch {
      // O tema continua disponível sem armazenamento local.
    }
    this.aplicar();
  }

  alternar(): void {
    this.tema.set(this.tema() === 'escuro' ? 'claro' : 'escuro');
    this.aplicar();
    if (this.navegador) {
      try {
        this.documento.defaultView?.localStorage.setItem('arsenal-tema', this.tema());
      } catch {
        // A troca visual não depende de armazenamento.
      }
    }
  }

  private aplicar(): void {
    if (this.navegador) this.documento.documentElement.dataset['theme'] = this.tema();
  }
}
