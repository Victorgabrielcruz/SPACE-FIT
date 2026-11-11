# API HTTP atual

## Escopo e fonte de verdade

Este documento inventaria contratos HTTP **implementados e verificados no código** em 2026-09-21. As classes controller, DTOs, validações e configuração de segurança são a autoridade para detalhes de payload, query parameters e códigos; não há especificação OpenAPI no repositório.

Os endpoints futuros de Cancellation, Return, Exchange, Refund e recuperação de senha não são definidos aqui porque não estão implementados e ainda possuem decisões técnicas pendentes.

## Autenticação e proteção HTTP

- autenticação atual: sessão server-side com Spring Security e Spring Session JDBC; não há JWT;
- política padrão: rota não declarada é negada por `denyAll()`;
- login troca o identificador de sessão para mitigar fixation;
- CSRF usa cookie `XSRF-TOKEN` legível pelo frontend (`HttpOnly=false`), header `X-XSRF-TOKEN` e path `/`; `GET /api/v1/auth/csrf` materializa o token e emite o cookie, cujo atributo `Secure` acompanha HTTPS; uma mutação protegida exige cookie e header correspondentes;
- somente `POST /api/v1/payments/webhooks/mercado-pago` está explicitamente fora do CSRF de navegador; sua segurança depende do contrato próprio do webhook;
- CORS aceita credenciais e restringe origens à configuração `spacefit.security.allowed-origins`;
- o header de correlação aceito/exposto é definido por `CorrelationIdResolver`;
- method security complementa as regras de rota.

### Endpoints de autenticação implementados

| Método e caminho | Acesso na filter chain | Estado |
|---|---|---|
| `GET /api/v1/auth/csrf` | público | IMPLEMENTED |
| `POST /api/v1/auth/register` | público; resposta `202 Accepted` | IMPLEMENTED |
| `GET /api/v1/auth/registrations/{userId}` | público | IMPLEMENTED |
| `POST /api/v1/auth/login` | público | IMPLEMENTED |
| `POST /api/v1/auth/logout` | autenticado | IMPLEMENTED |
| `GET /api/v1/auth/session` | público; informa estado da sessão | IMPLEMENTED |

Não existem endpoints implementados de solicitação, validação ou conclusão de password recovery. O comportamento esperado permanece em FR-011/ADR-006 e os parâmetros em PEND-TECH-001–003.

## Inventário de endpoints implementados

### Público

| Área | Método e caminho |
|---|---|
| Newsletter | `POST /api/v1/newsletter/subscriptions` |
| Catálogo | `GET /api/v1/categories`; `GET /api/v1/categories/tree`; `GET /api/v1/categories/{categoryId}` |
| Produtos | `GET /api/v1/products`; `GET /api/v1/products/facets`; `GET /api/v1/products/new-arrivals`; `GET /api/v1/products/{productId}` |
| Imagem do catálogo | `GET /api/v1/catalog/image-content/{storageId}` |
| Storefront | `GET /api/v1/storefront/home`; `GET /api/v1/storefront-content/media/{mediaId}/content` |
| Mercado Pago | `POST /api/v1/payments/webhooks/mercado-pago` |

### Cliente autenticado

#### Cancellation — intenção (Sprint 12) e decisão local (Sprint 13)

`POST /api/v1/orders/{orderId}/cancellation` exige sessão, CSRF e `ORDER_CANCEL_OWN`; aceita corpo ausente ou `{}`. Campos extras, arrays e valores financeiros/ator/estado são rejeitados com 400 `INVALID_CANCELLATION_REQUEST`. IDs/ator/customer/timestamp são derivados no servidor. `GET` na mesma rota exige `ORDER_READ_OWN`. Ambos verificam ownership; pedido/processo inexistente ou alheio responde 404 `ORDER_NOT_FOUND`. Falta de authority resulta 403; sessão ausente, 401 conforme configuração existente. Identidade autenticada sem Customer associado resulta 403.

