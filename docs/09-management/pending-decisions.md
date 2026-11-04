# Decisões pendentes

## Estado da entrevista

A Phase 6 foi encerrada. Os itens abaixo não reabrem a entrevista de produto: são pendências dependentes de evidência técnica, operacional, jurídica, fiscal, contábil ou do contrato real do provedor. Nenhuma delas pode ser resolvida por suposição.

| ID | Categoria | Estado | Decisão/evidência necessária | Impacto |
|---|---|---|---|---|
| PEND-TECH-001 | Segurança de Identity | PENDING | Definir comprimento/alfabeto do código de recuperação, expiração, tentativas, intervalo de reenvio, limites de frequência e política de emissão concorrente com modelo de ameaças e testes. | Segurança da conta e experiência do usuário. |
| PEND-TECH-002 | Segurança de Identity | PENDING | Formalizar invalidação de sessões após a redefinição. Recomendação: todas as sessões mantidas no servidor; verificar atomicidade entre troca de senha, consumo do processo e revogação. | Sequestro de sessão após recuperação. |
| PEND-TECH-003 | Notificação | PENDING | Escolher provedor/canal de e-mail e política durável para código de recuperação; validar proteção de conteúdo, entrega e observabilidade. | Disponibilidade e confidencialidade da redefinição. |
| PEND-TECH-004 | Refund | PENDING | Fechar enums e transições exatas de Refund e RefundAttempt sem contrariar os conceitos já decididos. | Persistência, API, workers e constraints. |
| PEND-TECH-005 | Mercado Pago | PENDING | Identificar e documentar produto/API/endpoint reais para refund, idempotência, consulta, webhooks, refunds parciais, códigos e saldo insuficiente usando documentação oficial correspondente. | Integração financeira e SEC-WO-001. |
| PEND-TECH-006 | Refund | PENDING | Definir restrições finais, identidade idempotente, claim/lease, política de reconciliação e retenção de Attempts. | Duplicidade e recuperação. |
| PEND-TECH-007 | Return | PENDING | Fechar nomes/transições da máquina compartilhada, atores, motivos estruturados, inspeção e catálogo de resoluções sem criar motor jurídico. | API, modelo e UI pós-venda. |
| PEND-TECH-008 | Conclusão | DECIDED — implementação pendente | Owner 2026-10-27: efeitos de negócio concluídos + obrigação de notificação durável/recuperável; confirmação externa não condiciona Completion. [Decisão](decisions/owner-completion-lock-coordination-2026-10-27.md). | Consolidação documental COMPLETION-001; implementação/provas nas Tasks respectivas. |
| PEND-TECH-009 | Coordenação por locks | DECIDED — implementação pendente | Order → Return → Payment → Refund → RefundAttempt → Stock; somente locks necessários, IDs determinísticos, revalidação pós-lock, nenhum provider sob lock. [Decisão](decisions/owner-completion-lock-coordination-2026-10-27.md). | Mesma política para HTTP/async/retry; estados específicos de Refund/Return permanecem pendentes. |
| PEND-TECH-010 | Mensageria | DECIDED — implementação pendente | Owner aprovou Q1–Q4 em 2026-09-29: Identity/Customer, Reporting/Notification e limpeza Catalog/Storefront são internos via Registry; transporte realmente externo usa outbox em publicação separada; responsabilidade operacional funcional é Owner / Technical Operator. [Matriz canônica](../03-architecture/event-publication-decisions.md). | Migração, recovery, testes e operação permanecem nas Tasks; decisão não prova entrega segura. |
| PEND-OPS-001 | Observabilidade | PENDING | Definir limites a partir da operação real, sem números arbitrários, e escolher métricas/alertas existentes que serão reutilizados. [Catálogo e processo de seleção](../08-operations/monitoring.md) consolidados documentalmente na Sprint 11; pessoas/canais, valores por ambiente e validação de alertas permanecem pendentes nas Tasks próprias. | Detecção de pendências críticas. |
| PEND-OPS-002 | Backup | PENDING | Definir tecnologia, RPO, RTO e retenção conforme a infraestrutura de produção. | Continuidade e restauração segura. |
| PEND-DATA-001 | Retenção e privacidade | PENDING | Validar períodos e bases de retenção com assessoria jurídica, fiscal e contábil; definir anonimização/pseudonimização por classe. | LGPD, auditoria e histórico. |
| PEND-LEGAL-001 | Consumidor e legislação | PENDING / RELEASE GATE — NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION | Validar formalmente política, sete dias/encerramento, avisos, exceções e direitos antes da operação definitiva; baseline atual e textos provisórios autorizados para engenharia/homologação. | Gate jurídico de release; não bloqueia Ready/AC/DoD técnicos. |
| PEND-LEGAL-002 | Contrato | Business/Product: DECIDED; Contractual Legal Validation: PENDING / RELEASE GATE | Software/conta e operação financeira do lojista, sem custódia/intermediação pela SpaceFit; logística física lojista/operador; defeito do software separado. Redação contratual definitiva exige validação profissional. | Contrato/release; não bloqueia engenharia/homologação. |
| PEND-INFRA-001 | Staging | PENDING | Selecionar provisionamento e isolamento concreto, incluindo secrets, contas do provedor, webhooks e dados sintéticos. | Validação pré-produção. |
| PEND-SEC-001 | Segurança financeira | OPEN / RELEASE BLOCKER | Concluir SEC-WO-001 com modelo de ameaças, controles, implementação, testes, evidências e risco residual. | Liberação de Refund. |
| PEND-SEC-002 | Segurança de Identity / suporte | PENDING | Owner deve decidir a fronteira do suporte/admin em password recovery: apenas orientação para o fluxo comum ou ação administrativa restrita, com autoridade, auditoria e ausência de acesso/reuso do segredo. O threat model `ID-THR-18` e a lacuna `IDENT-A12` não autorizam criar bypass. | Bloqueia `TASK-PASSWORD-RECOVERY-007` e a validação integral de `SEC-IDENT-001`; não altera a decisão já tomada sobre recovery por código de e-mail. |

