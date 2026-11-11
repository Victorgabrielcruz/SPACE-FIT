# Requisitos funcionais

## Escopo e estado

Os requisitos deste documento derivam de decisões explícitas da Phase 6. `DECIDED` significa comportamento esperado aprovado; não significa que ele já esteja implementado. O alinhamento da implementação é acompanhado em `docs/09-management/conflicts.md`.

Em 2026-09-30, o owner [autorizou a baseline atual para engenharia e homologação](../09-management/decisions/owner-legal-engineering-decision-2026-09-30.md), incluindo textos provisórios versionáveis de entrega/aceite. FR-002–008 e regras anteriores permanecem aprovados. PEND-LEGAL-001/002 não bloqueiam Ready, implementação, AC/DoD ou conclusão técnica; revisão jurídica definitiva/operação comercial permanece gate separado. Outros PENDs e autorização de staging/deploy/ações reais não foram removidos.

## Pedidos e entrega

### FR-001 — Fulfillment simplificado do pedido

- **Estado:** DECIDED / IMPLEMENTED IN ENGINEERING — `ORDER-ALIGNMENT-001–005` concluídas: lifecycle, comandos autorizados, audit, consulta própria e consumidores compatíveis; Payment-to-delivery validado na Sprint 9. Isso não fecha gates globais de release nem cria backend Order administrativo no dashboard demonstrativo.
- **Prioridade:** MVP
- **Descrição:** Após a aprovação do pagamento, o pedido entra em `IN_PREPARATION`; um owner autorizado o progride para `SHIPPED` e depois para `DELIVERED`.
- **Critérios de aceitação:**
  - o cliente consegue consultar o estado atual e timestamps relevantes;
  - apenas atores administrativos autorizados podem confirmar envio e entrega;
  - a previsão de entrega, quando existir, é diferente de `deliveredAt`;
  - o vencimento de uma previsão nunca comprova entrega física.

### FR-002 — Cancelamento pré-envio

- **Estado:** DECIDED / PARTIALLY IMPLEMENTED — intenção canônica (Sprint 12), decisão local atômica cancel×ship (Sprint 13) e boundary interno de compensação de estoque (Sprint 14); integração automática dos efeitos, Refund/notificações e Completion ainda pendentes. Não representa release pronto.
- **Prioridade:** MVP
- **Descrição:** O cliente proprietário do pedido pode cancelar o pedido inteiro enquanto ele estiver em `IN_PREPARATION`, sem aprovação do owner.
- **Critérios de aceitação:**
  - apenas o cliente autenticado proprietário do pedido pode solicitar o cancelamento;
  - exatamente uma das transições para `CANCELLED` ou `SHIPPED` vence atomicamente;
  - o cancelamento é integral e preserva o histórico original do pedido;
  - um `CancellationProcess` durável registra os efeitos sobre estoque, `Refund` e notificações;
  - retry, replay e concorrência não duplicam efeitos;
  - o cliente não pode enviar dados autoritativos de pagamento ou estoque.

### FR-003 — Aceite das condições de entrega

- **Estado:** DECIDED / CONFLICTING
- **Prioridade:** MVP
- **Descrição:** Para todo pedido com modalidade `DELIVERY`, o checkout explica que as condições e eventual custo serão combinados diretamente com a loja após a compra e exige aceite explícito.
- **Critérios de aceitação:**
  - o aceite é obrigatório antes da conclusão do checkout;
  - a evidência fica vinculada ao pedido, à versão da política/termo e a `acceptedAt`;
  - `Payment` e total do pedido contêm apenas valores controlados pelo Spacefit;
  - o frontend não pode enviar custo externo de entrega como valor autoritativo.

## Devoluções e trocas

### FR-004 — Solicitação e acompanhamento de Return

- **Estado:** DECIDED / NOT IMPLEMENTED
- **Evidência interna:** A Sprint 16 fornece persistência, vínculo à compra, compromissos e histórico. A solicitação e o acompanhamento pelo cliente seguem nas Tasks de aplicação. [Fundação de Return](../03-architecture/return-foundation-contract.md).
- **Prioridade:** MVP
- **Descrição:** O cliente pode solicitar uma `Return` para itens e quantidades elegíveis de um pedido entregue e acompanhar seu andamento separadamente do pedido e do `Refund`.
- **Critérios de aceitação:**
  - a `Return` referencia o pedido original e seus `ReturnItems`;
  - solicitações validam ownership, pertencimento do item, quantidade e processos conflitantes;
  - o self-service de `RIGHT_OF_WITHDRAWAL` fica disponível por sete dias corridos a partir de um `deliveredAt` confiável;
  - evidência de entrega ausente, inconsistente ou contestada leva a tratamento operacional, não à recusa automática;
  - fora do prazo normal do self-service, o contato da loja é apresentado e o owner pode registrar uma exceção auditável;
  - automação da logística reversa não faz parte do MVP.

