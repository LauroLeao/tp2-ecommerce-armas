import { Routes } from '@angular/router';
import { ProdutoList } from './components/produtos/produto-list/produto-list';
import { ProdutoForm } from './components/produtos/produto-form/produto-form';
import { produtoResolver } from './resolvers/produto-resolver';
import { ClienteList } from './components/clientes/cliente-list/cliente-list';
import { clienteResolver } from './resolvers/cliente-resolver';
import { CadastroAdmin } from './components/cadastros/cadastro-admin';
import { PedidoAdmin } from './components/pedidos/pedido-admin';
import { Login } from './components/acesso/login';
import { Painel } from './components/painel/painel';
import { exigirPerfil, redirecionarUsuarioAutenticado } from './services/auth.guard';
import { meuClienteResolver } from './resolvers/meu-cliente-resolver';

const carregarFormularioCliente = () =>
  import('./components/clientes/cliente-form/cliente-form').then(m => m.ClienteForm);

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./components/loja/loja-inicio/loja-inicio').then(m => m.LojaInicio),
    data: { layout: 'loja' },
    children: [
      { path: '', pathMatch: 'full', loadComponent: () => import('./components/loja/loja-inicio/loja-catalogo').then(m => m.LojaCatalogo), title: 'Arsenal Store' },
      { path: 'loja', loadComponent: () => import('./components/loja/loja-inicio/loja-catalogo').then(m => m.LojaCatalogo), title: 'Catálogo | Arsenal Store' },
      { path: 'loja/produto/:codigo', loadComponent: () => import('./components/loja/loja-inicio/loja-produto').then(m => m.LojaDetalheProduto), title: 'Produto | Arsenal Store' },
      { path: 'carrinho', loadComponent: () => import('./components/loja/loja-inicio/loja-carrinho').then(m => m.LojaCarrinho), title: 'Carrinho | Arsenal Store' },
      { path: 'finalizar-compra', loadComponent: () => import('./components/loja/loja-inicio/loja-finalizar').then(m => m.LojaFinalizar), title: 'Finalizar compra | Arsenal Store' },
      { path: 'meus-pedidos', canActivate: [exigirPerfil('CLIENTE')], loadComponent: () => import('./components/loja/loja-inicio/loja-pedidos').then(m => m.LojaPedidos), title: 'Meus pedidos | Arsenal Store' },
    ]
  },
  { path: 'login', component: Login, canActivate: [redirecionarUsuarioAutenticado], title: 'Entrar' },
  { path: 'recuperar-senha', loadComponent: () => import('./components/acesso/recuperar-senha').then(m => m.RecuperarSenha), title: 'Recuperar senha' },
  { path: 'cadastro', loadComponent: carregarFormularioCliente, canActivate: [redirecionarUsuarioAutenticado], title: 'Criar conta' },
  { path: 'painel', component: Painel, canActivate: [exigirPerfil()], title: 'Painel inicial' },
  { path: 'perfil', loadComponent: carregarFormularioCliente, canActivate: [exigirPerfil('CLIENTE')], resolve: { cliente: meuClienteResolver }, title: 'Meu perfil' },
  {
    path: 'produtos',
    component: ProdutoList,
    canActivate: [exigirPerfil('ADMIN')],
    title: 'Lista de Produtos'
  },
  {
    path: 'produtos/new',
    component: ProdutoForm,
    canActivate: [exigirPerfil('ADMIN')],
    title: 'Novo Produto'
  },
  {
    path: 'produtos/edit/:id',
    component: ProdutoForm,
    canActivate: [exigirPerfil('ADMIN')],
    title: 'Editar Produto',
    resolve: {
      produto: produtoResolver
    }
  },
  {
    path: 'clientes',
    component: ClienteList,
    canActivate: [exigirPerfil('ADMIN')],
    title: 'Lista de Clientes'
  },
  {
    path: 'clientes/new',
    loadComponent: carregarFormularioCliente,
    canActivate: [exigirPerfil('ADMIN')],
    title: 'Novo Cliente'
  },
  {
    path: 'clientes/edit/:id',
    loadComponent: carregarFormularioCliente,
    canActivate: [exigirPerfil('ADMIN')],
    title: 'Editar Cliente',
    resolve: {
      cliente: clienteResolver
    }
  },
  { path: 'categorias', component: CadastroAdmin, canActivate: [exigirPerfil('ADMIN')], data: { tipo: 'categorias' }, title: 'Categorias' },
  { path: 'marcas', component: CadastroAdmin, canActivate: [exigirPerfil('ADMIN')], data: { tipo: 'marcas' }, title: 'Marcas e Modelos' },
  { path: 'modelos', redirectTo: 'marcas' },
  { path: 'fornecedores', component: CadastroAdmin, canActivate: [exigirPerfil('ADMIN')], data: { tipo: 'fornecedores' }, title: 'Fornecedores' },
  { path: 'pedidos', component: PedidoAdmin, canActivate: [exigirPerfil('ADMIN')], title: 'Pedidos de clientes' },
  {
    path: '**',
    redirectTo: 'painel'
  }
];
