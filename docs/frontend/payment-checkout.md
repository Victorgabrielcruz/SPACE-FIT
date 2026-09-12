# Storefront — Checkout Transparente assíncrono

## 1. Objetivo

Especificar a experiência e os contratos frontend do Checkout Transparente. O storefront cria o pedido, coleta/tokeniza o meio de pagamento, solicita uma PaymentAttempt assíncrona e acompanha o estado sem bloquear a aplicação.

Esta é uma especificação; os contratos TypeScript serão derivados dos DTOs Java quando o backend for implementado.

Mercado Pago faz parte da implementação planejada. Sem configuração completa, o backend usa FAKE e o storefront não oferece cartão/Pix; com configuração válida, o backend seleciona Mercado Pago automaticamente. O request de checkout não escolhe o provider.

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
2. quando Mercado Pago estiver configurado, escolher `CREDIT_CARD` ou `PIX`; enquanto não estiver, seguir com FAKE;
3. enviar `POST /api/v1/checkout`;
4. guardar somente `orderId` e a rota retornada;
5. cartão: tokenizar e enviar tentativa;
6. Pix: enviar tentativa sem dados de cartão;
7. receber `202` e navegar para o acompanhamento do pedido.

Não guardar token nem payload do pagamento em URL, history state persistente, localStorage ou sessionStorage.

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
type CheckoutRequest = {
  cartVersion: number;
  cartItemIds: string[];
  fulfillmentType: 'DELIVERY' | 'PICKUP';
  addressId?: string;
};

type CheckoutResponse = {
  orderId: string;
  orderNumber: string;
  paymentId: string;
  orderStatus: 'PENDING_PAYMENT';
  paymentStatus: 'PENDING';
  total: number;
  currency: 'BRL';
};
```

`cartItemIds` deve ser não vazio e sem duplicatas. Não persistir checkbox no backend. O frontend
não envia `customerId`, `productVariantId`, `quantity`, `unitPrice`, `cost`, `subtotal`,
`discount`, `deliveryFee`, `total`, `orderStatus`, `paymentStatus` ou `availability`.

### Criar tentativa

```ts
type CardAttemptRequest = {
  clientRequestId: string;
  method: 'CREDIT_CARD';
  cardToken: string;
  paymentMethodId: string;
  issuerId?: string;
  installments: number;
  payer: {
    email: string;
    identificationType: 'CPF';
    identificationNumber: string;
  };
};

type PixAttemptRequest = {
  clientRequestId: string;
  method: 'PIX';
  payer: {
    email: string;
    identificationType: 'CPF';
    identificationNumber: string;
  };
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

### Consultar pedido/pagamento

```ts
type PaymentAttemptView = {
  attemptId: string;
  method: 'CREDIT_CARD' | 'PIX' | 'FAKE';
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

## 7. Retry comercial

Nova tentativa só aparece quando a anterior estiver terminal ou o backend autorizar retry. Ao tentar novamente:

- gerar novo `clientRequestId`;
- cartão: gerar novo token;
- Pix: solicitar nova tentativa apenas quando a anterior expirar/cancelar ou a política permitir;
- nunca reutilizar QR/token vencido;
- preservar Order e Payment; somente PaymentAttempt muda.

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
