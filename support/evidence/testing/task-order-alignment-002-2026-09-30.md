# TASK-ORDER-ALIGNMENT-002 — Phase 16 / Sprint 7

## Baseline e escopo

AGENTS.md integralmente lido, idêntico nos dois worktrees (SHA256 `002670F0492091B49E792664992EE5FCE3BFA5FA4186CEEF67F3E53BDF8B76EC`). Baseline local/upstream/remota `90643c59988c123e51501574319d4d4c0f6af143`, feat/sprint-06, Sprint 6 formalmente concluída. Branch isolada feat/sprint-07; planning publicado em `ab006b4`. Alterações preexistentes no diretório principal preservadas. Owner autorizou Phases 15–17, commits/push e tracking; nenhum PEND/ADR/requisito foi decidido ou alterado.

Somente #137: comandos backend de envio/entrega, consulta própria de timestamps, locking, audit e fatos internos. Não implementar Cancellation, Return, carriers, consumidores produtivos futuros, cleanup ou produção.

## Implementação e invariantes

- `POST /api/v1/admin/orders/{id}/shipment` e `.../delivery`: method security e caso de uso exigem ORDER_UPDATE_STATUS. CurrentActor fornece actor real; corpo não controla estado, identidade ou tempo. Sessão/CSRF permanecem obrigatórios.
- SELECT FOR UPDATE na linha de Order, transação curta, update condicionado ao estado aprovado e version+1. Nenhuma chamada externa. PAID permanece somente legado. Estados inválidos/tempo inconsistente retornam conflito.
- Retry de shipment em SHIPPED/DELIVERED e delivery em DELIVERED retorna snapshot existente, sem audit, version, timestamp ou emissão nova. Instant do Clock é truncado à precisão PostgreSQL; regressão temporal é rejeitada.
- AuditApi registra ORDER_SHIPPED/ORDER_DELIVERED com actor/correlation e metadados previousStatus/newStatus/occurredAt. Migration Identity aditiva expande apenas o vocabulário permitido; histórico e trigger append-only preservados. Nenhuma migration aplicada foi editada.
- Um fato OrderShippedEvent/OrderDeliveredEvent é publicado por mudança na mesma transação. Sem outbox/SQS interno. Produção ainda não tem Reporting/Notification consumers: Registry grava obrigações quando existir listener durável. Listener somente de teste prova Registry real, completion, unicidade e rollback sem criar capability fictícia.
- GET own-order conserva filtro orderId + customerId. Timestamps aditivos não expõem actor/correlation; contratos TypeScript opcionais permitem respostas antigas. Não há UI administrativa de fulfillment nesta Task.

## Testes, falhas e correções

Ambiente local autorizado: Java 24.0.2, target 21, Maven 3.9.16, Docker Desktop/PostgreSQL 18-alpine Testcontainers, providers fakes/inativos. Nenhuma cobrança/refund/webhook externo real.

1. Focal de seis classes: **26/0/0/0**, BUILD SUCCESS. Inclui 6 service, 3 endpoint security, 6 PostgreSQL fulfillment, 4 payment service, 2 payment controller, 5 Payment→Order integration.
2. Primeiro focal: 6 erros na fixture nova porque order_number excedia VARCHAR(32). Corrigido para sequência canônica; nenhum teste/enforcement foi relaxado.
3. Primeiro integral: **623 testes, 1 failure**, expectativa antiga de 13 migrations Identity. A migration aditiva torna 14; expectativa atualizada e razão registrada no teste. Focal IdentityDatabaseMigrationTest: **8/0/0/0**.
4. Gate integral final: **623/0/0/0**, exit 0, BUILD SUCCESS, 4:19, terminado 2026-09-30 11:41:51 -03:00. Inclui ArchitectureVerificationTest. Após esse gate houve somente remoção de linhas vazias extras no EOF de dez arquivos Java; nenhuma alteração funcional. Hashes finais normalizados constam no manifest.
5. `corepack pnpm --filter @space-fit/contracts typecheck`: PASS. `corepack pnpm test apps/storefront/src/features/payment/orderPaymentView.test.ts`: **3 PASS**.
6. Typecheck frontend geral: FAIL preexistente em `packages/api-client/src/customer/customer-client.test.ts:30,35`, TS2493/TS2339: mock fetch tem tupla de um argumento, teste lê segundo. `git diff 90643c5 -- <arquivo>` vazio; campos opcionais de fulfillment não alteram essa fixture. Não corrigido nem ocultado; não é blocker funcional do contrato aditivo. Gate frontend global não foi declarado verde.

