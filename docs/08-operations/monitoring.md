# Monitoramento e alertas

## Estado

`DESIGNED / PARTIALLY IMPLEMENTED / NOT OPERATIONALLY VALIDATED`.

NFR-007 exige detecção de trabalho financeiro envelhecido, ação/reconciliação necessária, workers sem saúde e falhas de outbox/inbox/DLQ/lease. PEND-OPS-001 mantém thresholds e seleção final de sinais pendentes de medição real.

## Sinais implementados encontrados

| Sinal | Local | Estado/limite |
|---|---|---|
| `spacefit.storefront.home.cache{result=hit|miss}` | `StorefrontContentMetrics` | contador implementado |
| `spacefit.storefront.home.composition{preview=...}` | `StorefrontContentMetrics` | timer implementado |
| `spacefit.storefront.catalog.reference.invalid` | `StorefrontContentMetrics` | contador implementado |
| `spacefit.storefront.media.storage.failure{operation=...}` | `StorefrontContentMetrics` | contador implementado |
| mensagens visíveis na Payment DLQ | `infra/aws/spacefit-messaging.yaml` | alarme CloudWatch definido; notificação depende de `PaymentAlarmTopicArn` no deploy |

Quando não existe outro `MeterRegistry`, a configuração do Storefront usa `SimpleMeterRegistry`. Isso permite registrar métricas no processo, mas não comprova exportação, scraping, persistência ou alerta. Não foi encontrado Spring Boot Actuator no inventário da Phase 9.

## Sinais obrigatórios ainda não comprovados

| Área | Estado necessário | Situação atual |
|---|---|---|
| Refund/Attempts | idade, estado ambíguo, ação necessária, reconciliação, saldo comprometido | NOT IMPLEMENTED |
| Cancellation/Return/Completion | processos parados e efeitos obrigatórios pendentes | NOT IMPLEMENTED |
| outbox/inbox | backlog, idade, falha/retry e duplicação | capacidade existe parcialmente; cobertura operacional não validada |
| workers/leases | heartbeat/saúde, lease expirado, processamento parado | não comprovado como monitorado |
| DLQs | backlog e redrive seguro para cada fluxo | Payment tem alarme definido; notificação/redrive não validados |
| banco/host | disponibilidade, disco, memória, CPU, conexões, locks e backup lag/failure | DESIGNED em arquitetura de produção; não comprovado como provisionado |
| disponibilidade externa | verificação do endpoint pela solução aprovada | UptimeRobot consta no desenho; configuração não comprovada |
| segurança | falhas de autenticação/autorização e eventos relevantes sem PII/secrets | logs/auditoria existem em partes; política operacional não validada |

## Política de alertas

- o alerta deve apontar para estado persistido/reconciliável e para o runbook aplicável;
- nenhum alerta autoriza retry financeiro automático ou alteração manual de estado;
- thresholds devem vir de operação medida, contrato do provider, capacidade e modelo de ameaças;
- alertas devem distinguir falha técnica, recusa comercial, pendência esperada e ambiguidade financeira;
- ausência de evento/webhook não prova ausência de efeito externo;
- a notificação de alerta precisa ser testada de ponta a ponta, não apenas declarada em IaC.

## Parâmetros pendentes

Valores de idade, frequência, janela, taxa, volume, disponibilidade e capacidade permanecem `PENDING` por PEND-OPS-001. O documento de arquitetura pode conter sugestões ou valores de cenário; eles não se tornam thresholds operacionais aprovados por repetição aqui.
