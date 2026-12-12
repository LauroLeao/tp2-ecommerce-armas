import { CurrencyPipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LojaService } from '../../../services/loja.service';
import { LojaFrete } from './loja-frete';

@Component({
  selector: 'app-loja-carrinho',
  imports: [CurrencyPipe, RouterLink, LojaFrete],
  templateUrl: './loja-carrinho.html',
})
export class LojaCarrinho {
  readonly loja = inject(LojaService);
}
