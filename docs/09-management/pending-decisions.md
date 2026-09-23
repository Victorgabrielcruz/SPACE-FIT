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
| PEND-TECH-008 | Conclusão | PENDING | Fechar a lista formal de verificação de CancellationCompletion e ReturnCompletion a partir das fontes canônicas e da ordem global de locks. | Conclusão prematura/deadlock. |
| PEND-TECH-009 | Coordenação por locks | PENDING | Mapear todas as transações entre múltiplos agregados e publicar a ordem canônica completa de locks. | Deadlock e consistência. |
| PEND-TECH-010 | Mensageria | PENDING | Aplicar a divisão Modulith/outbox a cada publicação e confirmar que nenhuma usa entrega dupla; definir DLQ e recuperação quando necessário. | Perda ou duplicação de efeitos. |
| PEND-OPS-001 | Observabilidade | PENDING | Definir limites a partir da operação real, sem números arbitrários, e escolher métricas/alertas existentes que serão reutilizados. | Detecção de pendências críticas. |
| PEND-OPS-002 | Backup | PENDING | Definir tecnologia, RPO, RTO e retenção conforme a infraestrutura de produção. | Continuidade e restauração segura. |
| PEND-DATA-001 | Retenção e privacidade | PENDING | Validar períodos e bases de retenção com assessoria jurídica, fiscal e contábil; definir anonimização/pseudonimização por classe. | LGPD, auditoria e histórico. |
| PEND-LEGAL-001 | Consumidor e legislação | PENDING / RELEASE GATE | Validar política de trocas/devoluções/cancelamentos/refunds, prazo e limite do sétimo dia, avisos de entrega, exceções e não renúncia de direitos. | Compras reais. |
| PEND-LEGAL-002 | Contrato | PENDING / RELEASE GATE | Validar delimitação de chargeback/contestações e responsabilidade operacional por logística/entrega externa. | Contrato e riscos do lojista. |
| PEND-INFRA-001 | Staging | PENDING | Selecionar provisionamento e isolamento concreto, incluindo secrets, contas do provedor, webhooks e dados sintéticos. | Validação pré-produção. |
| PEND-SEC-001 | Segurança financeira | OPEN / RELEASE BLOCKER | Concluir SEC-WO-001 com modelo de ameaças, controles, implementação, testes, evidências e risco residual. | Liberação de Refund. |

## Regras

- Pendência técnica não autoriza um comportamento padrão silencioso.
- Números operacionais devem vir de modelo de ameaças, contrato do provedor, medição ou validação especializada.
- `PEND-SEC-001` não bloqueia documentação, desenvolvimento ou staging; bloqueia a liberação do mecanismo financeiro em produção.
