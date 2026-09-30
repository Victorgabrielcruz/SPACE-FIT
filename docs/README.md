# Mapa da documentação canônica do Spacefit

## Como interpretar as fontes

- decisões explícitas da proprietária: `09-management/decisions/phase-6-decision-register.md`;
- comportamento esperado: escopo, requisitos, regras de negócio e ADRs;
- comportamento implementado: código, migrations, configuração e testes;
- divergências conhecidas entre esperado e implementado: `09-management/conflicts.md`;
- decisões ainda não tomadas: `09-management/pending-decisions.md`;
- histórico, evidências, drafts e referências não canônicas: [`support/`](../support/README.md).

Uma especificação de suporte não prevalece sobre a baseline aprovada. Um documento arquitetural marcado como `CONFLICTING` ou `NEEDS REVIEW` também não resolve silenciosamente uma divergência registrada.

## Produto

- [Escopo do MVP](01-product/mvp-scope.md)
- [Guia oficial da marca](01-product/brand-guide.md)

## Requisitos e regras

- [Requisitos funcionais](02-requirements/functional-requirements.md)
- [Requisitos não funcionais](02-requirements/non-functional-requirements.md)
- [Regras de negócio](02-requirements/business-rules.md)
- [Casos de uso](02-requirements/use-cases.md)
- [Matriz de rastreabilidade](02-requirements/traceability-matrix.md)

## Arquitetura

- [Arquitetura do backend](03-architecture/architecture.md)
- [Componentes, módulos e dependências](03-architecture/components.md)
- [Estado atual dos módulos](03-architecture/module-status.md)
- [Modelo e convenções de dados](03-architecture/data-model.md)
- [Catálogo de eventos](03-architecture/events.md)
- [Mensageria](03-architecture/messaging.md)
- [Home do storefront](03-architecture/frontend/storefront-home.md)
- [ADRs aceitos](03-architecture/adr/README.md)

Os documentos arquiteturais anteriores foram mantidos como canônicos apenas no escopo explicitado em seus avisos. Trechos de Order, Payment, entrega, pickup, Refund e pós-venda podem estar `CONFLICTING/NEEDS REVIEW`; nesses casos, requisitos, ADRs e o registro de conflitos definem a baseline-alvo.

## API

- [API HTTP atual, autenticação e erros](04-api/api.md)

## Segurança

- [Arquitetura de segurança](05-security/security-architecture.md)
- [Requisitos de segurança e gates](05-security/security-requirements.md)
- [Threat model dos endpoints públicos de Identity](05-security/identity-public-endpoint-threat-model.md)

## Qualidade e evidências

- [Estratégia de testes e evidências](06-quality/testing-strategy.md)
- [Matriz de evidências de segurança](06-quality/security-evidence-matrix.md)

## Infraestrutura e operações

- [Arquitetura de produção aprovada](07-infrastructure/production-architecture.md)
- [Integração de checkout com Mercado Pago](07-infrastructure/integrations/mercado-pago-checkout.md)
- [Operação e rollout de Payment](08-operations/payment-rollout.md)
- [Runbook operacional mínimo](08-operations/runbook.md)
- [Monitoramento e alertas](08-operations/monitoring.md)
- [Backup e restauração segura](08-operations/backup-restore.md)

## Gestão e rastreabilidade de decisões

- [Registro de decisões da Phase 6](09-management/decisions/phase-6-decision-register.md)
- [Decisões pendentes](09-management/pending-decisions.md)
- [Conflitos](09-management/conflicts.md)
- [Riscos](09-management/risks.md)
- [Dívida técnica](09-management/technical-debt.md)

## Planejamento de implementação

- [Roadmap de Implementation Epics](09-management/implementation/epic-roadmap.md)
- [Índice global de Tasks](09-management/implementation/task-index.md)
- [Epics e especificações canônicas de Tasks](09-management/implementation/epics/)
- [Sprint 01 — Quality Gate e fundações imediatas de segurança](09-management/sprints/sprint-01.md)
- [Roadmap de Sprints](09-management/sprints/sprint-roadmap.md)
- [Sprint 02 — contratos do quality gate e seleção controlada de checkout](09-management/sprints/sprint-02.md)

As Phases 12 e 13 foram concluídas como planejamento local e receberam reentrada focal após a Phase 18: 16 Epics estão no roadmap e 79 especificações canônicas de Tasks estão indexadas pelo `task-index.md`. O roadmap e as Tasks referenciam requisitos, ADRs, pendências, conflitos, riscos e gates canônicos sem substituí-los. GitHub Issues representam execução e apontam para os arquivos locais, sem duplicar ou substituir silenciosamente seu escopo.

A Phase 14 e sua reconciliação focal estão `COMPLETE`: o [GitHub Project Spacefit — Implementation Control](https://github.com/users/Victorgabrielcruz/projects/5) projeta os 16 Epics e as 79 Tasks como camada de controle de execução. Os arquivos Markdown locais continuam canônicos; Issues, campos, views, labels e relações remotas não substituem escopo, dependências, acceptance criteria, Definition of Done ou evidências exigidas. O [relatório original da Phase 14](../support/assessments/audit/phase-14-github-project-setup-report.md) preserva a publicação inicial de 15 Epics e 74 Tasks; o delta atual está no roadmap e no task-index.

A Phase 15 original permanece histórica: o [Sprint Plan 01](09-management/sprints/sprint-01.md) selecionou cinco Tasks, hoje encerradas em Done. O [relatório original da Phase 15](../support/assessments/audit/phase-15-sprint-planning-report.md) registra método, seleção, dependências e publicação. A [view Sprint 1 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/11) projeta exatamente essas cinco Tasks. A Phase 18 concluiu **RELEASE NOT READY**. O [Sprint Plan 02](09-management/sprints/sprint-02.md), a [view Sprint 2 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/12) e o [relatório focal da Phase 15](../support/assessments/audit/phase-15-sprint-02-planning-report.md) registram o novo compromisso publicado sem iniciar a Phase 16 nem alterar o resultado do release.

O relatório da Phase 7 é histórico e está preservado em [`support/assessments/audit/`](../support/assessments/audit/phase-7-consolidation-report.md). O relatório da Phase 8 fica no mesmo conjunto de avaliações.

## Cliente e experiência

- [Baseline de cláusulas e responsabilidades contratuais](10-client/legal/contract-responsibility-baseline.md)
- [Atenções para Owner, Cliente e Validação Jurídica](10-client/legal/owner-legal-attention-register.md)
- [Decisão do owner sobre engenharia/homologação e gates jurídicos — 2026-09-30](09-management/decisions/owner-legal-engineering-decision-2026-09-30.md)
- [Visão da solução do MVP](10-client/mvp-solution-overview.md)
- [Design system](10-client/design-system.md)
- [Assets oficiais usados pela documentação](10-client/assets/)

## Relatórios de auditoria

Os relatórios das Phases 7–15 são avaliações e registros históricos preservados em [`support/assessments/audit/`](../support/assessments/audit/), incluindo os fechamentos da [Phase 12](../support/assessments/audit/phase-12-implementation-epics-report.md), [Phase 13](../support/assessments/audit/phase-13-task-breakdown-report.md), [Phase 14](../support/assessments/audit/phase-14-github-project-setup-report.md) e a preparação local da [Phase 15](../support/assessments/audit/phase-15-sprint-planning-report.md). Eles explicam a consolidação, a auditoria, o planejamento e sua projeção operacional, mas não substituem as fontes canônicas acima.
