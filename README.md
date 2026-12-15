# Arsenal Store — TP2

Projeto acadêmico de e-commerce de airsoft e acessórios, desenvolvido com Angular, Quarkus e PostgreSQL. A aplicação reúne loja, painel do cliente e área administrativa. O checkout usa pagamento simulado.

## O que a versão entrega

- Gestão de produtos, clientes, categorias, marcas, modelos e fornecedores. A busca de produtos por nome e a paginação são executadas no banco.
- Catálogo público com filtros por categoria, fotos, disponibilidade e ficha de produto. O administrativo controla a publicação pelo painel.
- Cadastro de cliente com consulta ViaCEP, seleção manual de estado e município, foto opcional e validações no Angular e no Quarkus.
- Endereços salvos no perfil e na finalização da compra. O cliente pode nomear, editar e escolher um endereço principal. Cada pedido mantém o endereço usado na entrega.
- Upload, visualização, download e remoção de imagens PNG e JPEG de até 5 MB com SeaweedFS, compatível com a API S3.
- Autenticação com Keycloak intermediada pelo Quarkus, cookies HttpOnly, perfis `ADMIN` e `CLIENTE`, proteção de rotas e logout. O cliente entra pela loja e o administrador pelo painel.
- Recuperação de conta pelo link **Esqueceu a senha?**, com e-mail de redefinição emitido pelo Keycloak.
- Carrinho, finalização simulada, histórico do cliente e gestão de pedidos. A confirmação desconta o estoque. Só um pedido pendente impede a exclusão do produto. Pedidos confirmados e cancelados preservam os dados dos itens no histórico.
- Modos claro e escuro e menu de acessibilidade na loja e no painel. O menu oferece alto contraste, texto maior, espaçamento, alinhamento à esquerda, escala de cinza e redução de movimento. As preferências ficam salvas no navegador.
- VLibras em uma janela móvel para traduzir trechos selecionados do conteúdo público e rótulos das telas. A Central de ajuda reúne perguntas comuns e um formulário de dúvidas com envio simulado.

No cadastro de produto, a categoria classifica o item. A marca selecionada filtra os modelos e fornecedores disponíveis. O modelo pertence a uma marca e o fornecedor é opcional. No cadastro de cliente, o município fica associado ao estado.

## Demonstrar o fluxo do cliente

1. Abra a loja, crie uma conta de cliente e entre. Pelo menu da conta, acesse **Meu perfil** para cadastrar endereços como Casa e Trabalho.
2. Adicione um produto ao carrinho e abra a finalização. Para entrega padrão, escolha um endereço salvo ou use **Cadastrar novo endereço** para salvar e selecionar outro sem sair da compra.
3. Confirme o pedido simulado e consulte o resultado em **Meus pedidos**.
4. Abra o ícone de acessibilidade no canto inferior direito. Para usar o VLibras, selecione um trecho da página e escolha **Traduzir seleção**. O avatar usa o serviço oficial do VLibras e precisa de conexão com a internet.

## Executar a VPS local

Na raiz do projeto, com Docker Desktop ativo, use Git Bash ou Linux:

```bash
bash deploy/scripts/setup-vps.sh
docker compose --env-file deploy/vps/.env -f deploy/vps/docker-compose.yml up -d --build --wait
```

Abra a [loja em localhost](http://localhost/) ou a [tela de login](http://localhost/login). A conta inicial usa o e-mail `admin@arsenal.test` e a senha gerada em `deploy/vps/.env`.

O Nginx serve o Angular e encaminha `/api` para o Quarkus. A stack usa porta e volumes próprios. O Flyway cria o esquema em um PostgreSQL vazio e atualiza bancos existentes. Na migração de endereços salvos, o endereço estruturado do cadastro é aproveitado como principal. O setup preserva as credenciais existentes quando executado novamente.

O [guia da VPS local](docs/DEPLOY_VPS_LOCAL.md) descreve a execução no Windows, o login inicial, o healthcheck, as operações de atualização e reinício, o backup e a restauração.

## Executar em desenvolvimento

Use Docker Compose, Java 21 e Node.js 24. Copie `.env.example` para `.env` na raiz e `armas-api/.env.example` para `armas-api/.env`. Preencha os valores conforme os exemplos e mantenha iguais as credenciais compartilhadas entre o Compose e o Quarkus. Configure o e-mail e a senha inicial do administrador no arquivo do back-end.

Na raiz, suba o PostgreSQL, o Keycloak, o SeaweedFS e o Mailpit:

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

## Testar a recuperação de senha

Para uma instalação de desenvolvimento que já existia, aplique a configuração ao realm atual após subir o Compose.

```powershell
docker compose exec -T keycloak /bin/bash /opt/keycloak/conf/configurar-recuperacao.sh
```

Na tela de login, clique em **Esqueceu a senha?** e informe o e-mail de uma conta de teste. Abra a [caixa local do Mailpit](http://localhost:8025/), siga o link de 15 minutos e volte à loja para entrar com a nova senha. O Mailpit mantém as mensagens de teste na instalação local. Consulte o [guia da VPS](docs/DEPLOY_VPS_LOCAL.md#recuperação-de-senha) para executar esse teste na stack de produção local e configurar um servidor de e-mail.

### Enviar a recuperação pelo Gmail

Gere uma [senha de app do Google](https://myaccount.google.com/apppasswords) na conta que será a remetente. A conta deve ter a verificação em duas etapas ativada. Preencha `ARSENAL_GMAIL_USER` com o endereço do remetente e `ARSENAL_GMAIL_APP_PASSWORD` com a senha de app no `.env` local, sem os espaços de exibição.

```powershell
docker compose -f docker-compose.yml -f deploy/docker-compose.gmail.yml up -d keycloak
# Aguarde o Keycloak iniciar antes de aplicar a configuração ao realm existente.
docker compose -f docker-compose.yml -f deploy/docker-compose.gmail.yml exec -T keycloak /bin/bash /opt/keycloak/conf/configurar-recuperacao.sh
```

O Keycloak envia o link ao endereço da conta que solicitou a redefinição. Na instalação local, abra o link no mesmo computador onde a aplicação está rodando.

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

A suíte padrão do back-end usa banco em memória e serviços de teste para identidade e armazenamento. Os testes de endereços cobrem a separação por conta, a troca de endereço principal e a preservação do endereço no histórico dos pedidos. Na VPS local, foram verificados o login com Keycloak, a proteção de rotas, o upload e o download com S3, as migrações em PostgreSQL, a seleção de endereço na finalização, a restauração de backup e a persistência após reiniciar.

## Estrutura

- `armas-api/` — API REST e migrations do PostgreSQL.
- `ecommerce-armas/` — aplicação Angular.
- `docker-compose.yml` — serviços de desenvolvimento.
- `deploy/vps/` — stack de produção simulada.
- `deploy/scripts/` — scripts de setup e backup.
- `AGENTS.md` — orientações na raiz e nos módulos de frontend e backend.
- `.agents/skills/quarkus-backend/` — skill de implementação e revisão do backend.
