# ADR-003 — Return, Exchange e semântica explícita de estoque

## Estado

Aceito

## Contexto

Cancelamento pré-envio, devolução física de mercadoria e envio de substituição possuem causas e significados de auditoria diferentes. Reutilizar movimentos genéricos ocultaria o histórico de estoque e ampliaria a superfície de abuso.

## Alternativas consideradas

- usar `RETURN` para todo aumento de estoque;
- usar um movimento genérico e irrestrito de reversão/fulfillment;
- usar movimentos específicos de negócio derivados de processos autorizados.

## Decisão

- `ONLINE_SALE_REVERSAL` compensa uma venda online paga e cancelada antes do envio;
- `RETURN` reintegra mercadoria fisicamente recebida, inspecionada e considerada vendável;
- `EXCHANGE_FULFILLMENT` consome a substituição reservada quando uma Exchange é enviada.

Todos os movimentos são estruturalmente vinculados à sua causa, derivados pelo backend, idempotentes e não expostos como operações arbitrárias controladas pelo cliente. Inspeção e resolução da Return ocorrem por ReturnItem. A autorização de Exchange reserva estoque, e `SHIPPED` consome atomicamente essa reserva e registra o fulfillment.

## Justificativa

Semânticas distintas permitem reconciliação, relatórios, autorização e testes de invariantes sem criar antecipadamente um framework genérico de reversão.

## Consequências

- o `StockMovementType` atual não possui dois dos movimentos necessários;
- constraints do ledger e APIs precisam ser alinhadas;
- Return e Exchange devem coordenar com Catalog por transações locais curtas quando o monólito modular atual permitir;
- resultados parciais por unidade dentro de um ReturnItem permanecem POST-MVP.

## Relacionamentos

FR-002, FR-005, FR-006; BR-006, BR-013–022; PEND-001.3, PEND-003, PEND-004.

## Data

2026-09-20

## Responsável pela decisão

Proprietária do projeto
