# Registro de dívida técnica

## Critério

Dívida técnica é um compromisso técnico existente que exige tratamento futuro. Funcionalidade ausente, bug, conflito documental, risco e decisão pendente não são reclassificados automaticamente como dívida.

| ID | Estado | Descrição e localização | Impacto | Possível remediação | Relações |
|---|---|---|---|---|---|
| TD-001 | CONFIRMED | O enum `payment/PaymentStatus.java` e a constraint `ck_payment_status` da migration de Payment ainda incluem `REFUNDED`, embora a baseline determine que `Payment.status` represente a cobrança original e Refund seja ledger separado. | Compatibilidade de dados e risco de semântica ambígua durante a evolução. | Avaliar dados/migrations aplicadas; introduzir o ledger antes de remover ou descontinuar o valor com estratégia compatível. | BR-025; ADR-002; CONF-004 |
| TD-002 | CONFIRMED | Os envelopes HTTP de erro são duplicados por módulo e não são uniformes: Cart, Catalog, Customer, Identity e Storefront Content usam registros semelhantes `ApiErrorResponse`; Favorites usa `Map`; Order usa apenas `{error}` em seu handler. | Consumidores precisam tratar formatos diferentes e alterações podem divergir entre módulos. | Definir contrato comum compatível e migrar consumidores gradualmente, sem mascarar códigos/status atuais. | documentação de API; fontes em `*/api/*ExceptionHandler.java` |
| TD-003 | CONFIRMED — TOOLING | O Graphify informou cobertura semântica SQL limitada pela indisponibilidade do parser `tree_sitter_sql`; relações de migrations podem ficar incompletas no grafo. | Consultas ao grafo podem omitir vínculos de schema e exigir inspeção SQL direta. | Habilitar o parser suportado no ambiente do Graphify e reconstruir/validar a camada SQL pelo fluxo oficial. | relatório da Phase 8; `graphify-out/` |

## Itens deliberadamente não classificados como dívida

- Cancellation, Return, Exchange, Refund ledger e password recovery são funcionalidades `NOT IMPLEMENTED`, não dívida técnica.
- `delivery_fee` versus a política externa é `CONF-003`, um conflito entre baseline e implementação.
- parâmetros de segurança, observabilidade, backup e staging permanecem decisões pendentes.
- riscos financeiros permanecem no [registro de riscos](risks.md), ainda que uma futura implementação possa gerar dívida adicional.
