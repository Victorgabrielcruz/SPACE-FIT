# Cancellation — derivação técnica do contrato aprovado

## Autoridade e limites

**Atualização Sprint 13:** CANCELLATION-001 preserva intenção imutável/POST original. CANCELLATION-002 implementa confirmação local explícita em `/cancellation/confirmation`, com Order row lock, releitura/autorização, `CANCELLED`, decisão causal imutável e audit atomicamente. `orders.cancellation_decision` referencia processo pelo cancellationId, identidade estável para consumidores futuros; timestamp/ator/correlation da decisão não reescrevem a intenção original. A linha persistida é recuperável por consulta, não comprova entrega via Registry nem execução de consumidor. Efeitos e Completion continuam NOT IMPLEMENTED nas Tasks posteriores. Declarações históricas de runtime ausente abaixo referem-se à derivação de 2026-10-27. [Contrato HTTP](../04-api/api.md) e [Sprint 13](../09-management/sprints/sprint-13.md).

CONFIRMED / detalhe técnico derivado em 2026-10-27; runtime NOT IMPLEMENTED. Este documento não registra nova decisão de produto. Fontes: [Phase 6 §1](../09-management/decisions/phase-6-decision-register.md), [FR-002/013](../02-requirements/functional-requirements.md), [BR-002–007/027](../02-requirements/business-rules.md), [ADR-001](adr/ADR-001-simplified-order-and-post-sale-model.md), [ADR-003](adr/ADR-003-return-exchange-and-stock-semantics.md), [owner 008/009](../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md) e [checklist de Completion](completion-checklists.md).

Reavaliação de [CANCELLATION-001](../09-management/implementation/epics/EPIC-CANCELLATION/tasks/TASK-CANCELLATION-001-persist-cancellation-process.md): não foi identificada transição de negócio ausente que impeça seu escopo de persistência, comando/consulta e ownership. A exigência anterior de aprovação de todos os enums dos consumidores extrapolava esse escopo. Refund/Return conservam suas decisões materiais próprias.

## Contrato mínimo e representação de progresso

| Dimensão | Representação técnica derivada | Origem / consequência |
| --- | --- | --- |
| Identidade | cancellationId, orderId único, causa idempotente estável, actorId, timestamps de servidor e correlationId | FR-002, Phase 6: um processo canônico, duplicatas recuperam a mesma identidade; nunca novo Refund por novo request |
| Solicitação registrada | Registro durável de intenção; a ausência da decisão local é representada explicitamente como não confirmada | Não equivale a Order CANCELLED, aprovação de elegibilidade ou efeitos financeiros; evita apresentar mera persistência como cancelamento concluído |
| Decisão local | Referência à transição/histórico de Order CANCELLED, comprovada pela authority Order | Somente o proprietário autenticado, integralmente, em IN_PREPARATION; primeiro commit válido vence contra SHIPPED, com revalidação sob lock |
| Efeito obrigatório | Por efeito: satisfação ainda não comprovada ou satisfeita, com referência causal à evidência original; diagnóstico separado para pendência, ação ou reconciliação informada pela authority | Não criar enums financeiros paralelos nem inferir sucesso de envio de evento. Ausência de evidência significa não satisfeito |
| Refund | Referência à obrigação e resultado autoritativos; inicialmente satisfação não comprovada | Não fixar Refund/Attempt enums, retry financeiro, liberação ou ambiguidade. PEND-TECH-004–006 continuam próprios |
| Estoque | Referência causal à ONLINE_SALE_REVERSAL única da venda original | RETURN físico não substitui reversão; execução em STOCK-COMPENSATION-002 |
| Notificação | Obrigação durável/recuperável para e-mail ao owner e cliente; resultado de entrega externa separado | PEND-TECH-008/010: Registry interno, outbox externo, um mecanismo primário por boundary. Provider não condiciona Completion |
| Situação geral | Derivada: não concluído enquanto qualquer predicado obrigatório não estiver comprovado; concluído somente com selo válido e único | Nenhum estado terminal de abandono/falha que libere obrigação válida; estado derivado não altera as máquinas originais |

Os dois valores lógicos de satisfação são representação técnica de predicados aprovados, não novas opções de negócio. O nome do campo/enum pode seguir as convenções do módulo na implementação. A representação definida aqui não depende de conhecer o enum integral de Refund/Return: guarda referência e satisfação comprovada, sem decidir o resultado na authority consumidora.

## Unidade local e sequência das Tasks

CANCELLATION-001 entrega modelo persistente, migration aditiva, identidade única, comando/consulta autenticados, DTOs mínimos e testes de ownership/duplicata. Pode representar uma solicitação ainda não confirmada; não oferece um caminho alternativo que cancele Order ou origine obrigações sem a decisão atômica. CANCELLATION-002 implementa a confirmação local: Order lock → releitura/autorização/elegibilidade → CANCELLED + processo + intenção durável na mesma transação. Em rejeição por estado, não nasce cancelamento de negócio nem obrigação financeira. A integração final não pode deixar Order CANCELLED sem processo/intenção, nem confirmar solicitação antes desse commit.

CANCELLATION-003 conecta os consumidores; CANCELLATION-004 e COMPLETION-002/003 consolidam resultados e selo. Essas Tasks continuam HARDs reais para seus respectivos escopos; não se tornam predecessores de 001 apenas por conterem o runtime final. A entrega isolada de 001 não demonstra FR-002 integral nem autoriza disponibilizar o fluxo incompleto como cancelamento funcional.

## API, segurança e dados

Rotas/DTOs de solicitação e consulta são escolhas técnicas da Task de implementação. Preservar o [contrato existente de Order](../04-api/api.md): sessão, CSRF nas escritas, ownership server-side e ocultação de recurso alheio; os contratos finais devem ser documentados na Task, sem introduzir authority administrativa ou permitir valores financeiros no comando. A resposta distingue intenção registrada, confirmação local e satisfação dos efeitos; nenhum sucesso de transporte significa Completion.

Constraints aditivas garantem vínculo canônico/único por Order e causa, integridade referencial e histórico; SQL exige inspeção direta, pois o parser Graphify tem limitação conhecida. Não editar migrations aplicadas. Locks seguem 009, somente os necessários e nunca durante provider externo. Testes de 001 abrangem persistência/migration, IDOR, duplicata e representação conservadora de pendências; os de 002 comprovam cancel×ship, rollback integral e revalidação.

## AC/DoD de CANCELLATION-001

| Critério existente | Autoridade suficiente / obrigação futura |
| --- | --- |
| Identidade e vínculo único/canônico | FR-002 e Phase 6; constraints e testes ainda a implementar |
| Outro usuário não cria/consulta | FR-002 e contrato Order; IDOR e autorização ainda a testar |
| Duplicata não cria processo paralelo | Phase 6, FR-002 e 009; persistência/idempotência ainda a implementar |
| API/dados refletem apenas estados aprovados | Dimensões derivadas acima, sem nova transição de negócio; mapeamento e contrato ainda a testar/documentar |
| Cinco itens de DoD | Permanecem integralmente exigidos. Reconciliação promove READY; não marca execução, teste ou DONE |

Não fecha CONF-011, RISK-ARCH-001, SEC-WO-001, SEC-IDENT-001 ou PEND-SEC-001. Cleanup Registry PROPOSED. RELEASE NOT READY. Sem código, migration ou provider alterado nesta reconciliação.
