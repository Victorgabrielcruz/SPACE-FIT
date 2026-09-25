# TASK-PASSWORD-RECOVERY-007 — Definir e aplicar fronteira segura de suporte/admin no recovery

## Status / Priority / Severity

`BLOCKED` — `CRITICAL` / `SEC-IDENT-001` release gate do password recovery. Sem Sprint atribuída.

## Epic / Source

`EPIC-PASSWORD-RECOVERY`. Lacuna `IDENT-A12` na [matriz](../../../../../06-quality/security-evidence-matrix.md), `ID-THR-18` no [threat model](../../../../../05-security/identity-public-endpoint-threat-model.md), `SEC-IDENT-001` e [Phase 18](../../../../release-readiness.md).

## Objective

Estabelecer e aplicar o procedimento ou fluxo autorizado de suporte/admin para recuperação de acesso, com privilégio mínimo, sem leitura/reuso de segredo de recovery e com auditoria verificável.

## Scope

Inventariar ações e acessos de suporte existentes, apresentar ao owner a fronteira necessária para `PEND-SEC-002`, documentar o procedimento decidido e implementar apenas os controles técnicos correspondentes quando a decisão existir; fornecer casos verificáveis de autorização e auditoria para `SECURITY-VALIDATION-003/007`.

## Out of scope

Inventar bypass administrativo, revelar código, redefinir senha sem o usuário, escolher provedor de e-mail, fechar `SEC-IDENT-001` ou substituir as Tasks públicas de recovery `001–006`.

## Dependencies / blockers / PENDs

- **DECISION/HARD:** `PEND-SEC-002` — owner deve decidir se suporte/admin só orienta o usuário no fluxo comum ou possui alguma ação administrativa restrita; nenhum privilégio novo pode ser implementado antes da decisão.
- **INPUT:** `PASSWORD-RECOVERY-001` e threat model existente; implementação/teste final acompanham o fluxo efetivo de `PASSWORD-RECOVERY-002–006` conforme a decisão.
- **VALIDATION:** `SECURITY-VALIDATION-003/007` recebem a evidência, sem se tornarem predecessores circulares.
- **PENDs relacionados:** `PEND-TECH-001/002/003` continuam limitando o recovery público; não são resolvidos por esta Task.
- **Blocker atual:** modelo de atuação de suporte/admin não decidido e fluxo público ainda não implementado.

## Affected components

Identity recovery futuro, autorização/admin existente, auditoria, runbook de suporte e testes adversariais. Nenhum endpoint novo é pressuposto.

## Security / data / API

Least privilege, segregação de funções, nenhum acesso a código/senha/token, trilha auditável sanitizada e negação de atuação não autorizada. Eventual API requer autorização por caso de uso, contrato explícito e testes de IDOR/elevação. Sem migration presumida.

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
