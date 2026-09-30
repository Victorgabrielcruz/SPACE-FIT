# EPIC-SECURITY-VALIDATION — Validação transversal de segurança

## Epic ID

`EPIC-SECURITY-VALIDATION`

## Title

Validação transversal de segurança e evidências de release

## Status

BLOCKED

## Priority

CRITICAL

## Task Breakdown Readiness

READY WITH OPEN DEPENDENCIES

## Objective

Produzir a validação transversal, adversarial e de release dos controles implementados pelos Epics de capacidade, mantendo separados controle especificado, implementado, testado e validado.

## Why This Epic Exists

A Phase 11 classificou Security Readiness como `BLOCKED`, manteve `SEC-WO-001` e `SEC-IDENT-001` abertos e registrou riscos que não podem ser encerrados apenas por testes funcionais. O workstream evita que evidência de segurança fique implícita ou seja confundida com a implementação dos controles.

## Current State

**PARTIALLY IMPLEMENTED / NOT VALIDATED.** Há controles e testes atuais de autenticação, sessão, ownership, cobrança e webhook, mas rate limits estão ausentes, a suíte backend não está verde e não existe evidência suficiente para os fluxos-alvo de recovery e pós-venda financeiro.

## Target State

Os controles implementados em cada capacidade devem possuir threat model aplicável, cobertura adversarial e concorrente, evidência executada, validação em ambiente adequado e decisão explícita de risco residual antes dos gates correspondentes.

## In Scope

- coordenação e execução futura da evidência de `SEC-WO-001` e `SEC-IDENT-001`;
- validação transversal de autenticação, autorização, ownership, IDOR/BOLA, sessões e minimização;
- validação de abuse protection, concorrência, idempotência, replay, webhooks e duplicação;
- validação financeira de autoridade, limites, reconciliação e recuperação;
- validação de secrets, CORS, CSP/host, logs/PII, auditoria e ambientes;
- consolidação de risco residual e evidência para gates.

## Out of Scope

- implementar controles que pertencem aos Epics funcionais;
- escolher thresholds, provedores ou arquitetura pendentes;
- realizar pentest destrutivo nesta fase de planejamento;
- substituir validação jurídica, contratual ou oficial de provider;
- tratar CAPTCHA/Turnstile como requisito inicial obrigatório.

## Requirements

- FR: todos os FRs expostos por Identity e fluxos financeiros conforme seus Epics
- NFR: `NFR-001`, `NFR-002`, `NFR-003`, `NFR-004`, `NFR-005`, `NFR-006`, `NFR-007`, `NFR-008`, `NFR-010`, `NFR-012`, `NFR-013`

## Business Rules

Regras críticas de autoridade, ownership, estados, single-use, idempotência, Refund, estoque e Completion, sem redefini-las.

## Use Cases

Casos públicos de Identity e `UC-002`–`UC-006`/`UC-009` conforme o risco de cada fluxo.

## ADRs

`ADR-002`, `ADR-003`, `ADR-004`, `ADR-006` e `ADR-007`.

## Security Requirements

`SEC-WO-001`, `SEC-IDENT-001` e requisitos canônicos de segurança. Ambos os work orders permanecem **OPEN** até que seus critérios reais e a evidência ausente sejam satisfeitos.

## Pending Decisions

`PEND-TECH-001`–`PEND-TECH-010`, `PEND-OPS-001`, `PEND-DATA-001`, `PEND-INFRA-001` e `PEND-SEC-001` afetam subconjuntos da validação. `PEND-LEGAL-001/002` e `PEND-OPS-002` são dependências externas/operacionais de release, não decisões deste Epic.

## Conflicts

Todos os `CONF-001`–`CONF-012` devem ser considerados onde alteram a superfície validada; destaque para `CONF-010` e `CONF-011` em segurança/mensageria e `CONF-012` em compromissos operacionais.

## Risks

Todos os 18 riscos consolidados informam escopo ou gate; destaque para `RISK-FIN-001`–`RISK-FIN-006`, `RISK-SEC-001`–`RISK-SEC-008`, `RISK-ARCH-001`, `RISK-OPS-001` e `RISK-DATA-001`.

## Technical Debt

`TD-001` e `TD-002` podem afetar semântica/contratos sob teste. `TD-003` limita o grafo, não o runtime, e exige verificação direta das migrations durante validações de dados.

## Dependencies

- **HARD:** controles precisam ser implementados nos Epics de capacidade antes da validação final correspondente.
- **HARD:** `EPIC-QUALITY-GATE` deve fornecer execução confiável da suíte.
- **RELEASE:** `EPIC-INFRASTRUCTURE-READINESS` e `EPIC-OPERATIONS-READINESS` fornecem ambiente e observabilidade.
- **EXTERNAL:** validações jurídica/contratual e de provider permanecem fora da autoridade deste Epic.