### FR-005 — Recebimento físico, inspeção e resolução

- **Estado:** DECIDED / PARTIALLY IMPLEMENTED
- **Evidência local:** A Sprint 17 implementa operação administrativa de recebimento, inspeção, resolução local e chegada excepcional. Os efeitos e a coordenação integrada permanecem nas Tasks consumidoras. [Contrato](../03-architecture/return-administration-contract.md).
- **Prioridade:** MVP
- **Descrição:** Usuários autorizados da loja registram o recebimento e inspecionam/resolvem cada `ReturnItem`.
- **Critérios de aceitação:**
  - `RECEIVED` é registrado apenas por ator autorizado após o recebimento físico;
  - inspeção e resolução são fatos estruturados e distintos para cada `ReturnItem`;
  - resultados físicos suportados incluem vendável, não vendável e em avaliação;
  - nenhum `Refund` é criado antes do recebimento e da validação física necessária;
  - nenhum estoque é aumentado antes da confirmação de que o item é vendável;
  - casos não suportados ou juridicamente ambíguos permanecem em avaliação e bloqueiam a conclusão da `Return`.

### FR-006 — Processo de troca

- **Estado:** DECIDED / NOT IMPLEMENTED
- **Prioridade:** MVP
- **Descrição:** Após recebimento e inspeção, o owner pode aceitar uma troca economicamente equivalente e selecionar uma variante substituta.
- **Critérios de aceitação:**
  - a solicitação do cliente, isoladamente, não cria `ExchangeProcess` nem reserva estoque;
  - autorização e reserva são coordenadas;
  - o processo inicia em `IN_PREPARATION`, segue para `SHIPPED` e termina em `DELIVERED`;
  - o envio consome atomicamente a reserva e registra um único `EXCHANGE_FULFILLMENT`;
  - nenhuma diferença de preço, cobrança ou `Refund` é automatizada no MVP.

## Refunds

### FR-007 — Obrigação persistente de Refund

- **Estado:** DECIDED / NOT IMPLEMENTED
- **Prioridade:** MVP / RELEASE BLOCKED BY SEC-WO-001
- **Descrição:** O domínio Payment mantém obrigações persistentes de `Refund`, cada uma com uma ou mais `RefundAttempts`.
- **Critérios de aceitação:**
  - uma intenção de negócio cria no máximo um `Refund`;
  - valor e referências do provedor são derivados de dados autoritativos;
  - o `Refund` sobrevive a falhas/restarts e permanece visível até ser satisfeito ou formalmente liberado;
  - falhas de Attempt não apagam a obrigação;
  - `INSUFFICIENT_FUNDS` exige ação do owner e nunca sofre retry automático;
  - resultados ambíguos exigem reconciliação consultiva antes de novo movimento;
  - as visões do cliente e do owner distinguem processamento, ação necessária, reconciliação necessária e conclusão.

### FR-008 — Refund agregado da Return

- **Estado:** DECIDED / NOT IMPLEMENTED
- **Prioridade:** MVP
- **Descrição:** Uma `Return` cria no máximo um `Refund` agregado depois que todas as resoluções de `ReturnItem` estiverem estáveis.
- **Critérios de aceitação:**
  - alocações imutáveis permitem reconstruir o valor por `ReturnItem`, `OrderItem` e quantidade;
  - `Refund.amount = SUM(allocation.amount)`;
  - a base monetária da mercadoria usa `unit_price` histórico multiplicado pela quantidade aprovada;
  - preço atual do catálogo e custo externo da entrega são excluídos;
  - retry cria outro Attempt, nunca outro `Refund` ou novas alocações.

## Notificações e contato operacional

### FR-009 — Notificações de cancelamento e pendências

- **Estado:** DECIDED / NOT IMPLEMENTED
- **Prioridade:** MVP
- **Descrição:** Owner e cliente recebem notificações relevantes sobre cancelamento, `Refund` e `Return`, enquanto o estado persistido continua sendo a fonte de verdade.
- **Critérios de aceitação:**
  - confirmação do cancelamento é enviada ao cliente e ao owner por e-mail, conforme a política de entrega;
  - o owner é alertado sobre condições financeiras que exigem ação;
  - falha de notificação não desfaz estado de negócio ou financeiro;
  - retries são limitados e classificados, e o resultado terminal é auditável.

