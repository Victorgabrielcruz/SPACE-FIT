# Frontend Admin — Implementation Tasks

## 1. Integração do painel da proprietária

- [ ] Substituir o mock de resumo por `GET /api/v1/admin/dashboard/summary?date=YYYY-MM-DD` por meio de `DashboardRepository`, preservando tipagem, cancelamento por `AbortSignal` e estados de loading, erro e vazio.
- [ ] Substituir a persistência local da meta por `PUT /api/v1/admin/dashboard/monthly-goals/{yyyy-MM}` e invalidar/atualizar o cache do mês selecionado após sucesso.
- [ ] Substituir o mock de pedidos por `GET /api/v1/admin/orders`, enviando `date`, `search`, `status`, `page` e `size`; manter debounce da busca e todos os filtros na chave do React Query.
- [ ] Substituir o mock do modal de pedido por `GET /api/v1/admin/orders/{orderId}`, mantendo os estados acessíveis de carregamento, erro e conteúdo indisponível.
- [ ] Substituir `notification-mocks.ts` por `GET /api/v1/admin/notifications` e `PATCH /api/v1/admin/notifications/{notificationId}/read`, com atualização otimista segura ou invalidação do cache.
- [ ] Remover os mocks somente depois que cada contrato real estiver disponível e validado; manter fallback apenas quando explicitamente configurado para desenvolvimento.

## 2. Contratos e tratamento de falhas

- [ ] Mapear DTOs do backend para os modelos de apresentação sem `any` e sem acoplar componentes ao formato HTTP.
- [ ] Padronizar erros `401`, `403`, `404`, `409`, `422` e `5xx`, incluindo nova tentativa quando aplicável.
- [ ] Confirmar timezone `America/Sao_Paulo`, datas ISO e valores monetários entre backend e frontend.

## 3. Tests

- [ ] Testar os repositories com respostas de sucesso, vazias, parciais, abortadas e com erro.
- [ ] Testar que data, busca, status e paginação são enviados ao backend e alteram a chave de cache.
- [ ] Testar atualização da meta, abertura do detalhe do pedido e marcação de notificação como lida com a API real simulada.
- [ ] Executar lint, verificação de tipos, testes e build do admin após remover cada mock.

## 4. Definition of Done

- [ ] O painel não depende de dados demonstrativos em produção.
- [ ] Todos os filtros visíveis são executados pelo backend.
- [ ] Resumo, meta, pedidos, detalhe e notificações usam contratos públicos versionados.
- [ ] Loading, erro, vazio, respostas parciais e nova tentativa estão cobertos por testes.
- [ ] A documentação `IMPLEMENTATION.md` identifica os endpoints integrados e não lista como pendente um contrato já entregue.
