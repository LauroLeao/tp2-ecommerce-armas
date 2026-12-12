---
name: quarkus-backend
description: Implementar e revisar funcionalidades de backend Java com Quarkus, incluindo endpoints REST, Resources, Services, Repositories, DTOs, validações, contratos HTTP, autorização, regras de negócio e transações.
---

# Quarkus Backend

## Inspecionar e delimitar a tarefa

1. Leia o `AGENTS.md` da raiz e do módulo backend, o README e a documentação do domínio pertinente, quando existir.
2. Verifique o estado do Git e rastreie o fluxo completo da funcionalidade: Resource, Service, Repository, Entity, DTOs, configuração, consumidores da API e testes.
3. Identifique as regras de negócio e contratos já aprovados, requisitos explícitos da solicitação, lacunas de documentação e decisões pendentes. Use o código e testes como evidência do comportamento atual.
4. Não invente endpoints, entidades, atributos, estados, papéis, tenants ou regras para preencher lacunas. Apresente a decisão específica ao responsável se não for possível avançar sem defini-la.

## Arquitetura e implementação

- Trabalhe por domínio e preserve a organização existente, seguindo Resource -> Service -> Repository -> Entity. Evite refatorações amplas que não sejam necessárias à tarefa.
- **Resource:** defina o contrato HTTP, valide entrada, aplique autorização e delegue operações. Converta resultados para DTOs.
- **Service:** implemente as regras aprovadas e coordene dependências e transações. Use `@Transactional` no limite adequado de escrita, considerando integridade, concorrência e rollback.
- **Repository:** concentre consultas Panache/JPA. Use parâmetros, filtre e pagine no banco; mantenha a contagem consistente com os filtros, ordenação determinística e limites de tamanho de página.
- **Entity:** represente a persistência, cardinalidade e restrições. Valide referências e unicidade segundo o modelo aprovado.
- **DTO:** separe contratos de entrada e saída quando necessário. Use records e os mapeadores existentes. Nunca retorne entidades JPA diretamente pela API, evitando exposição de dados, dependência do modelo persistente e problemas de serialização.
- Aplique Bean Validation aos DTOs de entrada e `@Valid` nos pontos de entrada adequados. Valide regras dependentes do estado do banco no serviço.
- Preserve formatos de resposta, nomes de campos e semântica de status HTTP. Trate erros com os exception mappers do projeto; use 400 para entradas inválidas, 401 para ausência de autenticação, 403 para acesso proibido, 404 para recursos inexistentes e 409 para conflitos. Não retorne informações internas ou segredos.
- Não confie em valores sensíveis, papéis ou identidades fornecidos pelo cliente HTTP; obtenha os dados autoritativos do servidor.

## Autorização, escopo e privacidade

- Verifique autenticação e permissões no back-end em cada recurso afetado. O guard do frontend não substitui a proteção da API.
- Valide a propriedade dos registros usando a identidade autenticada; não aceite acesso a dados de outro usuário apenas porque o ID foi informado.
- Se houver multi-tenancy, aplique o isolamento de tenant nas consultas, operações e testes, conforme a arquitetura e identidade aprovadas. No projeto de loja única, preserve o isolamento por usuário e papel; não introduza tenants sem decisão explícita.
- Não exponha credenciais, hashes, tokens, dados pessoais desnecessários ou detalhes de infraestrutura em respostas e logs.

## Limites de alteração

- Não altere regras de negócio, entidades JPA ou migrations sem aprovação explícita da mudança específica. Se forem necessárias, descreva o motivo, os arquivos afetados, os impactos nos contratos e dados existentes e a estratégia de migração/teste antes de executar a parte que depende da decisão.
- Não altere contratos HTTP ou permissões já aprovados de forma silenciosa. Verifique consumidores e impactos antes da alteração autorizada.
- Não remova dados, tabelas, volumes, arquivos ou migrações históricas para contornar erros. Segregue bancos de teste e desenvolvimento.
- Não publique alterações, faça commit/push ou execute deploy externo sem autorização da tarefa e do responsável.

## Validar e registrar evidências

- Execute os testes do módulo com o Maven Wrapper (`./mvnw test` ou `./mvnw.cmd test` no Windows). Use testes focados quando adequados e amplie para os fluxos afetados.
- Teste cenários válidos, entradas inválidas, recursos ausentes, conflitos de negócio, ausência de sessão, papel incorreto e tentativas de acessar dados de outro usuário ou tenant quando aplicável.
- Para filtros e paginação, verifique os resultados e a contagem no banco. Para transações, verifique efeitos persistidos e rollback diante de falhas relevantes. Para alterações aprovadas de schema, valide migrations em banco limpo e compatibilidade com dados existentes.
- Quando a mudança envolver integração externa ou comportamento específico do PostgreSQL, não trate testes com mocks ou H2 como prova suficiente da integração real.
- Informe arquivos alterados, decisões tomadas, comandos executados, resultados observados e limitações. Distinga testes realizados de testes pendentes.

## Referência didática

O exemplo de Estados do professor Jânio em [sga-tp2-2026](https://github.com/janiojunior/sga-tp2-2026) demonstra Resource, Service, Repository, DTOs, mapeamento de resposta e consulta paginada. Use como referência quando pertinente; preserve os contratos e a arquitetura do projeto em que estiver trabalhando.
