# Casos de uso canônicos

Baseline funcional autorizada integralmente para desenvolvimento e homologação pelo [owner em 2026-09-30](../09-management/decisions/owner-legal-engineering-decision-2026-09-30.md). Textos provisórios de aviso/aceite são versionáveis e não juridicamente validados; PEND-LEGAL-001/002 permanecem gates de release, não blockers de AC/DoD técnicos. Outros PENDs/gates permanecem aplicáveis.

## Escopo e leitura

Estes casos de uso descrevem a baseline funcional aprovada na Phase 6. Eles não afirmam que o comportamento já exista. O campo **Estado da implementação** separa explicitamente `EXPECTED` de `IMPLEMENTED`; conflitos permanecem no [registro de conflitos](../09-management/conflicts.md).

Parâmetros, contratos de API e estados ainda cobertos por decisões pendentes não são fixados aqui.

## UC-001 — Acompanhar e cumprir um pedido pago

- **Estado esperado:** DECIDED
- **Estado da implementação:** IMPLEMENTED IN ENGINEERING nas Tasks ORDER-ALIGNMENT-001–005: pagamento aprovado entra em IN_PREPARATION, ator autorizado confirma SHIPPED/DELIVERED e cliente próprio consulta estado/timestamps/aceite histórico com atualização de fulfillment. Sprint 9 validou cadeia integrada; release gates preservados.
- **Atores:** cliente proprietário; owner autorizado.
- **Precondição:** cobrança aprovada e pedido existente.
- **Fluxo principal:** o pedido entra em `IN_PREPARATION`; o cliente consulta estado e timestamps; o owner autorizado confirma envio e, depois, entrega.
- **Garantias:** somente atores autorizados alteram fulfillment; previsão não equivale a entrega física.
- **Rastreabilidade:** FR-001; BR-001, BR-003, BR-032; ADR-001; CONF-001.

## UC-002 — Aceitar condições de entrega externa

- **Estado esperado:** DECIDED
- **Estado da implementação:** IMPLEMENTED IN ENGINEERING — aviso provisório versionado, checkbox explícito, snapshot imutável com acceptedAt e replay histórico nas Tasks ORDER-ALIGNMENT-004/005. Conteúdo jurídico definitivo permanece pendente como release gate.
- **Ator:** cliente autenticado em checkout com modalidade `DELIVERY`.
- **Fluxo principal:** o sistema apresenta a política versionada; o cliente aceita; o pedido preserva versão e `acceptedAt`; eventual custo e condições são combinados fora do Spacefit.
- **Garantias:** custo externo não compõe Order, Payment ou Refund; o frontend não é autoridade financeira.
- **Rastreabilidade:** FR-003; BR-024; ADR-005; CONF-003; PEND-LEGAL-001, PEND-LEGAL-002.

## UC-003 — Cancelar pedido antes do envio

- **Estado esperado:** DECIDED
- **Estado da implementação:** NOT IMPLEMENTED; release financeiro bloqueado por SEC-WO-001.
- **Ator:** cliente autenticado proprietário do pedido.
- **Precondição:** pedido em `IN_PREPARATION`.
- **Fluxo principal:** o cliente solicita cancelamento integral; uma transição atômica decide entre `CANCELLED` e `SHIPPED`; um processo durável registra e conduz compensação de estoque, obrigação de Refund e notificações; a conclusão só ocorre após os efeitos obrigatórios.
- **Exceções:** depois de `SHIPPED`, o caminho é Return/Exchange; retry, replay e concorrência não podem duplicar efeitos.
- **Rastreabilidade:** FR-002, FR-013; BR-002–BR-007, BR-027; NFR-001–NFR-006, NFR-013; ADR-001, ADR-002, ADR-004, ADR-007; SEC-WO-001; CONF-002, CONF-005, CONF-006.

## UC-004 — Solicitar e acompanhar uma Return

- **Estado esperado:** DECIDED
- **Estado da implementação:** NOT IMPLEMENTED.
- **Ator:** cliente autenticado proprietário do pedido.
- **Precondição:** item pertencente a pedido entregue e quantidade elegível.
- **Fluxo principal:** o cliente informa itens e quantidades; o backend valida ownership, pertencimento, quantidade e processos conflitantes; a Return é criada separadamente de Order e Refund; o cliente acompanha seu estado.
- **Exceções:** incerteza sobre `deliveredAt` ou situação fora do self-service segue para avaliação operacional; logística reversa automatizada está fora do MVP.
- **Rastreabilidade:** FR-004; BR-004, BR-005, BR-013–BR-015, BR-019; ADR-001, ADR-003; PEND-TECH-007; PEND-LEGAL-001.

## UC-005 — Receber, inspecionar e resolver uma Return

