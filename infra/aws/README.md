# Space Fit — AWS Messaging

O template `spacefit-messaging.yaml` provisiona somente os recursos permitidos pelo projeto:

- um SNS Standard Topic para eventos de negócio;
- uma SQS Standard Queue e uma DLQ para o consumidor Customer;
- uma SQS Standard Queue e uma DLQ para o consumidor Identity;
- uma SQS Standard Queue e uma DLQ para o consumidor Reporting;
- uma SQS Standard Queue e uma DLQ para o consumidor Payment;
- subscriptions com raw delivery e filtros por `eventType`;
- criptografia em repouso: chave gerenciada `alias/aws/sns` no tópico e SSE gerenciada pelo SQS nas filas.

## Deploy de desenvolvimento

```powershell
aws cloudformation deploy `
  --stack-name dev-spacefit-messaging `
  --template-file infra/aws/spacefit-messaging.yaml `
  --parameter-overrides Environment=dev
```

Depois do deploy, use os outputs da stack:

```text
SPRING_PROFILES_ACTIVE=aws
AWS_REGION=<região da stack>
SPACEFIT_MESSAGING_TOPIC_ARN=<TopicArn>
SPACEFIT_MESSAGING_QUEUE_URLS=<CustomerRegistrationQueueUrl>,<IdentityRegistrationQueueUrl>,<PaymentProcessingQueueUrl>
```

Enquanto o módulo Reporting não estiver implementado, não adicione `ReportingQueueUrl` a
`SPACEFIT_MESSAGING_QUEUE_URLS`. A subscription continuará armazenando de forma durável os eventos
`StockChanged`, `ProductCreated`, `ProductActivated` e `ProductDeactivated` para o futuro consumidor.

A credencial é resolvida pela cadeia padrão do AWS SDK. Não grave access key ou secret no repositório.

A identidade usada pela aplicação precisa apenas de `sns:Publish` no tópico e `sqs:ReceiveMessage`,
`sqs:DeleteMessage` e `sqs:GetQueueAttributes` nas filas que o processo realmente consome, incluindo
`PaymentProcessingQueueArn` quando Payment estiver ativo. A
role/usuário da aplicação não é criada pelo template para não acoplar a infraestrutura ao ambiente.

O profile local não requer AWS: ele persiste no mesmo outbox e entrega aos mesmos handlers por transporte local.

## Checkout Transparente

O template define `PaymentProcessingQueue` e `PaymentProcessingDlq`, com cinco recebimentos antes do redrive, além da subscription raw delivery filtrada por `eventType=payment.attempt-requested`. Use `PaymentProcessingQueueUrl` no mesmo `SPACEFIT_MESSAGING_QUEUE_URLS` consumido pelo poller AWS; a aplicação não lê `SPACEFIT_PAYMENT_PROCESSING_QUEUE_URL`. A role da aplicação precisa de permissões SQS sobre `PaymentProcessingQueueArn`, além das permissões do tópico. Mensagens na DLQ representam falhas técnicas; recusa comercial é estado de Payment, não uma mensagem para DLQ. Ver [`docs/architecture/MESSAGING.md`](../../docs/architecture/MESSAGING.md).

`PaymentProcessingDlqAlarm` monitora mensagens visíveis na DLQ. Para receber notificações, informe um tópico SNS operacional existente no parâmetro opcional `PaymentAlarmTopicArn` durante o deploy e permita que o CloudWatch publique nele. Sem esse parâmetro, o alarme continua visível no CloudWatch, mas não envia notificações.

## Recuperação de Payment

A aplicação varre tentativas Mercado Pago pendentes mesmo sem entrega SQS. Uma tentativa `QUEUED` nunca iniciada pode ser processada com o mesmo `attemptId`; se a instrução cifrada expirou antes do primeiro POST, a tentativa encerra com `EXPIRED` sem cobrança. Em `PROCESSING` ou `RETRYABLE_ERROR`, o worker consulta a Orders API pela `external_reference=attemptId` antes de qualquer nova cobrança. Em `PENDING_PROVIDER`, consulta o ID da order e só aplica `EXPIRED` quando o Mercado Pago confirma esse estado. Consulta vazia ou falha mantém a tentativa pendente, com lease e backoff no banco.

Quando o alarme da DLQ disparar, identifique `attemptId` e `paymentId` da mensagem e confira o estado em `payment.payment_attempt`, incluindo `recovery_attempts`, `recovery_next_at` e `external_order_id`. Verifique o estado da order no Mercado Pago e os logs de reconciliação antes do redrive. Mensagens cuja tentativa já terminou são idempotentes. Para `QUEUED` ainda válida, corrija a causa da falha e faça redrive controlado da DLQ para `PaymentProcessingQueue`; se a instrução expirou, o cliente precisa iniciar uma nova tentativa. Para `PROCESSING` ou `RETRYABLE_ERROR` sem order localizada, não conclua que não houve cobrança e não crie outra tentativa sem investigação. A DLQ não cancela nem rejeita Payment automaticamente.
