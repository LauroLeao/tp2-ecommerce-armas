# Arsenal Store — TP2

Projeto acadêmico de e-commerce de airsoft e acessórios, desenvolvido com Angular, Quarkus e PostgreSQL. A aplicação reúne loja, painel do cliente e área administrativa. O checkout usa pagamento simulado.

## O que a versão entrega

- Gestão de produtos, clientes, categorias, marcas, modelos e fornecedores. A busca de produtos por nome e a paginação são executadas no banco.
- Catálogo público com filtros por categoria, fotos, disponibilidade e ficha de produto. O administrativo controla a publicação pelo painel.
- Cadastro de cliente com consulta ViaCEP, seleção manual de estado e município, foto opcional e validações no Angular e no Quarkus.
- Upload, visualização, download e remoção de imagens PNG e JPEG de até 5 MB com SeaweedFS, compatível com a API S3.
- Autenticação com Keycloak intermediada pelo Quarkus, cookies HttpOnly, perfis `ADMIN` e `CLIENTE`, proteção de rotas e logout.
- Carrinho, finalização simulada, histórico do cliente e gestão de pedidos. A confirmação desconta o estoque. Só um pedido pendente impede a exclusão do produto. Pedidos confirmados e cancelados preservam os dados dos itens no histórico.
- Modos claro e escuro na loja e no painel.

No cadastro de produto, a categoria classifica o item. A marca selecionada filtra os modelos e fornecedores disponíveis. O modelo pertence a uma marca e o fornecedor é opcional. No cadastro de cliente, o município fica associado ao estado.

## Executar a VPS local

Na raiz do projeto, com Docker Desktop ativo, use Git Bash ou Linux:

```bash
bash deploy/scripts/setup-vps.sh
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml up -d --build --wait
```

Abra a [loja em localhost](http://localhost/) ou a [tela de login](http://localhost/login). A conta inicial usa o e-mail `admin@arsenal.test` e a senha gerada em `deploy/vps/.env`.

O Nginx serve o Angular e encaminha `/api` para o Quarkus. A stack usa porta e volumes próprios. O Flyway cria o esquema em um PostgreSQL vazio. O setup preserva as credenciais existentes quando executado novamente.

O [guia da VPS local](docs/DEPLOY_VPS_LOCAL.md) descreve a execução no Windows, o login inicial, o healthcheck, as operações de atualização e reinício, o backup e a restauração.

## Executar em desenvolvimento

Use Docker Compose, Java 21 e Node.js 24. Copie `.env.example` para `.env` na raiz e `armas-api/.env.example` para `armas-api/.env`. Preencha os valores conforme os exemplos e mantenha iguais as credenciais compartilhadas entre o Compose e o Quarkus. Configure o e-mail e a senha inicial do administrador no arquivo do back-end.

Na raiz, suba o PostgreSQL, o Keycloak e o SeaweedFS:

```powershell
docker compose up -d
```

Aguarde a [descoberta OIDC do Keycloak](http://127.0.0.1:8180/realms/arsenal/.well-known/openid-configuration) responder. Em um terminal separado, inicie a API:

```powershell
cd armas-api
.\mvnw.cmd quarkus:dev
```

Em outro terminal, inicie o Angular:

```powershell
cd ecommerce-armas
npm.cmd ci
npm.cmd start
```

Abra a [loja em desenvolvimento](http://localhost:4200/). A API de desenvolvimento responde em `http://localhost:8080`.

## Testes

Back-end:

```powershell
cd armas-api
.\mvnw.cmd test
```

Front-end:

```powershell
cd ecommerce-armas
npm.cmd test -- --watch=false
```

A suíte padrão do back-end usa banco em memória e serviços de teste para identidade e armazenamento. Na VPS, também foram verificados o login com Keycloak, a proteção de rotas, o upload e o download com S3, a criação do banco por migration, o backup restaurado em um banco separado e a persistência após reiniciar.

## Estrutura

- `armas-api/` — API REST e migrations do PostgreSQL.
- `ecommerce-armas/` — aplicação Angular.
- `docker-compose.yml` — serviços de desenvolvimento.
- `deploy/vps/` — stack de produção simulada.
- `deploy/scripts/` — scripts de setup e backup.
