# Phase 6 — Registro de decisões

## Estado

`PHASE 6: ENCERRADA` em 2026-09-20 por autorização da proprietária do produto.

Este registro consolida as decisões explícitas da entrevista técnica. Ele é a baseline autorizada para a Phase 7 e não descreve, por si só, funcionalidades já implementadas. Quando o código ainda não atende à decisão, a classificação é `DECIDED / NOT IMPLEMENTED` ou `DECIDED / CONFLICTING`, conforme o caso.

## Regras de leitura

Reconciliação posterior explícita: [owner em 2026-09-30](owner-legal-engineering-decision-2026-09-30.md) preserva esta baseline e autoriza engenharia/homologação integral sem blocker jurídico; negócio de chargeback/logística decidido na baseline contratual. Validação jurídica definitiva permanece gate de release; a entrevista e registros históricos abaixo não foram reescritos.

- `DECIDED`: decisão explícita da proprietária.
- `SUPERSEDED`: formulação anterior substituída por decisão posterior.
- `OBSOLETE / NOT APPLICABLE`: questão que deixou de existir no escopo atual.
- `NOT IMPLEMENTED`: decisão aprovada ainda ausente do sistema.
- `CONFLICTING`: implementação ou documento atual contradiz a baseline.
- `PENDING`: detalhe ainda depende de evidência técnica, operacional, jurídica, fiscal, contábil ou do provedor.
- `POST-MVP`: evolução expressamente excluída do MVP.

## 1. Pedido, fulfillment e cancelamento

| Registro | Estado | Decisão consolidada |
|---|---|---|
| PEND-001 | DECIDED | O MVP usa o ciclo `PAYMENT_APPROVED → IN_PREPARATION → SHIPPED → DELIVERED`. O owner progride envio e entrega; o cliente acompanha o estado. |
| PEND-001 | DECIDED | O modelo documentado de ticket/código seguro de retirada não integra o MVP canônico. |
| PEND-001.1 | DECIDED | Durante `IN_PREPARATION`, o cliente cancela diretamente, sem aprovação do owner. `CANCELLED` e `SHIPPED` são transições concorrentes e mutuamente exclusivas. |
| PEND-001.2 | DECIDED — Opção C | Cancelamento pré-envio é sempre integral no MVP. Cancelamento parcial ou alteração de item é evolução futura por conceito próprio. |
| PEND-001.3 | DECIDED — Opção B | A compensação de venda cancelada antes do envio usa semântica `ONLINE_SALE_REVERSAL`; `RETURN` fica reservado ao retorno físico de mercadoria. |
| PEND-001.4 | DECIDED — Opção C | A confirmação local é curta e transacional: bloqueia o Order, persiste `CANCELLED`, Cancellation/CancellationProcess e intenção durável. Refund, estoque e notificações continuam de forma assíncrona, durável, idempotente e reconciliável. |
| Família PEND-001 | DECIDED | O lock pessimista da linha do Order serializa `cancel()` e `ship()`. Nenhuma integração externa permanece dentro da transação. |
| Família PEND-001 | DECIDED | Cancellation mantém estados canônicos por efeito e situação geral derivada. O finalizador é automático, idempotente e estrito. |
| Família PEND-001 | DECIDED | `CancellationCompletion` é selo único e imutável, criado somente após Order cancelado, Refund obrigatório concluído, estoque compensado, notificações em estado terminal permitido e ausência de pendência/reconciliação obrigatória. |
| Família PEND-001 | DECIDED | Owner e cliente recebem e-mail; o cliente também acompanha o estado autenticado. Notificação nunca é fonte de verdade e sua falha não desfaz o cancelamento. |

## 2. Refund e segurança financeira

