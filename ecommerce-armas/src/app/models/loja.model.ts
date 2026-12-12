export interface LojaProduto {
  codigo: string;
  nome: string;
  categoria: string;
  descricao: string;
  preco: number;
  estoque: number;
  imagens: string[];
  caracteristicas: { titulo: string; valor: string }[];
}

export type EntregaLoja = 'PADRAO' | 'RETIRADA';

export interface EnderecoLoja {
  cep: string | null;
  logradouro: string;
  numero: string;
  complemento: string;
  bairro: string;
  municipio: string;
  uf: string;
}

export interface CheckoutLoja {
  referencia: string;
  endereco: EnderecoLoja | null;
  enderecoId?: number | null;
  entrega: EntregaLoja;
  totalCentavos: number;
  itens: { codigo: string; quantidade: number }[];
}
