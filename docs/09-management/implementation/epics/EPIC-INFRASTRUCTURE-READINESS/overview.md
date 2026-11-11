# EPIC-INFRASTRUCTURE-READINESS — Ambientes e infraestrutura verificável

## Epic ID

`EPIC-INFRASTRUCTURE-READINESS`

## Title

Ambientes isolados e infraestrutura verificável

## Status

BLOCKED

## Priority

CRITICAL

## Task Breakdown Readiness

READY WITH OPEN DEPENDENCIES

## Objective

Converter o desenho de infraestrutura em ambientes versionados, provisionados, configurados, testados e validáveis, começando pelo staging isolado requerido para evidência de release.

## Why This Epic Exists

A Phase 11 confirmou `NFR-010` como não implementado, staging bloqueado por `PEND-INFRA-001` e produção sem evidência de recursos provisionados. Edge/proxy rate limiting, secrets, provider/webhooks, isolamento e dados sintéticos são dependências reais, não presumidas a partir de documentação ou IaC parcial.

## Current State

**DESIGNED / PARTIALLY VERSIONED / NOT PROVISIONED OR VALIDATED.** Existem desenho, Docker local e subconjuntos versionados, mas não há staging isolado conhecido nem prova de edge, contas/provider, secrets, deploy e integrações em ambiente representativo. A [decisão parcial de ingresso de 2026-11-06](../../../decisions/owner-staging-ingress-2026-11-06.md) escolhe HTTPS restrito/autenticado, sem resolver conta/hostnames/acessos/isolamento/mecanismo concreto ou autorizar provisão.

## Target State

Ambientes devem possuir separação explícita, configuração e secrets seguros, conectividade e providers controlados, edge/proxy adequado, deployment reprodutível e evidência distinta para `VERSIONED`, `PROVISIONED`, `CONFIGURED`, `TESTED` e `VALIDATED`.

## In Scope

- decisão e materialização do staging isolado;
- IaC/configuração de ambientes, rede, banco, filas, storage e secrets conforme arquitetura aceita;
- edge/reverse proxy e capacidade de rate limit por IP sem escolher parâmetros antecipadamente;
- configuração segura de providers e webhooks por ambiente;
- deployment, isolamento de dados e smoke/integration evidence;
- prerequisites de backup, observabilidade e validação de segurança.

## Out of Scope

- assumir recursos provisionados por existirem em documentação;
- escolher arbitrariamente WAF/CDN/provider, thresholds ou topologia pendente;
- operar backups, incidentes ou reconciliação, que pertencem a Operations;
- implementar regras de domínio ou publicar recursos nesta Phase 12.

## Requirements

- FR: suporte transversal às capacidades destinadas a staging/produção
- NFR: `NFR-003`, `NFR-005`, `NFR-007`, `NFR-008`, `NFR-009`, `NFR-010`, `NFR-013`

## Business Rules

Não redefine BRs; fornece ambiente para aplicar e validar regras canônicas.

## Use Cases

Transversal aos UCs que dependem de integrações externas, dados, mensageria e exposição pública.

## ADRs

`ADR-004`, `ADR-006` e `ADR-007`.

## Security Requirements

Least privilege, segregação, secrets, TLS, configuração segura, edge/IP rate limiting, webhook authenticity, logging seguro e evidência de deploy. `SEC-IDENT-001` e `SEC-WO-001` dependem de ambiente representativo, mas os controles de aplicação pertencem a seus Epics.

## Pending Decisions

- `PEND-INFRA-001`: ingresso escolhido parcialmente; identificação de conta/perfil AWS e hostname/zona adiada pelo owner para a etapa final. Acessos/isolamento, autenticação concreta e autorização de provisionamento permanecem pendentes; retomada conforme registro canônico, sem repetir solicitação durante implementação local salvo necessidade inevitável demonstrada.
- `PEND-OPS-002`: afeta tecnologia de backup e compromissos de continuidade.
- `PEND-TECH-003/005/010`: afetam providers e mensageria por ambiente.
- `PEND-DATA-001`: afeta dados/retention no ambiente produtivo.

## Conflicts

`CONF-011` afeta a topologia de mensageria; `CONF-012` impede tratar RPO/RTO documentados como compromisso aprovado.