| Registro | Estado | Decisão consolidada |
|---|---|---|
| PEND-002 | DECIDED — Opção B | Existe um `Refund` por intenção de negócio e múltiplos `RefundAttempt` por Refund. `PaymentStatus.REFUNDED` não é a fonte detalhada dos reembolsos. |
| Família PEND-002 | DECIDED | `sourceType + sourceId` identifica estruturalmente a origem, inicialmente `CANCELLATION` ou `RETURN`; a mesma intenção não cria Refund duplicado. |
| Família PEND-002 | DECIDED — Opção C | Um Refund válido compromete saldo reembolsável na criação e continua comprometendo em pendência, processamento, ação necessária, reconciliação e conclusão. Attempt não compromete saldo de novo. |
| Família PEND-002 | DECIDED — Opção A | A linha Payment, com lock pessimista, é o ponto canônico de serialização para criar ou liberar formalmente obrigações. O ledger de Refunds é a fonte de verdade e o saldo é recalculado depois do lock. |
| Família PEND-002 | DECIDED — Opção A | O Refund coordena Attempts: no máximo uma tentativa financeira ativa ou ambígua por Refund; chamada externa ocorre fora do lock. |
| PEND-002.4 | DECIDED — Opção A | Refund possui uma máquina de estados explícita da obrigação; RefundAttempt possui máquina separada. Refund não possui `FAILED` genérico. |
| Família PEND-002 | DECIDED — Opção A | A transição `QUEUED → EXECUTING` é persistida antes da primeira operação que possa alcançar o provedor. Depois de `EXECUTING`, crash, timeout ou lease expirado não provam não execução. |
| Família PEND-002 | DECIDED — Opção A | A identidade idempotente nasce persistida e imutável com o RefundAttempt e é reutilizada em recuperação/reentrega. Nova identidade exige novo Attempt legitimamente autorizado. |
| Família PEND-002 | DECIDED — Opção A | Reconciliação é conservadora e somente consultiva. Consulta vazia não é prova de não execução. `RECONCILIATION_REQUIRED` só libera nova tentativa após evidência autoritativa de que o movimento não ocorreu. |
| Família PEND-002 | DECIDED — Opção B | Não há retry financeiro automático no MVP. Retry manual autorizado cria novo Attempt no mesmo Refund somente após revalidação. `INSUFFICIENT_FUNDS` exige ação do owner e não libera saldo. |
| Família PEND-002 | DECIDED | `FORMALLY_RELEASED` é terminal excepcional para obrigação comprovadamente indevida; não é exclusão nem solução para falha operacional. No MVP, somente caso de uso técnico interno, controlado e auditável, sem botão/autoatendimento. |
| PEND-005.2 | DECIDED — Opção A | `Payment.status` representa a cobrança original e permanece `APPROVED`; `Refund[]` representa restituições. Resumo `NONE/PARTIAL/FULL` e flags operacionais são derivados. |

### Invariantes financeiras centrais

1. Uma intenção financeira gera no máximo um Refund.
2. `committedRefundAmount <= totalRefundableAmount` em todos os momentos.
3. Criação/liberação de Refund é serializada pelo Payment e recalculada após o lock.
4. Um Refund pode possuir vários Attempts, mas no máximo um movimento ativo ou ambíguo.
5. `RESULT_UNKNOWN`, `PROVIDER_PENDING` e `RECONCILIATION_REQUIRED` bloqueiam novo movimento financeiro.
6. `COMPLETED` é terminal e não devolve saldo reembolsável.
7. O frontend nunca é autoridade para valor, Payment, identificadores do provedor, beneficiário ou estado financeiro.
8. Timeout ou 5xx ambíguo nunca autoriza retry cego.
9. Nenhuma obrigação válida desaparece por falha, restart, notificação, worker ou indisponibilidade do provedor.

## 3. Return

