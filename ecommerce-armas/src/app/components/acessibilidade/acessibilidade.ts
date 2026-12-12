import { DOCUMENT } from '@angular/common';
import { afterNextRender, Component, inject, Injector, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatIconModule } from '@angular/material/icon';
import { LibrasFlutuante } from './libras-flutuante';

const CHAVE = 'arsenal-acessibilidade';
const TAMANHOS = [100, 115, 130, 145] as const;
type Tamanho = (typeof TAMANHOS)[number];

const AJUSTES = [
  { chave: 'contraste', rotulo: 'Alto contraste', descricao: 'Reforça a diferença entre texto e fundo.' },
  { chave: 'espacamento', rotulo: 'Espaçamento de texto', descricao: 'Aumenta o espaço entre letras e linhas.' },
  { chave: 'alinhamento', rotulo: 'Alinhar à esquerda', descricao: 'Alinha parágrafos e descrições para facilitar a leitura.' },
  { chave: 'cinza', rotulo: 'Imagens em escala de cinza', descricao: 'Reduz a saturação das imagens.' },
  { chave: 'movimento', rotulo: 'Reduzir movimento', descricao: 'Desativa animações e transições visuais.' },
] as const;
type Ajuste = (typeof AJUSTES)[number]['chave'];
type Preferencias = { tamanho: Tamanho } & Record<Ajuste, boolean>;
type Secao = 'ajustes' | 'ajuda' | 'contato';

const PADRAO: Preferencias = {
  tamanho: 100,
  contraste: false,
  espacamento: false,
  alinhamento: false,
  cinza: false,
  movimento: false,
};

@Component({
  selector: 'app-acessibilidade',
  imports: [MatIconModule, ReactiveFormsModule, LibrasFlutuante],
  templateUrl: './acessibilidade.html',
  styleUrl: './acessibilidade.css',
})
export class Acessibilidade {
  private readonly documento = inject(DOCUMENT);
  private readonly injector = inject(Injector);
  readonly ajustes = AJUSTES;
  readonly preferencias = signal<Preferencias>(PADRAO);
  readonly aberto = signal(false);
  readonly secao = signal<Secao>('ajustes');
  readonly envioSimulado = signal(false);
  readonly librasAberta = signal(false);
  readonly contato = new FormGroup({
    assunto: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(100), Validators.pattern(/\S/)],
    }),
    mensagem: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.maxLength(1000), Validators.pattern(/\S/)],
    }),
  });

  constructor() {
    afterNextRender(() => {
      const preferencias = { ...PADRAO };
      try {
        const salvo: Partial<Preferencias> | null = JSON.parse(
          this.documento.defaultView?.localStorage.getItem(CHAVE) ?? 'null',
        );
        if (salvo?.tamanho && TAMANHOS.includes(salvo.tamanho)) {
          preferencias.tamanho = salvo.tamanho;
        }
        for (const { chave } of AJUSTES) {
          preferencias[chave] = salvo?.[chave] === true;
        }
      } catch {
        // O menu também funciona com o armazenamento bloqueado ou inválido.
      }
      this.aplicar(preferencias);
    });
  }

  abrir(dialogo: HTMLDialogElement): void {
    dialogo.showModal();
    this.aberto.set(true);
  }

  aoFechar(botao: HTMLButtonElement): void {
    this.aberto.set(false);
    this.secao.set('ajustes');
    this.contato.reset();
    botao.focus();
  }

  abrirLibras(dialogo: HTMLDialogElement): void {
    dialogo.close();
    this.librasAberta.set(true);
  }

  fecharLibras(botao: HTMLButtonElement): void {
    this.librasAberta.set(false);
    botao.focus();
  }

  simularEnvio(confirmacao: HTMLElement): void {
    if (this.contato.invalid) {
      this.contato.markAllAsTouched();
      return;
    }
    this.contato.reset();
    this.envioSimulado.set(true);
    afterNextRender(() => confirmacao.focus(), { injector: this.injector });
  }

  abrirContato(titulo: HTMLElement): void {
    this.contato.reset();
    this.envioSimulado.set(false);
    this.mostrar('contato', titulo);
  }

  mostrar(secao: Secao, titulo: HTMLElement): void {
    if (this.secao() === 'contato') {
      this.contato.reset();
    }
    this.secao.set(secao);
    afterNextRender(() => titulo.focus(), { injector: this.injector });
  }

  redimensionar(direcao: -1 | 1): void {
    const posicao = TAMANHOS.indexOf(this.preferencias().tamanho) + direcao;
    const tamanho = TAMANHOS[posicao];
    if (tamanho) {
      this.salvar({ ...this.preferencias(), tamanho });
    }
  }

  alternar(chave: Ajuste): void {
    this.salvar({ ...this.preferencias(), [chave]: !this.preferencias()[chave] });
  }

  restaurar(): void {
    this.salvar(PADRAO);
  }

  private aplicar(preferencias: Preferencias): void {
    this.preferencias.set(preferencias);
    const raiz = this.documento.documentElement;
    raiz.style.setProperty('--a11y-escala', String(preferencias.tamanho / 100));
    for (const { chave } of AJUSTES) {
      raiz.toggleAttribute(`data-a11y-${chave}`, preferencias[chave]);
    }
  }

  private salvar(preferencias: Preferencias): void {
    this.aplicar(preferencias);
    try {
      this.documento.defaultView?.localStorage.setItem(CHAVE, JSON.stringify(preferencias));
    } catch {
      // Os ajustes continuam ativos durante a navegação.
    }
  }
}
