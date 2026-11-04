# Monitoramento e alertas

## Estado

`DESIGNED / PARTIALLY IMPLEMENTED / NOT OPERATIONALLY VALIDATED`.

Catálogo documental de [TASK-OPERATIONS-READINESS-001](../09-management/implementation/epics/EPIC-OPERATIONS-READINESS/tasks/TASK-OPERATIONS-READINESS-001-define-operational-signals-and-ownership.md), verificado na Sprint 11 em 2026-11-04. Autoridade: [Phase 6 §8](../09-management/decisions/phase-6-decision-register.md), NFR-004–010/013, ADR-002/004/006/007 e [matriz canônica de publicações](../03-architecture/event-publication-decisions.md). Define inventário/processo dentro de decisões aprovadas; não aprova novos valores, pessoas, canais, permissões ou SLOs.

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

## Catálogo por fluxo, fonte e lacuna

**Como ler:** IMPLEMENTED significa código/fonte local encontrado; CONSULTÁVEL significa que há estado persistido a partir do qual um sinal pode ser derivado, sem exporter/dashboard comprovado; GAP significa capacidade ou prova operacional ausente; TEMPLATE significa somente IaC. Nenhuma linha abaixo afirma monitoramento implantado. Sinais esperados são critérios derivados dos requisitos, não nomes de métricas novas já emitidas.

O responsável funcional de triagem, investigação, autorização de replay quando permitido e verificação é **Owner / Technical Operator**, papel já aprovado na matriz. Produtor e consumidor mantêm a responsabilidade técnica por seu estado e efeito; o operador não ganha novas permissões de domínio. Pessoas, substituição, canal, horário, tempo de resposta e destino de alerta: **GAP / PENDING**. Não há plantão ou SLA estabelecido por este catálogo.

