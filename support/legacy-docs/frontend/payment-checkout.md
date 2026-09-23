# Storefront — Checkout Transparente assíncrono

> **Classificação documental:** LEGACY / CONFLICTING. Este contrato preserva o desenho anterior do checkout e contém premissas de frete e fulfillment que não representam a baseline aprovada na Phase 6. Consulte FR-001–003, BR-001–004/024, ADR-001, ADR-005 e `docs/09-management/conflicts.md`.

## 1. Objetivo

Especificar a experiência e os contratos frontend do Checkout Transparente. O storefront cria o pedido, coleta/tokeniza o meio de pagamento, solicita uma PaymentAttempt assíncrona e acompanha o estado sem bloquear a aplicação.

Os contratos TypeScript em `code/front/packages/contracts/src/checkout` refletem os DTOs Java.
O storefront expõe `/sacola` (também `/checkout`) para revisar a seleção e criar o pedido,
e `/pedidos/{orderId}` para acompanhar o pagamento. O cliente tipado fica em
`code/front/packages/api-client/src/checkout`.

O request de checkout não escolhe o provider. O frontend só monta MercadoPago.js quando a
Order informa `MERCADO_PAGO` e a variável pública `VITE_MERCADO_PAGO_PUBLIC_KEY` está presente.
O backend ainda seleciona FAKE enquanto `MercadoPagoCheckoutAvailability` não for implementado;
este incremento prepara o fluxo de cartão para quando essa disponibilidade for habilitada.
Na página do pedido, o Card Payment Brick tokeniza crédito ou débito, e Pix permanece separado.

## 2. Princípios

- `cartItemIds` é a seleção transitória de linhas; o backend é autoridade de variante, quantidade, preço, desconto, frete, total, moeda e estado;
- item desmarcado não é cotado, reservado ou enviado à Order e permanece no carrinho sucessor;
- o checkout síncrono termina depois de criar Order, reserva e Payment PENDING;
- cada solicitação de pagamento recebe `clientRequestId` UUID;
- a tentativa retorna `202 Accepted`; o navegador não espera a chamada ao Mercado Pago;
- cartão é tokenizado por `MercadoPago.js` com Public Key;
- PAN, validade e CVV nunca entram em React state global, API SPACE-FIT, analytics, logs ou Web Storage;
- webhook e reconciliação server-to-server são autoridade do resultado;
- refresh ou navegação não podem criar cobrança duplicada.

## 3. Fluxo de telas

### 3.1 Checkout

1. revisar itens, endereço e entrega;
2. enviar `POST /api/v1/checkout` sem escolher provider;
3. guardar somente `orderId` e a rota retornada;
4. no acompanhamento, usar FAKE ou escolher Pix/cartão quando a Order informar Mercado Pago;
5. cartão: Card Payment Brick tokeniza e envia tentativa;
6. Pix: enviar tentativa sem dados de cartão;
7. receber `202` e continuar o polling do pedido.

Não guardar token nem payload do pagamento em URL, history state persistente, localStorage ou sessionStorage.
O Card Payment Brick é carregado sob demanda via `https://sdk.mercadopago.com/js/v2` e
desmontado ao sair da opção de cartão. O callback só envia token, método, parcelas e e-mail
ao endpoint allowlisted da Order; ignora PAN, CVV, documento e valor retornados pelo Brick.
O valor é sempre o da Order. Falha HTTP reaproveita o mesmo `clientRequestId`, e uma tentativa
terminal usa novo ID e novo token.

### 3.2 Processamento

| Estado | UI | Ação |
|---|---|---|
| `QUEUED` | “Pagamento recebido. Preparando processamento…” | polling |
| `PROCESSING` | “Processando com segurança…” | polling; não permitir novo submit |
| `RETRYABLE_ERROR` | “Ainda estamos processando…” | polling; não mostrar recusa |
| `PENDING_PROVIDER` cartão | “Pagamento em análise” | polling |
| `PENDING_PROVIDER` Pix | QR Code, copia-e-cola e expiração | polling + copiar |
| `APPROVED` | confirmação do pedido | encerrar polling |
| `REJECTED` | motivo amigável allowlisted | oferecer nova tentativa |
| `CANCELLED`/Order cancelada | estado terminal | voltar à loja |

O usuário pode fechar a página e retomar pelo detalhe do pedido. A UI nunca deduz aprovação por retorno do SDK, QR exibido ou timeout.

## 4. Contratos esperados

