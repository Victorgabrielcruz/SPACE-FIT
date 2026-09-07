# Space Fit — AWS Messaging

O template `spacefit-messaging.yaml` provisiona somente os recursos permitidos pelo projeto:

- um SNS Standard Topic para eventos de negócio;
- uma SQS Standard Queue e uma DLQ para o consumidor Customer;
- uma SQS Standard Queue e uma DLQ para o consumidor Identity;
- uma SQS Standard Queue e uma DLQ para o consumidor Reporting;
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
SPACEFIT_MESSAGING_QUEUE_URLS=<CustomerRegistrationQueueUrl>,<IdentityRegistrationQueueUrl>
```

Enquanto o módulo Reporting não estiver implementado, não adicione `ReportingQueueUrl` a
`SPACEFIT_MESSAGING_QUEUE_URLS`. A subscription continuará armazenando de forma durável os eventos
`StockChanged`, `ProductCreated`, `ProductActivated` e `ProductDeactivated` para o futuro consumidor.

A credencial é resolvida pela cadeia padrão do AWS SDK. Não grave access key ou secret no repositório.

A identidade usada pela aplicação precisa apenas de `sns:Publish` no tópico e `sqs:ReceiveMessage`,
`sqs:DeleteMessage` e `sqs:GetQueueAttributes` nas filas que o processo realmente consome. A
role/usuário da aplicação não é criada pelo template para não acoplar a infraestrutura ao ambiente.

O profile local não requer AWS: ele persiste no mesmo outbox e entrega aos mesmos handlers por transporte local.

## Checkout Transparente

A especificação de Payment requer uma SQS Standard e DLQ adicionais para o consumer `payment-processing`, com filtro `eventType=payment.attempt-requested`. O template atual ainda não provisiona esses recursos; Mercado Pago não deve ser habilitado no profile `aws` até o template, outputs, IAM e `SPACEFIT_PAYMENT_PROCESSING_QUEUE_URL` serem implementados conforme [`docs/architecture/MESSAGING.md`](../../docs/architecture/MESSAGING.md).