POST retorna **202**, inclusive replay, com `{cancellationId, orderId, requestedAt, localDecisionConfirmed, refundSatisfied, stockSatisfied, notificationIntentionRecorded, completed}`. Uma intenção não confirmada tem os cinco predicados `false`; o POST de intenção não confirma decisão nem origina efeitos. Após confirmação local, POST/GET refletem `localDecisionConfirmed=true`, preservando os demais predicados `false` enquanto os consumidores posteriores não forem implementados. GET retorna 200 com o mesmo snapshot. Respostas usam `Cache-Control: no-store`; actor/correlation de auditoria não são expostos. Não há endpoint administrativo de Cancellation nesta Task.

Nova intenção somente em Order próprio, canônico, `IN_PREPARATION`/Payment `APPROVED`, após lock/releitura; estado incompatível responde 409 `ORDER_CANCELLATION_CONFLICT`. Uma intenção canônica por Order; duplicatas recuperam o registro original mesmo após mudança posterior de estado, sem nova auditoria/efeito. A confirmação local é separada da intenção; efeitos e Completion continuam nas Tasks posteriores. O fluxo incompleto não deve ser apresentado como cancelamento funcional completo no storefront.

#### Estoque causal — Sprint 12

`POST /api/v1/admin/stock/movements` nega **RETURN, ONLINE_SALE_REVERSAL e EXCHANGE_FULFILLMENT** com 403, inclusive para operador com authorities de estoque. Serviço genérico também recusa esses tipos antes de qualquer replay/lookup. Sua criação pertence às operações de negócio posteriores, sem novo endpoint/permissão genérica. O histórico administrativo preserva tipos anteriores e acrescenta `originalMovementId` opcional na leitura; para reversal identifica a venda original. RefType/RefId existentes representam a causa canônica. Nenhuma inspeção/compensação/fulfillment consumidor foi implementado nesta fundação.

| Área | Método e caminho | Regra principal na configuração HTTP |
|---|---|---|
| Perfil | `GET/PUT /api/v1/customers/me` | autenticado; regras de ownership no backend |
| Endereços | `GET/POST /api/v1/customers/me/addresses`; `GET/PUT/DELETE /api/v1/customers/me/addresses/{addressId}`; `PATCH .../{addressId}/primary` | autenticado; ownership no backend |
| Favoritos | `GET /api/v1/customers/me/favorites`; `GET .../status`; `PUT/DELETE .../{productId}` | autenticado |
| Carrinho | `GET/DELETE /api/v1/cart`; `POST /api/v1/cart/items`; `PATCH/DELETE /api/v1/cart/items/{itemId}` | authority `CART_MANAGE_OWN` |
| Checkout | `POST /api/v1/checkout` | authority `ORDER_CREATE` |
| Pedido/pagamento | `POST /api/v1/orders/{orderId}/payment-attempts`; `GET /api/v1/orders/{orderId}` | `ORDER_CREATE` / `ORDER_READ_OWN` |

Payment decide e persiste o provider ao criar um novo Order no checkout; o cliente não o envia nem o altera. O contrato HTTP dessas rotas não mudou com o gate local de seleção Mercado Pago. Tentativas antigas continuam vinculadas ao provider persistido.

Após `TASK-ORDER-ALIGNMENT-001`, a aprovação de Payment altera o `orderStatus`
retornado por `GET /api/v1/orders/{orderId}` para `IN_PREPARATION`; `PAID`
permanece possível apenas para histórico anterior à migration. A criação do
checkout continua em `PENDING_PAYMENT`, e a rejeição de Payment continua em
`CANCELLED`. O endpoint conserva ownership, estrutura de resposta e códigos;
`inPreparationAt`, `shippedAt` e `deliveredAt` expõem fatos persistidos (UTC), não previsões. Actor/correlation de auditoria não são expostos ao cliente. Na Sprint 9, `deliveryAcceptance` acrescenta o snapshot histórico `{policyId, version, notice, provisional, acceptedAt}` ou `null`; nenhum conteúdo é reconstruído da política corrente. Os campos são aditivos e os tipos frontend aceitam respostas históricas sem esses campos. O storefront permite atualizar fulfillment após encerrar o polling financeiro. `PAID` tem adapter explícito de leitura legada, sem inventar timestamps. O resumo de pagamento do dashboard administrativo continua demonstrativo, com adapter próprio; não é integração administrativa de Order.