## Dependents

Gates de exposição pública de Identity, fluxo financeiro, produção e release.

## Release Impact

- Development: não impede desenvolvimento isolado, mas informa critérios desde o desenho.
- Staging: requer ambiente isolado e suíte executável para gerar evidência.
- Production/Security: blocker enquanto work orders e riscos materiais permanecerem sem evidência.
- Financial Flow: fechamento de `SEC-WO-001` é obrigatório.
- Identity Exposure: fechamento suficiente de `SEC-IDENT-001` e dos controles de abuso é obrigatório.
- Legal/External Gate: não pode ser fechado por este Epic.

## Validation Expectations

Resultados reproduzíveis de testes funcionais, de segurança, concorrência, replay, falha/restart e integração; evidência de configuração/provisionamento; observabilidade; análise de risco residual; e rastreabilidade aos critérios dos work orders.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-SECURITY-VALIDATION-001](tasks/TASK-SECURITY-VALIDATION-001-maintain-threat-control-evidence-matrix.md) | Manter matriz threat → control → evidence | DONE | SOFT: todos os capability Epics fornecem ownership dos controles. | Lacuna `IDENT-A12` explícita; work orders dependem das implementações e evidências futuras. |
| [TASK-SECURITY-VALIDATION-002](tasks/TASK-SECURITY-VALIDATION-002-validate-identity-abuse-controls.md) | Validar controles adversariais de Identity | BLOCKED | HARD: IDENTITY-HARDENING-002/003/005, PASSWORD-RECOVERY-003-006, INFRASTRUCTURE-READINESS-003/… | Blocked até controles implementados e staging autorizado; thresholds continuam decisão aplicáv… |
| [TASK-SECURITY-VALIDATION-003](tasks/TASK-SECURITY-VALIDATION-003-validate-authorization-boundaries.md) | Validar authorization, IDOR/BOLA e privilege boundaries | BLOCKED | HARD: capacidades/API implementadas; IDENTITY-HARDENING-004; QUALITY-GATE-004; INFRASTRUCTURE-… | Blocked para fluxos ainda não implementados e staging. |
| [TASK-SECURITY-VALIDATION-004](tasks/TASK-SECURITY-VALIDATION-004-validate-financial-authority-and-replay.md) | Validar autoridade financeira, limites e replay | BLOCKED | HARD: REFUND-003-007, CANCELLATION-002-004, COMPLETION-003, QUALITY-GATE-004, staging. | Blocked até fluxo implementado e provider sandbox/staging autorizado. |
| [TASK-SECURITY-VALIDATION-005](tasks/TASK-SECURITY-VALIDATION-005-validate-webhook-trust-boundary.md) | Validar autenticidade, replay e ordering de webhooks | BLOCKED | HARD: REFUND-001/006, MESSAGING-RELIABILITY-003/005, INFRASTRUCTURE-READINESS-004/005. | Blocked até contrato oficial validado, secrets/config e ambiente autorizado. |
| [TASK-SECURITY-VALIDATION-006](tasks/TASK-SECURITY-VALIDATION-006-validate-concurrency-fault-reconciliation.md) | Validar concorrência, fault injection e reconciliação | BLOCKED | HARD: capability controls, MESSAGING-RELIABILITY-005, COMPLETION-003, OPERATIONS-READINESS-004… | Blocked até fluxos e ambiente representativo. |
| [TASK-SECURITY-VALIDATION-007](tasks/TASK-SECURITY-VALIDATION-007-assess-security-release-evidence.md) | Consolidar evidência e risco residual dos gates | BLOCKED | HARD: SECURITY-VALIDATION-002-006, QUALITY-GATE-004, INFRASTRUCTURE/OPERATIONS evidence. | Blocked até suites e ambiente concluídos; owner decide aceitação/release. |

+## Completion Outcome

Cada gate de segurança possui evidência rastreável e suficiente para uma decisão explícita; `SEC-WO-001` e `SEC-IDENT-001` somente são fechados quando seus critérios, não apenas a documentação, forem satisfeitos.

## Legal Gate Reconciliation — 2026-09-30

[Owner decision](../../../decisions/owner-legal-engineering-decision-2026-09-30.md): PEND-LEGAL-001 remains PENDING / RELEASE GATE, NON-BLOCKING FOR DEVELOPMENT AND CLIENT HOMOLOGATION; PEND-LEGAL-002 business/product DECIDED, contractual validation PENDING / RELEASE GATE. Baseline and versioned provisional content authorize technical AC/DoD. All other HARD/TECH/SEC/INFRA/DATA/OPS blockers remain; this note does not promote this Task/Epic or authorize commercial operation.
