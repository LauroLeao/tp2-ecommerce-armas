import { NgTemplateOutlet, isPlatformBrowser } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnInit, PLATFORM_ID, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Subscription, finalize } from 'rxjs';
import { EnderecoCliente, EnderecoClienteDados } from '../../../models/endereco-cliente.model';
import { EstadoIbge, MunicipioIbge } from '../../../models/localidade.model';
import { CepService } from '../../../services/cep.service';
import { EnderecoClienteService } from '../../../services/endereco-cliente.service';
import { LocalidadeService } from '../../../services/localidade.service';

@Component({
  selector: 'app-enderecos-salvos',
  imports: [ReactiveFormsModule, NgTemplateOutlet],
  templateUrl: './enderecos-salvos.html',
  styleUrl: './enderecos-salvos.css',
})
export class EnderecosSalvos implements OnInit {
  private readonly api = inject(EnderecoClienteService);
  private readonly cepService = inject(CepService);
  private readonly localidades = inject(LocalidadeService);
  private readonly destruidor = inject(DestroyRef);
  private readonly navegador = isPlatformBrowser(inject(PLATFORM_ID));
  private readonly fb = inject(FormBuilder);
  private consultaMunicipios?: Subscription;
  private consultaCep?: Subscription;
  private editandoId: number | null = null;

  readonly checkout = input(false);
  readonly cepInicial = input('');
  readonly selecaoInicial = input<number | null>(null);
  readonly usarSalvo = input(true);
  readonly bloqueado = input(false);
  readonly selecionado = output<number>();
  readonly principalAtualizado = output<EnderecoCliente>();
  readonly editorAlterado = output<boolean>();

  readonly enderecos = signal<EnderecoCliente[]>([]);
  readonly estados = signal<EstadoIbge[]>([]);
  readonly municipios = signal<MunicipioIbge[]>([]);
  readonly selecionadoId = signal<number | null>(null);
  readonly editorAberto = signal(false);
  readonly carregando = signal(true);
  readonly salvando = signal(false);
  readonly consultandoCep = signal(false);
  readonly carregandoMunicipios = signal(false);
  readonly falhaLista = signal(false);
  readonly erro = signal('');
  readonly erroLocalidade = signal('');
  readonly aviso = signal('');

