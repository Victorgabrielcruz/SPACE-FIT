# Owner decision — Suporte apenas orienta no password recovery

## Estado e fonte

**DECIDED pelo owner em 2026-11-06.** Na entrevista de `PEND-SEC-002`, o owner respondeu explicitamente **“Suporte apenas orienta (recomendado)”**. Este registro resolve a fronteira de atuação, sem criar implementação, canal de atendimento ou privilégio administrativo.

## Política aprovada

O próprio usuário executa o fluxo comum de recuperação por código enviado ao e-mail cadastrado. O suporte apenas o orienta nesse fluxo; não executa recovery em seu nome.

O suporte não pede, lê ou reutiliza código/senha; não inicia recovery pelo usuário; não troca senha ou e-mail para recuperar acesso; não contorna limites nem revoga sessões por simples pedido. **Não há alternativa administrativa aprovada para perda de acesso ao e-mail neste MVP.**

Desativação e redução de roles administrativas já existentes continuam regidas pelas respectivas autoridades. Não constituem atalhos de recovery e não são ampliadas por esta decisão.

A proibição de agir em nome do usuário é uma regra operacional; a fronteira técnica é não conceder privilégio, UI, API ou bypass administrativo de recovery. Não se afirma que uma futura rota pública consiga identificar e impedir toda pessoa do suporte que a utilize anonimamente. Essa capacidade não foi decidida ou demonstrada; a validação futura deve distinguir procedimento de ausência de privilégio especial.

## Impacto e limites

`PEND-SEC-002` passa a **DECIDED — procedimento/validação pendentes**. `TASK-PASSWORD-RECOVERY-007` continua BLOCKED: o fluxo público integrado e os testes/revisão que demonstrem a fronteira efetiva ainda faltam. Decisão documentada não conclui `IDENT-A12`, não satisfaz integralmente `SEC-IDENT-001` nem aceita risco residual por inferência.

O procedimento e a evidência futura devem demonstrar orientação sem acesso ao segredo, ausência de caminho administrativo de recuperação, preservação dos controles do fluxo comum e rastreabilidade sanitizada aplicável. Nenhum endpoint, authority, ação administrativa ou canal real é criado por este registro.

Permanecem as [políticas aprovadas do código/lifecycle](owner-recovery-code-policy-2026-11-06.md), inclusive o recorte isolado de Recovery002, e a [revogação após reset bem-sucedido](owner-recovery-session-policy-2026-11-05.md). A proibição de revogação por simples solicitação não altera essa política pós-reset. Demais PENDs e release gates permanecem nos próprios escopos. **RELEASE NOT READY.**

## Relações

[PENDs](../pending-decisions.md), [Recovery007](../implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-007-secure-support-admin-boundary.md), FR-011, NFR-012/013, BR-029–031, ADR-006, `ID-THR-18`, `IDENT-A12` e `SEC-IDENT-001`.