| Registro | Estado | Decisão consolidada |
|---|---|---|
| Família PEND-003 | DECIDED | Return é entidade separada do Order, suporta itens e quantidades parciais e preserva o pedido original. Logística reversa física permanece fora do Spacefit. |
| Família PEND-003 | DECIDED — Opção B | O momento de reconhecer Refund depende da categoria estruturada, inicialmente `RIGHT_OF_WITHDRAWAL`, `DEFECT_OR_NONCONFORMITY` e `COMMERCIAL`. Motivo declarado pelo cliente não é autoridade jurídica ou financeira. |
| Correção PEND-003 | SUPERSEDED | Foi substituída a hipótese de Refund antes do retorno físico. No MVP, Return não cria/executa Refund antes de `RECEIVED` e da inspeção/validação física necessária. |
| PEND-003.2 | DECIDED — Opção A | Uma máquina `Return.status` compartilhada atende às categorias, com regras condicionais por categoria. Não há máquinas paralelas nem motor jurídico genérico. |
| PEND-003.3 | DECIDED — Opção B | `REQUESTED/UNDER_REVIEW` não comprometem quantidade. A autorização leva a `AWAITING_RETURN` e compromete quantidade sob lock e recálculo. |
| Família PEND-003 | DECIDED — Opção A | A contabilidade de elegibilidade é derivada centralmente dos estados e ReturnItems; não há ledger adicional no MVP. `AWAITING_RETURN` compromete, cancelamento antes do recebimento libera e `RECEIVED` ou posterior consome definitivamente. |
| Família PEND-003 | DECIDED — Opção B | Inspeção e resolução ocorrem por ReturnItem. |
| Família PEND-003 | DECIDED | `SELLABLE` gera exatamente um movimento Catalog `RETURN`; `NOT_SELLABLE` não aumenta estoque; `HOLD_FOR_EVALUATION` bloqueia conclusão. |
| Família PEND-003 | DECIDED | Solicitação, inspeção e resolução são fatos distintos. `NO_REFUND` exige fundamento estruturado/auditável; caso ambíguo ou sem resolução suportada fica `HOLD_FOR_EVALUATION`. |
| Família PEND-003 | DECIDED — Opção B | Abatimento proporcional não é automatizado; `PRICE_REDUCTION` fica POST-MVP. |
| Família PEND-003 | DECIDED | Direito de arrependimento no autoatendimento usa sete dias corridos desde `deliveredAt` registrado. Dado ausente, inconsistente ou contestado vai para tratamento operacional; outras categorias não herdam a regra automaticamente. |
| Família PEND-003 | DECIDED | Fora do prazo normal, o cliente não abre Return por autoatendimento e recebe contato da loja. O owner pode aceitar exceção administrativa auditável, sem transformar análise em poder de negar direitos obrigatórios. |
| Família PEND-003 | DECIDED | Owner autorizado visualiza contato operacional necessário do cliente no contexto da Return; o cliente visualiza contato da loja quando precisa de tratamento direto. Comunicação externa não altera automaticamente estados. |
| Família PEND-003 | DECIDED — Opção A | Uma Return possui zero ou um Refund agregado, com `RefundAllocation` imutável por ReturnItem. O Refund nasce somente quando todas as resoluções estão estáveis. |
| PEND-003.12 | DECIDED — Opção A | `Return.status = COMPLETED` e `ReturnCompletion` único/imutável são persistidos atomicamente. A equivalência entre status e selo é invariante. |

### Limitação aceita

O MVP não suporta recebimento ou cancelamento parcial dentro de um mesmo ReturnItem. Se essa necessidade surgir, deverá ser avaliado ledger de quantidades explícito.

## 4. Exchange

| Registro | Estado | Decisão consolidada |
|---|---|---|
| Família PEND-004 | DECIDED — Opção A | A variante substituta é reservada quando o owner aceita a troca e confirma a variante. Solicitação do cliente não autoriza troca nem reserva estoque. |
| Família PEND-004 | DECIDED — Opção A | No MVP, troca não possui ajuste financeiro: mesma quantidade e equivalência prevista pela política, normalmente mesmo produto em outro tamanho/cor. Diferença de preço atual não gera cobrança ou Refund. |
| PEND-004.3 | DECIDED — Opção B | A saída da substituição usa movimento próprio `EXCHANGE_FULFILLMENT`, ligado ao ExchangeProcess e independente do `RETURN` da peça original. |
| Família PEND-004 | DECIDED — Opção B | Autorização é marco auditável. ExchangeProcess nasce em `IN_PREPARATION` após aceitação, variante confirmada e reserva. |
| PEND-004.5 | DECIDED — Opção A | `IN_PREPARATION → SHIPPED` e consumo da reserva/`EXCHANGE_FULFILLMENT` são uma única transação local, curta e idempotente. |
| PEND-004.7 | DECIDED — Opção A | `DELIVERED` é terminal; não existe ExchangeCompletion no MVP. ReturnCompletion aguarda Exchanges aplicáveis em `DELIVERED`. |

