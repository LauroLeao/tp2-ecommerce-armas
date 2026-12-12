import { DOCUMENT } from '@angular/common';
import { Component, ElementRef, inject, output, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router } from '@angular/router';
import { MatIconModule } from '@angular/material/icon';

const LIMITE_TEXTO = 500;

@Component({
  selector: 'app-libras-flutuante',
  imports: [MatIconModule],
  templateUrl: './libras-flutuante.html',
  styleUrl: './libras-flutuante.css',
  host: {
    '(window:message)': 'receberEstado($event)',
    '(window:resize)': 'posicao.set(null)',
    '(document:selectionchange)': 'lerSelecao()',
  },
})
export class LibrasFlutuante {
  private readonly documento = inject(DOCUMENT);
  private readonly quadro = viewChild.required<ElementRef<HTMLIFrameElement>>('quadro');
  private readonly painel = viewChild.required<ElementRef<HTMLElement>>('painel');
  private arrasto?: { ponteiro: number; dx: number; dy: number };

  readonly fechar = output<void>();
  readonly posicao = signal<{ x: number; y: number } | null>(null);
  readonly selecao = signal('');
  readonly pronto = signal(false);
  readonly aviso = signal('');

  constructor() {
    inject(Router).events.pipe(takeUntilDestroyed()).subscribe(evento => {
      if (evento instanceof NavigationEnd) {
        this.selecao.set('');
        this.aviso.set('');
      }
    });
  }

  lerSelecao(): void {
    const selecao = this.documento.getSelection();
    if (!selecao?.rangeCount || selecao.isCollapsed) {
      return;
    }
    const comum = selecao.getRangeAt(0).commonAncestorContainer;
    const elemento = comum.nodeType === Node.ELEMENT_NODE ? comum as Element : comum.parentElement;
    const texto = selecao.toString().trim();
    this.selecao.set(elemento?.closest('[data-libras-texto]') ? texto.slice(0, LIMITE_TEXTO) : '');
    this.aviso.set(this.selecao() ? '' : 'Selecione um trecho do conteúdo público ou um título da página.');
  }

  receberEstado(evento: MessageEvent): void {
    if (evento.origin !== 'null' || evento.source !== this.quadro().nativeElement.contentWindow) {
      return;
    }
    if (evento.data === 'arsenal-libras-pronto' || evento.data === 'arsenal-libras-aguardando') {
      this.pronto.set(evento.data === 'arsenal-libras-pronto');
    }
  }

  traduzir(): void {
    const texto = this.selecao();
    if (!this.pronto() || texto.length < 3) {
      return;
    }
    this.quadro().nativeElement.contentWindow?.postMessage({ tipo: 'arsenal-libras-traduzir', texto }, '*');
    this.aviso.set('Trecho selecionado para tradução.');
    this.selecao.set('');
    this.documento.getSelection()?.removeAllRanges();
  }

  iniciarArrasto(evento: PointerEvent): void {
    if (evento.button !== 0) {
      return;
    }
    const { left, top } = this.painel().nativeElement.getBoundingClientRect();
    this.arrasto = { ponteiro: evento.pointerId, dx: evento.clientX - left, dy: evento.clientY - top };
    (evento.currentTarget as HTMLElement).setPointerCapture(evento.pointerId);
  }

  mover(evento: PointerEvent): void {
    if (this.arrasto?.ponteiro === evento.pointerId) {
      this.posicionar(evento.clientX - this.arrasto.dx, evento.clientY - this.arrasto.dy);
    }
  }

  terminarArrasto(): void {
    this.arrasto = undefined;
  }

  moverPorTeclado(evento: KeyboardEvent): void {
    const direcoes: Record<string, [number, number]> = {
      ArrowLeft: [-24, 0],
      ArrowRight: [24, 0],
      ArrowUp: [0, -24],
      ArrowDown: [0, 24],
    };
    const direcao = direcoes[evento.key];
    if (direcao) {
      evento.preventDefault();
      const { left, top } = this.painel().nativeElement.getBoundingClientRect();
      this.posicionar(left + direcao[0], top + direcao[1]);
    }
  }

  private posicionar(x: number, y: number): void {
    const painel = this.painel().nativeElement;
    const { clientWidth, clientHeight } = this.documento.documentElement;
    this.posicao.set({
      x: Math.min(Math.max(0, x), Math.max(0, clientWidth - painel.offsetWidth)),
      y: Math.min(Math.max(0, y), Math.max(0, clientHeight - painel.offsetHeight)),
    });
  }
}
