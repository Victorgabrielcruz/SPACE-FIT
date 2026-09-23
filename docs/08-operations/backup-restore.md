# Backup e restauração segura

## Estado

`DESIGNED / NOT PROVISIONING-VERIFIED / NOT RESTORE-VALIDATED`.

NFR-009 e ADR-007 exigem backups protegidos, recuperáveis e testados. A arquitetura de produção aprovada seleciona PostgreSQL autogerenciado na VPS, backup PostgreSQL/WAL criptografado em Backblaze B2 separado e snapshot do host como camada adicional. A checklist do próprio documento ainda marca configuração e teste como pendentes.

Tecnologia detalhada, agenda, retenção, RPO e RTO operacionais continuam em PEND-OPS-002. Os valores numéricos citados em `production-architecture.md` conflitam com essa pendência e, até decisão do owner, estão classificados em CONF-012 como `NEEDS REVIEW`, não como compromisso operacional.

## Requisitos mínimos do backup

- cópia de banco e WAL fora do host de produção e protegida por criptografia/acesso mínimo;
- snapshot do host como camada adicional, nunca como única cópia do banco;
- migrations, versão do PostgreSQL e configuração necessária para reconstrução identificáveis;
- monitoramento de falha/atraso do backup sem registrar secrets;
- restauração periódica em ambiente isolado com evidência preservada;
- retenção e descarte alinhados a PEND-DATA-001 e à validação jurídica/fiscal/contábil.

## Checklist antes do restore

1. registrar incidente, período potencialmente perdido e autorização;
2. preservar host/banco afetado quando possível para investigação;
3. selecionar backup/WAL por evidência de integridade, não apenas pelo timestamp nominal;
4. preparar ambiente isolado e impedir conexões de clientes, webhooks e workers com efeitos externos;
5. identificar versão da aplicação, migrations e configuração compatíveis;
6. registrar quais filas, outbox, inbox, leases, uploads e estados do provider podem ter divergido.

## Checklist de validação após restore

Com workers capazes de efeitos financeiros ainda pausados:

1. confirmar integridade e migrations do banco;
2. delimitar o intervalo entre o ponto restaurado e a falha;
3. reconciliar Payment/Attempts e, quando existirem, Refund/RefundAttempts com o provider;
4. reconciliar outbox, inbox, filas, DLQs e leases, evitando redelivery não idempotente;
5. verificar sessões, auditoria, estoque e objetos externos referenciados;
6. executar verificações técnicas e de negócio aplicáveis em modo seguro;
7. documentar lacunas, incertezas e riscos residuais;
8. obter autorização explícita antes de reativar workers; retomar gradualmente e observar.

## Evidência obrigatória do exercício

- origem e identificador do backup/WAL/snapshot;
- ambiente isolado usado e controles contra efeitos externos;
- tempos medidos, sem promovê-los automaticamente a RPO/RTO aprovado;
- comandos/procedimento versionado realmente usado;
- resultado das verificações de banco, aplicação, mensageria e provider;
- incidentes, dados não recuperados e risco residual;
- responsável pela validação e pela autorização de retomada.

## Não definido nesta fase

Não foram definidos agenda, retenção, RPO, RTO, fornecedor alternativo, credenciais, comandos exatos ou thresholds. Esses itens dependem de PEND-OPS-002, PEND-DATA-001 e da infraestrutura realmente provisionada.