`PEND-TECH-010` foi respondido explicitamente pelo owner em Q1–Q4 e reconciliado na [matriz canônica](../03-architecture/event-publication-decisions.md). A [preparação anterior](../../support/assessments/audit/pend-tech-010-decision-preparation-2026-09-29.md) permanece evidência histórica PROPOSED. Retenção temporal e frequência concretas de limpeza das publicações concluídas do Registry **não foram decididas**: validar prazo em `PEND-DATA-001` e frequência/parâmetros operacionais em `PEND-OPS-001`, sem remover publicações necessárias para retry/recovery. O PEND arquitetural está DECIDED; implementação e validação não estão concluídas.

### PEND-SEC-002 — fronteira de suporte/admin no password recovery

- **Categoria / estado / prioridade:** segurança de Identity; `PENDING`; `CRITICAL` para liberar o recovery do MVP, sem criar novo gate para as demais capacidades.
- **Contexto e evidência:** `SEC-IDENT-001` exige análise de abuso administrativo; `ID-THR-18` modela o risco, e `IDENT-A12` demonstrou que faltava owner de implementação. A Phase 18 classificou o gate como não pronto. A decisão de recovery por código de e-mail continua válida.
- **Alternativas conhecidas:** (a) suporte apenas orienta o usuário no fluxo comum e não executa ação de recovery; (b) ação administrativa estritamente delimitada, autorizada e auditada, sem ler/reusar código ou senha. Escopo, necessidade e viabilidade da alternativa (b) não estão aprovados.
- **Impacto:** define controles/procedimento e testes de `TASK-PASSWORD-RECOVERY-007`; ausência de decisão bloqueia seu DONE e a evidência `IDENT-A12` do gate `SEC-IDENT-001`.
- **Documentos/componentes afetados:** `docs/05-security/security-requirements.md`, `identity-public-endpoint-threat-model.md`, `docs/06-quality/security-evidence-matrix.md`, `EPIC-PASSWORD-RECOVERY`, autorização/auditoria de Identity e runbook de suporte se existir.
- **Decisão necessária do owner:** quem pode auxiliar, quais ações são permitidas/proibidas, como a autorização e a auditoria são verificadas, e se há algum fluxo administrativo a implementar. Nenhuma opção é aceita por esta linha.

### PEND-LEGAL-001/002 — reconciliação explícita em 2026-09-30

Histórico: ambos eram registrados PENDING / RELEASE GATE; a Phase 17 da Sprint 7 manteve 004 com dependência aberta. O owner agora [aprovou a baseline para engenharia e homologação](decisions/owner-legal-engineering-decision-2026-09-30.md), incluindo textos provisórios versionáveis, implementação integral e conclusão técnica. **PEND-LEGAL-001 NÃO BLOQUEIA ENGENHARIA:** Ready, planning, migrations/endpoints/UI, testes, AC/DoD e homologação não exigem parecer final. Continua PENDING para conteúdo jurídico definitivo/operação comercial e Phase 18.

PEND-LEGAL-002 separa negócio DECIDED de validação contratual PENDING. Decisões permanentes na [baseline contratual](../10-client/legal/contract-responsibility-baseline.md); revisões futuras no [registro de atenção](../10-client/legal/owner-legal-attention-register.md). Não fechar nenhum gate jurídico nem declarar conformidade definitiva. Outros PENDs/gates conservam seu escopo; não promover Task com HARD ou blocker técnico/segurança/infra/dados/operação aberto.

## Regras

- Pendência técnica não autoriza um comportamento padrão silencioso.
- Números operacionais devem vir de modelo de ameaças, contrato do provedor, medição ou validação especializada.
- `PEND-SEC-001` não bloqueia documentação, desenvolvimento ou staging; bloqueia a liberação do mecanismo financeiro em produção.
- `PEND-SEC-002` foi identificado na reentrada focal das Phases 12–13 após a Phase 18. A decisão exige owner e evidência do fluxo de suporte; nenhuma alternativa foi aceita por inferência.

## PEND-TECH-008/009 — histórico e aplicação

PENDING até o checkpoint da Sprint 9; DECIDED pelo owner em 2026-10-27. A [decisão canônica](decisions/owner-completion-lock-coordination-2026-10-27.md) preserva a proposta anterior e define as obrigações de mensageria e a ordem global. Decisão não comprova runtime nem fecha PEND-TECH-004–007, CONF-011, riscos ou gates de segurança.

## Revisão de classificação — 2026-10-27

[Checkpoint de reconciliação](../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md): 008/009/010 já DECIDED (A); ausência de runtime é E. Cancelamento básico e movimentos causais de estoque são B/G dentro de decisões aprovadas, sem fechar PEND-TECH-004–007. PEND-OPS-001 não bloqueia inventário/processo de thresholds (OPERATIONS-READINESS-001), cujo AC preserva o próprio PEND. Valores/configuração permanecem C/D. E-mail de recovery e Cancellation já é canal aprovado; provider/proteção do conteúdo de recovery em 003 conservam escopo C/D. Gate jurídico permanece F. Nenhuma nova decisão material recebida neste run; detalhes de sessões002 continuam exigindo owner.
