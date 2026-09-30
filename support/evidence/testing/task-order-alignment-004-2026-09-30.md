# ORDER-ALIGNMENT-004 — Evidência da Sprint 8

## Baseline / escopo

Planning `b7cf1046684611fbfe3752e5c2092de6f0532b45`, branch `feat/sprint-08`, após decisão/reconciliação `ce83e8e`. Somente #139 committed. AGENTS.md integralmente lido; owner autoriza baseline e texto provisório, jurídico segue release gate. Nenhuma regra de negócio nova, produção, provider real, infra ou alteração de Sprint 1–7.

## Implementação / decisões locais / invariantes

`DeliveryPolicy` é fonte backend do aviso de entrega externa para homologação, id `external-store-delivery`, versão `homologation-2026-09-30-v1`, provisional=true. UI carrega aviso protegido por ORDER_CREATE/no-store, apresenta indicação provisória e checkbox sem pré-seleção. Novo DELIVERY exige aceite true/versão vigente antes de trabalho financeiro/inventory. Corpo não controla customer/actor/correlation/conteúdo/tempo; PICKUP não recebe consentimento artificial.

Migration aditiva de Order guarda snapshot JSONB completo e actor/correlation; Instant UTC/micros gerado pelo Clock. Check/trigger PostgreSQL exigem aceite novo e impedem edição/exclusão da evidência, ownership e fulfillment; dados antigos ficam NULL, montantes históricos preservados. Ampliação aditiva do vocabulário AuditApi conserva append-only e chaves mínimas policy/version/acceptedAt, sem PII extra. Auditoria, aceite, Order e Payment participam da transação local; rollback remove todos. Advisory lock de request serializa retry. Fingerprint inclui decisão/versão quando presentes e mantém fingerprints históricos sem aceite. Replay confirmado antecede validação da versão corrente, sem reescrever ou duplicar evidência.

Reversão mantém schema/histórico; aplicação antiga sem aceite deve suspender novos DELIVERY ou receber correção compatível. Não remover evidência para contornar migration. Novos textos exigem nova versão; retenção/cleanup permanecem nas decisões próprias. Não foi criada publicação interna adicional sem consumidor canônico: a mudança é evidência transacional/auditoria, sem novo evento de capability ou SQS.

## Validação / falhas classificadas

| Validação | Resultado |
| --- | --- |
| Focal backend/PostgreSQL inicial | 21 PASS / 0 failure/error/skip |
| Regressão backend inicial | 632; uma falha no novo teste HTTP: aceite ausente desserializado como primitive inválido antes da validação |
| Correção funcional focal HTTP | Campo Boolean nullable convertido com TRUE.equals; 5 PASS |
| Regressão backend final `mvn test` | **632 PASS / 0 failure / 0 error / 0 skip**, BUILD SUCCESS, 04:27 |
| Frontend checkout api-client | 4 PASS; fixture inicial reutilizava Response consumido, corrigida para criar Response por chamada |
| Storefront typecheck | PASS `pnpm --filter @space-fit/storefront typecheck` |
| Typecheck geral | FAIL preexistente, sem alteração em Customer: `customer-client.test.ts:30/35` TS2493/TS2339, também documentado na Sprint 7 |
| UI Edge / API sintética loopback | PASS: aviso provisório/versão visíveis; checkbox inicial=false; botão bloqueado até aceite; primeira resposta 503 simulada; retomar transmite requestId/versão/body idênticos e navega ao pedido; sem acceptedAt/actor/conteúdo no comando |

Fontes: logs locais `sprint-08-focused-backend.log`, `sprint-08-api-validation.log`, `sprint-08-full-backend.log` e `sprint-08-full-backend-final.log` em esta pasta (logs gerados ignorados); relatórios Surefire. Testes canônicos: `OrderCheckoutPaymentIntegrationTest`, `DeliveryAcceptanceReplayTest`, `CheckoutAcceptanceEndpointSecurityTest`, `OrderDeliveryFinanceMigrationTest`, `IdentityDatabaseMigrationTest`, `checkout-client.test.ts`. Harness reproduzível [sprint-08-ui-harness.mjs](sprint-08-ui-harness.mjs), exclusivo para teste sintético; não prova segurança do backend, coberta nos testes próprios. Nenhum pagamento foi executado pela verificação UI.

Casos validados: ausência/falso/versão inválida; versão/tempo/conteúdo server-controlled; ownership/CSRF/permission; proteção de audit/histórico; corrida de dois checkouts; rollback completo; mesma versão/histórico em replay; replay de política anterior e legacy sem inventar aceites; preservação de montantes anteriores e regra de zero deliveryFee para novos Orders. Teste de migration financeira foi limitado explicitamente à sua migration antes de aplicar a migration posterior e verificar preservação histórica e exigência nova. Warnings de encerramento JVM/containers conhecidos permaneceram nos logs; Surefire confirmou sucesso, sem esconder skips/falhas.

## AC / DoD / dependências / limites

Três AC satisfeitos: novo DELIVERY exige aceite válido; versão/conteúdo/instante confiáveis e snapshot imutável; conteúdo provisório autorizado e substituível sem declarar conformidade jurídica. Cinco DoD satisfeitos por implementação, testes/migrations/contratos/segurança, documentação/evidência, Graphify e reconciliação de lifecycle. API/data docs atualizados. Não houve alteração funcional depois da regressão final; documentação posterior não exige ritual de regressão.

ORDER-ALIGNMENT-005 passa a ter 001–004 e MESSAGING-RELIABILITY-001 DONE; promovida para Ready sem atribuição à Sprint 8. Demais Tasks exigem análise própria: jurídico não bloqueia engenharia, outros HARD/PENDs continuam. CONF-011/RISK-ARCH-001 OPEN, SEC-WO-001 release blocker, SEC-IDENT-001 conforme canônico, PEND-SEC-001 financeiro. Gaps de outbox/inbox/Catalog/cleanup preservados. RELEASE NOT READY; Phase 18 não executada.

## Git / Graphify / GitHub

Persistência focada após validação; revisão final e números do Graphify/Project constam na Phase 17. Graphify atualizado após código/documentação; migrations lidas/testadas diretamente devido a TD-003/parser SQL. Issue #139 somente Done/Closed após critérios, Sprint 8; #140 Ready sem Sprint até a próxima Phase 15. Worktree isolado preserva mudanças alheias da pasta principal.
