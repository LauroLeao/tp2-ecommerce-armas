import { ClienteRequest } from './cliente.model';

export type EnderecoClienteDados = Pick<ClienteRequest, 'cep' | 'logradouro' | 'numero' | 'complemento'
  | 'bairro' | 'municipioNome' | 'municipioCodigoIbge' | 'estadoSigla' | 'estadoNome'> & {
  rotulo: string;
};

export interface EnderecoCliente extends EnderecoClienteDados {
  id: number;
  principal: boolean;
}
