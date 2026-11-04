# Sprint 12 — Fundações de Cancellation e estoque causal

## Status

COMPLETED — PHASE 17 RECONCILED. Phases 15→16→17 concluídas em 2026-11-04; execução encerrada após Phase 17. RELEASE NOT READY; Phase 18 fora do escopo.

## Baseline / Goal / Commitment

Base confirmada por fetch/ls-remote: Sprint 11 COMPLETED / PHASE 17 RECONCILED, `0ada0fe96e27814f1ac379cfacb38a724aee6187`, branch `feat/sprint-11`. Checkout principal `feat/sprint-04` dirty preservado. Worktree isolado `.worktrees/sprint-12`, branch `feat/sprint-12`. 79 Tasks: 18 Done / 2 Ready / 9 com dependências abertas / 50 Blocked. [Readback remoto](../../../support/evidence/management/sprint-12-remote-inspect.json): 79 Issues e 140 HARDs. As duas Ready continuam open e sem predecessor HARD aberto; Order Alignment 5/5 Done e 008/009/010 DECIDED.

Goal: persistir intenção de Cancellation autenticada e canônica por Order e estabelecer movimentos causais de estoque com compatibilidade histórica e proteção contra criação genérica, preparando as integrações posteriores sem antecipá-las.

| Task committed | Issue | Entrega / limite |
| --- | --- | --- |
| [CANCELLATION-001](../implementation/epics/EPIC-CANCELLATION/tasks/TASK-CANCELLATION-001-persist-cancellation-process.md) | [#100](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/100) | Intenção durável, identidade única por Order, comando/consulta próprios, ownership, erro, audit e migration. Sem decisão cancel×ship ou efeitos |
| [STOCK-COMPENSATION-001](../implementation/epics/EPIC-STOCK-COMPENSATION/tasks/TASK-STOCK-COMPENSATION-001-introduce-causal-stock-movements.md) | [#170](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/170) | Tipos/referências causais, mapping, constraints/índices aditivos, compatibilidade do ledger e negação da API genérica. Sem consumidores |

## Dependências / decisões / segurança

Fontes: contrato técnico de Cancellation, Phase 6 §1/3/4, FR-002/005/006/013, BR-002–007/017/020–022/027, NFR-001–007/013, ADR-001/003/004/007, owner008/009 e matriz010. PEND-TECH-007 pertence aos consumidores Return, sem exigir nova resolução nesta fundação. Nenhuma política de Refund/provider/retention/cleanup é decidida.

Order mantém autoridade; registrar intenção não modifica status nem confirma elegibilidade de cancelamento de negócio. POST/GET próprios, sessão/CSRF/authorities existentes ORDER_CANCEL_OWN/ORDER_READ_OWN, owner derivado do contexto e 404 uniforme para recurso alheio. Payload não concede actor, customer, valor, estado ou efeito. Transação curta: Order lock → releitura/ownership → identidade canônica/audit → commit. Duplicata recupera identidade sem efeito novo. Consumidores/decisão atômica continuam nas Tasks próprias.

Stock mantém authority no Catalog. RETURN novo exige referência a item físico autorizado; reversal distingue Cancellation e venda original; Exchange distingue saída reservada. Nenhuma API administrativa genérica pode fabricar RETURN/reversal/fulfillment, inclusive replay com ID existente. Histórico anterior permanece legível e imutável; não editar migrations aplicadas. Unique constraints protegem causalidade; autorização da causa concreta será validada pelos consumidores posteriores.

008/009/010 preservados: locks Order → Return → Payment → Refund → RefundAttempt → Stock somente necessários, IDs ordenados, revalidação e nenhuma chamada externa sob lock; Registry interno/outbox externo; Completion exige efeitos e intenção de notificação durável/recuperável sem entrega externa. CONF-011/RISK-ARCH-001 e SEC-WO-001/SEC-IDENT-001/PEND-SEC-001 não serão fechados. Jurídico é release gate; cleanup Registry PROPOSED.

## Estratégia de validação / riscos / rollback

Testes focais primeiro: domínio/mapping, migration/upgrade com histórico, API/auth/CSRF/IDOR/payload, duplicata concorrente e rollback com PostgreSQL/Testcontainers. Provar que intenção não altera Order/Payment/estoque/publicações. Regressão backend completa pelo impacto em segurança, migrations e ledger. Inspeção SQL direta porque Graphify não tem tree_sitter_sql. Registrar números exatos e skips; Docker deve estar disponível, não aceitar integração silenciosamente skipped como validação. Sem provider externo, staging/deploy ou produção.

Riscos: intenção apresentada como cancelamento concluído, replay genérico expondo efeitos protegidos, reinterpretação de RETURN histórico, duplicidade causal e upgrade de constraints. Mitigações explícitas nos testes e contrato HTTP. Não criar novas Tasks/requisitos/ADRs Accepted. Se houver decisão material/AC impossível, registrar e parar sem falsa conclusão.

Rollback: reverter aplicação/config e impedir novos comandos; preservar dados/intenção/ledger. Migration aditiva não deve ser removida com dados existentes. Binário antigo não entende os novos enums: retorno após novos movimentos exige versão compatível ou pausa/reconciliação; não apagar histórico para fazer downgrade. Nenhum force push/reset/merge main.

## Execução e review

Duas Tasks committed e implementadas, sem estimativa de capacidade inventada. Planning publicado em `22e530bacb3d613223880a4db693f04faec108fb`; o primeiro draft local de Cancellation foi iniciado durante a verificação de contexto, ainda sem validação/publicação, sem alteração do commitment. Phase 17 compara plano, AC/DoD, fonte/migration, testes, docs, Issues/Project e Graphify sobre entrega publicada.

| Task | Resultado da execução | AC / DoD |
| --- | --- | --- |
| CANCELLATION-001/#100 | DONE — intenção durável autenticada/canônica e audit; sem decisão ou efeito | 4/4 e 5/5 |
| STOCK-COMPENSATION-001/#170 | DONE — movimentos causais/constraints/mapping/compatibilidade; API genérica protegida | 4/4 e 5/5 |

[Evidência por critério e testes](../../../support/evidence/testing/sprint-12-foundations.md): backend650/166 suítes e frontend75 PASS, sem skips; TypeScript/lint PASS. Primeira regressão teve duas expectativas antigas de contagem de migrations; corrigidas e regressão integral repetida com sucesso. Tentativas frontend indisponíveis e avisos de teardown preservados. Docker Desktop indisponível; PostgreSQL18.6 via Testcontainers/Podman local existente. Sem provider real/produção.

Documentos atualizados: contratos Cancellation/estoque/API/dados, disponibilidade operacional, Tasks/Epics/index/roadmap. Frontend somente compatibilidade de enums/histórico e remoção de RETURN genérico. Nenhum requisito, regra, arquitetura significativa ou ADR Accepted novo. Zero Tasks parciais, bloqueadas ou com validação final falha dentro do commitment. Mismatch MANUAL_EXIT controller/serviço preexistente registrado fora do escopo; nenhum novo trabalho/Task criado. Causa concreta dos efeitos segue validada pelos consumidores futuros.

Graphify update exit0: 13.646 nós/36.980 arestas/535 comunidades. Sem refresh semântico dos documentos; 49 SQL sem parser, com revisão SQL direta/testes reais nesta entrega. 45 self-loops preexistentes e zero endpoints inválidos; não afirmar integridade semântica completa. [Checks de rastreabilidade](../../../support/evidence/testing/sprint-12-traceability-checks.json): 184 PASS na execução local; validator inicialmente identificou formatos históricos diferentes nas Tasks não alteradas, corrigido para comparar tais fontes byte a byte com baseline, sem reclassificá-las.

Reconciliação local: 79 Tasks, **20 Done / 1 Ready / 9 Ready with open dependencies / 49 Blocked**. CANCELLATION-002/#101 é a única recém-Ready, sem Sprint futura atribuída/execução. #108/#171/#172/#173 mantêm blockers restantes. 140 HARDs preservadas, sem ciclos. [Snapshot individual](../../../support/evidence/management/sprint-12-backlog.json).

Gates/PENDs/riscos permanecem conforme plano; nenhum fechamento de SEC-WO-001/SEC-IDENT-001/PEND-SEC-001, CONF-011 ou RISK-ARCH-001. Sem release/deploy.

## Phase 17 — resultado final

[Review formal](../../../support/evidence/testing/phase-17-sprint-12-2026-11-04.md) em passe separado pelo mesmo agente sobre implementação publicada `51587b7773fb0e47e2c92af480262d1b44941c1d`, sem mudança funcional posterior. **187 checks PASS / 0 FAIL** incluindo readback remoto: 79 Issues e 140 HARDs preservadas/sem ciclos, #100/#170 closed/completed, #101 Ready/open sem Sprint; #108/#171/#172/#173 permanecem Blocked. [Readback](../../../support/evidence/management/sprint-12-remote-done.json). Project atualizado com Done/Sprint12 para as duas entregas, Ready sem Sprint para #101 e README com histórico preservado.

Goal atendido; 2 COMPLETED, 0 partial/blocked/failed validation no commitment. Sem carry-over dessas Tasks. A única próxima Ready permanece sem execução. Parar aqui: nenhuma Sprint 13 ou Phase 18 planejada/executada.