  readonly form = this.fb.nonNullable.group({
    rotulo: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(40)]],
    cep: ['', Validators.pattern(/^\d{5}-?\d{3}$/)],
    logradouro: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(120)]],
    numero: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(20)]],
    complemento: ['', Validators.maxLength(120)],
    bairro: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    estadoSigla: ['', Validators.required],
    municipioCodigoIbge: ['', Validators.required],
  });

  ngOnInit(): void {
    if (this.navegador) this.carregar();
  }

  carregar(): void {
    this.carregando.set(true);
    this.falhaLista.set(false);
    this.api.listar().pipe(
      takeUntilDestroyed(this.destruidor),
      finalize(() => this.carregando.set(false)),
    ).subscribe({
      next: enderecos => {
        this.enderecos.set(enderecos);
        const principal = enderecos.find(endereco => endereco.principal);
        const inicial = enderecos.find(endereco => endereco.id === this.selecaoInicial()) ?? principal;
        if (this.checkout() && this.usarSalvo() && inicial) this.selecionar(inicial.id);
        if (!this.checkout() && principal) this.principalAtualizado.emit(principal);
      },
      error: () => this.falhaLista.set(true),
    });
  }

  selecionar(id: number): void {
    this.selecionadoId.set(id);
    this.selecionado.emit(id);
  }

  abrirEditor(endereco?: EnderecoCliente): void {
    this.editandoId = endereco?.id ?? null;
    this.erro.set('');
    this.aviso.set('');
    this.erroLocalidade.set('');
    this.form.reset({
      rotulo: endereco?.rotulo ?? '',
      cep: endereco?.cep ?? this.cepInicial(),
      logradouro: endereco?.logradouro ?? '',
      numero: endereco?.numero ?? '',
      complemento: endereco?.complemento ?? '',
      bairro: endereco?.bairro ?? '',
      estadoSigla: endereco?.estadoSigla ?? '',
      municipioCodigoIbge: endereco?.municipioCodigoIbge ?? '',
    });
    this.municipios.set(endereco ? [{ id: Number(endereco.municipioCodigoIbge), nome: endereco.municipioNome }] : []);
    this.editorAberto.set(true);
    this.editorAlterado.emit(true);
    if (this.estados().length === 0) this.carregarEstados();
    if (endereco) this.carregarMunicipios(endereco.estadoSigla);
  }

  fecharEditor(): void {
    this.consultaCep?.unsubscribe();
    this.consultaMunicipios?.unsubscribe();
    this.erro.set('');
    this.editorAberto.set(false);
    this.editorAlterado.emit(false);
  }

  carregarEstados(): void {
    this.erroLocalidade.set('');
    this.localidades.listarEstados().pipe(takeUntilDestroyed(this.destruidor)).subscribe({
      next: estados => this.estados.set(estados),
      error: () => this.erroLocalidade.set('Não foi possível carregar os estados. Tente novamente.'),
    });
  }

  trocarEstado(): void {
    this.consultaCep?.unsubscribe();
    this.form.controls.municipioCodigoIbge.reset('');
    this.municipios.set([]);
    this.carregarMunicipios(this.form.controls.estadoSigla.value);
  }

  consultarCep(): void {
    const cep = this.form.controls.cep.value.replace(/\D/g, '');
    if (cep.length !== 8) {
      this.erro.set('Informe um CEP com oito números para consultar.');
      return;
    }
    this.consultaCep?.unsubscribe();
    this.erro.set('');
    this.consultandoCep.set(true);
    this.consultaCep = this.cepService.consultar(cep).pipe(
      takeUntilDestroyed(this.destruidor),
      finalize(() => this.consultandoCep.set(false)),
    ).subscribe({
      next: dados => {
        if (this.form.controls.cep.value.replace(/\D/g, '') !== cep) return;
        if (dados.erro) {
          this.erro.set('CEP não encontrado. Preencha o endereço manualmente.');
          return;
        }
        this.form.patchValue({
          logradouro: dados.logradouro || this.form.controls.logradouro.value,
          bairro: dados.bairro || this.form.controls.bairro.value,
          estadoSigla: dados.uf,
          municipioCodigoIbge: dados.ibge,
        });
        this.municipios.set(dados.ibge ? [{ id: Number(dados.ibge), nome: dados.localidade }] : []);
        this.carregarMunicipios(dados.uf);
      },
      error: () => this.erro.set('Consulta de CEP indisponível. Preencha o endereço manualmente.'),
    });
  }

  salvar(): void {
    if (this.salvando() || this.bloqueado()) return;
    this.erro.set('');
    const valor = this.form.getRawValue();
    const estado = this.estados().find(item => item.sigla === valor.estadoSigla);
    const municipio = this.municipios().find(item => String(item.id) === valor.municipioCodigoIbge);
    if (this.form.invalid || !estado || !municipio) {
      this.form.markAllAsTouched();
      this.erro.set('Preencha os campos obrigatórios e selecione o estado e o município.');
      return;
    }
    const dados: EnderecoClienteDados = {
      ...valor,
      cep: valor.cep.replace(/\D/g, '') || null,
      estadoNome: estado.nome,
      municipioNome: municipio.nome,
    };
    this.salvando.set(true);
    this.api.salvar(dados, this.editandoId).pipe(
      takeUntilDestroyed(this.destruidor),
      finalize(() => this.salvando.set(false)),
    ).subscribe({
      next: endereco => {
        this.atualizarLista(endereco);
        this.fecharEditor();
        this.aviso.set('Endereço salvo.');
        if (this.checkout()) this.selecionar(endereco.id);
      },
      error: erro => this.falhou(erro, 'Não foi possível salvar o endereço.'),
    });
  }

  tornarPrincipal(id: number): void {
    if (this.salvando() || this.bloqueado()) return;
    this.erro.set('');
    this.aviso.set('');
    this.salvando.set(true);
    this.api.tornarPrincipal(id).pipe(
      takeUntilDestroyed(this.destruidor),
      finalize(() => this.salvando.set(false)),
    ).subscribe({
      next: endereco => {
        this.atualizarLista(endereco);
        this.aviso.set('Endereço principal atualizado.');
      },
      error: erro => this.falhou(erro, 'Não foi possível atualizar o endereço principal.'),
    });
  }

  private atualizarLista(endereco: EnderecoCliente): void {
    this.enderecos.update(anteriores => {
      const outros = anteriores.filter(item => item.id !== endereco.id);
      return endereco.principal
        ? [endereco, ...outros.map(item => ({ ...item, principal: false }))]
        : [...outros, endereco];
    });
    if (endereco.principal) this.principalAtualizado.emit(endereco);
  }

  private carregarMunicipios(uf: string): void {
    this.consultaMunicipios?.unsubscribe();
    if (!uf) return;
    this.erroLocalidade.set('');
    this.carregandoMunicipios.set(true);
    this.consultaMunicipios = this.localidades.listarMunicipios(uf).pipe(
      takeUntilDestroyed(this.destruidor),
      finalize(() => this.carregandoMunicipios.set(false)),
    ).subscribe({
      next: municipios => this.municipios.set(municipios),
      error: () => this.erroLocalidade.set('Não foi possível carregar os municípios. Confira o CEP ou escolha o estado novamente.'),
    });
  }

  private falhou(erro: HttpErrorResponse, fallback: string): void {
    this.erro.set(erro.error?.errors?.[0]?.message ?? erro.error?.mensagem ?? fallback);
  }
}