## 5. Valores, entrega e apresentação financeira

| Registro | Estado | Decisão consolidada |
|---|---|---|
| PEND-005 | DECIDED — Opção A | Refund parcial de mercadoria usa `checkout_order_item.unit_price × approvedRefundQuantity`, sempre histórico e calculado no backend. Catálogo atual não participa. |
| PEND-005.1 | REFORMULATED | Opções baseadas em rateio ou Refund automático de taxa de entrega foram rejeitadas por premissa incompatível. |
| PEND-005.1A | SUPERSEDED EM PARTE | A exigência de aceite explícito no checkout permanece; a restrição “fora de Taiobeiras” foi substituída por regra aplicável a toda entrega. |
| PEND-005.1B | OBSOLETE / NOT APPLICABLE | Não existe política financeira específica para Taiobeiras. |
| Política de entrega | DECIDED | Para toda modalidade `DELIVERY`, valor e condições são combinados owner/cliente após a compra e fora da automação financeira. Checkout exige aviso destacado e aceite persistido com versão e `acceptedAt`. |
| Política de entrega | DECIDED / CONFLICTING | Spacefit não calcula taxa de entrega, não a adiciona a Payment/Order e não a reembolsa automaticamente. O modelo implementado atual contradiz essa regra. |

## 6. Mensageria, locking e integrações

| Registro | Estado | Decisão consolidada |
|---|---|---|
| Mensageria | DECIDED | Spring Modulith Event Publication Registry atende publicações internas entre módulos; a outbox atende transporte externo. A mesma publicação não usa os dois mecanismos. |
| Inbox | DECIDED — Opção A | O consumidor realiza claim atômico da inbox antes do handler. |
| Entrega de mensagens | DECIDED | Mensagens podem duplicar, atrasar e reordenar; efeitos e handlers são idempotentes. A reentrega recupera trabalho persistido e não cria nova intenção financeira. |
| Coordenação por locks | DECIDED | Locks são de banco, transações são curtas, cálculos são refeitos após lock e integrações externas ficam fora. Uma ordem global/determinística deve ser respeitada; ordens já decididas incluem `Return → Payment` para criar Refund de Return. |

## 7. Chargeback e restituições externas

| Registro | Estado | Decisão consolidada |
|---|---|---|
| Família PEND-008 | DECIDED | Evidência autoritativa de chargeback/restituição externa deve ser detectada, registrada e bloquear movimentos incompatíveis. |
| Família PEND-008 | DECIDED | Refund pode alcançar condição equivalente a `SATISFIED_EXTERNALLY` quando a obrigação foi satisfeita de modo autoritativamente comprovado fora do fluxo normal. |
| PEND-008.2 / PEND-008.3 | DECIDED — Opção B | Spacefit não gerencia integralmente contestações nem representa o lojista perante Mercado Pago, banco ou emissor. A limitação deve constar da entrega e do contrato, sujeita a validação jurídica. |
| Família PEND-008 | DECIDED — Opção A | Chargeback parcial ou sem correspondência inequívoca cria conflito financeiro e bloqueia novos movimentos no Payment até reconciliação. Não há rateio automático nem alocação administrativa no MVP. |

## 8. Segurança, autorização e operação

