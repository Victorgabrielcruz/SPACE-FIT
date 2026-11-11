# TASK-PASSWORD-RECOVERY-002 — Persistir lifecycle seguro de password recovery

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-PASSWORD-RECOVERY

## Objective

Criar processo persistente de curta duração com segredo protegido, expiração, tentativas e single-use.

## Why

Nenhum modelo/tabela existe; SEC-IDENT-001 exige estado server-side seguro.

## Current State

DONE técnico local, review AGENT-17 de 2026-11-06: domínio/persistência/constraints e quota isolados, sem exposição/integração pública.

## Target State

Recovery possui identidade, principal elegível, representação não plaintext, status/expiração/tentativas e constraints aprovados.

## Scope

Somente domínio, persistence/repository, migration aditiva e testes locais do lifecycle isolado, conforme recorte aprovado pelo owner. Preservar dados necessários; não escolher retenção ou limpeza destrutiva por omissão.

## Out of Scope

Endpoints, envio de e-mail, reset, exposição produtiva ou parâmetros não aprovados. Provider, edge/IP e gates dos fluxos públicos/produção não são dispensados.

## Traceability

FR-011; NFR-001/002/004/008/012/013; BR-029/030; UC-009; ADR-006; SEC-IDENT-001; PEND-TECH-001; CONF-008/010; RISK-SEC-001; TD-003.

[Ajuste de dependência aprovado pelo owner em 2026-11-06](../../../../decisions/owner-recovery-code-policy-2026-11-06.md): lifecycle isolado, sem exigir conclusão integral de PASSWORD-RECOVERY-001/PEND-TECH-001.

## Likely Affected Components

Novo modelo com.spacefit.identity; persistence/migrations Identity; UserRepository/NormalizedEmail.

## Dependencies

DECISION SATISFIED: políticas aplicáveis ao lifecycle isolado, aprovadas no [registro canônico](../../../../decisions/owner-recovery-code-policy-2026-11-06.md). O owner substituiu o vínculo integral com conclusão de PASSWORD-RECOVERY-001/fechamento de PEND-TECH-001 por essa aprovação focal. Ambos continuam abertos para edge/IP nos seus próprios escopos; não são predecessores integrais deste recorte isolado.

## Blocking Conditions

AGENT-15 verificou em 2026-11-06 decisão focal, escopo e políticas do lifecycle: entrada satisfeita, BLOCKED→READY para Sprint15. IP/provider e demais gates continuam exigidos para seus fluxos próprios e exposição produtiva; não bloqueiam o recorte aprovado de domínio/persistência/migration/testes locais. Essa readiness era entrada, não aceite; execução e review posteriores comprovaram os quatro AC/cinco DoD locais, sem fechar os gates públicos.

## Implementation Notes

Migration nova; nunca editar aplicada; confirmar SQL por TD-003. Seguir os parâmetros aprovados no [registro parcial de PEND-TECH-001](../../../../decisions/owner-recovery-code-policy-2026-11-06.md), sem ampliar a política aprovada de substituição após expiração/esgotamento nem renovar orçamento/prazo por reenvio. Processo ativo único por identidade, inclusive sob emissão/reenvio concorrentes, e ausência de reativação de consumido/esgotado são invariantes aprovados que exigem testes. Provar quota móvel compartilhada, identidade durável da intenção para retries e ausência de emissão/substituição com controle indisponível.

## Security Considerations

Representação segura, comparação adequada, minimização e retention.

## Concurrency / Idempotency Considerations

Unique/locking/counters e single-use sob concorrência.

## Data / Migration Impact

REQUIRED: tabelas/constraints/índices e rollback avaliados.

## API Impact

Somente porta interna PasswordRecoveryRepository; nenhum endpoint/contrato HTTP ou reset público.

## Observability Impact

Audit/security events sem código/e-mail bruto.

## Testing Expectations

Domain, persistence, migration, concurrency, expiry/single-use.

## Acceptance Criteria

- [x] Código não persiste em texto puro quando evitável
- [x] Constraints impedem estado inválido
- [x] Concorrência respeita policy
- [x] Migration aplica em PostgreSQL.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Migration/persistence/concurrency tests e schema doc.

## Handoff Notes

Ler migrations Identity reais; ausência no grafo não prova ausência.

## Ajuste focal — 2026-11-06

Owner aprovou “Liberar somente lifecycle isolado (recomendado)”. AGENT-15 deve verificar entradas e readiness usando a dependência atualizada acima. Não incluir endpoints, envio de e-mail, reset ou exposição produtiva no commitment. Demais Tasks, decisões de segurança e gates conservam seus próprios requisitos; a Task continua NOT IMPLEMENTED até execução e validação.

## Phase15 — entrada verificada e Sprint15, 2026-11-06

Decisão owner e consolidação07 verificadas; políticas de código/processo/rotação/quota por identidade/falha segura suficientes para o lifecycle isolado; nenhum predecessor HARD adicional nesse recorte. [Plano e evidência de entrada](../../../../sprints/sprint-15.md). READY sem implementação, testes ou promoção de001/fechamento dePEND001. Metadata de intenção prova quota/idempotência local, não entrega completa deNotification. Estado remoto não verificado/alterado.



## Phase16 — Sprint15, 2026-11-06

Quatro AC e cinco itens técnicos de DoD comprovados na [evidência](../../../../../../support/evidence/testing/sprint-15-recovery-lifecycle.md).22focais/4suítes e regressão681/169 PASS,zero failures/errors/skips,exit0; comando integral usa Hikari1000ms efêmero,BUG-TEST-001 continua aberto. Nove hashes15 preservam19anteriores. Graphify exit0 e limitaçõesSQL/semântica explícitas. [Contrato](../../../../../03-architecture/password-recovery-lifecycle.md).

Porta interna sem endpoint,email,reset,sessões ou payload de entrega; metadata da intenção não é Notification completa e retry não recupera plaintext do hash. OPEN não comprova validade; tempo do banco e rechecagem após BCrypt decidem. Status REVIEW aguarda AGENT-17, sem GitHub alterado ou gate fechado. IP/provider/suporte permanecem nos próprios escopos.

## Phase17 — aceite técnico local, 2026-11-06

DONE após review separada: quatro AC/cinco DoD atendidos. [Review](../../../../../../support/evidence/testing/phase-17-sprint-15-2026-11-06.md) conferiu nove hashes15/dezenove anteriores, SQL/fonte e XMLs681/169 sem failures/errors/skips. Exit0 do comando Hikari1000ms efêmero não representa vanilla verde; BUG-TEST-001 OPEN. Snapshot.OPEN não é grant, metadata de intenção não é entrega e proteção BCrypt não elimina baixa entropia offline. Sem endpoint/email/reset/sessões/IP ou liberação de SEC-IDENT-001. GitHub PENDING/NOT VERIFIED.
