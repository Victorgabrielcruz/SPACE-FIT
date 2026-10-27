# ADR-002 — Ledger de obrigações de Refund e execução financeira conservadora

## Estado

Aceito

## Contexto

Um único estado do Payment não consegue representar com segurança múltiplas obrigações parciais, tentativas técnicas, resultados ambíguos do provedor ou condições que exigem ação.

## Alternativas consideradas

- representar o reembolso somente por `PaymentStatus.REFUNDED`;
- criar um novo Refund para cada tentativa no provedor;
- persistir um Refund por intenção de negócio e separar os RefundAttempts.

## Decisão

Payment mantém `Refund[]`; cada Refund mantém `RefundAttempt[]`. Refund representa a obrigação e compromete saldo reembolsável em sua criação. O lock pessimista do Payment serializa criação e liberação formal; o lock do Refund serializa a autorização de Attempts. Os registros do ledger são canônicos e os resumos são derivados.

A identidade do Attempt é persistente e imutável. A transição `QUEUED → EXECUTING` é persistida antes que o provedor possa ser alcançado. Resultados ambíguos exigem reconciliação somente consultiva e bloqueiam novo movimento. Não existe retry financeiro automático no MVP. `FORMALLY_RELEASED` é excepcional, interno e auditado.

## Justificativa

O desenho impede over-refund e movimentos duplicados, preservando a obrigação diante de falhas, retries e restarts.

## Consequências

- haverá mais registros e transições de domínio;
- locks, constraints, reconciliação e auditoria rigorosos são obrigatórios;
- a integração deve usar o contrato exato do produto Mercado Pago realmente utilizado;
- `SEC-WO-001` é release blocker para produção;
- o atual `PaymentStatus.REFUNDED` é legado/reservado, não fonte canônica.

## Relacionamentos

FR-007, FR-008, FR-012; NFR-001–006 e NFR-013; PEND-002 e PEND-005.2; SEC-WO-001.

## Data

2026-09-20

## Responsável pela decisão

Proprietária do projeto

## Complemento do owner — 2026-10-27

[PEND-TECH-008/009 DECIDED](../../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md) e [checklist consolidado](../completion-checklists.md): notificação obrigatória satisfeita por intenção durável recuperável, sem aguardar provider. Unidade multiagregado usa Order → Return → Payment → Refund → RefundAttempt → Stock somente quando necessário; reler/revalidar após lock e nunca chamar provider sob lock. Não resolve os demais PENDs de Refund/Return nem comprova runtime.
