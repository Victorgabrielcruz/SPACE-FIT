# SPACE FIT Frontend Foundation

Base técnica do frontend da SPACE FIT. Este workspace contém somente configuração, contratos públicos do backend, infraestrutura de autenticação e clientes HTTP tipados.

## Aplicações

- `apps/storefront`: aplicação pública, porta local `5173`.
- `apps/admin`: aplicação administrativa, porta local `5174`.

A storefront oferece `/sacola` e `/pedidos/{orderId}` para checkout e acompanhamento.

## Pacotes

- `@space-fit/contracts`: tipos derivados exclusivamente dos DTOs públicos Java em pastas `api`.
- `@space-fit/api-client`: Fetch API, erros, timeout, cookies, correlation ID, CSRF e clientes de endpoints.
- `@space-fit/auth`: verificações puras de roles e permissions, sem React.
- `@space-fit/config`: configuração comum, inclusive proxy do Vite.
- `@space-fit/design-tokens`: espaço reservado, sem tokens implementados.
- `@space-fit/ui`: espaço reservado, sem componentes implementados.

## Configuração

Copie `.env.example` para `.env` quando precisar alterar o destino do proxy:

```dotenv
VITE_BACKEND_URL=http://localhost:8080
VITE_MERCADO_PAGO_PUBLIC_KEY=
```

O navegador utiliza `/api/v1` por padrão. Durante o desenvolvimento, os dois servidores Vite encaminham `/api` ao backend configurado.

`VITE_MERCADO_PAGO_PUBLIC_KEY` é uma credencial pública usada apenas pelo `MercadoPago.js` no storefront. Access Token e webhook secret nunca podem usar prefixo `VITE_` ou entrar no bundle.
O Card Payment Brick é carregado somente para Orders com provider `MERCADO_PAGO`; a chave
pública sozinha não ativa esse provider no backend.

## HTTP, sessão e CSRF

`createSpaceFitApiClient()` cria um cliente independente de React. Todas as chamadas usam `credentials: "include"` e `Accept: application/json`. `Content-Type` só é enviado quando existe body.

Antes de `POST`, `PUT`, `PATCH` ou `DELETE`, o cliente busca `GET /api/v1/auth/csrf` quando ainda não possui um token em memória e usa o `headerName` retornado. O token nunca é salvo em `localStorage`. Mutações não são repetidas automaticamente. Login invalida o token CSRF anterior e logout bem-sucedido limpa tanto o token quanto a sessão mantida pelo cliente.

O cliente não registra requests ou responses e, portanto, não expõe senha, cookies, CSRF, dados pessoais ou credenciais em logs.

## Contratos numéricos e temporais

- Java `UUID` → TypeScript `string`.
- Java `Instant` → string ISO-8601 com offset, normalmente UTC.
- Java `LocalDateTime` → string ISO-8601 sem offset.
- Java `BigDecimal` → `number`, acompanhando a serialização JSON numérica atual do Jackson.
- Coleções paginadas → `PageResponse<T>`.

## Endpoints mapeados

### Autenticação

- `GET /auth/csrf`
- `POST /auth/register`
- `GET /auth/registrations/{userId}`
- `POST /auth/login`
- `POST /auth/logout`
- `GET /auth/session`

### Catálogo público

- `GET /categories`
- `GET /categories/tree`
- `GET /categories/{categoryId}`
- `GET /products`
- `GET /products/{productId}`

### Autoatendimento do cliente

- `GET|PUT /customers/me`
- `GET|POST /customers/me/addresses`
- `GET|PUT|DELETE /customers/me/addresses/{addressId}`
- `PATCH /customers/me/addresses/{addressId}/primary`

### Administração

- usuários: listagem, detalhe, status e substituição de roles;
- roles e permissions: listagem de roles com suas permissions;
- auditoria: pesquisa paginada com os filtros reais do Controller;
- clientes: listagem paginada e detalhe;
- categorias: listagem, árvore, detalhe, criação, atualização, movimentação e status;
- produtos: pesquisa, detalhe, criação, atualização, status e destaque;
- variantes: criação, atualização, status e busca por SKU;
- imagens: listagem, inclusão, atualização, ordenação, imagem principal e remoção;
- estoque: posição, estoque baixo, movimentações, ajustes e estoque mínimo;
- etiquetas: geração, consultas, status e dados de impressão.

Não existem clientes para Cart, Order, Payment, Sales, Reporting ou Notification porque ainda não há DTOs e Controllers públicos desses módulos no backend.

O contrato anterior do Checkout Transparente assíncrono foi preservado como material legado em [`payment-checkout.md`](../../support/legacy-docs/frontend/payment-checkout.md). Ele não substitui a baseline atual de requisitos e ADRs. Quando contratos aprovados forem implementados, adicionar tipos a `@space-fit/contracts` e clientes versionados a `@space-fit/api-client`; componentes não devem chamar `fetch` diretamente.

## Google Stitch

Nenhuma UI foi implementada intencionalmente nesta etapa. Storefront e administração pertencem a projetos distintos no Google Stitch.

O código exportado do Stitch será tratado como base visual. Telas e componentes deverão ser adaptados à arquitetura deste workspace, nunca copiados cegamente. Os componentes visuais deverão consumir os clientes e contratos já preparados; não se deve colocar `fetch` diretamente em componentes importados.

A integração futura não deve alterar contratos reais para acomodar dados fictícios produzidos pelo Stitch. Divergências devem ser resolvidas adaptando view models e componentes ao backend existente.

## Comandos

```bash
pnpm dev:storefront
pnpm dev:admin
pnpm build
pnpm typecheck
pnpm lint
pnpm format
pnpm test
```
