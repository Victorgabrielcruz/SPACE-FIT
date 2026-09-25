# Escopo do MVP do Spacefit

## Objetivo do produto

O Spacefit atende uma loja online de vestuário operada por sua proprietária. O MVP abrange catálogo, checkout, cobrança original, fulfillment administrado pela proprietária, acompanhamento pelo cliente, cancelamento antes do envio, devoluções e trocas pós-venda e os respectivos efeitos financeiros e de estoque controlados.

## Jornada canônica do cliente

```text
Catálogo → Carrinho → Checkout → Pagamento
                                  ↓ aprovado
                           IN_PREPARATION
                             ├─ cliente cancela → CANCELLED
                             └─ owner envia → SHIPPED → owner confirma → DELIVERED
```

Depois do envio, o cancelamento deixa de ser utilizado. Necessidades de pós-venda usam uma `Return` separada, que poderá resultar em `Refund`, `Exchange` e/ou destinação de estoque.

## Incluído no MVP

- catálogo online, carrinho, checkout e pagamento original pela integração real existente com Mercado Pago, conforme [decisão explícita do owner na Phase 18](../09-management/decisions/phase-18-mercado-pago-checkout.md); o runtime atual e o gate de liberação são avaliados separadamente;
- estados simplificados de envio e entrega administrados pelo owner;
- acompanhamento pelo cliente;
- cancelamento self-service do pedido inteiro antes do envio;
- processamento durável do cancelamento e notificação ao owner e ao cliente;
- `Returns` por item e quantidade, com recebimento físico, inspeção e resolução por item;
- trocas equivalentes aprovadas pelo owner, sem ajuste financeiro;
- obrigações de `Refund`, tentativas e reconciliação conservadora;
- semântica de estoque que distingue reversão de venda, devolução física e cumprimento de troca;
- aceite explícito no checkout de que condições e custos de `DELIVERY` são combinados diretamente com a loja;
- recuperação de senha por código temporário enviado por e-mail;
- auditoria, autorização, idempotência, segurança concorrente e sinais operacionais mínimos;
- evidência da política/versão necessária para identificar os termos aplicáveis a uma compra.

## Expressamente fora do MVP

- fulfillment por ticket/código de retirada;
- logística reversa automatizada, etiquetas, seleção de transportadora, coleta ou rastreamento;
- cálculo, cobrança ou reembolso automático do custo de entrega;
- cancelamento parcial pré-envio ou alteração do pedido;
- diferenças financeiras em trocas ou solução externa representada como fluxo oficial do Spacefit;
- automação de abatimento proporcional;
- retry financeiro automático;
- gestão completa de disputas/chargebacks;
- motor genérico de regras jurídicas;
- dashboard operacional financeiro completo;
- recebimento ou cancelamento parcial por unidade dentro de um mesmo `ReturnItem`.

## Condições para liberação

- Fluxos capazes de produzir `Refund` exigem a conclusão da `SEC-WO-001` com evidências.
- Compras reais nos fluxos afetados exigem validação jurídica das políticas públicas, avisos de checkout, privacidade/retenção e limites contratuais.
- Testes adversariais devem ocorrer apenas em ambientes autorizados locais, isolados ou sandbox.

## Alerta sobre a implementação atual

Este documento representa o escopo-alvo decidido, não uma afirmação de que tudo já está implementado. Conflitos materiais estão registrados em `docs/09-management/conflicts.md`.
