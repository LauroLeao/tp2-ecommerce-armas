import { CurrencyPipe, isPlatformBrowser } from '@angular/common';
import { Component, DestroyRef, PLATFORM_ID, inject, signal } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EMPTY, catchError, distinctUntilChanged, finalize, map, switchMap } from 'rxjs';
import { EnderecoLoja, EntregaLoja } from '../../../models/loja.model';
import { AuthService } from '../../../services/auth.service';
import { CepService } from '../../../services/cep.service';
import { LojaService } from '../../../services/loja.service';
import { EnderecosSalvos } from '../../clientes/enderecos-salvos/enderecos-salvos';

@Component({
  selector: 'app-loja-finalizar',
  imports: [CurrencyPipe, ReactiveFormsModule, RouterLink, EnderecosSalvos],
  templateUrl: './loja-finalizar.html',
})
export class LojaFinalizar {
  readonly auth = inject(AuthService);
  readonly loja = inject(LojaService);
  private readonly cepService = inject(CepService);
  private readonly router = inject(Router);
  private readonly destruidor = inject(DestroyRef);
  private readonly fb = inject(FormBuilder);
  private readonly navegador = isPlatformBrowser(inject(PLATFORM_ID));
  readonly ufs = ['AC','AL','AP','AM','BA','CE','DF','ES','GO','MA','MT','MS','MG','PA','PB','PR','PE','PI','RJ','RN','RS','RO','RR','SC','SP','SE','TO'];
  readonly enviando = signal(false);
  readonly erro = signal('');
  readonly consultaCep = signal('');
  readonly consultando = signal(false);
  readonly aceito = signal(false);
  readonly enderecoId = signal<number | null>(null);
  readonly enderecoAvulso = signal(false);
  readonly editorEnderecoAberto = signal(false);
  private ultimaTentativa?: { chave: string; referencia: string };

  readonly endereco = this.fb.nonNullable.group({
    cep: [this.loja.cepEntrega(), Validators.pattern(/^\d{5}-?\d{3}$/)],
    logradouro: ['', [Validators.required, Validators.maxLength(120)]],
    numero: ['', [Validators.required, Validators.maxLength(20)]],
    complemento: ['', Validators.maxLength(120)],
    bairro: ['', [Validators.required, Validators.maxLength(100)]],
    municipio: ['', [Validators.required, Validators.maxLength(100)]],
    uf: ['', Validators.required],
  });

  constructor() {
    if (!this.navegador) return;
    toObservable(this.auth.usuario).pipe(
      map(usuario => usuario?.perfil === 'CLIENTE' ? usuario.clienteId : null),
      distinctUntilChanged(),
      switchMap(id => id ? this.auth.meuCadastro().pipe(catchError(() => EMPTY)) : EMPTY),
      takeUntilDestroyed(),
    ).subscribe(cliente => {
      if (this.endereco.dirty) return;
      const cepEscolhido = this.loja.cepEntrega();
      if (cepEscolhido && cepEscolhido !== cliente.cep?.replace(/\D/g, '')) {
        this.endereco.reset({ cep: cepEscolhido });
        return;
      }
      this.endereco.patchValue({
        cep: cliente.cep ?? '',
        logradouro: cliente.logradouro ?? '',
        numero: cliente.numero ?? '',
        complemento: cliente.complemento ?? '',
        bairro: cliente.bairro ?? '',
        municipio: cliente.municipioNome ?? '',
        uf: cliente.estadoSigla ?? '',
      });
    });
  }

  selecionarEntrega(valor: EntregaLoja): void {
    this.loja.entrega.set(valor);
    this.editorEnderecoAberto.set(false);
  }

  selecionarEnderecoSalvo(id: number): void {
    this.enderecoId.set(id);
    this.enderecoAvulso.set(false);
    this.erro.set('');
  }

  usarEnderecoAvulso(): void {
    this.enderecoAvulso.set(true);
    this.erro.set('');
  }

  consultarCep(): void {
    const cep = this.endereco.controls.cep.value.replace(/\D/g, '');
    if (cep.length !== 8) {
      this.consultaCep.set('Informe um CEP com 8 números ou preencha o endereço manualmente.');
      return;
    }
    this.consultando.set(true);
    this.consultaCep.set('');
    this.cepService.consultar(cep).pipe(
      takeUntilDestroyed(this.destruidor),
      finalize(() => this.consultando.set(false)),
    ).subscribe({
      next: dados => {
        if (this.endereco.controls.cep.value.replace(/\D/g, '') !== cep) return;
        if (dados.erro) {
          this.consultaCep.set('CEP não encontrado. Preencha o endereço manualmente.');
          return;
        }
        this.endereco.patchValue({
          logradouro: dados.logradouro || this.endereco.controls.logradouro.value,
          bairro: dados.bairro || this.endereco.controls.bairro.value,
          municipio: dados.localidade,
          uf: dados.uf,
        });
        this.endereco.markAsDirty();
        this.consultaCep.set('Confira o endereço e informe o número.');
      },
      error: () => this.consultaCep.set('O serviço de CEP está indisponível. Preencha o endereço manualmente.'),
    });
  }

  confirmar(): void {
    if (this.enviando() || this.editorEnderecoAberto() || !this.loja.prontoParaComprar()
        || this.auth.usuario()?.perfil !== 'CLIENTE') return;
    this.erro.set('');
    if (!this.aceito()) {
      this.erro.set('Confirme que você está realizando uma compra simulada.');
      return;
    }
    const entrega = this.loja.entrega();
    let endereco: EnderecoLoja | null = null;
    const enderecoId = entrega === 'PADRAO' && !this.enderecoAvulso() ? this.enderecoId() : null;
    if (entrega === 'PADRAO' && enderecoId === null) {
      if (!this.enderecoAvulso()) {
        this.erro.set('Escolha um endereço salvo ou informe um endereço para esta compra.');
        return;
      }
      if (this.endereco.invalid) {
        this.endereco.markAllAsTouched();
        this.erro.set('Confira os campos obrigatórios do endereço.');
        return;
      }
      const dados = this.endereco.getRawValue();
      endereco = { ...dados, cep: dados.cep.replace(/\D/g, '') || null };
    }
    const dados = {
      endereco, enderecoId, entrega,
      totalCentavos: this.loja.subtotal() + this.loja.frete(),
      itens: this.loja.linhas().map(({ codigo, quantidade }) => ({ codigo, quantidade })),
    };
    const chave = JSON.stringify(dados);
    if (this.ultimaTentativa?.chave !== chave) this.ultimaTentativa = { chave, referencia: crypto.randomUUID() };
    this.enviando.set(true);
    this.loja.finalizar({ referencia: this.ultimaTentativa.referencia, ...dados }).pipe(
      finalize(() => this.enviando.set(false)),
    ).subscribe({
      next: pedido => {
        this.loja.limpar();
        void this.router.navigate(['/meus-pedidos'], { queryParams: { confirmado: pedido.id } });
      },
      error: erro => {
        this.erro.set(this.loja.mensagem(erro));
        if (erro.status === 409 || erro.status === 404) this.loja.carregar();
      },
    });
  }
}
