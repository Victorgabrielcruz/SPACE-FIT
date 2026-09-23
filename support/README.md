# Mapa da documentação de suporte

`support/` preserva material útil que não representa, por si só, o estado oficial atual do projeto. A fonte canônica deve ser procurada primeiro em [`docs/`](../docs/README.md).

## Classificações aplicadas

| Local | Classificação | Uso permitido |
|---|---|---|
| `assessments/audit/` | ASSESSMENT / HISTORICAL | Relatórios das fases concluídas e suas conclusões no momento da execução. |
| `assessments/product/` | ASSESSMENT / LEGACY | Inventários pontuais de produto preservados para comparação histórica. |
| `drafts/` | DRAFT / NOT IMPLEMENTED | Propostas que não comprovam comportamento existente nem decisão aceita. |
| `evidence/` | EVIDENCE / HISTORICAL ou GENERATED | Resultados datados, artefatos de validação e índices gerados. |
| `legacy-docs/` | LEGACY, OBSOLETE, SUPERSEDED ou CONFLICTING | Documentos substituídos ou incompatíveis com a baseline atual. |
| `references/` | SUPPORT / REFERENCE / NEEDS REVIEW | Material explicativo ou operacional útil, mas não canônico. |

## Inventário resumido

- `assessments/audit/phase-7-consolidation-report.md`: avaliação histórica da Phase 7;
- `assessments/audit/phase-8-documentation-organization-report.md`: relatório desta organização;
- `assessments/audit/phase-9-missing-documentation-report.md`: avaliação do fechamento das lacunas documentais comprovadas;
- `assessments/audit/phase-10-cross-validation-report.md`: cross-validation entre baseline, implementação, dados, configuração, infraestrutura, testes e segurança;
- `assessments/audit/phase-11-final-audit-report.md`: encerramento da auditoria e baseline oficial para planejamento;
- `assessments/audit/phase-12-implementation-epics-report.md`: registro histórico da decomposição em Implementation Epics;
- `assessments/audit/phase-13-task-breakdown-report.md`: fechamento histórico da decomposição dos 15 Epics em 74 especificações canônicas de Tasks;
- `assessments/audit/phase-14-github-project-setup-preparation.md`: plano de pré-publicação aprovado, preservado como evidência da autorização e do desenho remoto;
- `assessments/audit/phase-14-github-issue-manifest.md`: manifesto das 74 Issues de Tasks publicadas, derivado das especificações canônicas;
- `assessments/audit/phase-14-github-project-setup-report.md`: fechamento da Phase 14, com Project, Issues, campos, views, labels, relações e validação remota;
- `assessments/audit/phase-15-sprint-planning-report.md`: fechamento da Sprint Planning, com análise de candidatas, dependências, lanes, publicação restrita e validação remota da Sprint 01;
- `assessments/product/ouse-flow-functional-inventory-2026-09-12.docx`: inventário funcional anterior à baseline atual;
- `drafts/backend/modules/`: propostas de Notification e Reporting não encontradas na implementação;
- `drafts/infrastructure/local-development.md`: desenho de Docker cujos arquivos-alvo não existem integralmente;
- `evidence/testing/payment-validation-2026-09-13.md`: evidência de execução datada;
- `evidence/testing/task-quality-gate-001-2026-09-22.md`: evidência da execução da primeira Task da Sprint 1, incluindo baseline antes/depois, suítes dirigidas, regressão backend e handoff para review;
- `evidence/testing/task-quality-gate-002-2026-09-22.md`: evidência da correção do bootstrap de `event_publication` nas cinco suites modulares, incluindo reprodução, migrations reais, regressão de publicação e suíte backend completa;
- `evidence/security/task-identity-hardening-001-2026-09-22.md`: evidência da modelagem de ameaças dos endpoints públicos de Identity, com readiness, fontes, matriz de controles, validação, Graphify e gates preservados;
- `evidence/generated/phase-14-github-publication.ps1`: automação idempotente de publicação, reparo, relações e validação de leitura da Phase 14; deriva expectativas dos Markdown canônicos e não os substitui;
- `evidence/generated/legacy-doc-stat-index.json`: índice gerado e obsoleto, removido da árvore canônica;
- `legacy-docs/backend/modules/`: desenhos anteriores e conflitantes de Identity e Order;
- `legacy-docs/frontend/payment-checkout.md`: contrato anterior do checkout, conflitante com a baseline atual;
- `legacy-docs/implementation-plans/`: checklists anteriores, que não constituem o backlog canônico das futuras Phases 12–18;
- `references/backend/modules/`: documentação técnica explicativa mantida como suporte; o estado canônico dos módulos está em `docs/03-architecture/module-status.md`;
- `references/design-tools/stitch/`: prompts e instruções de ferramenta de design.

## Regras de uso

- Não converter um item de suporte em decisão aceita.
- Não usar checkbox antigo como estado oficial de execução.
- Não usar proposta não implementada como contrato atual.
- Quando houver conflito, consultar `docs/09-management/conflicts.md` e as fontes canônicas relacionadas.