| Registro | Estado | Decisão consolidada |
|---|---|---|
| SEC-WO-001 | OPEN / RELEASE BLOCKER | Threat model, controles, testes adversariais, concorrência, fault injection, reconciliação e evidências são obrigatórios antes da produção do mecanismo de cancelamento/refund/return. |
| Autorização | DECIDED | Ações administrativas usam autorização granular no backend e relação canônica entre ator e recurso. Frontend não concede autoridade. |
| Retry operacional | DECIDED | No MVP, somente retry manual de Refund quando permitido é exposto ao owner; reconciliação financeira permanece interna e consultiva. |
| Observabilidade | DECIDED — Opção B | MVP usa sinais proporcionais: idade de pendências, workers, outbox/inbox/DLQ/leases, estados críticos, alertas e runbook mínimo; dashboard completo fica POST-MVP. |
| Retenção | DECIDED — Opção B | Retenção é por classe de dado. Ledger/auditoria preservam integridade e referências mínimas; dados pessoais podem ser eliminados, anonimizados ou pseudonimizados quando permitido. Sem períodos arbitrários. |
| Backup/restauração | DECIDED — Opção A | Produção requer backup recuperável, protegido e testado. Após a restauração, workers financeiros permanecem pausados até consistência, intervalo perdido, provedor e mecanismos duráveis serem reconciliados e a retomada ser liberada explicitamente. |
| Staging | DECIDED — Opção A | Staging isolado, reproduzível e preferencialmente sob demanda, com banco, secrets, contas de teste e dados separados de produção. Produção não é ambiente de testes adversariais. |
| Gate jurídico | DECIDED — Opção A | Validação jurídica bloqueia compras reais dos fluxos afetados, mas não desenvolvimento, documentação técnica, staging ou apresentação. Mudança material exige nova avaliação. |

## 9. Recuperação de senha por código de e-mail

| Registro | Estado | Decisão consolidada |
|---|---|---|
| FR-011 / Complemento Phase 6 | DECIDED / NOT IMPLEMENTED | Usuário pode recuperar acesso por código temporário enviado ao e-mail cadastrado, com resposta neutra, validação do código e definição de nova senha. |
| Baseline de segurança | DECIDED | Código criptograficamente seguro, expirável, de uso único, com representação persistida segura, limite de tentativas, rate limiting, controle de reenvio, proteção contra enumeração, invalidação de códigos anteriores conforme a política e concorrência segura. |
| Baseline de segurança | DECIDED | Auditoria não registra código nem senha; a nova senha segue a política vigente; o backend é autoridade sobre validade, expiração e tentativas. |
| Tratamento de sessões | PENDING — TÉCNICO/SEGURANÇA | Definir formalmente a política após a redefinição. A evidência atual mostra suporte para invalidar todas as sessões por principal; a recomendação de segurança é revogar todas as sessões ativas após o sucesso. |
| Parâmetros | PENDING — BASEADO EM EVIDÊNCIA | Quantidade de dígitos, expiração, tentativas, intervalo de reenvio e limites de frequência serão definidos com justificativa técnica e testes; nenhum número foi aprovado na entrevista. |

**Complemento posterior:** as duas linhas de pendência acima preservam o snapshot da Phase 6. A [política de sessões foi decidida em 2026-11-05](owner-recovery-session-policy-2026-11-05.md), e a [política do código foi decidida parcialmente em 2026-11-06](owner-recovery-code-policy-2026-11-06.md). PEND-TECH-001 continua aberto no escopo restante; as decisões não comprovam implementação ou validação.

## 10. Itens POST-MVP explícitos

- cancelamento parcial pré-envio e alteração de pedido;
- logística reversa automatizada, etiqueta, coleta e rastreamento;
- troca com ajuste financeiro;
- abatimento proporcional (`PRICE_REDUCTION`);
- retry financeiro automático por lista de permissões segura;
- dashboard operacional/técnico financeiro completo;
- granularidade por unidade dentro do mesmo ReturnItem;
- gestão integral de chargebacks/contestações;
- exposição administrativa de `FORMALLY_RELEASED`;
- motor jurídico genérico.

