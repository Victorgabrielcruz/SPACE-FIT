# TASK-RETURN-001 — Resolver contrato de estados, atores e inspeção de Return

## Status

DONE

## Priority

CRITICAL

## Parent Epic

EPIC-RETURN

## Objective

Obter e registrar a decisão que falta para estados, atores, motivos, inspeção e resolução de Return.

## Why

PEND-TECH-007 bloqueia modelagem segura; inferir enumerações criaria regra de negócio.

## Current State

DONE no recorte documental do MVP. A matriz consolida as decisões do owner sobre guardas, autoridades, transições e efeitos por linha. A revisão independente de 2026-11-09 concluiu PEND-TECH-007 para esse recorte.

## Target State

Decisão canônica registrada, documentos e rastreabilidade alinhados, sem automatizar logística reversa.

## Matriz de transições de Return

As linhas usam os nomes já referenciados pelas decisões da Phase 6. A máquina de Return é compartilhada entre categorias. Os efeitos físicos, financeiros e de elegibilidade são determinados pelos fatos de cada linha. As descrições de desistência, revisão e chegada excepcional indicam comportamentos, com a representação técnica a definir na implementação.

| Passagem | Comportamento aprovado | Fonte |
| --- | --- | --- |
| Pedido entregue → solicitação | O cliente autenticado proprietário do pedido solicita a Return. O backend verifica propriedade, pertencimento dos itens, quantidades elegíveis e processos conflitantes. O autoatendimento para direito de arrependimento usa sete dias corridos desde um `deliveredAt` confiável. Evidência de entrega incerta segue para análise operacional. Fora do prazo normal, apresentar o contato da loja. O owner pode registrar a exceção administrativa auditável já prevista. | [FR-004](../../../../../02-requirements/functional-requirements.md#fr-004--solicitação-e-acompanhamento-de-return) · [UC-004](../../../../../02-requirements/use-cases.md#uc-004--solicitar-e-acompanhar-uma-return) |
| Solicitação e análise antes do recebimento | Solicitação e revisão antes da autorização não comprometem quantidades. Para uma Return já aberta antes do primeiro recebimento, a loja registra o motivo auditável e mantém a análise, sem recusa definitiva. Se já houver compromisso válido, a análise o preserva até retirada ou recebimento aplicável. A triagem objetiva ocorre na abertura. | [Phase 6 §3 e decisão de análise](../../../../decisions/phase-6-decision-register.md#análise-pela-loja-antes-do-recebimento-de-return-2026-11-08) · [BR-014/015](../../../../../02-requirements/business-rules.md) |
| Autorização → aguardando devolução | O dono da loja ou operador com permissão específica autoriza uma devolução elegível. Revalidar e recalcular a elegibilidade sob lock antes de comprometer as quantidades em `AWAITING_RETURN`, com registro do responsável e trilha auditável. Recebimento, inspeção e autorização de troca são ações distintas, sujeitas às próprias autoridades. | [Decisão sobre a autoridade](../../../../decisions/phase-6-decision-register.md#autoridade-para-autorizar-return-2026-11-09) · [Phase 6, PEND-003.3](../../../../decisions/phase-6-decision-register.md#3-return) |
| Desistência integral ou retirada de linha | O cliente proprietário autenticado pode desistir de toda a Return antes de qualquer recebimento, ou retirar todas as unidades de uma linha ainda não recebida. O operador autorizado pode registrar o pedido expresso e rastreável desse cliente. A retirada de linha vale mesmo se outra já foi recebida. Preservar histórico e demais linhas. Liberar só as quantidades aplicáveis que estavam comprometidas, atomicamente e com auditoria. | [Decisões de desistência e retirada](../../../../decisions/phase-6-decision-register.md#desistência-integral-de-return-antes-do-recebimento-2026-11-08) · [BR-015](../../../../../02-requirements/business-rules.md) |
| Última linha retirada antes de qualquer recebimento | Encerrar por desistência com histórico, sem `ReturnCompletion`. Quando houve recebimento, os itens recebidos seguem o processamento normal e suas obrigações aplicáveis. | [Decisão de encerramento](../../../../decisions/phase-6-decision-register.md#encerramento-por-desistência-antes-do-recebimento-2026-11-08) |
| Chegada fora do fluxo → exceção operacional | Antes da autorização, após retirada ou desistência, ou sem linha correspondente, registrar exceção auditável e visível para análise por pessoa autorizada. Separar de `RECEIVED`. O registro sozinho não reabre nem transita a Return, altera quantidades, gera estoque ou cria Refund. Tratamento posterior válido exige revalidação no fluxo aplicável. | [Decisão de chegada excepcional](../../../../decisions/phase-6-decision-register.md#chegada-fora-do-fluxo-de-return-2026-11-09) |
| Linha autorizada e ativa → recebimento formal | Dono da loja ou operador autorizado a receber registra `RECEIVED` após verificar o recebimento físico da linha correspondente. A linha é tratada inteira. O recebimento consome definitivamente sua quantidade para elegibilidade e conserva as obrigações da linha. | [UC-005](../../../../../02-requirements/use-cases.md#uc-005--receber-inspecionar-e-resolver-uma-return) · [BR-014](../../../../../02-requirements/business-rules.md) |
| Linha recebida → inspeção e resolução | Dono da loja ou operador autorizado à ação registra inspeção e resolução como fatos distintos por linha, com resultado físico e resolução estruturados. Refund exige recebimento e a validação física aplicável. Mercadoria inspecionada como vendável segue o movimento causal `RETURN`; item não vendável fica sem reintegração. O aceite de troca equivalente exige owner autorizado e variante confirmada. | [FR-005/006](../../../../../02-requirements/functional-requirements.md#fr-005--recebimento-físico-inspeção-e-resolução) · [UC-005/006](../../../../../02-requirements/use-cases.md#uc-005--receber-inspecionar-e-resolver-uma-return) · [ADR-003](../../../../../03-architecture/adr/ADR-003-return-exchange-and-stock-semantics.md) |
| Item inspecionado sem resolução aprovada | Manter em `HOLD_FOR_EVALUATION`, com motivo auditável e pendência visível. No MVP, esse caso segue sem `NO_REFUND` autônomo, negação automática ou selo. Refund devido e troca equivalente autorizada seguem suas regras próprias. Catálogo futuro exige aprovação do owner, observado o requisito de fundamento estruturado de BR-018. | [Avaliação após inspeção no MVP](../../../../decisions/phase-6-decision-register.md#avaliação-de-item-sem-resolução-aprovada-no-mvp-2026-11-09) |
| Resoluções e efeitos aplicáveis → Completion | Para itens recebidos, exigir resoluções estáveis e os efeitos aplicáveis de Refund, estoque, Exchange e notificações. Casos em avaliação impedem a conclusão. Persistir `COMPLETED` junto com o selo único quando os predicados estiverem satisfeitos. | [Checklist de ReturnCompletion](../../../../../03-architecture/completion-checklists.md#returncompletion) |

### Projeção mista, locks e invariantes

- Derivar o progresso e a elegibilidade dos fatos por linha. Em uma Return com A recebida, B aguardando devolução e C retirada, A conserva recebimento, quantidade consumida e obrigações. B conserva o compromisso até recebimento ou retirada válida. C preserva o histórico e libera apenas o compromisso aplicável. O primeiro recebimento não torna as outras linhas recebidas. Uma linha ativa aguardando devolução impede `ReturnCompletion`. A conclusão aguarda a resolução das linhas e seus efeitos aplicáveis. [Phase 6 §3](../../../../decisions/phase-6-decision-register.md#3-return) · [BR-014/015](../../../../../02-requirements/business-rules.md).
- Em operação concorrente que altera o compromisso ou o recebimento, usar o lock do Order como raiz de coordenação e o de Return quando necessário, na ordem aprovada. Sob lock, reler os fatos atuais e revalidar autoridade, guardas e quantidades. Gravar a mudança e os efeitos locais de forma atômica, com trilha auditável. A ordem global, as transações locais curtas e as chamadas externas após o commit seguem PEND-TECH-009. [Coordenação por locks](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md#pend-tech-009--coordenação-multiagregado).
- Autorização válida compromete uma vez. Retirada libera só o compromisso vigente da linha e registra seu histórico. Recebimento válido consome uma vez e torna incompatível a retirada da mesma linha. Retries preservam esses efeitos. A guarda de desistência exige verificar a ausência de recebimento físico. Uma chegada excepcional identificada com a linha comprova sua chegada física e, portanto, a guarda de ausência física não é satisfeita. O registro excepcional continua separado de `RECEIVED` e sem efeitos automáticos. A ausência de `RECEIVED`, por si só, é insuficiente para provar ausência física. Vínculo incerto segue em análise até haver evidência, sem inferência sobre a linha ou liberação de compromisso. [BR-013–015](../../../../../02-requirements/business-rules.md) · [Decisão de chegada excepcional](../../../../decisions/phase-6-decision-register.md#chegada-fora-do-fluxo-de-return-2026-11-09).

**Contrato documental aceito.** A guarda factual de desistência e os demais critérios foram verificados na revisão abaixo. A representação técnica deve mapear os significados aprovados. Destinação física, procedimento de regularização, delegações específicas e eventual catálogo de `NO_REFUND` exigem seus escopos próprios. [PEND-TECH-007](../../../../pending-decisions.md).

## Scope

Preparar opções/evidência, decisão do owner, atualização de PEND/BR/UC/ADR/docs afetados.

## Out of Scope

Implementação, migrations, API, logística reversa ou decisão jurídica.

## Traceability

FR-004/005/008/010/013; BR-013-019/023/026/027; UC-004/005/008/010; ADR-003; PEND-TECH-007; PEND-LEGAL-001/002; CONF-007; RISK-LEGAL-001.

## Likely Affected Components

Documentos canônicos de Return, decisões, API/data model planejados.

## Dependencies

DECISION: owner e validação legal externa para release; ORDER-ALIGNMENT informa `DELIVERED`/`deliveredAt`.

## Blocking Conditions

Dependência documental satisfeita no recorte do MVP. A avaliação de entrada das Tasks de implementação verifica separadamente os HARDs e os critérios próprios.

## Implementation Notes

Separar request, physical receipt, inspection, financial resolution, Refund, stock e Exchange.

## Security Considerations

Definir atores/autoridades; não aceitar mass assignment de resultado.

## Concurrency / Idempotency Considerations

O contrato deve tratar a disputa de recebimento com a desistência integral e com a retirada de linha. A primeira exige ausência de recebimento em toda a Return. A segunda exige ausência de recebimento na linha selecionada e libera só a quantidade comprometida por ela. A definição da implementação fica para as tarefas que aplicam o contrato.

## Data / Migration Impact

NONE nesta Task.

## API Impact

NONE nesta Task.

## Observability Impact

Definir eventos auditáveis esperados, sem thresholds.

## Testing Expectations

Review de consistência e traceability.

- Antes da autorização, a retirada é registrada no histórico e a quantidade disponível permanece igual. Uma autorização concorrente deve reler as linhas elegíveis.
- Após a autorização, retirar uma linha libera apenas sua quantidade comprometida. Repetir a retirada não gera nova liberação.
- Quando retirada e recebimento concorrem pela mesma linha, a primeira operação efetivada torna a outra incompatível após a releitura. Os demais itens mantêm seus recebimentos, quantidades e obrigações.
- Retirar a última linha antes de qualquer recebimento encerra por desistência e preserva o histórico sem criar selo. Recebimentos já registrados seguem o processamento normal e conservam suas obrigações.
- As três situações de chegada fora do fluxo geram registro excepcional auditável, visível para análise autorizada, separado de `RECEIVED` e sem efeitos automáticos. A projeção mista preserva fatos, compromissos e obrigações por linha.
- Análise após a autorização preserva o compromisso vigente. Chegada excepcional vinculada à linha impede que se comprove a guarda de ausência física para desistência, mesmo sem `RECEIVED`. Vínculo incerto aguarda evidência em análise. Uma linha ativa aguardando devolução impede o selo.

## Acceptance Criteria

- [x] PEND-TECH-007 possui decisão autorizada ou permanece explicitamente aberto.
- [x] Estados/atores/transições e inspeção são não ambíguos.
- [x] Logística reversa automática continua fora do MVP.
- [x] Docs canônicos não conflitam.

## Definition of Done

- [x] Escopo aprovado implementado sem ampliar decisões pendentes.
- [x] Critérios de aceite e testes aplicáveis aprovados.
- [x] Migrations, contratos e segurança validados quando aplicável.
- [x] Documentação/rastreabilidade atualizadas e Graphify atualizado após código.
- [x] Evidência preservada e nenhum blocker oculto.

## Evidence Required

Registro de decisão aprovado e diff documental rastreável.

## Handoff Notes

Comece pelo Epic pai e pelas fontes em Traceability; confirme o estado atual diretamente no repositório e não resolva PENDs por suposição.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.

## Revisão documental independente — 2026-11-09

AGENT-17 verificou os quatro critérios de aceite no recorte do MVP. As decisões autorizadas da Phase 6 e de 2026-11-08/09 sustentam a matriz. FR-004/005/008/010/013, BR-013–019/023/026/027, UC-004/005/008/010, ADR-003 e o checklist de Completion preservam a mesma separação entre solicitação, autorização, recebimento, inspeção, resolução e efeitos.

A análise preserva compromissos válidos. A chegada excepcional vinculada comprova chegada física sem produzir `RECEIVED`. Vínculo incerto segue em análise até haver evidência. Linha ativa aguardando recebimento impede Completion. As autoridades de autorizar, receber, inspecionar, resolver e aceitar troca seguem as guardas próprias, com revalidação sob lock quando aplicável.

O modelo de Return002 deve ligar cada representação técnica ao significado aprovado. A grafia dos enums fica no desenho técnico. A logística reversa automatizada continua fora do MVP. O aceite e a evidência são documentais, com implementação nas Tasks seguintes. GitHub PENDING / NOT VERIFIED. [Decisões do owner](../../../../decisions/phase-6-decision-register.md#chegada-fora-do-fluxo-de-return-2026-11-09) · [Checklist](../../../../../03-architecture/completion-checklists.md#returncompletion).