### Criar checkout

```ts
type CreateCheckoutRequest = {
  requestId: string;
  cartVersion: number;
  cartItemIds: string[];
  fulfillmentType: 'DELIVERY' | 'PICKUP';
  addressId: string | null;
};

type CheckoutResponse = {
  orderId: string;
  orderNumber: string;
  customerId: string;
  paymentId: string;
  reservationId: string;
  subtotal: number;
  deliveryFee: number;
  total: number;
  fulfillmentType: 'DELIVERY' | 'PICKUP';
  status: 'PENDING_PAYMENT';
};
```

`cartItemIds` deve ser não vazio e sem duplicatas. Não persistir checkbox no backend. O frontend
não envia `customerId`, `productVariantId`, `quantity`, `unitPrice`, `cost`, `subtotal`,
`discount`, `deliveryFee`, `total`, `orderStatus`, `paymentStatus` ou `availability`.
O request de checkout (IDs, versão do carrinho e entrega, sem dados financeiros) é mantido em
`sessionStorage` enquanto a resposta do POST estiver incerta. A tela oferece "Retomar pedido"
após refresh e reutiliza o mesmo `requestId`. Após a resposta confirmada, só o
`orderId` entra na rota de acompanhamento. O subtotal exibido antes do POST é uma
estimativa, e o frontend não inventa taxa de entrega.

### Criar tentativa

```ts
type CardAttemptRequest = {
  clientRequestId: string;
  method: 'CREDIT_CARD' | 'DEBIT_CARD';
  cardToken: string;
  paymentMethodId: string;
  installments: number;
  payer: {
    email: string;
  };
};

type PixAttemptRequest = {
  clientRequestId: string;
  method: 'PIX';
  payer: {
    email: string;
  };
};

type FakeAttemptRequest = {
  clientRequestId: string;
  method: 'FAKE';
};

type PaymentAttemptAcceptedResponse = {
  orderId: string;
  paymentId: string;
  attemptId: string;
  status: 'QUEUED';
  statusUrl: string;
};
```

`POST /api/v1/orders/{orderId}/payment-attempts` devolve a mesma tentativa quando o mesmo `clientRequestId` é reenviado.
O backend rejeita campos extras, inclusive amount, status, issuerId e identificação do pagador.
O método deve corresponder ao provider escolhido pelo backend para o Payment do pedido.

### Consultar pedido/pagamento

```ts
type PaymentAttemptView = {
  attemptId: string;
  method: 'CREDIT_CARD' | 'DEBIT_CARD' | 'PIX' | 'FAKE';
  status:
    | 'QUEUED'
    | 'PROCESSING'
    | 'PENDING_PROVIDER'
    | 'APPROVED'
    | 'REJECTED'
    | 'RETRYABLE_ERROR'
    | 'CANCELLED';
  failureCode?: string;
  expiresAt?: string;
  pix?: {
    qrCodeBase64?: string;
    copyAndPaste: string;
  };
  lastUpdatedAt: string;
};
```

`GET /api/v1/orders/{orderId}` devolve `orderId`, `orderNumber`, `orderStatus`,
`total`, `currency`, `paymentId`, `paymentStatus` e `attempt` (nulo antes da primeira
tentativa). A projeção Pix só aparece para a tentativa Pix pendente e válida.
Ambas as rotas exigem sessão e permissão própria; o pedido é buscado por `orderId`
e pelo customer da sessão. Respostas usam `Cache-Control: no-store`.

`failureCode` é allowlisted e convertido em mensagem amigável por view model. Nunca renderizar mensagem crua do provider.

## 5. Tokenização de cartão

- carregar o SDK somente na etapa de pagamento;
- consultar a disponibilidade do provider e a Public Key expostas pelo backend; inicializar o SDK somente quando Mercado Pago estiver disponível;
- usar os campos seguros suportados pelo SDK;
- tokenizar apenas no submit e manter token em variável local pelo menor tempo possível;
- limpar campos e referência ao token depois do `202` ou erro;
- gerar novo token para nova tentativa terminal;
- impedir duplo clique, mas reutilizar o mesmo `clientRequestId` se a resposta HTTP for perdida.

Erro do SDK antes da criação do token permanece no frontend e não cria PaymentAttempt.

## 6. Polling