## 11. Autoridade e rastreabilidade

As decisões acima vieram de respostas explícitas da proprietária durante a Phase 6. Os requisitos derivados estão em `docs/02-requirements/`; conflitos com o estado atual estão em `docs/09-management/conflicts.md`; pendências remanescentes estão em `docs/09-management/pending-decisions.md`.

## Complemento posterior — PEND-TECH-008/009, 2026-10-27

A [decisão explícita](owner-completion-lock-coordination-2026-10-27.md) substitui apenas a leitura de “notificações em estado terminal permitido” que exigisse confirmação externa: obrigação de notificação duravelmente registrada e recuperável satisfaz o predicado de Completion. Demais efeitos obrigatórios e ausência de ambiguidade permanecem. Ordem global de locks decidida; detalhes de Refund/Return ainda pendentes conservam seu escopo. Linhas históricas acima preservadas.

## Confirmação posterior do corte de cancelamento, 2026-11-08

Ao dizer “Quando ja estiver em entrega so pode devolver”, o owner confirmou que o despacho (`SHIPPED`) encerra o cancelamento pré-envio do pedido, inclusive enquanto ele está em trânsito. A solicitação de devolução segue a elegibilidade de pedido entregue e as etapas previstas em FR-004/005. A confirmação se restringe ao cancelamento do pedido. A decisão específica sobre desistência de Return está registrada a seguir. [Contrato de Cancellation](../../03-architecture/cancellation-contract.md) · [Sprint 13](../sprints/sprint-13.md) · [FR-004/005](../../02-requirements/functional-requirements.md#fr-004--solicitação-e-acompanhamento-de-return) · [PEND-TECH-007](../pending-decisions.md).

## Desistência integral de Return antes do recebimento, 2026-11-08

**DECIDED.** O owner respondeu “Pode” à recomendação de permitir que o cliente proprietário autenticado registre a desistência de toda a Return ou que um operador autorizado a registre mediante pedido expresso e rastreável desse cliente. A desistência exige que a loja ainda não tenha recebido fisicamente nenhum dos itens dessa Return.

O efeito se limita à liberação explícita, atômica e auditável das quantidades comprometidas pela Return, conforme BR-015. A operação não altera Order, estoque ou Refund. O contrato ainda deve tratar a concorrência com o recebimento, revalidando a ausência de recebimento para aplicar a desistência. O recorte aprovado é a Return inteira. Desistência por ReturnItem, encerramento unilateral pela loja, nomes de estados e terminais de recusa seguem fora desta decisão. [BR-015](../../02-requirements/business-rules.md) · [PEND-TECH-007](../pending-decisions.md).

## Retirada de um ReturnItem inteiro ainda não recebido, 2026-11-08

**DECIDED.** O owner respondeu “Permitir retirar um item inteiro (recomendado)”. O cliente proprietário autenticado pode retirar uma linha inteira da devolução antes de a loja receber qualquer unidade daquela linha. Um operador autorizado pode registrá-la mediante pedido expresso e rastreável desse cliente. A regra se aplica mesmo se a loja já tiver recebido outro item da mesma Return.

A retirada libera somente a quantidade comprometida pelo ReturnItem selecionado, de forma atômica e auditável. As unidades da linha são tratadas juntas. Os outros itens seguem seu fluxo, com os recebimentos e o histórico preservados. O contrato deve tratar a concorrência com o recebimento da linha selecionada. A decisão se limita à retirada da linha. O encerramento quando não restarem itens tem decisão própria abaixo. [BR-014/015](../../02-requirements/business-rules.md) · [PEND-TECH-007](../pending-decisions.md).

## Análise pela loja antes do recebimento de Return, 2026-11-08

**DECIDED.** O owner respondeu “Manter em análise”. No MVP, antes de receber fisicamente qualquer item de uma Return já aberta, a loja registra um motivo auditável para a análise e mantém a devolução em análise, sem encerrá-la por recusa definitiva. Casos duvidosos seguem para revisão.

Os critérios objetivos da triagem na abertura e as resoluções após inspeção seguem suas regras próprias. Esta decisão trata apenas da análise de uma Return já aberta antes do primeiro recebimento. O recorte de resolução após inspeção no MVP está registrado abaixo. [FR-004/005](../../02-requirements/functional-requirements.md) · [BR-018](../../02-requirements/business-rules.md) · [PEND-TECH-007](../pending-decisions.md).

## Encerramento por desistência antes do recebimento, 2026-11-08

**DECIDED.** O owner respondeu “Encerrar por desistência”. A retirada da última linha de uma Return sem qualquer recebimento físico encerra a devolução por desistência. O encerramento preserva o histórico e libera apenas os compromissos aplicáveis, conforme BR-015. O desfecho é registrado sem `ReturnCompletion`. Se algum item já foi recebido, o processamento normal segue para os itens recebidos. Aplicam-se os atores já decididos para a desistência. A representação em estados e o tratamento da concorrência com o recebimento permanecem no contrato a definir. [BR-014/015](../../02-requirements/business-rules.md) · [Checklist de ReturnCompletion](../../03-architecture/completion-checklists.md#returncompletion).

## Avaliação de item sem resolução aprovada no MVP, 2026-11-09

**DECIDED.** O owner respondeu “Manter em avaliação no MVP (recomendado)”. Depois do recebimento físico e da inspeção, o `ReturnItem` sem resolução aprovada fica em `HOLD_FOR_EVALUATION`, com motivo auditável e pendência visível. O MVP mantém esses casos em avaliação, sem `NO_REFUND` autônomo ou negação automática. A pendência impede o selo de `ReturnCompletion`.

Refund devido e troca equivalente autorizada seguem as regras próprias. Um catálogo futuro de motivos de `NO_REFUND` exige aprovação do owner. BR-018 continua exigindo fundamento estruturado para qualquer resolução `NO_REFUND` que venha a ser aprovada. [BR-018](../../02-requirements/business-rules.md) · [FR-005/006](../../02-requirements/functional-requirements.md) · [Checklist de ReturnCompletion](../../03-architecture/completion-checklists.md#returncompletion).

## Autoridade para autorizar Return, 2026-11-09

**DECIDED.** O owner respondeu “Dono ou operador com permissão (recomendado)”. O dono da loja ou um operador com permissão específica pode autorizar uma devolução elegível. Antes de comprometer as quantidades e avançar para `AWAITING_RETURN`, a operação revalida a elegibilidade sob lock e recalcula a quantidade disponível. A decisão registra o responsável em trilha auditável.

A autorização da devolução é uma ação distinta do recebimento, da inspeção e da autorização de troca. Cada ação segue seus próprios requisitos e autoridades. [PEND-003.3](#3-return) · [BR-014](../../02-requirements/business-rules.md) · [FR-005/006](../../02-requirements/functional-requirements.md).

## Chegada fora do fluxo de Return, 2026-11-09

**DECIDED.** O owner respondeu “Registrar exceção no sistema (recomendado)”. Quando um produto chega antes da autorização, após a retirada da linha ou desistência, ou sem linha correspondente, o sistema registra uma exceção auditável e visível para análise por pessoa autorizada. Esse registro é distinto do recebimento formal em `RECEIVED`.

A chegada excepcional, por si só, não reabre nem transita a Return, não compromete, libera ou consome quantidades e não gera movimento de estoque ou Refund. Um tratamento posterior válido exige revalidar o caso no fluxo aplicável. A decisão especifica o registro e os limites de seus efeitos. Destinação física, procedimento de regularização e delegações específicas ficam fora desse recorte. [FR-005](../../02-requirements/functional-requirements.md#fr-005--recebimento-físico-inspeção-e-resolução) · [UC-005](../../02-requirements/use-cases.md#uc-005--receber-inspecionar-e-resolver-uma-return).
