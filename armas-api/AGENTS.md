# AGENTS.md — Back-end (armas-api)

## Estrutura e responsabilidades

- Siga as orientações da raiz e consulte o README, o contrato HTTP e os arquivos do domínio antes de alterar código.
- Código Java em `src/main/java/com/ecommerce/`; configuração em `src/main/resources/application.properties`; testes em `src/test/java/com/ecommerce/`.
- Preserve a arquitetura Resource -> Service -> Repository -> Entity (model). Há serviços com implementações separadas e outros concretos; mantenha o padrão do domínio, sem refatoração ampla não solicitada.
- Resource: rotas Jakarta REST, autorização, parâmetros, validação e respostas HTTP.
- Service: regras de negócio, coordenação de dependências e limites transacionais.
- Repository: consultas Panache, filtros, ordenação, paginação e contagem. Há consultas legadas diretamente com Panache; prefira concentrar novas consultas no repository.
- Entity: mapeamento JPA, relacionamentos e restrições de integridade.
- DTO: contratos explícitos de entrada e saída; utilize records e mapeadores conforme o padrão existente. Nunca exponha entidades JPA diretamente nas respostas da API.

## Contratos e validação

- Valide entradas com Jakarta Bean Validation (`@Valid` e anotações nos DTOs); a validação Angular é complementar.
- Preserve o formato dos DTOs e respostas existentes. Ao mudar um contrato aprovado, ajuste os consumidores e os testes correspondentes.
- Utilize os exception mappers existentes para erros de validação, cadastro, imagem e recurso inexistente; não retorne stack traces nem detalhes internos.
- Respeite a semântica HTTP: 400 para entrada inválida, 401 para ausência de autenticação, 403 para falta de autorização, 404 para recurso ausente e 409 para conflitos de negócio.
- Aplique filtros diretamente no banco, com parâmetros de consulta, ordenação consistente e paginação quando prevista. No catálogo administrativo de produtos, preserve `PageResponse<T>` com `items, page, pageSize, totalItems` e página inicial zero.
- Garanta a integridade dos relacionamentos, valide IDs de referência e preserve restrições de unicidade. Não altere entidades, regras de negócio ou migrations sem aprovação explícita.

## Autenticação e dados

- Mantenha as restrições ADMIN e CLIENTE nos recursos REST. Use a identidade autenticada para autorizar o acesso a registros do próprio cliente; nunca confie apenas em IDs fornecidos pela interface.
- O projeto atual possui uma única loja, sem multi-tenancy. Não crie tenants ou regras de isolamento inexistentes. Caso a arquitetura mude, valide o isolamento conforme a decisão aprovada.
- A autenticação usa Keycloak e Quarkus OIDC, com roles de realm, verificação de tokens, cookies HttpOnly e renovação via backend. Vincule usuários locais pelo subject do Keycloak; não persista senhas ou hashes em novas contas. A coluna legada fica vazia após migração verificada. Preserve a separação entre o client de login e a conta técnica de provisionamento.
- Nunca exponha senhas, hashes, tokens ou credenciais em DTOs, respostas, logs ou arquivos versionados.
- Centralize operações atômicas de escrita nos serviços com `@Transactional`; preserve as regras existentes de integridade dos registros administrativos e resolução de conflitos.
- Imagens de produto e fotos de cliente são armazenadas em Object Storage S3, com chave e tipo nas entidades próprias. Preserve a migração idempotente dos arquivos legados, a validação de conteúdo, tipo, tamanho e dimensões, a autorização e a remoção após commit. O SDK não deve expor credenciais ou chaves de objetos nos DTOs.
- Não faça alterações destrutivas no banco. Migrations e migração dos arquivos/identidades existentes exigem estratégia aprovada e verificação de preservação dos dados.

## Verificação

- Execute `./mvnw.cmd test` (Windows) ou `./mvnw test` (Linux) ao alterar comportamento relevante.
- Os testes atuais usam H2 em memória; valide também no PostgreSQL quando a mudança depender do SGBD, migrations, armazenamento externo ou infraestrutura.
- Teste casos de sucesso e falha pertinentes, autorização por papel, isolamento entre clientes, erros de validação e conflitos.
- Registre os comandos, resultados, falhas e limitações. Não declare funcionalidade testada sem evidência.