Após `TASK-ORDER-ALIGNMENT-003`, novos checkouts `PICKUP` e `DELIVERY` calculam `subtotal = total` somente com os itens cotados pelo servidor; o `Payment` pendente recebe esse mesmo valor. `POST /api/v1/checkout` não aceita preço, total ou custo de entrega do cliente. O campo de resposta `deliveryFee` continua por compatibilidade e vale `0.00` para novos Orders. Replay do checkout histórico devolve o `deliveryFee` e o `total` persistidos; `GET /api/v1/orders/{orderId}` continua retornando o `total` persistido, sem campo `deliveryFee`. Nenhum histórico foi recalculado. `ORDER-ALIGNMENT-004` implementou aceite provisório versionado; PEND-LEGAL-001/002 preservam validação jurídica definitiva como gate de release, sem bloquear engenharia/homologação e sem autorizar cobrança real.

### Aceite versionado da entrega — ORDER-ALIGNMENT-004

`GET /api/v1/checkout/delivery-policy` exige `ORDER_CREATE`, retorna `{policyId, version, notice, provisional}` e `Cache-Control: no-store`. Fonte do conteúdo provisório: `DeliveryPolicy`; versão inicial `homologation-2026-09-30-v1`, id `external-store-delivery`. A interface identifica homologação e exige checkbox explícito.

Para um **novo** checkout `DELIVERY`, `POST /api/v1/checkout` requer `deliveryAccepted: true` e `deliveryPolicyVersion` igual à versão apresentada/vigente. Ausência, recusa ou versão inválida retorna `400 {error: "INVALID_DELIVERY_ACCEPTANCE"}` antes de reserva/Payment. `PICKUP` não envia esses campos. Actor/customer/correlation, conteúdo, instante e classificação provisória vêm do servidor, não do corpo HTTP. CSRF e ownership existentes permanecem.

A resposta de checkout acrescenta `deliveryAcceptance: {policyId, version, notice, provisional, acceptedAt}` ou `null` no legado/retirada. `acceptedAt` é Instant UTC com precisão de microssegundos. Retry idêntico retorna evidência persistida antes de validar a política corrente; versão/conteúdo/instante não são reescritos, e mudança de input com mesmo requestId é rejeitada. O snapshot não calcula frete nem implica validação jurídica/renúncia de direitos. Conteúdo futuro deve receber nova versão, preservando o histórico; [decisão do owner](../09-management/decisions/owner-legal-engineering-decision-2026-09-30.md).

### Administração autenticada

| Área | Endpoints implementados |
|---|---|
| Usuários, roles e auditoria | `GET /api/v1/admin/users`; `GET/PATCH /api/v1/admin/users/{userId}` (status); `PUT .../{userId}/roles`; `GET /api/v1/admin/roles`; `GET /api/v1/admin/audit-logs` |
| Clientes | `GET /api/v1/admin/customers`; `GET /api/v1/admin/customers/{customerId}` |
| Categorias | CRUD e árvore/ordenação/movimentação/status sob `/api/v1/admin/categories` |
| Produtos e variantes | CRUD, duplicação, summary, status, featured e busca por SKU sob `/api/v1/admin/products` e `/api/v1/admin/variants` |
| Imagens de produto | listagem, cadastro, upload, edição, ordenação, primary e remoção sob `/api/v1/admin/products/{productId}/images` |
| Etiquetas | emissão, consulta, status e print-data sob `/api/v1/admin/variants` e `/api/v1/admin/labels` |
| Estoque | consultas, low stock, movimentos, ajustes e mínimo sob `/api/v1/admin/stock` |
| Payment | `GET /api/v1/admin/payments`; `GET /api/v1/admin/payments/{paymentId}` |
| Storefront home | `GET /api/v1/admin/storefront-content/home`; `PUT .../sections`; `PUT .../featured-categories`; `GET .../preview` |
| Heroes/Musas | listagem, detalhe, criação, edição, publicação, arquivamento; Musas também possuem reorder, unarchive e delete |
| Mídia do storefront | listagem, conteúdo, upload e delete sob `/api/v1/admin/storefront-content/media` |

