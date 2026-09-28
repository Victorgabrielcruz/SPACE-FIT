# TASK-PAYMENT-CHECKOUT-002 — Validar integração Mercado Pago em staging

## Status / Priority / Severity

`BLOCKED` — `CRITICAL` / release blocker do checkout do MVP. Sem Sprint atribuída.

## Epic / Source

`EPIC-PAYMENT-CHECKOUT`. Decisão de checkout real, [Phase 18](../../../../release-readiness.md), [integração](../../../../../07-infrastructure/integrations/mercado-pago-checkout.md) e [runbook](../../../../../08-operations/payment-rollout.md).

## Objective

Demonstrar em staging isolado e sandbox autorizado que a integração da cobrança original funciona com cartão e Pix, worker, webhook, consulta e reconciliação, inclusive falhas relevantes.

## Scope

Execuções controladas com credenciais **de teste** de cartão/Pix; enfileiramento, processamento, DLQ/alerta, webhook assinado, consulta à Orders API, referência/valor/moeda, resultado ambíguo, duplicatas, timeout, Pix pendente/expirado e recusa terminal verdadeira. Registrar falhas como gaps sem improvisar retry.

## Out of scope

Configurar secrets/contas (`INFRASTRUCTURE-READINESS-004`), provar deploy e isolamento geral (`005`), jornada E2E do storefront (`PAYMENT-CHECKOUT-003`), Refund, cobranças reais ou produção.

## Dependencies / blockers / PENDs

- **HARD:** `TASK-PAYMENT-CHECKOUT-001` (DONE e persistida no Git), `TASK-INFRASTRUCTURE-READINESS-004/005` (BLOCKED); ambiente, conta sandbox e webhook de teste autorizados.
- **RELEASE:** sinais/alertas e resposta operacional de `OPERATIONS-READINESS-001/002/005`, security validation aplicável e `QUALITY-GATE-004` permanecem gates, sem formar dependência inversa com staging genérico.
- **PEND:** `PEND-INFRA-001` impede staging até decisão/provisionamento; `PEND-OPS-001` impede declarar monitoramento produtivo. `PEND-TECH-005` continua restrito a Refund.
- **Blocker atual:** a seleção local foi implementada em `001`, mas não há staging isolado nem configuração efetiva comprovada. `INFRASTRUCTURE-READINESS-004/005` e `PEND-INFRA-001` continuam bloqueando esta Task. Não executar contra produção/contas não autorizadas.

## Affected components

Payment worker, PaymentAttempt, clientes Mercado Pago de cartão/Pix/lookup, webhook/inbox, fila/DLQ e configuração de staging; `OrderPaymentEndToEndIntegrationTest` e testes de Payment são baseline local, não substitutos da execução real de sandbox.

## Security / data / API

Usar somente dados sintéticos e valores autorizados de teste; preservar idempotência, ownership, assinatura, redaction e correlação. Não publicar Access Token, webhook secret, PAN/CVV, QR ou payload bruto. Sem contrato de API ou migration presumido; falha descoberta gera Task própria quando necessário.

## Risks

Cobrança duplicada por retry/redelivery, aprovação por webhook não confiável, reconciliação ambígua, DLQ sem aviso e vazamento de dados operacionais. Rastrear `RISK-OPS-001`, `RISK-ARCH-001` e `RISK-SEC-008`; `RISK-FIN-003/005/006` permanecem blockers canônicos de Refund mesmo que cenários análogos da cobrança original passem.

## Acceptance criteria

- [ ] Cartão e Pix de teste percorrem fila/worker e resultado autenticado da Orders API, com IDs e estado local reconciliados.
- [ ] Webhook válido/duplicado/fora de ordem e inválido obedecem autenticação e transições seguras, sem tratar payload como autoridade financeira.
- [ ] Timeout, redelivery, DLQ, Pix pendente/expirado e recusa são classificados sem cobrança duplicada ou falso resultado terminal.
- [ ] Sinais e redaction são observados; gaps de alerta/rollback ficam abertos no Epic operacional.
- [ ] Resultado indica build/SHA, ambiente/conta de teste sem identificadores sensíveis, casos, resultados, limites e falhas.

## Definition of Done

Pré-requisitos concluídos, testes de sandbox/staging autorizados executados, falhas triadas, evidência preservada e riscos residuais explícitos; documentação e Graphify atualizados se houver código. Não concluir por smoke isolado da Orders API.

## Traceability / expected evidence

FR-001; BR-001; UC-001; NFR-001/003/005/006/007/010/013; ADR-002/004/007; RISK-OPS-001 e riscos de cobrança original no threat model aplicável. Evidência esperada: relatório redigido de staging por cenário, estados de tentativa/Order, mensagens e alertas sanitizados, resultados de webhook/lookup e SHA. Nenhuma execução ocorreu nesta reentrada.
