# Sprint 12 — evidência das fundações

2026-11-04. Escopo: TASK-CANCELLATION-001/#100 e TASK-STOCK-COMPENSATION-001/#170. Baseline `0ada0fe96e27814f1ac379cfacb38a724aee6187`; planning publicado em `22e530bacb3d613223880a4db693f04faec108fb`. Sem execução de outra Task, merge main, deploy, provider ou produção.

## AC — Cancellation001, 4/4

| Critério original | Evidência implementada e executada |
| --- | --- |
| Identidade e vínculo canônico | `CancellationProcess`, `JdbcCancellationStore`, migration Order `V202611041200`; PK, FK e UNIQUE(order_id), trigger imutável. `CancellationIntegrationTest` prova identidade, constraints e auditoria transacional |
| Outro usuário não cria/consulta | Sessão/CurrentCustomer/CurrentActor, ORDER_CANCEL_OWN/ORDER_READ_OWN, consulta restrita ao dono e 404 uniforme. Testes MockMvc com segurança real: POST/GET alheios, autoridade, CSRF |
| Duplicatas não criam paralelo | Lock Order primeiro, releitura sob lock e UNIQUE; concorrência PostgreSQL retorna mesmo ID. Audit rollback não deixa intenção parcial |
| Estados apenas aprovados | API202/200 representa intenção, cinco predicados falsos. Sem status CANCELLED, evento, valor ou efeito novo. Rejeita legacy/shipped ao criar; retry de intenção existente continua intenção mesmo após envio; teste revalida estado pós-lock |

Fontes: `code/back/spacefit/src/main/java/com/spacefit/order/{CancellationView,domain/CancellationProcess,application/CancellationService,application/port/CancellationStore,infrastructure/JdbcCancellationStore,api/CancellationController}.java`; testes `src/test/java/com/spacefit/order/CancellationIntegrationTest.java`. Migration Identity `V202611041220` amplia vocabulário de audit sem alterar permissões ou semântica financeira.

## AC — Stock001, 4/4

| Critério original | Evidência implementada e executada |
| --- | --- |
| Novos tipos persistem/mapeiam | ONLINE_SALE_REVERSAL e EXCHANGE_FULFILLMENT em enum/domínio, entidade, mapper e DTO; teste Hibernate real grava, limpa sessão e lê `originalMovementId` com PostgreSQL |
| Movimento protegido exige causa | Factories/validação; SQL BEFORE INSERT deriva provenance e exige RETURN_ITEM/EXCHANGE/CANCELLATION. Reversal exige ONLINE_SALE original, variante/quantidade iguais, FK e UNIQUE(original). Testes rejeitam causas inválidas, ausência e duplicatas, inclusive concorrentes |
| Ledger histórico legível | Upgrade das dez migrations Catalog anteriores com RETURNs genéricos repetidos; valores/snapshots preservados e mapper restore legado. Índice parcial usa provenance de novos efeitos; append-only preservado |
| API genérica não fabrica efeito | Controller, CatalogPermissions e serviço rejeitam RETURN e novos tipos, antes de replay. Testes403 e ausência de acesso ao repositório mesmo com ID existente. Admin remove opção RETURN, adiciona labels/filtros históricos dos enums; contratos TypeScript compatíveis |

Fontes: `catalog/domain/stock`, `catalog/infrastructure/persistence/{StockMovementEntity,CatalogPersistenceMapper}`, `InventoryApplicationService`, migration Catalog `V202611041210`; `CausalStockMovementTest`, `CausalStockMigrationTest`, `InventoryApplicationServiceTest`, `CatalogEndpointSecurityTest` e `stock-model.test.ts`.

## DoD — 5/5 em cada Task

