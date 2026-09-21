# Payment — validação de segurança e resiliência

> **Classificação documental:** EVIDENCE / HISTORICAL. Os resultados abaixo pertencem à versão e ao ambiente registrados em 13/09/2026; não substituem nova execução nem a SEC-WO-001.

Validação local em 13/09/2026. Nenhuma cobrança real, webhook externo ou recurso AWS foi acionado.

| Caminho | Evidência local | Resultado |
|---|---|---|
| Checkout → Payment PENDING → tentativa FAKE → mensagem local → Payment APPROVED → Order PAID | `OrderPaymentEndToEndIntegrationTest` com PostgreSQL/Testcontainers | Passou; replay da mesma solicitação e da mensagem não duplicou a tentativa nem o consumo da reserva; acesso por outro customer foi negado. |
| Tentativa, outbox, instrução efêmera e concorrência | `PaymentAttemptQueueIntegrationTest`, `PaymentAttemptLocalHandlerIntegrationTest`, testes de persistência/cifra | Passou na suíte focada. |
| Webhook, consulta autenticada à Orders API, duplicatas e divergências | Testes de controller, lookup e reconciliação | Passou na suíte focada; o payload da notificação não decide o resultado. |
| Timeout, expiração e recuperação após perda de mensagem | `PaymentAttemptRecoveryIntegrationTest` | Passou na suíte focada; expiração local isolada não produz recusa. |
| Contratos e retry do storefront | Vitest, typecheck e lint | 50 testes passaram; typecheck e lint passaram. |

Comando da suíte focada: `mvn -q '-Dtest=com.spacefit.payment.**,com.spacefit.order.**,com.spacefit.sales.**' test`.
Resultado: **126 testes, 0 falhas, 0 erros, 0 ignorados**. O novo teste ponta a ponta
também passou isoladamente.

Na revalidação do rollout em 13/09/2026, `MercadoPagoConfigurationTest`,
`OrderPaymentEndToEndIntegrationTest`, `PaymentAttemptRecoveryIntegrationTest` e
`PixQueuedProcessingIntegrationTest` somaram **10 testes, 0 falhas, 0 erros e 0
ignorados**. O teste de configuração confirma o fallback FAKE com propriedades
ausentes, parciais ou completas sem `MercadoPagoCheckoutAvailability`; o teste com
marcador registrado prova apenas a seleção condicional em teste, não a ativação
em runtime. O [runbook](../../../docs/08-operations/payment-rollout.md) mantém Mercado Pago como **NO-GO** até
validar o fluxo completo em staging com webhook público, fila/DLQ e credenciais
de teste. `git diff --check` também passou.

A suíte completa `mvn test` foi iniciada, mas não ficou verde: testes de contexto de
Cart, Catalog, Customer e Identity falharam ao iniciar porque a tabela
`event_publication` não existia nesses contextos. A execução foi encerrada após o
Surefire não finalizar o processo de teste. Esses erros ficam fora da suíte focada
acima e precisam de correção própria antes de usar a suíte geral como gate de release.

Permanecem **sem validação operacional**: entrega real SNS/SQS, redrive da DLQ e
notificação do alarme, webhook público e cobrança Mercado Pago em sandbox/produção,
rotação de credenciais e recuperação após queda real do processo. O template AWS
define fila, DLQ, redrive, filtro SNS, policy restrita por origem e alarme; a
ferramenta `cfn-lint` não está instalada neste ambiente. O alarme da DLQ só envia
notificação quando `PaymentAlarmTopicArn` é informado na implantação.
