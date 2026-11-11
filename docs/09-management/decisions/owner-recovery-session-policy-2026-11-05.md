# Owner decision — Sessões após recuperação de senha

## Estado e fonte

**DECIDED pelo owner em 2026-11-05.** Na entrevista coordenada AGENT-05 → AGENT-06, o owner respondeu explicitamente **“Encerrar todas automaticamente (recomendado)”** à pergunta de `PEND-TECH-002`. A baseline da consulta foi `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b`, worktree `.worktrees/sprint-12`; a Sprint 13/Cancellation continua independente.

## Decisão

Após uma redefinição de senha por recuperação bem-sucedida, invalidar automaticamente **todas as sessões server-side do usuário, inclusive a atual**, e exigir login normal com a nova senha. Não autenticar automaticamente após o reset.

Troca de senha, consumo do recovery e invalidação das sessões antigas devem produzir um resultado seguro e verificável. Não comunicar sucesso com revogação incompleta ou silenciosamente falha. A implementação deve demonstrar atomicidade/recuperação aplicável, rollback, falha do session store e concorrência entre login e reset, além de consumo único do recovery.

## Alternativas e impactos

Foi escolhida a invalidação automática de todas as sessões, em vez de deixar a revogação à escolha do usuário. A política reduz o risco de uma sessão roubada sobreviver à recuperação; o custo aceito é exigir novo login nos dispositivos. A [orientação OWASP sobre recuperação](https://cheatsheetseries.owasp.org/cheatsheets/Forgot_Password_Cheat_Sheet.html) sustenta login normal após reset e admite revogação automática ou por escolha; a escolha específica acima é do owner.

## Consequências e limites

`PEND-TECH-002` deixa de ser bloqueio decisório. O fluxo de reset e suas garantias continuam **NOT IMPLEMENTED / NOT VALIDATED**: `SessionPort.invalidateAllForPrincipal` e a enumeração/exclusão em `SpringSessionAdapter` não provam atomicidade com troca de senha e consumo do recovery.

`PASSWORD-RECOVERY-001` mantém os parâmetros de `PEND-TECH-001` abertos; `PASSWORD-RECOVERY-005` permanece BLOCKED pelo predecessor HARD `PASSWORD-RECOVERY-004`. Nenhuma Task torna-se DONE ou READY por esta decisão isolada. Não decide `PEND-TECH-001/003`, suporte/admin ou provider, nem encerra `SEC-IDENT-001` ou outros gates. RELEASE NOT READY.

## Relações

[ADR-006](../../03-architecture/adr/ADR-006-password-recovery-by-email-code.md), [PENDs](../pending-decisions.md), FR-011, BR-031, SEC-IDENT-001 e Tasks [PASSWORD-RECOVERY-001](../implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-001-resolve-recovery-security-decisions.md) / [005](../implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-005-reset-password-and-handle-sessions.md).