- iniciar após `202` usando `statusUrl`;
- backoff sugerido: 1s, 2s, 3s e depois 5s, com jitter;
- respeitar `Retry-After` quando enviado;
- pausar ou reduzir frequência quando a aba estiver oculta e consultar imediatamente ao voltar;
- cancelar requests anteriores com AbortController;
- encerrar em estado terminal;
- para Pix pendente, manter polling menos frequente até expiração;
- após limite de UX, mostrar “continuaremos processando” e permitir retomar, sem declarar falha.

Polling duplicado em duas abas é somente leitura e não pode gerar nova tentativa.

Na implementação da página `/pedidos/{orderId}`, o `statusUrl` corresponde ao GET tipado
do próprio pedido. As consultas são sequenciais, com intervalos de 1, 2, 3 e depois 5
segundos (5 segundos para Pix pendente). A aba oculta cancela a consulta atual e pausa o
agendamento; ao voltar, consulta imediatamente. O polling para quando a Order chega a
`PAID` ou `CANCELLED`. Se o Pix ultrapassar o prazo mostrado, a página oculta o código
e aguarda o estado definitivo do servidor, sem inferir aprovação ou recusa pelo relógio.
Falhas de consulta preservam o último estado e oferecem atualização manual.

## 7. Retry comercial

Nova tentativa só aparece quando a anterior estiver terminal ou o backend autorizar retry. Ao tentar novamente:

- gerar novo `clientRequestId`;
- cartão: gerar novo token;
- Pix: solicitar nova tentativa apenas quando a anterior expirar/cancelar ou a política permitir;
- nunca reutilizar QR/token vencido;
- preservar Order e Payment; somente PaymentAttempt muda.

O storefront oferece nova tentativa quando a última tentativa está `REJECTED` ou
`CANCELLED`, com Order `PENDING_PAYMENT` e Payment `PENDING`. O `clientRequestId`
fica associado no `sessionStorage` ao ID da tentativa anterior observada. Se o POST
tiver resposta incerta e a Order ainda mostrar essa tentativa anterior, o mesmo ID é
reutilizado; após a nova tentativa aparecer e terminar, outro ID é gerado. O polling
não apaga IDs de requisições em andamento. Uma nova tentativa de cartão remonta o
Brick e exige tokenização nova. Expiração local do Pix não habilita retry até a
tentativa ser encerrada pelo backend. Antes de cada POST, o storefront consulta a
Order novamente e não envia se outra aba já iniciou uma tentativa ou se o pedido
deixou de estar pendente. O backend continua sendo a autoridade final para aceitar
ou rejeitar a transição.

## 8. Segurança, privacidade e acessibilidade

- CSP permite apenas os domínios necessários do Mercado Pago;
- Access Token e webhook secret nunca usam prefixo `VITE_` nem chegam ao bundle;
- não registrar body de tentativa, token, CPF, e-mail ou QR copia-e-cola;
- mascarar identificação em revisão;
- mensagens de status usam região `aria-live=polite`;
- erros de campo usam associação label/description;
- QR Code sempre possui alternativa copia-e-cola e botão com feedback;
- foco vai para o título do novo estado após transição relevante;
- não usar apenas cor para aprovado, pendente ou recusado.

## 9. Resiliência e testes

- duplo clique cria uma tentativa;
- timeout do POST e retry com mesmo clientRequestId retornam a mesma tentativa;
- refresh durante QUEUED/PROCESSING retoma pelo Order;
- webhook pode aprovar antes do primeiro polling;
- worker e webhook fora de ordem não fazem a UI regredir;
- RETRYABLE_ERROR não aparece como cartão recusado;
- Pix sem QR inicial continua em processamento;
- Pix expirado não aparece como aprovado;
- nova tentativa usa novo token/clientRequestId;
- nenhuma captura de analytics contém dados de pagamento;
- teclado e leitor de tela cobrem seleção, submit, estados e cópia Pix.

## 10. Componentes e responsabilidades

- `CheckoutPage`: revisão, endereço, método e criação do Order;
- `MercadoPagoCardForm`: integração isolada com SDK e tokenização;
- `PaymentAttemptController`/hook: clientRequestId, submit único e `202`;
- `PaymentStatusPoller`: backoff, visibility e cancelamento;
- `PixInstructions`: QR, copia-e-cola, expiração e acessibilidade;
- `PaymentStatusPanel`: estados e mensagens allowlisted;
- `OrderConfirmationPage`: fonte de verdade baseada no GET Order.

Componentes não chamam `fetch` diretamente; usam cliente tipado em `@space-fit/api-client` e contratos em `@space-fit/contracts`.