| Fluxo | Sinal necessário / fonte autoritativa | Evidência atual e lacuna | Responsabilidade técnica / encaminhamento |
| --- | --- | --- | --- |
| Identity: registro e login | resultados de autenticação/autorização, abuso/negação por operação; User PENDING/FAILED e divergência User × Customer | Auditoria IMPLEMENTED em [AuditLog](../../code/back/spacefit/src/main/java/com/spacefit/identity/domain/audit/AuditLog.java) e [AuditAction](../../code/back/spacefit/src/main/java/com/spacefit/identity/domain/audit/AuditAction.java); listeners Registry novos e reconciliação/drenagem legada existentes. GAP: limiter, cobertura de abuso por operação, taxas/exportação/alertas e correlação completa. [Threat model](../05-security/identity-public-endpoint-threat-model.md), IH002/003/005 e SECURITY-VALIDATION-002 conservam escopo | Identity produz estado/outcome, Customer confirma efeito; operador encaminha suspeita de abuso/acesso indevido à investigação de segurança do runbook |
| Recovery e sessões | emissão/validação/expiração/consumo/reenvio, tentativas negadas, falha parcial no reset e tratamento de sessão; nenhuma indicação pública de existência de conta | GAP: runtime de password recovery e sua instrumentação. Sessão após redução de privilégios tem mitigação local, sem decidir política pós-reset. PEND-TECH-001/002/003 e PEND-SEC-002 permanecem; IH005 não fica concluída instrumentando apenas login | Identity e Notification na fronteira de e-mail; operador encaminha abuso/enumeração/sessão para segurança, sem bypass administrativo |
| Order/Payment | idade e resultado de Attempts; Payment × Order/reserva, falha de progressão após aprovação, replay sem novo efeito | CONSULTÁVEL: [PaymentAttempt](../../code/back/spacefit/src/main/java/com/spacefit/payment/domain/payment/PaymentAttempt.java), listeners internos e auditoria de fulfillment. GAP: consulta operacional agregada, exportação e alertas testados; Payment APPROVED não significa Refund concluído | Payment mantém cobrança/Attempts; Order mantém lifecycle; Catalog mantém reserva. Operador investiga divergências pelo [Payment rollout](payment-rollout.md) |
| Webhook de cobrança | assinatura inválida/replay, recebimento duplicado, idade e retries da inbox, divergência com consulta ao provider | CONSULTÁVEL: [JdbcOrderWebhookInbox](../../code/back/spacefit/src/main/java/com/spacefit/payment/infrastructure/persistence/JdbcOrderWebhookInbox.java), request único, attempts/lease/processed_at. Controller verifica entrada; [reconciliador](../../code/back/spacefit/src/main/java/com/spacefit/payment/application/ReconcileMercadoPagoOrderWebhooks.java) consulta autoridade. GAP: métricas de rejeição/replay/aging, alertas e evidência de provider/staging; inbox de cobrança não prova webhook Refund | Payment mantém autenticidade/consulta; Messaging mantém transporte aplicável. Operador escala efeito de webhook inválido ou ambiguidade financeira; não repete movimento |
| Cancellation | idade da intenção, decisão local ainda não comprovada, efeitos obrigatórios pendentes e divergência com Order | GAP: processo/consumidores ainda nas CANCELLATION-001–004. Fonte esperada: [contrato aprovado](../03-architecture/cancellation-contract.md), Order e referências causais; intenção registrada não comprova cancelamento | Order coordena; Cancellation referencia authorities; operador investiga obrigação parada, sem finalizar por ausência de alerta |
| Refund/Attempt | idade por estado, ação necessária, reconciliação, Attempt ativo/ambíguo, saldo comprometido e evidência externa incompatível | GAP: runtime canônico REFUND-002–007; PEND-TECH-004–006 continuam próprios. [ADR-002](../03-architecture/adr/ADR-002-refund-obligation-ledger-and-concurrency.md) e Phase 6 §2 são autoridades; não mapear erros de cobrança como estados Refund | Refund mantém obrigação/Attempts/allocations; Payment serializa saldo. Operador escala ambiguidade, over-refund ou duplicidade; consulta conservadora, sem retry financeiro automático |
| Return/Exchange | idade da autorização/recebimento/inspeção/resolução, HOLD, quantidades comprometidas, reserva/substituição e entrega pendentes | GAP: runtime e contrato detalhado em RETURN/EXCHANGE; PEND-TECH-007 permanece. Fonte esperada: resolução autoritativa por item e referência de Exchange; contato externo não altera estado | Return mantém inspeção; Exchange mantém substituição; Catalog mantém reserva/saída. Operador encaminha tratamento operacional, sem arbitrar nova resolução |
| Stock Compensation | venda × reversão causal única, retorno vendável × RETURN, Exchange × saída única, duplicação ou divergência de estoque | Ledger legado CONSULTÁVEL; movimentos causais/consumidores nas STOCK-COMPENSATION-001–004 ainda GAP. [ADR-003](../03-architecture/adr/ADR-003-return-exchange-and-stock-semantics.md) distingue reversão e retorno físico; histórico não é apagado para reconciliar | Catalog mantém ledger; Order/Return/Exchange fornecem causas autorizadas. Operador investiga divergência e preserva histórico |
| Completion | processos com predicado obrigatório não comprovado, referência ausente, ambiguidade e divergência selo × estado | Checklist documental existe; runtime COMPLETION-002/003 GAP. [Checklist canônico](../03-architecture/completion-checklists.md): efeitos obrigatórios + intenção de notificação durável/recuperável; aceitação/entrega do provider é diagnóstico separado | Order coordena processos ligados ao pedido; cada capability prova seu resultado. Operador encaminha pendência à authority; métrica não cria selo |
| Registry interno | quantidade/idade de publicações incompletas por listener, repetição/falha e divergência producer × consumer após restart | Registry/listeners IMPLEMENTED para fronteiras documentadas na matriz; exportação/alertas e cobertura global GAP. Fonte: publicações persistidas e estado de negócio, sem presumir SQS/DLQ para evento apenas interno | Produtor/consumidor mantêm emissão/efeito; operador investiga publicação incompleta/reconciliação. CONF-011 e RISK-ARCH-001 OPEN |
| Outbox/inbox externa | backlog/idade, nextAttemptAt, falhas/retry, duplicate suppression, claim/lease expirado e progresso do worker | [OutboxStateService](../../code/back/spacefit/src/main/java/com/spacefit/messaging/infrastructure/dispatch/OutboxStateService.java) CONSULTÁVEL; [OutboxDispatcher](../../code/back/spacefit/src/main/java/com/spacefit/messaging/infrastructure/dispatch/OutboxDispatcher.java) registra eventId/eventType/classe da falha. Claim/lease comum e inbox atômica seguem MESSAGING-RELIABILITY-003; log não comprova saúde | Messaging mantém transporte/estado de entrega; consumidor mantém idempotência de negócio. Operador preserva backlog e autoriza redrive somente após verificação |
| Workers/leases | última execução e progresso útil, falha persistida, claim vencido, trabalho elegível sem progresso | [JdbcPaymentAttemptRecoveryQueue](../../code/back/spacefit/src/main/java/com/spacefit/payment/infrastructure/persistence/JdbcPaymentAttemptRecoveryQueue.java) e inbox de cobrança têm leases/attempts CONSULTÁVEIS; heartbeat/alerta transversal GAP. Expiração não prova que provider não executou; defaults do código não são thresholds aprovados | Payment mantém recovery específico; Messaging mantém infraestrutura comum; operador distingue processo vivo de consumidor progredindo e evita restart/retry cego |
| Filas externas/DLQ | backlog/idade, consumidor sem ACK, mensagem venenosa, redrive e drenagem verificável | [Template AWS](../../infra/aws/spacefit-messaging.yaml) define alarme PaymentProcessingDlqAlarm condicionado a PaymentAlarmTopicArn; [poller](../../code/back/spacefit/src/main/java/com/spacefit/messaging/infrastructure/consumer/AwsSqsMessagePoller.java) registra falha sem ACK. TEMPLATE/LOG, sem provisioning/rota/disparo/recovery provados. Números do template são configuração existente, não aceite de PEND-OPS-001 | Messaging/Infrastructure mantêm fila/alarme; operador investiga causa e idempotência antes de redrive; sem nova fila para Registry |
| Notification/provider | intenção durável pendente, idade/falha/retry/ambiguidade de entrega e referência ao efeito que a originou | GAP: contratos/provider e integração NOTIFICATION-001–005/PEND-TECH-003; canal e-mail aprovado não prova envio. Outbox externa separada do listener Registry interno; entrega não é authority de Completion | Notification mantém intenção/entrega; capability mantém obrigação original. Operador encaminha falha do provider preservando intenção, sem desfazer negócio |
| Host/banco/storage/disponibilidade | disponibilidade HTTP/DB, disco/memória/CPU/conexões/locks, falha de armazenamento, saturação e erro/latência de dependência | Desenho em [arquitetura produtiva](../07-infrastructure/production-architecture.md), sem ambiente validado. Métricas Storefront IMPLEMENTED; exportação, probes, dashboards e rotas GAP. Micrometer core no pom; nenhum Actuator verificado. Ausência de dado deve ser visível, não tratada como zero | Infrastructure mantém recursos; módulos mantêm suas dependências. Operador usa triagem HTTP/banco do runbook; PEND-INFRA-001 preservado |
| Backup/restore | idade do último backup verificável, falha/lag de WAL, restauração exercitada e pendências de reconciliação antes da retomada | GAP: solução/medição/drill e compromissos PEND-OPS-002; [backup/restore](backup-restore.md) define procedimento, não prova execução/RPO/RTO | Infrastructure e authorities de negócio validam restauração; operador mantém pausa e evidência antes de autorizar retomada |

