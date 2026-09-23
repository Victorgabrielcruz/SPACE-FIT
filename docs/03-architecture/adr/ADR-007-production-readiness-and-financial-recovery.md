# ADR-007 — Prontidão para produção e recuperação financeira

## Estado

Aceito

## Contexto

Processamento assíncrono financeiramente crítico não pode ser considerado pronto para produção apenas porque o happy path funciona.

## Alternativas consideradas

- depender de logs e inspeção manual;
- adiar controles operacionais e de segurança para depois do lançamento;
- estabelecer controles proporcionais ao MVP e gates explícitos de liberação.

## Decisão

O MVP exige evidências da `SEC-WO-001`, observabilidade estruturada mínima, alertas e runbook, backups recuperáveis e testados, pausa e reconciliação segura após restore, staging isolado e reproduzível e validação jurídica antes de compras reais afetadas. Dashboard operacional completo fica POST-MVP.

## Justificativa

Os controles são proporcionais à escala inicial e tratam obrigações que não podem desaparecer, duplicar ou ser retomadas de forma insegura após falha de infraestrutura.

## Consequências

- a produção de Refund permanece bloqueada até a conclusão da SEC-WO-001;
- thresholds, RPO/RTO e tecnologias concretas continuam como decisões pendentes baseadas em evidência;
- procedimentos de restore devem reconciliar o banco de dados com a realidade do provedor externo;
- validação jurídica bloqueia o uso em produção, não o progresso da engenharia.

## Relacionamentos

NFR-006–011 e NFR-013; PEND-OPS-001/002; PEND-LEGAL-001/002; PEND-INFRA-001; PEND-SEC-001.

## Data

2026-09-20

## Responsável pela decisão

Proprietária do projeto
