# TASK-PASSWORD-RECOVERY-007 — Definir e aplicar fronteira segura de suporte/admin no recovery

## Status / Priority / Severity

`BLOCKED` — `CRITICAL` / `SEC-IDENT-001` release gate do password recovery. Sem Sprint atribuída.

## Epic / Source

`EPIC-PASSWORD-RECOVERY`. Lacuna `IDENT-A12` na [matriz](../../../../../06-quality/security-evidence-matrix.md), `ID-THR-18` no [threat model](../../../../../05-security/identity-public-endpoint-threat-model.md), `SEC-IDENT-001` e [Phase 18](../../../../release-readiness.md).

## Objective

Documentar e demonstrar a fronteira aprovada de suporte somente orientativo, sem fluxo administrativo de recovery, sem acesso/reuso do segredo e com evidência sanitizada aplicável.

## Scope

Inventariar ações/acessos existentes, documentar o procedimento coerente com a [decisão PEND-SEC-002 de 2026-11-06](../../../../decisions/owner-recovery-support-policy-2026-11-06.md) e demonstrar orientação sem atuação administrativa de recovery. Fornecer revisão/testes verificáveis de ausência de bypass e proteção do segredo para `SECURITY-VALIDATION-003/007`, acompanhando o fluxo público efetivo.

## Out of scope

Criar canal real, endpoint, authority ou ação administrativa de recovery, inventar alternativa para perda do e-mail, escolher provider, fechar `SEC-IDENT-001` ou substituir as Tasks públicas `001–006`. Proibições operacionais completas estão no registro canônico; não alterar operações administrativas existentes de desativação/redução de roles.

## Dependencies / blockers / PENDs

- **DECISION SATISFIED:** `PEND-SEC-002` — owner decidiu suporte apenas orientativo em 2026-11-06. Não há privilégio ou alternativa administrativa de recovery aprovada.
- **INPUT:** `PASSWORD-RECOVERY-001` e threat model existente; implementação/teste final acompanham o fluxo efetivo de `PASSWORD-RECOVERY-002–006` conforme a decisão.
- **VALIDATION:** `SECURITY-VALIDATION-003/007` recebem a evidência, sem se tornarem predecessores circulares.
- **PENDs relacionados:** `PEND-TECH-001` permanece parcialmente aberto para edge/IP; `PEND-TECH-003` mantém provider/entrega. Políticas anteriores de aplicação/sessões e lifecycle002 preservadas; esta Task não resolve esses fluxos.
- **Blocker atual:** decisão resolvida, mas fluxo público integrado, procedimento efetivo e testes/revisão da fronteira ainda ausentes. Lifecycle002 isolado não comprova esses controles. Manter BLOCKED, sem promoção ou DONE automático.

## Affected components

Identity recovery futuro, autorização/admin existente, auditoria, runbook de suporte e testes adversariais. Nenhum endpoint novo é pressuposto.

## Security / data / API

Least privilege, nenhum acesso a código/senha/token, trilha sanitizada aplicável e negação de bypass. A decisão não autoriza privilégio/UI/API administrativa de recuperação; confirmar que permissões administrativas existentes não são atalhos para o fluxo comum. Distinguir proibição operacional de agir pelo usuário de controles técnicos de privilégio, sem alegar identificação universal de suporte em rota pública anônima. Sem migration presumida.

## Risks

`RISK-SEC-001` continua aberto. Um bypass de suporte/admin ou leitura do segredo pode contornar entropia, uso único, limiter e auditoria do recovery; criar endpoint por inferência agravaria o risco. `RISK-SEC-007/008` são interfaces de autorização e redaction a validar quando aplicáveis.

## Acceptance criteria

- [ ] Decisão `PEND-SEC-002` registrada pelo owner com limites de atuação e procedimento aprovado; nenhum bypass inferido.
- [ ] Permissões e procedimentos efetivos impedem exposição/reuso do segredo e ações não autorizadas, com auditoria sanitizada.
- [ ] Testes e revisão demonstram negação para ator não autorizado e rastreabilidade de ação permitida sem revelar dado sensível.
- [ ] `IDENT-A12` liga controle, Task, teste, resultado e risco residual; `SEC-IDENT-001` só é reavaliado com evidência integral.

## Definition of Done

Decisão autorizada, implementação/procedimento correspondente, testes adversariais aplicáveis, documentação e evidência revisadas, Graphify atualizado após código. Sem encerrar `SEC-IDENT-001` ou `RISK-SEC-001` automaticamente.

## Traceability / expected evidence

FR-011; BR-029–031; UC-009; NFR-005/012/013; ADR-006; `SEC-IDENT-001`; `IDENT-A12`; `ID-THR-18`; `PEND-SEC-002`; `RISK-SEC-001`. Evidência esperada: decisão/procedimento aprovado, matriz de permissões, testes de privilégio/auditoria, resultado com SHA/ambiente e risco residual. Nenhuma execução ocorreu nesta reentrada.

## Decisão recebida — 2026-11-06

PEND-SEC-002 DECIDED: [suporte apenas orienta](../../../../decisions/owner-recovery-support-policy-2026-11-06.md). O componente decisório do primeiro AC foi atendido; o procedimento efetivo, controles e testes integrados ainda não. Checkboxes/DoD permanecem abertos, sem Sprint atribuída ou promoção de status. O lifecycle isolado002 e as demais políticas aprovadas não são reabertos. Nenhuma execução de teste ocorreu nesta consolidação documental.