A filter chain exige authorities específicas para users/roles/audit e `PRODUCT_CREATE` em `POST /api/v1/admin/products`; as demais rotas de `/api/v1/admin/**` exigem autenticação antes das permissões por método/caso de uso. O filtro nega a criação de produto por CUSTOMER com `403` antes de desserializar o JSON; um corpo inválido enviado por ator autorizado continua sujeito a `400`. Em `CreateVariantRequest`, `initialQuantity` omitido equivale a zero. As anotações de method security e os casos de uso continuam sendo parte do contrato de autorização.

Para essa rota, com token CSRF válido, a ordem observável é: autenticação (`401` se ausente), authority `PRODUCT_CREATE` na filter chain (`403` se ausente), parsing/desserialização (`400` se malformado), Bean Validation (`400` se inválido), autorização em método/caso de uso e regras de domínio. O handler de Catalog mapeia `DomainValidationException` para `400`; conflitos e recursos ausentes conservam seus próprios status. Requisição de escrita sem CSRF válido é rejeitada na filter chain antes do controller, inclusive quando o ator possui `PRODUCT_CREATE`.

## Contratos de erro atuais

Não existe hoje um único envelope global:

| Escopo | Formato implementado |
|---|---|
| Cart, Catalog, Customer, Identity e Storefront Content | `{timestamp, status, error, message, path, correlationId, fieldErrors}` |
| falhas 401/403 da filter chain | mesmo conjunto de campos, `Cache-Control: no-store` e correlation ID |
| Favorites | `{timestamp, status, error, message}` |
| Order/checkout/payment-attempt | `{error}` e `Cache-Control: no-store` |

Os códigos de erro específicos permanecem definidos nos exception handlers. A divergência de formatos está registrada como TD-002; este documento não os unifica nem promete compatibilidade inexistente.

## Contratos planejados ou pendentes

| Área | Estado documental |
|---|---|
| Cancellation e Completion | EXPECTED / NOT IMPLEMENTED; caminhos HTTP ainda não definidos |
| Return e Exchange | Return possui fundação e operação administrativa local. Solicitação pública e coordenação de Exchange seguem nas Tasks próprias. [Contrato administrativo e rotas](../03-architecture/return-administration-contract.md). |
| Refund e reconciliação | EXPECTED / NOT IMPLEMENTED; contrato do provedor depende de PEND-TECH-005 |
| password recovery | EXPECTED / NOT IMPLEMENTED; parâmetros e política dependem de PEND-TECH-001–003 |

Nenhum endpoint, payload ou comportamento do Mercado Pago foi criado para essas áreas nesta fase.

## Fulfillment de Order — TASK-ORDER-ALIGNMENT-002

Contrato implementado na Sprint 7:

| Método e caminho | Autorização | Resultado |
| --- | --- | --- |
| `POST /api/v1/admin/orders/{orderId}/shipment` | Sessão + CSRF + `ORDER_UPDATE_STATUS` em método e caso de uso | `IN_PREPARATION → SHIPPED` |
| `POST /api/v1/admin/orders/{orderId}/delivery` | Mesma permissão granular | `SHIPPED → DELIVERED` |