- **Estado esperado:** DECIDED
- **Estado da implementação:** PARTIAL. Operação administrativa local na Sprint 17, com fatos e motivo persistidos. Efeitos integrados seguem nas Tasks próprias. [Contrato](../03-architecture/return-administration-contract.md).
- **Ator:** owner ou operador autorizado.
- **Precondição:** Return existente e mercadoria fisicamente recebida.
- **Fluxo principal:** o ator registra recebimento; inspeciona cada item; registra resultado físico e resolução estruturados; itens vendáveis podem gerar movimento `RETURN`; itens não vendáveis não aumentam estoque; casos incertos permanecem em avaliação.
- **Garantias:** recebimento, inspeção, resolução, reintegração e Refund são fatos distintos e auditáveis.
- **Exceção de chegada:** antes da autorização, após retirada ou desistência, ou sem linha correspondente, registrar a chegada para análise autorizada. O registro tem trilha auditável e fica separado do recebimento formal e de seus efeitos. [Decisão do owner](../09-management/decisions/phase-6-decision-register.md#chegada-fora-do-fluxo-de-return-2026-11-09).
- **Rastreabilidade:** FR-005; BR-013–BR-018; ADR-003; CONF-006, CONF-007; PEND-TECH-007.

## UC-006 — Autorizar e cumprir uma Exchange

- **Estado esperado:** DECIDED
- **Estado da implementação:** NOT IMPLEMENTED.
- **Ator:** owner autorizado.
- **Precondição:** item recebido e inspecionado; variante substituta confirmada.
- **Fluxo principal:** o owner aceita a troca economicamente equivalente; a reserva é coordenada; o processo progride por preparação, envio e entrega; o envio consome a reserva e registra exatamente um `EXCHANGE_FULFILLMENT`.
- **Garantias:** a solicitação do cliente não reserva estoque; diferença de preço, nova cobrança e Refund não são automatizados no MVP.
- **Rastreabilidade:** FR-006; BR-020–BR-022; ADR-003; CONF-006, CONF-007; PEND-TECH-007.

## UC-007 — Criar, executar e reconciliar um Refund

- **Estado esperado:** DECIDED
- **Estado da implementação:** NOT IMPLEMENTED; bloqueado para produção por SEC-WO-001.
- **Atores:** sistema; owner quando ação explícita for necessária; provedor externo.
- **Precondição:** intenção de negócio autorizada e dados financeiros autoritativos internos.
- **Fluxo principal:** é criada no máximo uma obrigação persistente de Refund; o valor fica comprometido; cada execução cria um Attempt; resultado conclusivo atualiza a obrigação; resultado ambíguo exige consulta e reconciliação antes de novo movimento.
- **Exceções:** saldo insuficiente preserva a obrigação e requer retry explícito do owner; ausência de webhook, timeout, 5xx ou resposta vazia não prova falha externa.
- **Garantias:** não há over-refund; alocações de Return são imutáveis; estado da cobrança original e resumo de Refund são apresentados separadamente.
- **Rastreabilidade:** FR-007, FR-008, FR-012; BR-008–BR-012, BR-023, BR-025, BR-026, BR-028; ADR-002, ADR-007; SEC-WO-001; CONF-004, CONF-005; PEND-TECH-004–PEND-TECH-006; RISK-FIN-006.

## UC-008 — Notificar e disponibilizar contato operacional

- **Estado esperado:** DECIDED
- **Estado da implementação:** NOT IMPLEMENTED para Cancellation/Return/Refund.
- **Atores:** cliente; owner; serviço de notificação.
- **Fluxo principal:** o sistema solicita notificações relevantes e apresenta apenas os contatos necessários ao ator autorizado; o estado persistido continua sendo a fonte de verdade.
- **Garantias:** falha de notificação não reverte estado de negócio, financeiro ou de estoque; conversas externas não alteram automaticamente uma Return.
- **Rastreabilidade:** FR-009, FR-010; BR-007; NFR-003–NFR-005, NFR-007; ADR-004; PEND-TECH-003, PEND-TECH-010.

## UC-009 — Recuperar senha por código de e-mail

- **Estado esperado:** DECIDED
- **Estado da implementação:** NOT IMPLEMENTED.
- **Ator:** usuário que não consegue autenticar.
- **Fluxo principal:** o usuário solicita recuperação; a resposta pública permanece neutra; para conta elegível, o backend cria processo e segredo temporário e solicita entrega; o usuário apresenta o código e nova senha; o backend valida e consome o processo atomicamente com a troca da senha.
- **Garantias:** código temporário, uso único, validade server-side, armazenamento não reversível quando possível, limites distribuídos, auditoria sanitizada e política de senha vigente.
- **Pendências:** parâmetros numéricos, política de emissão concorrente, provedor de e-mail e revogação de sessões.
- **Rastreabilidade:** FR-011; BR-029–BR-031; NFR-012, NFR-013; ADR-006; SEC-IDENT-001; CONF-008–CONF-010; PEND-TECH-001–PEND-TECH-003.

## UC-010 — Concluir um processo pós-venda

- **Estado esperado:** DECIDED
- **Estado da implementação:** NOT IMPLEMENTED.
- **Ator:** sistema, após verificação de todos os efeitos obrigatórios.
- **Precondição:** Cancellation ou Return persistente com resultados estáveis.
- **Fluxo principal:** sob coordenação transacional, o sistema verifica Refund, Exchange, estoque, inspeção, reconciliação e notificações obrigatórias; cria um selo único e imutável de conclusão somente quando nenhuma obrigação impeditiva permanece.
- **Garantias:** conclusão prematura é proibida; notificação obrigatória está satisfeita por intenção durável recuperável, independentemente de confirmação externa (PEND-TECH-008 DECIDED). Falha do provider mantém obrigação observável/recuperável sem reverter negócio. Coordenação segue PEND-TECH-009 DECIDED. Correções posteriores são compensatórias e auditáveis.
- **Rastreabilidade:** FR-013; BR-027; NFR-001–NFR-004, NFR-013; ADR-001–ADR-004, ADR-007; SEC-WO-001; PEND-TECH-008, PEND-TECH-009.

## Rastreabilidade de Completion — Sprint 10

FR-013 / BR-027 / UC-003/010 → [checklist canônico](../03-architecture/completion-checklists.md) → TASK-COMPLETION-001 / #104 / Sprint 10. Revisão documental concluída; runtime NOT IMPLEMENTED nas Tasks COMPLETION-002/003 e capabilities. PEND-TECH-008/009 DECIDED não fecha outros PENDs ou gates.
