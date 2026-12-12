import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { LojaService } from '../../../services/loja.service';

describe('LojaService', () => {
  it('restaura o carrinho e impede avançar quando falta estoque', () => {
    localStorage.setItem('arsenal-loja-carrinho', JSON.stringify({ 'lanterna-portatil': 2 }));
    try {
      TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
      const loja = TestBed.inject(LojaService);
      const http = TestBed.inject(HttpTestingController);
      loja.carregar();
      http.expectOne('http://localhost:8080/loja/catalogo').flush([
        { codigo: 'lanterna-portatil', nome: 'Lanterna', preco: 89.90, estoque: 1 },
      ]);
      expect(loja.totalItens()).toBe(2);
      expect(loja.prontoParaComprar()).toBe(false);
      loja.definirQuantidade('lanterna-portatil', 1);
      expect(loja.subtotal()).toBe(8990);
      expect(loja.prontoParaComprar()).toBe(true);
      http.verify();
    } finally {
      localStorage.removeItem('arsenal-loja-carrinho');
    }
  });
});
