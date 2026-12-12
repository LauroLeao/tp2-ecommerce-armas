import { CurrencyPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { LojaService } from '../../../services/loja.service';

@Component({
  selector: 'app-loja-frete',
  imports: [CurrencyPipe, FormsModule],
  template: `
    <form class="loja-frete" (ngSubmit)="calcular()" aria-label="Prévia do frete">
      <label>Calcular entrega
        <input name="cep" maxlength="9" inputmode="numeric" autocomplete="postal-code" placeholder="00000-000"
          [ngModel]="cep()" (ngModelChange)="editar($event)">
      </label>
      <button class="loja-secundario" type="submit">Calcular</button>
      @if (invalido()) {
        <p class="loja-erro" role="status">Informe um CEP com 8 números.</p>
      } @else if (calculado()) {
        <p role="status">Entrega simulada: {{ loja.fretePadrao / 100 | currency:'BRL' }}. Retirada simulada gratuita.</p>
      }
    </form>
  `,
})
export class LojaFrete {
  readonly loja = inject(LojaService);
  readonly cep = signal(this.loja.cepEntrega());
  readonly invalido = signal(false);
  readonly calculado = signal(false);

  editar(cep: string): void {
    this.cep.set(cep);
    this.invalido.set(false);
    this.calculado.set(false);
  }

  calcular(): void {
    const cep = this.cep().replace(/\D/g, '');
    if (cep.length !== 8) {
      this.invalido.set(true);
      return;
    }
    this.cep.set(cep);
    this.loja.cepEntrega.set(cep);
    this.invalido.set(false);
    this.calculado.set(true);
  }
}