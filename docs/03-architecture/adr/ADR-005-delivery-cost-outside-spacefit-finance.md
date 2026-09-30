# ADR-005 — Custo de entrega fora da automação financeira do Spacefit

## Estado

Aceito

## Contexto

O checkout implementado calcula `delivery_fee` e o inclui no total do Order e no Payment. A proprietária decidiu que toda entrega, independentemente da cidade, será combinada diretamente com o cliente após a compra.

## Alternativas consideradas

- precificação automática de entrega local ou externa;
- acordo prévio antes do checkout;
- concluir a compra primeiro, com aceite explícito, e combinar a entrega posteriormente.

## Decisão

Para toda modalidade `DELIVERY`, o checkout apresenta um aviso claro e exige evidência de aceite vinculada à compra, à versão da política e ao momento. Payment e Order incluem somente valores controlados pelo Spacefit. Condições e eventuais custos da entrega são combinados posteriormente e não são calculados, cobrados, alocados ou reembolsados automaticamente pelo Spacefit.

## Justificativa

A decisão corresponde ao modelo operacional da loja e evita uma falsa automação de valor que o Spacefit não conhece nem controla.

## Consequências

- o schema, as constraints, a API, a interface e os testes atuais estão em conflito;
- compatibilidade de migrations e histórico precisa ser desenhada antes de remoção ou alteração;
- o aviso e a política voltada ao consumidor exigem validação jurídica antes de compras reais;
- este ADR não decide a responsabilidade jurídica pelos custos de entrega.

## Relacionamentos

FR-003; BR-024; reformulação da PEND-005.1; CONF-003; PEND-LEGAL-001.

## Data

2026-09-20

## Responsável pela decisão

Proprietária do projeto

## Reconciliação posterior — 2026-09-30

Histórico e decisão de entrega preservados. O [owner autorizou engenharia/homologação integral](../../09-management/decisions/owner-legal-engineering-decision-2026-09-30.md), incluindo aviso provisório versionável e conclusão técnica de aceite, sem exigir validação jurídica final. PEND-LEGAL-001 permanece PENDING / RELEASE GATE. Negócio de PEND-LEGAL-002 agora DECIDED: execução física lojista/operador e software/suporte pela SpaceFit, conforme [baseline contratual](../../10-client/legal/contract-responsibility-baseline.md); redação jurídica definitiva permanece PENDING / RELEASE GATE. Não interpretar a consequência histórica como blocker de implementação nem como exoneração de direitos indisponíveis.