Todos os encaminhamentos acima usam o papel funcional aprovado. Onde a capability não existe, a fonte é esperada e a lacuna é explícita; a Task documental não afirma resolução dos respectivos AC de runtime.

## Triagem e escalonamento sem novos SLAs

Aplicar as classes e condições já aprovadas no [runbook](runbook.md): disponibilidade/infraestrutura, segurança/conta, financeiro ambíguo e recuperação/mensageria. Registrar impacto real e incerteza; não criar escala numérica de severidade nem tempo de resposta nesta Task. O operador recebe o diagnóstico e encaminha ao responsável técnico da linha; se não houver pessoa/canal configurados, registrar **GAP de roteamento**, sem alegar alerta acionável.

Possibilidade de duplicidade/over-refund, webhook inválido com efeito, acesso indevido, exposição de segredo, perda de dados e redrive sem prova exigem escalonamento conforme runbook. Preservar evidência e conter o menor fluxo capaz de ampliar dano. Backlog esperado ou recusa comercial não são automaticamente incidentes; falha de observação não demonstra saúde. Um alerta não concede autorização para alterar o ledger, criar Attempt, liberar saldo ou fechar obrigação.

## Processo de seleção e aprovação de thresholds

1. **Definir a medição:** registrar linha do catálogo, requisito/ameaça, ambiente/versão, fonte, unidade, dimensões limitadas, consulta proposta e o significado de dado ausente. Separar idade de obrigação, latência do processamento e latência do provider.
2. **Coletar evidência autorizada:** após infraestrutura/capability disponíveis, medir carga normal, picos e falhas controladas em testes locais ou staging autorizado. Guardar dataset sanitizado, período amostral, volume, distribuição, capacidade e restrições contratuais verificadas do provider. Nenhuma amostra ou valor foi produzido nesta Task.
3. **Propor valores:** justificar janela, limiar, atraso, agrupamento, recuperação e supressão a partir dos dados, custo de falso positivo/negativo e risco do fluxo. Defaults SQL/IaC/application config, dados de outro ambiente ou sugestões arquiteturais não são aprovação. Retenção segue PEND-DATA-001; RPO/RTO seguem PEND-OPS-002.
4. **Submeter a decisão:** Owner / Technical Operator avalia impacto operacional junto ao responsável técnico; decisão autorizada registra evidência, valores por ambiente, responsável nominal/canal/substituição, critério de recuperação e rollback na fonte canônica PEND-OPS-001. Esta descrição de processo não atribui a pessoa desconhecida nem fecha o PEND.
5. **Implementar e provar:** OPERATIONS-READINESS-002, capability instrumentation e MESSAGING-RELIABILITY-004 aplicam somente configuração aprovada. Provar emissão → exportação/consulta → condição de alerta → destinatário → runbook → recuperação e caso de ausência de dados, incluindo redaction e autorização. Registrar failures, ruído e cobertura não testada. Fakes não aprovam provider/staging reais.
6. **Revisar e ajustar:** acompanhar sinal/ação útil, falsos positivos e incidentes não detectados. Nova proposta recebe evidência e aprovação; alteração/rollback reversível de configuração é registrada. Não escolher periodicidade numérica nem reclassificar gate por ausência de incidente.

