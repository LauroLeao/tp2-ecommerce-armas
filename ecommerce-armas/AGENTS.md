# AGENTS.md — Front-end (ecommerce-armas)

## Estrutura e padrões Angular

- Siga as orientações da raiz e inspecione componentes, models, services, rotas e contratos da API antes de alterar arquivos.
- Código em `src/app/`: componentes em `components/`, interfaces em `models/`, comunicação HTTP em `services/`, resolvers em `resolvers/` e rotas em `app.routes.ts`.
- Preserve componentes standalone, Angular Material, templates HTML, CSS por componente, Reactive Forms, signals e RxJS conforme o padrão já utilizado.
- Separe responsabilidades: componentes coordenam a interface; services fazem as chamadas HTTP; models representam os contratos da API. Não replique regras de persistência ou autorização no navegador.
- Reutilize componentes e estilos quando fizer sentido; evite dependências e refatorações desnecessárias.

## Dados, autenticação e formulários

- Preserve contratos de entrada, saída e paginação do Quarkus. A filtragem e paginação de conjuntos de produtos são executadas no banco do back-end; envie os parâmetros apropriados e apresente o resultado recebido.
- Use os guards de `services/auth.guard.ts` e o `AuthService` para controlar navegação e sessão por papel. A proteção efetiva dos dados continua no back-end.
- A configuração atual usa um interceptor de credenciais para localhost:8080. Não envie cookies de autenticação a APIs externas (ViaCEP, IBGE ou outros domínios).
- A autenticação Keycloak é intermediada pelo Quarkus. Preserve o interceptor de credenciais e renovação em caso de 401, os Guards e o controle de sessão; não chame o Keycloak diretamente nem armazene tokens ou credenciais de serviço no Angular.
- Preserve a seleção encadeada de marca/modelo e estado/município, a consulta de CEP e seu preenchimento manual alternativo.
- Mantenha validações locais de campos, CPF, e-mail, telefone, senha e imagens, além do tratamento dos erros retornados pela API. Não bloqueie cadastros válidos quando uma consulta externa opcional falhar.
- A interface de upload deve oferecer feedback de arquivo inválido, visualização, substituição e remoção conforme as regras do domínio. Não embuta chaves de armazenamento.

## Interface e usabilidade

- Preserve a identidade visual Arsenal Store, os temas claro e escuro e a localização pt-BR.
- Utilize a paleta, tokens e componentes existentes. Garanta contraste, legibilidade, foco visível, navegação por teclado e rótulos claros (também para botões compostos apenas por ícones).
- Mantenha layouts responsivos e os estados de carregamento, vazio, sucesso e erro.
- Evite ações ou botões que pareçam interativos mas não executem nenhuma função. Alinhe controles e informe a consequência de ações destrutivas.
- Respeite a separação entre área administrativa e área do cliente; não exponha ações administrativas na interface do consumidor.
- Considere que a configuração atual inclui SSR/hydration: proteja acessos a APIs exclusivas do navegador e verifique o funcionamento após reload de rotas internas.
- A centralização da URL da API por ambiente será realizada na preparação para a VPS; preserve localhost:8080 no desenvolvimento até a mudança aprovada.

## Verificação

- Execute `npm.cmd test -- --watch=false` e, quando necessário, `npm.cmd run build` (Windows; em outros sistemas, use `npm`).
- Verifique o fluxo afetado em ambos os temas, em telas menores e maiores quando houver mudança visual.
- Inclua testes relevantes para formulários, consumo da API, mensagens de erro e navegação protegida; registre as evidências e condições não verificadas.
