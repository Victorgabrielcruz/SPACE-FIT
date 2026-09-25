# Phase 18 — evidência focal de checkout Mercado Pago (2026-09-24)

## Pergunta e fonte da decisão

O owner decidiu nesta continuidade da Phase 18 que o checkout do MVP deve usar a integração real existente com Mercado Pago, com as credenciais já configuradas para o projeto, em vez de `FAKE`. A [decisão canônica](../../../docs/09-management/decisions/phase-18-mercado-pago-checkout.md) registra o alcance e os limites. Esta inspeção é read-only: nenhuma cobrança, webhook, deploy, teste de sandbox ou mudança de secret foi executada.

## Snapshot examinado

- Branch `feat/sprint-01`, HEAD `34d6f04`; o working tree continha alterações locais não relacionadas a esta avaliação. Elas foram preservadas.
- A view GitHub [Sprint 1 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/11) foi consultada nesta continuidade: exatamente cinco Tasks committed, todas `Done`, Issues #111, #114, #147, #148 e #163 fechadas. Nenhuma Task de ativação Mercado Pago foi adicionada à Sprint 1 ou teve estado remoto alterado.
- `graphify query` do fluxo Mercado Pago foi consultado; os detalhes abaixo foram conferidos no código e nos documentos canônicos. Não houve alteração de código nesta avaliação.

## Estado comprovado do código

| Camada | Evidência | Estado |
|---|---|---|
| Seleção do provider | `PaymentInfrastructureConfiguration.paymentProviderResolver` exige `MercadoPagoProperties.isComplete()` **e** bean `MercadoPagoCheckoutAvailability` para Order; caso contrário resolve `FAKE`. | CONFIRMED; não basta ter credenciais. |
| Marcador de disponibilidade | `MercadoPagoCheckoutAvailability` é somente interface; busca em `src/main/java` não encontrou implementação/bean. | NOT IMPLEMENTED; Order checkout atual resolve `FAKE`, inclusive se as quatro propriedades forem completas. |
| Integração existente | Clientes de cartão/Pix/consulta Orders API, tentativa enfileirada, worker, webhook assinado/inbox e reconciliação aparecem no código; storefront tem caminhos `MERCADO_PAGO` e lê `VITE_MERCADO_PAGO_PUBLIC_KEY` no build. | PARTIAL: presença de código e testes locais não é ativação ou validação ponta a ponta. |
| CounterSale | `PaymentApplicationService.providerForNewPayment` seleciona `FAKE` para `COUNTER_SALE`. | CONFIRMED; a decisão do owner tratou do checkout do MVP e não decidiu CounterSale. |

## Configuração examinada sem expor valores

- `application.properties` contém apenas o mapeamento dos nomes de configuração para quatro variáveis Mercado Pago e duas da cifra de instrução. O `.env.example` lista os nomes correspondentes.
- O arquivo local `code/back/spacefit/.env` existe e está ignorado pelo Git. Por inspeção **somente de presença/ausência**, Access Token, Public Key e Notification URL constam com texto não vazio; Webhook Secret está vazio; as duas variáveis da cifra de instrução não constam. Texto não vazio pode ser placeholder e não prova validade, ambiente ou permissão.
- No ambiente do processo de inspeção, somente Access Token constava como não vazio entre os quatro campos Mercado Pago; os demais não estavam presentes. Isto **não** prova o ambiente de um eventual processo da aplicação, staging ou produção. Não foi demonstrado que o launcher carrega `.env`.
- Não se inspecionaram valores, prefixos, URLs, contas, console do provedor ou gerenciador de secrets. Não foi validado se credenciais são de teste ou produção. A afirmação do owner de que credenciais estão configuradas permanece registrada como decisão/contexto, separada da completude efetiva observada.

## Evidência de testes e limites

O [registro histórico de Payment](../testing/payment-validation-2026-09-13.md) contém 126 testes focados verdes e 10 testes adicionais de rollout/recovery; `MercadoPagoConfigurationTest` confirma `FAKE` com propriedades completas mas sem marcador. São testes locais/mocks/Testcontainers, sem cobrança, webhook público ou AWS reais. Nenhum teste foi reexecutado nesta continuação da Phase 18: a ausência do marcador e a configuração parcial já determinam `NOT READY`; novas chamadas ao provedor não eram necessárias nem autorizadas. O [runbook](../../../docs/08-operations/payment-rollout.md) exige staging isolado, cartão/Pix de teste, fila/DLQ, webhook assinado, reconciliação, alertas e rollback antes de ativação.

## Conclusão e trabalho formal

**Checkout Mercado Pago: DECIDED como alvo, NOT READY como gate de release.** A decisão não reduz `PEND-SEC-001`, `SEC-WO-001`, `SEC-IDENT-001`, `PEND-TECH-005` (Refund), riscos ou gates externos. `TASK-INFRASTRUCTURE-READINESS-004/005` cobrem configuração e validação do ambiente; nenhuma Task canônica encontrada cobre integralmente habilitar e comprovar o checkout real. O próximo ciclo deve especificar essa Task de implementação/validação com dependências e aceite próprios, sem criá-la ou executá-la retroativamente nesta Phase.