PEND-OPS-001 permanece **PENDING** até a decisão aplicável com evidência; aprovação parcial deve nomear sinal/ambiente, sem fechar o restante. Nenhum SLO, SLA, volume, prazo ou taxa final foi aprovado pela Sprint 11.

## Redaction, acesso e integridade

- Métricas usam dimensões de baixa cardinalidade (operação, classe de resultado, módulo/ambiente). Não colocar userId, e-mail, IP, orderId, eventId ou correlationId como labels. Correlação detalhada fica em diagnóstico restrito, com IDs internos sanitizados e necessidade demonstrada.
- Não registrar senha, código/token de recovery, sessão/cookie, CSRF, Authorization, credencial, segredo/assinatura de webhook, dados de cartão/beneficiário ou payload completo de provider. Não transformar corpo de exceção externa em log sem filtragem. Allowlists de AuditLog são controles locais, sem prova global contra segredo sob chave inocente.
- Respostas públicas neutras de Identity permanecem; diagnóstico interno não pode permitir enumeração por usuários sem autorização. Acesso a auditoria, métricas, dashboards e traces deve seguir privilégios mínimos e authorization server-side; ferramenta/contas/retention concretas continuam GAP e PEND-DATA-001.
- Registrar ator/ação/tempo/referência e correlação mínima para investigação; preservar integridade do ledger e evidência de antes/depois. Não apagar trilha nem publicações incompletas para reduzir backlog. Implementação de cleanup Registry continua PROPOSED, sem Task aprovada; este catálogo não a autoriza.
- Tracing distribuído/exportação são GAP; não afirmar spans por existir correlationId. Não exportar segredos para observabilidade externa; validação de redaction e acesso pertence às Tasks de instrumentação/segurança e deve incluir amostras adversariais autorizadas.

## Conclusão documental e dependências restantes

Inventário, ownership funcional/lacunas, processo de thresholds e restrições de dados documentados. [Evidência AC/DoD](../../support/evidence/operations/task-operations-readiness-001-2026-11-04.md). OPERATIONS-READINESS-002 continua BLOCKED: ainda requer infraestrutura/capabilities, valores/roteamento aprovados e prova de alerta; 003–005 mantêm seus próprios gates. CONF-011 PARCIALMENTE ALINHADO / OPEN; RISK-ARCH-001 OPEN; SEC-WO-001/SEC-IDENT-001 e PEND-SEC-001 não são fechados. Jurídico permanece gate de release; **RELEASE NOT READY**. Não há operação produtiva ou Phase 18 nesta entrega.

## Sprint 12 — atualização de disponibilidade

A intenção persistente de Cancellation e os tipos causais do Catalog agora existem; isso não implementa consumidores, decisão cancel×ship, métricas/alertas ou compensação. [Evidência da Sprint 12](../../support/evidence/testing/sprint-12-foundations.md). PEND-OPS-001/002 e demais gaps operacionais permanecem.
