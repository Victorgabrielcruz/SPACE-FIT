# SPACE FIT — Lotes de compartilhamento/exportação do Stitch

O Stitch permite selecionar no máximo 16 telas por operação de compartilhamento/exportação. Isso não limita o total do projeto. Selecione e processe os lotes abaixo separadamente, sem duplicar telas.

Mantenha dois projetos no Stitch:

- `SPACE FIT — E-commerce`: storefront e conta da cliente;
- `SPACE FIT — Gestão`: operação da proprietária.

Depois que o MCP estiver autenticado, registre os IDs reais em `.stitch/metadata.json`. O nome de cada tela deve começar pelo código abaixo para permitir seleção e conferência previsíveis.

## SF-EC-01 — E-commerce principal — 16 telas

1. `EC01 Home — Desktop 1440`
2. `EC02 Home — Mobile 390`
3. `EC03 Catálogo — Desktop 1440`
4. `EC04 Catálogo — Mobile 390`
5. `EC05 Busca — Desktop 1440`
6. `EC06 Busca — Mobile 390`
7. `EC07 Produto — Desktop 1440`
8. `EC08 Produto — Mobile 390`
9. `EC09 Sacola Drawer — Desktop`
10. `EC10 Sacola — Mobile`
11. `EC11 Checkout Identificação — Responsive`
12. `EC12 Checkout Entrega — Responsive`
13. `EC13 Checkout Pagamento — Responsive`
14. `EC14 Checkout Revisão — Responsive`
15. `EC15 Pedido Confirmado — Desktop 1440`
16. `EC16 Pedido Confirmado — Mobile 390`

## SF-EC-02 — Cliente e estados — até 16 telas

1. `EC17 Login — Desktop 1440`
2. `EC18 Login — Mobile 390`
3. `EC19 Cadastro — Desktop 1440`
4. `EC20 Cadastro — Mobile 390`
5. `EC21 Minha Conta — Desktop 1440`
6. `EC22 Minha Conta — Mobile 390`
7. `EC23 Pedidos da Cliente — Responsive`
8. `EC24 Detalhe do Pedido — Responsive`
9. `EC25 Favoritos — Desktop 1440`
10. `EC26 Favoritos — Mobile 390`
11. `EC27 Endereços — Responsive`
12. `EC28 Catálogo — Loading Empty Error`
13. `EC29 Produto — Esgotado Indisponível`
14. `EC30 Sacola — Empty Error`
15. `EC31 UI Kit Storefront`
16. `EC32 Menu e Filtros Mobile — Drawers`

## SF-GT-01 — Gestão principal — 16 telas

1. `GT01 Login da Proprietária — Desktop 1440`
2. `GT02 Login da Proprietária — Mobile 390`
3. `GT03 Visão Geral — Desktop 1440`
4. `GT04 Visão Geral — Mobile 390`
5. `GT05 Produtos — Lista`
6. `GT06 Produto — Criar Editar`
7. `GT07 Produto — Variantes`
8. `GT08 Produto — Imagens`
9. `GT09 Categorias`
10. `GT10 Estoque — Lista`
11. `GT11 Estoque — Detalhe e Movimentações`
12. `GT12 Estoque — Registrar Ajuste`
13. `GT13 Etiquetas`
14. `GT14 Pedidos — Lista`
15. `GT15 Pedido — Detalhe Entrega`
16. `GT16 Pedido — Detalhe Retirada`

## SF-GT-02 — Gestão comercial e acesso — 16 telas

1. `GT17 Retirada — Validar Código`
2. `GT18 Pedido — Cancelamento e Exceções`
3. `GT19 Notificações Preparadas`
4. `GT20 Venda no Balcão — Nova Venda`
5. `GT21 Venda no Balcão — Revisão e Sucesso`
6. `GT22 Vendas — Histórico e Detalhe`
7. `GT23 Pagamentos — Lista`
8. `GT24 Pagamento — Detalhe`
9. `GT25 Relatórios — Desktop 1440`
10. `GT26 Relatórios — Mobile 390`
11. `GT27 Clientes — Lista e Detalhe`
12. `GT28 Usuários — Lista e Detalhe`
13. `GT29 Usuários — Roles e Último Owner`
14. `GT30 Auditoria — Lista e Detalhe`
15. `GT31 UI Kit Gestão`
16. `GT32 Estados — Loading Empty Error Permission Denied`

## Protocolo de cada lote

1. No Stitch, selecione somente as telas do lote.
2. Confirme que a seleção contém no máximo 16 telas.
3. Exporte/compartilhe e nomeie o resultado com o código do lote, por exemplo `SF-GT-01`.
4. No Figma, cole em uma Section com o mesmo código.
5. Verifique se todos os códigos inicial/final chegaram e se não há duplicatas.
6. Registre a data, o projeto e os IDs em `.stitch/metadata.json`.
7. Somente depois processe o lote seguinte.

## Uso pelo MCP

O MCP elimina a necessidade de selecionar manualmente todas as telas para leitura e download. O agente deve:

1. listar os projetos e resolver o ID pelo título;
2. listar as telas e associá-las pelos prefixos `ECxx` ou `GTxx`;
3. buscar HTML e screenshot tela a tela;
4. salvar os artefatos em `.stitch/exports/<batch-id>/`;
5. validar que a contagem e os códigos batem com este arquivo;
6. nunca incluir mais de 16 telas em uma operação que aceite uma lista de telas;
7. retomar pelo primeiro código ausente se uma operação falhar.

Não crie projetos duplicados apenas para contornar o limite. O limite é resolvido pelos lotes.
