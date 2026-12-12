# AGENTS.md — Arsenal Store (TP2)

## Contexto e escopo

- Projeto acadêmico da disciplina Tópicos em Programação II, desenvolvido em dupla.
- `armas-api/`: API REST em Java/Quarkus, Hibernate ORM, Panache e PostgreSQL.
- `ecommerce-armas/`: aplicação Angular/Angular Material em TypeScript.
- `docker-compose.yml`: PostgreSQL, SeaweedFS (S3), Keycloak e banco do Keycloak no ambiente de desenvolvimento, com volumes persistentes.
- A referência inicial de execução, arquitetura e funcionalidades é o `README.md`; confira o código para confirmar o estado real.
- Consulte também o AGENTS.md do módulo em que estiver trabalhando. As orientações locais detalham as gerais.

## Fluxo de trabalho

1. Inspecione o repositório, o estado do Git, os arquivos relevantes e a documentação antes de propor alterações.
2. Identifique requisitos explícitos, regras existentes e decisões pendentes. Diferencie fatos verificáveis de propostas.
3. Preserve as funcionalidades, contratos, dados, layout e escolhas já aprovados. Não invente regras de negócio, endpoints, entidades, permissões ou fluxos.
4. Faça alterações pequenas e coerentes entre front-end e back-end. Mudanças de regras de negócio, modelo persistente ou migrations precisam de aprovação explícita para a mudança em questão.
5. Verifique o resultado com os testes pertinentes e relate arquivos alterados, evidências, limitações e casos não testados.
6. Trabalhe localmente. Não faça commits, pushes, publicações ou deploys externos sem instrução explícita do responsável.

## Regras estabelecidas

- A área administrativa possui gestão de produtos, categorias, marcas, modelos, fornecedores, clientes e registros de pedidos. Marcas e modelos compartilham uma tela.
- A marca é selecionada antes do modelo; os modelos apresentados devem pertencer à marca escolhida. Preserve as relações e a integridade referencial existentes.
- O cadastro de cliente utiliza endereço estruturado com município e estado. A consulta ViaCEP é complementada pela seleção manual de localidade pelo IBGE.
- CPF, e-mail e telefone são validados e possuem restrição de duplicidade. O endereço pode ser compartilhado por pessoas distintas.
- A aplicação distingue os perfis ADMIN e CLIENTE; o cliente acessa somente os próprios dados e histórico. O servidor é responsável pela autorização.
- A interface utiliza português do Brasil, navegação por perfil, modos claro e escuro e controles com função efetiva.
- O projeto é uma demonstração acadêmica. Preserve o escopo de gestão existente; eventuais fluxos demonstrativos de compra devem limitar-se a itens de uso geral permitidos, com pagamento simulado. Não habilite vendas reais ou pagamentos reais.

## Requisitos pendentes (não são funcionalidades prontas)

- Completar a área pública e a experiência do cliente. A loja pública tem catálogo de itens demonstrativos aprovados, carrinho persistido no navegador, finalização simulada e histórico integrado à gestão de pedidos.
- VPS local com Docker Compose, Nginx, migrations versionadas, healthchecks, segredos, backups e documentação operacional.
- Hospedagem externa fica para etapa posterior, mediante autorização.

## Execução e validação

- Na raiz: `docker compose up -d` (PostgreSQL em localhost:5433, SeaweedFS em 127.0.0.1:8333 e Keycloak em 127.0.0.1:8180; configure primeiro os arquivos .env conforme o README).
- Em `armas-api/`: `./mvnw.cmd quarkus:dev` (localhost:8080); testes: `./mvnw.cmd test`.
- Em `ecommerce-armas/`: `npm.cmd install` quando necessário; `npm.cmd start` (localhost:4200); testes: `npm.cmd test -- --watch=false`; build: `npm.cmd run build`.
- Em Linux, use `./mvnw` e `npm`. Consulte o README para a configuração inicial.
- Nunca exiba nem versione credenciais, chaves ou arquivos `.env`. Use exemplos sem segredos.
- Não apague volumes, bancos, uploads ou dados existentes para resolver problemas de desenvolvimento. Confirme o ambiente antes de qualquer operação de dados.