Não há campos de comando no corpo: status, ator, timestamp e correlação são resolvidos pelo backend; parâmetros enviados não concedem autoridade. `200` retorna `{orderId,status,inPreparationAt,shippedAt,deliveredAt}`, com `Cache-Control: no-store`. Order ausente: `404 ORDER_NOT_FOUND`; transição inválida, `PAID` legado ou relógio anterior ao marco precedente: `409 ORDER_FULFILLMENT_CONFLICT`. Ausência da permissão é `403`; autenticação/CSRF conservam a política HTTP existente.

Retry de shipment em SHIPPED/DELIVERED e de delivery em DELIVERED retorna o estado atual sem alterar audit, timestamps, version ou republicar. O lock pessimista na linha de Order e update condicional serializam comandos; cancel × ship é primeiro commit válido, sem implementar o processo Cancellation aqui. Não há autoentrega por previsão.

`GET /api/v1/orders/{orderId}` conserva `ORDER_READ_OWN` e a consulta por customer autenticado: Order de outro cliente retorna `404`. Acrescenta `inPreparationAt`, `shippedAt`, `deliveredAt` como fatos de servidor (nulos quando ausentes), sem expor actor/correlation; contrato TypeScript usa campos opcionais para compatibilidade. Interfaces administrativas/frontend de fulfillment e consumidores pós-venda continuam fora desta Task.


### Confirmação local de Cancellation — Sprint 13

`POST /api/v1/orders/{orderId}/cancellation/confirmation` exige sessão, CSRF, `ORDER_CANCEL_OWN`, ownership e corpo ausente ou `{}`, com os mesmos erros 400/403/404 do recurso de intenção. Confirma a decisão local: lock Order → releitura de identidade, authority e elegibilidade → processo canônico (criando intenção se ausente) + `CANCELLED` + decisão/causa imutável + audit na mesma transação. Primeiro commit válido vence contra envio. Estado incompatível, inclusive intenção antiga após `SHIPPED`, responde 409 `ORDER_CANCELLATION_CONFLICT` sem decisão parcial. Retorna 202/no-store com `localDecisionConfirmed=true` e `completed=false`; replay recupera a mesma identidade sem nova causa/audit. GET do recurso original reflete a decisão. Nenhum endpoint administrativo é criado.

Payment permanece `APPROVED`; Refund, estoque, Notification e Completion não são executados. Nenhum provider é chamado sob lock. Rejeição de pagamento `PENDING_PAYMENT→CANCELLED/REJECTED` é causa distinta, preservada sem processo Cancellation do cliente pago. Ver [contrato](../03-architecture/cancellation-contract.md).


### Boundary interno de estoque — Sprint 14

`CatalogCancellationCompensationApi.compensateCancellation(orderId,cancellationId)` não é rota HTTP. Retorna comprovantes persistidos `CatalogInventoryMovement`; nenhum parâmetro autoritativo de quantidade/variante/ator é aceito. Valida causa Order confirmada e reserva/vendas originais, coordena lock Order antes dos estoques e compensa cada venda uma única vez. Causa inválida/incompatível falha sem efeito; replay retorna o mesmo resultado. API genérica administrativa continua negando os tipos protegidos. [Contrato e limites](../03-architecture/causal-stock-contract.md#sprint-14--boundary-interno-de-compensação-de-cancellation).


### Lifecycle interno de password recovery — Sprint15

`PasswordRecoveryRepository` fornece somente domínio/persistência isolados de emissão/rotação, metadata de intenção, consulta de snapshot e consumo local. **Não cria rota HTTP, envio de e-mail, reset ou revogação de sessões.** Status internos não são respostas públicas neutras; snapshot OPEN não autoriza reset. Recibo em retry não contém código e não recupera plaintext do hash. [Contrato de segurança e transação](../03-architecture/password-recovery-lifecycle.md). Endpoints/integrações permanecem nas Tasks próprias e sujeitos a IP/provider/gates.