As primeiras tentativas de log/frontend sob sandbox não executaram Maven ou foram bloqueadas por filesystem; as execuções efetivas posteriores constam acima. O Surefire reporta timeout de encerramento de JVM/contextos após containers desligados, mas retorna 0/BUILD SUCCESS e XMLs sem failures/errors/skips; isso não é prova de shutdown operacional.

Logs locais ignorados `sprint-07-focused.log`, `focused-final.log`, `migration.log`, `backend-full.log`, `backend-full-final.log` permanecem no worktree. [Resumo persistido](sprint-07-test-summary.json) inclui suites, hashes de fontes e logs; não depende da disponibilidade futura desses logs locais. Hash do integral final: `15D36B5AFEAE1FCF438DCDF569C08BF7FB5E87232DBAA66BADBAB0F641D55E77`.

## Segurança e concorrência

Autorização negativa para customer e role-only OWNER sem permissão granular; caso de uso nega ator ausente/sem autoridade antes do lookup. CSRF negativo e mass-assignment testados. PostgreSQL comprova ownership (cliente diferente não encontra), legacy/constraints, dois shipments concorrentes com um efeito, e os dois vencedores de cancel × ship. O concorrente de Cancellation é fixture controlada com o lock e update condicionado; não prova o futuro processo multiagregado, callbacks, Refund/Stock ou lock ordering global de PEND-TECH-009. Rollback remove estado, audit e Registry. Não se executou staging/adversarial contra terceiros.

## AC / DoD

| Critério | Resultado / evidência |
| --- | --- |
| AC1 Unauthorized não transita | PASS — security endpoints e service negative |
| AC2 Retry definido | PASS — retry após entrega e concurrent shipments |
| AC3 History imutável | PASS — PostgreSQL rejeita UPDATE/DELETE no audit; retry preserva timestamps |
| AC4 Mecanismo único | PASS — fatos Spring, Registry real com test subscriber; zero outbox |
| DoD1 Escopo/decisões | PASS — sem nova capability ou decisão |
| DoD2 AC/testes | PASS — focal + gate integral; limitação frontend global explícita |
| DoD3 migrations/API/security | PASS — PostgreSQL, audit vocabulary, CSRF/authorization/ownership |
| DoD4 documentação/Graphify | PASS — API, matriz, FR/UC, Tasks/Epic/index; update executado |
| DoD5 evidência/blockers | PASS — relatório e manifest; gates futuros preservados |

## Dependências, Graphify e release

79 IDs únicos: 14 Done, 0 Ready, 14 Ready with open dependencies, 51 Blocked. CANCELLATION-002 ainda depende de 001/PEND-TECH-009; STOCK-COMPENSATION-002 de Stock001/Cancellation002/decisões; ORDER-ALIGNMENT-005 de 004/aceite governado juridicamente. Não promover por proximidade.

Graphify update/explain confirmou novos serviços/stores/events/tests: 13293 nodes, 35843 edges após código. SQL parser ausente para 44 arquivos é TD-003 conhecido: migration validada diretamente e por PostgreSQL. Churn/reagrupamento de artefatos gerados não foi editado manualmente.

CONF-001 parcialmente alinhado (backend entregue, consumidores/interface futuros); CONF-011 e RISK-ARCH-001 OPEN. SEC-WO-001/SEC-IDENT-001/PEND-SEC-001 e gates técnicos/infra/ops/data/legal mantidos. RELEASE NOT READY; sem Phase 18, deploy, main merge ou ação financeira real. Tracking/commit e review final constam na Phase 17.
