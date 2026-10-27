# ADR-004 — Fronteiras da entrega durável de eventos

## Estado

Aceito

## Contexto

Cancellation, Refund, estoque e notificações continuam após commits locais curtos. O projeto já possui suporte de publicações do Spring Modulith e uma outbox, o que cria risco de entrega duplicada se ambos forem usados para a mesma publicação.

## Alternativas consideradas

- execução assíncrona somente em memória;
- um único mecanismo aplicado indiscriminadamente a toda interação;
- separação semântica entre entrega interna entre módulos e transporte externo.

## Decisão

O Spring Modulith Event Publication Registry é usado para publicações internas duráveis entre módulos. A outbox existente é usada para transporte externo. Cada publicação deve possuir exatamente um mecanismo de entrega. Consumidores da inbox realizam claim atômico antes do handler; a entrega é tratada como pelo menos uma vez e os efeitos são idempotentes.

## Justificativa

A solução reutiliza infraestrutura existente, sobrevive a restart e evita tanto a perda de trabalho em memória quanto a publicação dupla.

## Consequências

- toda nova publicação exige classificação explícita do mecanismo de entrega;
- inbox, outbox, DLQ e leases exigem monitoramento e procedimentos de recuperação;
- redelivery localiza o trabalho de negócio existente em vez de criar novas obrigações ou Attempts.

## Relacionamentos

NFR-001, NFR-003, NFR-007; PEND-001.4 e decisões de mensageria.

## Data

2026-09-20

## Responsável pela decisão

Proprietária do projeto

## Complemento do owner — 2026-10-27

[PEND-TECH-008/009 DECIDED](../../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md) e [checklist consolidado](../completion-checklists.md): notificação obrigatória satisfeita por intenção durável recuperável, sem aguardar provider. Unidade multiagregado usa Order → Return → Payment → Refund → RefundAttempt → Stock somente quando necessário; reler/revalidar após lock e nunca chamar provider sob lock. Não resolve os demais PENDs de Refund/Return nem comprova runtime.