1. Escopo aprovado implementado: intenção e fundação causal; nenhuma decisão cancel×ship, consumidor, Refund, Notification ou Completion antecipada.
2. Quatro AC por Task aprovados pelas evidências acima e suítes executadas.
3. Segurança/API/migrations: ownership, authorities existentes, CSRF, payload, no-store, rollback, concorrência, imutabilidade, upgrade histórico e mapping real. SQL revisado diretamente; nenhuma migration anterior alterada.
4. Contratos API/arquitetura/dados/operação e rastreabilidade atualizados. `graphify update .` exit0: 13.646 nós, 36.980 arestas, 535 comunidades. AST sem custo de API; não significa cobertura semântica completa dos documentos. 49 SQL sem parser `tree_sitter_sql`, suprido para esta entrega por revisão SQL e testes PostgreSQL. Diagnóstico:45 self-loops preexistentes, zero endpoints inválidos; grafo utilizável com essa ressalva, sem alegar integridade semântica completa.
5. Evidências preservadas; riscos/gates explícitos abaixo. Resultado de execução não substitui a reconciliação formal da Phase 17.

## Validação executada

| Comando / âmbito | Resultado |
| --- | --- |
| Maven compile (Java24, target21) | exit0 |
| Quatro suítes focais unit/security | 21 PASS, 0 skipped |
| Duas suítes focais PostgreSQL | 13 PASS, 0 skipped; mapping Hibernate reforçado depois e incluído na regressão final |
| Primeira regressão `mvn -q clean test` | 650, 2 failures, 0 errors/skips; expectativas antigas contavam 10/15 migrations Catalog/Identity. Atualizadas para11/16, verificando campos novos |
| Regressão final `mvn -q test` | **650 PASS / 166 suítes / 0 failures/errors/skips, exit0** |
| Frontend `pnpm exec vitest run` | **75 PASS, 0 failures/skips, exit0** |
| Admin `pnpm --filter @space-fit/admin typecheck` | exit0 |
| ESLint nos quatro arquivos frontend alterados | exit0 |
| Graphify update | exit0, limitações acima |

Resultados estruturados adjacentes `sprint-12-*-summary.json`, `sprint-12-frontend-tests.json` e `sprint-12-frontend-final-exit.json`. As primeiras tentativas frontend não executaram testes por caminho de redirecionamento incorreto e, depois, restrição de acesso ao cache/registro; corrigidas com caminho válido e execução autorizada com cache pnpm. Não são resultados PASS. Arquivos `frontend-*-exit.json` individuais registram essa tentativa indisponível; o resultado final está explicitamente nomeado `frontend-final-exit.json`.

Docker Desktop não ficou disponível. Foi iniciada a máquina Podman já existente, expondo Docker API local; Testcontainers usou PostgreSQL18-alpine (18.6), sem reset de dados/configuração. Hikari registrou avisos de conexões fechadas no teardown de containers; Surefire registrou timeout de encerramento de fork após testes. Os relatórios finais contêm zero falhas/erros/skips e comando exit0; não são uma prova operacional de produção. Testcontainers encerra seus containers. Nenhum teste de provider real ou produção executado.

## Limites e riscos remanescentes

Intenção não reserva direito ao cancelamento nem impede envio; CANCELLATION002 implementará a decisão atômica. As cinco flags não mudam nesta fundação. UUID causal é referência técnica, não prova de autorização da causa concreta: consumidores seguintes validam resolução autorizada. Nenhum saldo é compensado por esta entrega. Binário antigo não entende novos enums; downgrade após novos movimentos requer versão compatível/pausa/reconciliação, nunca apagar ledger.

Mismatch preexistente MANUAL_EXIT entre controller e serviço foi identificado e preservado fora do escopo. Sem nova Task ou decisão criada. 008/009/010 DECIDED preservados; PEND-TECH-001–007 conforme âmbito original. CONF-011 parcialmente alinhado/OPEN, RISK-ARCH-001 OPEN; SEC-WO-001/SEC-IDENT-001/PEND-SEC-001 não encerrados. LEGAL001 e validação contratual LEGAL002, OPS/INFRA/provider e cleanup PROPOSED continuam. **RELEASE NOT READY**.
