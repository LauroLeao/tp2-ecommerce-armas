import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';

describe('Sessão Keycloak pelo backend', () => {
  let auth: AuthService;
  let http: HttpTestingController;
  const api = 'http://localhost:8080';
  const sessao = { email: 'teste@example.test', perfil: 'CLIENTE' as const, clienteId: 1, nome: 'Teste' };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('utiliza apenas o backend para entrar e carregar a identidade', () => {
    auth.entrar('teste@example.test', 'senha-teste').subscribe(resultado => expect(resultado).toEqual(sessao));
    const login = http.expectOne(api + '/auth/login');
    expect(login.request.withCredentials).toBe(true);
    expect(login.request.body).toEqual({email: 'teste@example.test', senha: 'senha-teste'});
    login.flush(null, {status: 204, statusText: 'No Content'});
    http.expectOne(api + '/auth/me').flush(sessao);
    expect(auth.usuario()).toEqual(sessao);
  });

  it('renova a sessão uma única vez para requisições concorrentes com 401', () => {
    auth.carregar().subscribe();
    auth.carregar().subscribe();
    const consultas = http.match(api + '/auth/me');
    expect(consultas.length).toBe(2);
    consultas.forEach(req => req.flush(null, {status: 401, statusText: 'Unauthorized'}));
    const refresh = http.expectOne(api + '/auth/refresh');
    expect(refresh.request.withCredentials).toBe(true);
    refresh.flush(null, {status: 204, statusText: 'No Content'});
    const novasConsultas = http.match(api + '/auth/me');
    expect(novasConsultas.length).toBe(2);
    novasConsultas.forEach(req => req.flush(sessao));
    expect(auth.usuario()).toEqual(sessao);
  });

  it('não envia credenciais a APIs externas e não tenta renovar ao receber 403', () => {
    const client = TestBed.inject(HttpClient);
    client.get('https://viacep.com.br/ws/01001000/json/').subscribe();
    const externo = http.expectOne('https://viacep.com.br/ws/01001000/json/');
    expect(externo.request.withCredentials).toBe(false);
    externo.flush({});
    client.get(api + '/produtos').subscribe({error: erro => expect(erro.status).toBe(403)});
    http.expectOne(api + '/produtos').flush(null, {status: 403, statusText: 'Forbidden'});
    http.expectNone(api + '/auth/refresh');
  });
});
