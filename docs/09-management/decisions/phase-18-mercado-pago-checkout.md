# Decisão do owner — Mercado Pago no checkout do MVP (2026-09-24)

## Estado e autoridade

**DECIDED pelo owner nesta continuidade da Phase 18.** O checkout do MVP deve usar a integração **real existente com Mercado Pago**, com as credenciais configuradas para o projeto, em vez do provider `FAKE`. A decisão define o comportamento-alvo para o checkout de Order; não declara o comportamento atual implementado nem autoriza cobranças reais.

## Limites da decisão

- `FAKE` não satisfaz o gate de release do checkout do MVP. Seu uso em testes ou ambientes isolados não é alterado por esta decisão.
- A afirmação de que há credenciais configuradas é informação do owner. Completude, ambiente (teste/produção), validade, segregação, carga efetiva pelo processo e segurança dessas credenciais exigem verificação própria. Nenhum valor deve ser copiado para Git, documentação, logs ou evidência.
- A decisão não ativa `MercadoPagoCheckoutAvailability`, não confirma checkout ponta a ponta, webhook, fila/DLQ, reconciliação, Refund, staging ou operação de produção.
- Não altera `PEND-TECH-005`, `PEND-INFRA-001`, `PEND-SEC-001`, `SEC-WO-001`, requisitos legais, demais PENDs/riscos ou decisão de CounterSale. Não é aceite de risco nem aprovação de release.

## Relação com o estado encontrado

O [runbook de Payment](../../08-operations/payment-rollout.md) e o [relatório de release](../release-readiness.md) distinguem esta decisão do estado atual: os clientes Mercado Pago e o fluxo assíncrono existem parcialmente, mas o resolvedor só seleciona `MERCADO_PAGO` com configuração completa **e** `MercadoPagoCheckoutAvailability` registrado. Não foi encontrada implementação/bean desse marcador. A configuração local consultada por presença de campos é incompleta; não houve leitura pública, teste de validade de credenciais ou chamada ao provedor. Portanto o checkout atual permanece `FAKE` e o gate de integração permanece **NOT READY**.

## Trabalho futuro e rastreabilidade

A ativação segura do checkout real precisa de **trabalho formal de implementação no próximo ciclo**: completar/verificar configuração segregada, habilitar o marcador apenas após cumprir o gate do runbook, validar cartão/Pix/webhook/worker/reconciliação em staging autorizado e ensaiar rollback. Nenhuma Task canônica existente cobre integralmente essa ativação. `TASK-INFRASTRUCTURE-READINESS-004` cobre configuração segura de providers/secrets e `TASK-INFRASTRUCTURE-READINESS-005` cobre validação de staging; não substituem a Task de ativação de checkout a especificar no planejamento apropriado. `TASK-REFUND-001` trata contrato de Refund e não ativa cobrança original. Nenhuma Task foi criada ou adicionada retroativamente à Sprint 1 nesta Phase.

Fontes: [escopo MVP](../../01-product/mvp-scope.md), [integração Mercado Pago](../../07-infrastructure/integrations/mercado-pago-checkout.md), [runbook](../../08-operations/payment-rollout.md), [evidência focal da Phase 18](../../../support/evidence/release/phase-18-mercado-pago-checkout-2026-09-24.md).