### FR-010 — Visibilidade autorizada de contatos operacionais

- **Estado:** DECIDED / NOT IMPLEMENTED
- **Prioridade:** MVP
- **Descrição:** O owner autorizado visualiza os contatos necessários do cliente no contexto da `Return`; o cliente visualiza o contato da loja quando não puder utilizar o self-service.
- **Critérios de aceitação:**
  - o backend deriva a autorização pela relação `Owner → Order → Customer`;
  - apenas os campos de contato necessários são expostos;
  - conversas externas não alteram automaticamente o estado da `Return`;
  - decisões relevantes alcançadas externamente são registradas no Spacefit.

## Identidade

### FR-011 — Recuperação de senha por código de e-mail

- **Estado:** DECIDED / PARTIALLY IMPLEMENTED — lifecycle isolado de domínio/persistência na Sprint15; request/validação públicos,entrega,reset/sessões e gates ainda pendentes
- **Prioridade:** MVP
- **Descrição:** Um usuário pode recuperar o acesso à conta por meio de um código temporário enviado ao e-mail cadastrado.
- **Fluxo:**
  1. o usuário informa um e-mail em “Esqueci minha senha”;
  2. a resposta pública permanece neutra, exista ou não uma conta elegível;
  3. o backend cria e envia um código somente quando existir conta elegível;
  4. o usuário informa o código;
  5. o backend valida o código e permite definir uma nova senha;
  6. a senha anterior deixa de autenticar e o processo de recuperação utilizado é invalidado.
- **Critérios de aceitação:**
  - geração do código usa fonte criptograficamente segura;
  - o código expira, é de uso único e não é persistido em texto puro quando isso puder ser evitado;
  - tentativas de validação, frequência de solicitação e frequência de reenvio são limitadas no servidor;
  - nova emissão invalida códigos anteriores conforme a política aprovada;
  - requisições concorrentes ou repetidas não conseguem reutilizar o código;
  - a nova senha segue a política vigente;
  - registros de auditoria não contêm código, senha ou payload sensível;
  - limites numéricos exatos permanecem configuráveis e respaldados por justificativa de segurança aprovada.

## Projeções administrativas e do cliente

### FR-012 — Apresentação financeira derivada

- **Estado:** DECIDED / NOT IMPLEMENTED
- **Prioridade:** MVP
- **Descrição:** APIs e interfaces apresentam o estado da cobrança original separadamente do resumo derivado de `Refund` e dos indicadores operacionais.
- **Critérios de aceitação:**
  - `NONE/PARTIAL/FULL` usa apenas o valor de Refunds concluídos;
  - valores comprometidos e disponíveis consideram obrigações abertas segundo as regras canônicas;
  - indicadores de processamento, ação necessária e reconciliação necessária permanecem visíveis separadamente;
  - um único componente canônico de projeção implementa as fórmulas.

### FR-013 — Selos de conclusão dos processos

- **Estado:** DECIDED / NOT IMPLEMENTED
- **Prioridade:** MVP
- **Descrição:** Cancellation e Return criam registros de conclusão únicos e imutáveis somente quando todos os efeitos obrigatórios estiverem concluídos.
- **Critérios de aceitação:**
  - a conclusão é idempotente e segura sob concorrência;
  - o estado da Return e o `ReturnCompletion` são persistidos atomicamente;
  - nenhuma conclusão existe com `Refund`, Exchange, estoque, inspeção ou reconciliação obrigatória pendente;
  - notificação obrigatória exige intenção durável recuperável, sem aguardar aceitação/entrega externa; falha do provider não reverte o negócio nem apaga a obrigação (PEND-TECH-008 DECIDED);
  - correções posteriores usam operações compensatórias e auditáveis em vez de reescrever o histórico.

## Rastreabilidade de Completion — Sprint 10

FR-013 / BR-027 / UC-003/010 → [checklist canônico](../03-architecture/completion-checklists.md) → TASK-COMPLETION-001 / #104 / Sprint 10. Revisão documental concluída; runtime NOT IMPLEMENTED nas Tasks COMPLETION-002/003 e capabilities. PEND-TECH-008/009 DECIDED não fecha outros PENDs ou gates.
