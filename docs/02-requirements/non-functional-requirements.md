# Requisitos não funcionais

## NFR-001 — Idempotência

- **Estado:** DECIDED
- Cancelamento, criação de Refund, execução/recuperação de RefundAttempt, compensação/reintegração de estoque, cumprimento de troca, notificações e conclusões devem tolerar requisição, evento, mensagem, webhook, retry e restart duplicados sem duplicar o efeito de negócio.

## NFR-002 — Concorrência transacional

- **Estado:** DECIDED
- Locks no banco de dados e constraints estruturais devem preservar as invariantes de transição de Order, saldo reembolsável, quantidade de Return e reserva entre threads, workers e instâncias da aplicação.
- Decisões devem ser recalculadas depois da aquisição do lock relevante.
- Chamadas externas não podem ocorrer enquanto locks de Order, Payment, Refund, Return ou Exchange estiverem mantidos.

## NFR-003 — Trabalho assíncrono durável

- **Estado:** DECIDED
- Trabalho assíncrono obrigatório deve ser persistido antes da confirmação e sobreviver a crash/restart.
- Executors em memória, threads ou somente `@Async` não constituem garantia de entrega.
- Publicação interna entre módulos e transporte externo não podem entregar a mesma publicação por dois mecanismos.

## NFR-004 — Auditabilidade e integridade histórica

- **Estado:** DECIDED
- Ações críticas registram ator/origem, timestamps, estado anterior/resultante, motivo, identificadores internos/externos e resultado sanitizado.
- Históricos financeiro, de estoque e de conclusão não são silenciosamente alterados ou apagados.
- Códigos, senhas, tokens, credenciais, segredos de webhook e dados pessoais/financeiros desnecessários nunca são auditados ou registrados em logs.

## NFR-005 — Autorização e minimização de dados

- **Estado:** DECIDED
- A autorização é aplicada nos casos de uso do backend e nas relações entre recursos; identificadores enviados pelo cliente não concedem acesso.
- O cliente acessa apenas recursos próprios; acesso administrativo fica limitado aos pedidos/devoluções gerenciados e aos dados pessoais necessários.
- Controles contra IDOR/BOLA, mass assignment e elevação de privilégio são obrigatórios.

## NFR-006 — Segurança financeira

- **Estado:** DECIDED / RELEASE BLOCKED BY SEC-WO-001
- Over-refund, Refund duplicado, retry cego após ambiguidade ou obrigação financeira invisível não são aceitáveis.
- `RISK-FIN-006` (falso negativo de reconciliação) e over-refund sob concorrência são release blockers.
- Operações financeiras devem usar a idempotência do provedor quando suportada/exigida, além de invariantes locais independentes.

## NFR-007 — Observabilidade e operação

- **Estado:** DECIDED
- O MVP fornece estado, métricas e logs estruturados suficientes para detectar trabalho financeiro envelhecido, ação ou reconciliação necessária, workers sem saúde, falhas de outbox/inbox/DLQ/lease e processamento parado.
- Alertas e runbook mínimo são obrigatórios; dashboard operacional completo não é.
- Observabilidade nunca é fonte de autoridade financeira.

## NFR-008 — Privacidade e retenção

- **Estado:** DECIDED
- Retenção é definida por classe de dado e pela finalidade/base aplicável.
- Encerramento da conta ou pedido de exclusão não pode apagar em cascata o histórico financeiro/pós-venda obrigatório.
- Referências necessárias podem permanecer enquanto dados pessoais são eliminados, anonimizados ou pseudonimizados quando permitido.

## NFR-009 — Backup e restauração segura

- **Estado:** DECIDED
- Backups de produção devem ser protegidos, recuperáveis e periodicamente testados por restauração.
- Após restore, workers capazes de produzir efeitos financeiros permanecem pausados até que intervalo perdido, estado do provedor, consistência do banco, outbox, inbox e leases sejam reconciliados e a retomada seja explicitamente autorizada.

## NFR-010 — Staging isolado

- **Estado:** DECIDED
- Um ambiente de staging reproduzível, preferencialmente sob demanda, usa banco, secrets, contas, credenciais de teste do provedor e dados sintéticos separados.
- Ele deve suportar aplicação implantada, migrations, workers, webhooks, outbox/inbox, restart e a integração de teste oficialmente suportada pelo provedor.
- Produção nunca é utilizada para testes financeiros adversariais ou experimentais.

## NFR-011 — Gate jurídico de liberação

- **Estado:** DECIDED
- Antes de compras reais, políticas, termos, avisos de checkout, privacidade/retenção e limites contratuais afetados devem receber validação jurídica e corresponder ao comportamento implementado.
- Esse gate não bloqueia engenharia, Ready/planning, implementação integral/migrations/endpoints/UI, textos provisórios versionáveis, testes, AC/DoD/conclusão técnica ou homologação com cliente. [Decisão explícita do owner em 2026-09-30](../09-management/decisions/owner-legal-engineering-decision-2026-09-30.md); staging/deploy/ações reais continuam exigindo autorização aplicável separada.

## NFR-012 — Segurança da recuperação de senha

- **Estado:** DECIDED / NOT IMPLEMENTED
- Respostas públicas e comportamento observável devem resistir à enumeração de contas.
- Geração, armazenamento, comparação, expiração, esgotamento de tentativas, invalidação por reenvio e consumo final do segredo de recuperação devem ser autoritativos no servidor e seguros sob concorrência.
- Abuso de solicitação e validação deve ser limitado por controles efetivos entre múltiplas instâncias da aplicação. Formato, validade, orçamento, processo ativo único e substituição no reenvio seguem as [decisões parciais de PEND-TECH-001](../09-management/decisions/owner-recovery-code-policy-2026-11-06.md); quota/intervalo por identidade, substituição após expiração/esgotamento e falha segura também foram aprovados no mesmo registro. Edge/IP continua pendente. Implementação e prova concorrente ainda são exigidas.
- O reset bem-sucedido deve invalidar o processo de recuperação e todas as sessões server-side, inclusive a atual, exigindo login normal; política aprovada em [PEND-TECH-002](../09-management/decisions/owner-recovery-session-policy-2026-11-05.md). Integração segura sob falha/concorrência permanece sem implementação/validação demonstrada.

## NFR-013 — Gate de testes e evidências

- **Estado:** DECIDED
- Comportamentos críticos financeiros e de segurança exigem testes executáveis e evidências preservadas ligando ameaça → requisito → controle → teste → resultado → risco residual.
- Falhas em testes de duplicidade/over-refund, IDOR/BOLA, autoridade financeira do cliente, timeout/reconciliação, saldo insuficiente, conclusão prematura, autenticidade de webhook ou perda por crash/restart bloqueiam a liberação.
