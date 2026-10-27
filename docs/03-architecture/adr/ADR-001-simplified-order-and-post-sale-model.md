# ADR-001 — Order simplificado e processos pós-venda separados

## Estado

Aceito

## Contexto

A documentação anterior concentrava o fulfillment em ticket/PickupCode e misturava diferentes responsabilidades de pós-venda no estado do Order. A proprietária escolheu um MVP mais simples, voltado à entrega, com fronteiras explícitas entre os processos.

## Alternativas consideradas

- manter o modelo documentado de fulfillment por ticket/código de retirada;
- representar cancelamento, devoluções, trocas e refunds diretamente no estado do Order;
- usar ciclo simples do Order e processos separados.

## Decisão

O Order usa `PAYMENT_APPROVED → IN_PREPARATION → SHIPPED → DELIVERED`, além de `IN_PREPARATION → CANCELLED` para cancelamento integral. Cancelamento e envio são atomicamente exclusivos. Cancellation, Return, Exchange e Refund são conceitos de domínio separados. Ticket/código de retirada está fora do MVP canônico.

O cancelamento confirma estado local e trabalho durável em uma transação curta; os efeitos obrigatórios continuam de maneira durável após o commit. Return trata mercadoria física após o envio e pode ser parcial. Selos de conclusão são registros imutáveis separados quando aprovados.

## Justificativa

O modelo corresponde ao fulfillment operado pela proprietária, mantém estável o histórico do Order, aceita casos pós-venda parciais e evita comprimir estados financeiros e físicos em um único status ambíguo.

## Consequências

- a documentação e a máquina de estados atuais do Order estão em conflito;
- serão necessários novos modelos persistentes de Cancellation e Return;
- o acompanhamento do cliente e do admin deverá compor estados de Order, Return, Refund e Exchange;
- testes de concorrência e idempotência são obrigatórios.

## Relacionamentos

FR-001, FR-002, FR-004, FR-005, FR-013; BR-001–019; famílias PEND-001 e PEND-003.

## Data

2026-09-20

## Responsável pela decisão

Proprietária do projeto

## Complemento do owner — 2026-10-27

[PEND-TECH-008/009 DECIDED](../../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md): Completion exige efeitos obrigatórios e obrigação durável recuperável de notificação, sem aguardar provider; Order primeiro e ordem global canônica para transações multiagregado. Primeiro commit válido vence em cancel×ship. Nenhuma integração externa sob lock. Não altera os estados de Order nem cria enums de Cancellation/Return.
