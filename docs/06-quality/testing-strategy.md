# Estratégia de testes e evidências

## Distinções obrigatórias

- **REQUIRED TEST:** teste exigido por requisito/gate, ainda que não exista.
- **IMPLEMENTED TEST:** arquivo/caso de teste presente no repositório; não implica execução recente.
- **EXECUTED TEST:** teste realmente executado em ambiente identificado.
- **EXECUTION EVIDENCE:** registro preservado contendo comando, data, ambiente e resultado.

Nenhum teste da aplicação foi executado na Phase 9. O inventário abaixo foi obtido por inspeção do repositório.

Na Sprint 3 / Phase 16, a [evidência de QG-004](../../support/evidence/testing/task-quality-gate-004-2026-09-28.md) registra execução integral posterior: `mvn test`, 595 testes, 0 failures, 0 errors e 0 skipped no SHA `bc2f660`. Isso valida a suíte backend implementada naquele ambiente; não substitui os gates de segurança, staging ou release abaixo.

## Base implementada

| Área | Evidência existente | Estado |
|---|---|---|
| Backend | Maven, JUnit/Spring test e Testcontainers; 150 arquivos Java sob `src/test` | IMPLEMENTED TESTS, não executados nesta fase |
| Frontend | Vitest; 24 arquivos `*.test.*`/`*.spec.*` encontrados | IMPLEMENTED TESTS, não executados nesta fase |
| Integração com banco | testes de repository, migrations e fluxos com Testcontainers; vários usam `disabledWithoutDocker=true` | IMPLEMENTED; execução depende de Docker |
| Segurança HTTP atual | testes de configuração Identity e de endpoints Cart/Catalog/Customer/Storefront | IMPLEMENTED; cobertura não equivale aos gates futuros |
| Cobrança atual | testes de Payment, checkout, attempts, webhook e reconciliação da cobrança | IMPLEMENTED; não validam o futuro Refund ledger |
| Evidência histórica | `support/evidence/testing/payment-validation-2026-09-13.md` | EXECUTION EVIDENCE histórica; contém também falha da suíte completa e lacunas operacionais |

Contagem de arquivos não é cobertura. A ausência de ferramenta/relatório de cobertura no inventário não permite inferir percentual.

## Estratégia por nível

| Nível | Objetivo mínimo |
|---|---|
| Unitário | invariantes, transições, cálculos, políticas e sanitização determinísticos |
| Persistência | constraints, locks, idempotência, consultas autoritativas e compatibilidade de migrations |
| Integração | coordenação entre módulos, transações, outbox/inbox, restart e adapters |
| API | autenticação, autorização, ownership, validação, status e contratos de erro |
| Concorrência | races reais sobre cancelamento/envio, saldo reembolsável, Return e conclusão |
| Segurança | IDOR/BOLA, mass assignment, autoridade financeira, enumeração, replay, falsificação e vazamento |
| Fault injection | timeout, 5xx, resposta vazia, crash após efeito externo, perda/replay/reordenação de mensagem e lease expirado |
| Provedor | mock determinístico e sandbox oficial somente em ambiente autorizado; nunca produção para teste adversarial |
| End-to-end | jornada com serviços reais do ambiente de teste, migrations, workers e observabilidade |

### Bootstrap dos JPA test slices

Os `@DataJpaTest` do backend usam o scan JPA da aplicação, não um conjunto de entidades restrito ao pacote da suíte. Quando `spring.jpa.hibernate.ddl-auto=validate` está ativo, as locations Flyway do slice devem portanto criar o schema de toda entidade JPA carregada. Em particular, os slices de migration de Cart, Catalog, Customer e Identity e o teste transacional de Identity incluem `classpath:db/migration/payment`, pois `PaymentEntity` e `PaymentAttemptEntity` participam do persistence unit global.

Esse bootstrap reutiliza as migrations reais de produção e preserva a validação de mappings. Não é permitido obter um context verde excluindo entidades do scan, criando tabelas artificiais divergentes ou alterando migrations já aplicadas. Por `TD-003`, qualquer mudança futura na lista deve ser confirmada diretamente contra os arquivos SQL, e não apenas pelo Graphify.

### Bootstrap do registro de eventos nos contextos modulares

Os testes modulares de Cart, Catalog, New Arrivals, Customer e Identity iniciam o repositório persistente do Spring Modulith enquanto a inicialização automática de schema permanece desabilitada pela configuração da aplicação. Suas locations Flyway devem, portanto, incluir `classpath:db/migration/order`, que contém as migrations reais atualmente responsáveis pelo schema de Order e pela criação de `event_publication` em `V202609131310__order_payment_events.sql`.

Essa composição preserva o comportamento real de publicação e não pode ser substituída por tabela artificial, mock do repositório, remoção de entidades, desabilitação da infraestrutura ou enfraquecimento das assertions. A localização atual da migration não decide o boundary arquitetural final, a matriz de entrega ou os mecanismos de retry/DLQ/recovery: `PEND-TECH-010` foi decidido na [matriz canônica](../03-architecture/event-publication-decisions.md), enquanto `CONF-011` permanece parcialmente alinhado e aberto até migração/validação. Por `TD-003`, o conteúdo e a ordem dos SQLs devem continuar sendo verificados diretamente.

## Gates obrigatórios ainda sem evidência suficiente

NFR-013 e SEC-WO-001 exigem testes e resultados preservados para Cancellation, Return, Refund, over-refund, duplicidade, autoridade financeira, IDOR/BOLA, webhook, reconciliação, crash/restart, estoque e conclusão. Como esses fluxos não estão implementados, os testes correspondentes são **REQUIRED / NOT IMPLEMENTED**.

SEC-IDENT-001 exige evidências de enumeração, força bruta, replay, concorrência, expiração, consumo único, rate limiting distribuído, política de senha, auditoria e revogação de sessões para password recovery. O fluxo é **NOT IMPLEMENTED** e não possui evidência de execução.

Falha de qualquer invariante classificada como release blocker impede a liberação do fluxo afetado; um teste feliz ou a existência de um arquivo não substitui a matriz ameaça → controle → execução → risco residual.

## Preservação de evidências

Novas evidências de execução devem ficar em `support/evidence/testing/` e registrar no mínimo:

- commit ou estado identificável do código;
- data e ambiente;
- comando e escopo executados;
- dependências externas/mocks/sandbox utilizados;
- resultado completo, inclusive falhas, skips e limitações;
- relação com FR/NFR/BR/SEC/RISK;
- risco residual ou motivo pelo qual o gate continua aberto.

O documento canônico descreve a estratégia; resultados datados permanecem como evidência de suporte para evitar duplicação de fonte de verdade.