## Risks

`RISK-OPS-001`, `RISK-DATA-001`, `RISK-SEC-003`, `RISK-SEC-004`, `RISK-SEC-005`, `RISK-SEC-006`, `RISK-SEC-008` e `RISK-ARCH-001`.

## Technical Debt

`TD-003` permanece limitação de análise documental/SQL e não justifica um Epic próprio. `TD-002` pode afetar consumidores expostos nos ambientes.

## Dependencies

- **EXTERNAL/HARD:** `PEND-INFRA-001` e acesso/decisões sobre contas, domínio, providers e secrets.
- **ARCHITECTURAL:** `EPIC-MESSAGING-RELIABILITY` informa recursos de mensageria necessários.

## Dependents

`EPIC-IDENTITY-HARDENING`, `EPIC-OPERATIONS-READINESS`, `EPIC-SECURITY-VALIDATION` e todos os gates de staging/produção.
`EPIC-PAYMENT-CHECKOUT` consome a configuração e o smoke genérico de staging para validar a cobrança original; a dependência não é reversa.

## Release Impact

- Development: desenvolvimento local pode continuar dentro dos limites conhecidos.
- Staging: blocker direto até decisão, provisionamento e validação.
- Production: blocker até configuração, operação e segurança comprovadas.
- Identity Exposure: fornece edge/proxy por IP e ambiente distribuído para validação.
- Financial Flow: fornece provider/webhook/messaging representativos.

## Validation Expectations

Evidência versionada e de provisionamento real, isolamento, secret handling, conectividade, edge, providers/webhooks, deployment/rollback técnico, smoke tests e integração com observabilidade sem expor segredos.

## Tasks

| Task | Title | Status | Main dependencies | Main blocker |
| --- | --- | --- | --- | --- |
| [TASK-INFRASTRUCTURE-READINESS-001](tasks/TASK-INFRASTRUCTURE-READINESS-001-resolve-staging-platform-decision.md) | Resolver arquitetura e ownership de staging | READY WITH OPEN DEPENDENCIES | EXTERNAL: owner/cloud access/provider accounts; ingresso parcialmente decidido. | Identificação concreta adiada para etapa final; acessos/isolamento/autenticação/autorização pendentes. Sem promoção ou dispensa de gates. |
| [TASK-INFRASTRUCTURE-READINESS-002](tasks/TASK-INFRASTRUCTURE-READINESS-002-provision-isolated-staging.md) | Versionar e provisionar staging isolado | BLOCKED | HARD/DECISION: INFRASTRUCTURE-READINESS-001; ARCH: MESSAGING-RELIABILITY-001. | Blocked until staging decision and authorized cloud access. |
| [TASK-INFRASTRUCTURE-READINESS-003](tasks/TASK-INFRASTRUCTURE-READINESS-003-configure-edge-ip-rate-limit.md) | Configurar rate limiting por IP no edge/proxy | BLOCKED | HARD: INFRASTRUCTURE-READINESS-001/002; DECISION: parâmetros threat-model/owner; INPUT: IDENTI… | Blocked até edge escolhido/provisionado e parâmetros aprovados; não inventar valores. |
| [TASK-INFRASTRUCTURE-READINESS-004](tasks/TASK-INFRASTRUCTURE-READINESS-004-configure-secrets-providers-webhooks.md) | Configurar secrets, providers, webhooks e dados sintéticos | BLOCKED | HARD: INFRASTRUCTURE-READINESS-002; EXTERNAL: provider accounts/contracts; REFUND-001 só para configuração específica de Refund. | Staging/contas ausentes; checkout original não depende do contrato de Refund. |
| [TASK-INFRASTRUCTURE-READINESS-005](tasks/TASK-INFRASTRUCTURE-READINESS-005-validate-staging-environment.md) | Validar isolamento, deploy e smoke de staging | BLOCKED | HARD: INFRASTRUCTURE-READINESS-002-004, QUALITY-GATE-004; OPERATIONS signals. | Staging ausente; validação específica de checkout segue em PAYMENT-CHECKOUT-002/003. |

+## Completion Outcome

Staging e, posteriormente, produção podem ser distinguidos como ambientes realmente provisionados e validados, não apenas desenhados, com controles e integrações rastreáveis.
