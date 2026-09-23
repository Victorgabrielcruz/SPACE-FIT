# Phase 14 — Proposed GitHub Issue Manifest

## Classification and Authority

- **Classification:** ASSESSMENT / PRE-PUBLICATION MANIFEST
- **Remote publication:** EXECUTED AND VALIDATED on 2026-09-22
- **Canonical source:** local Epic overview or `TASK-*.md`
- **Baseline commit for stable links:** `5719deae79f1dca2535495cf772b950eae91dd35`

This manifest identifies every Task Issue derived by the [Phase 14 preparation plan](phase-14-github-project-setup-preparation.md) and published as repository Issues `#100`–`#173`. The authorized result is recorded in the [Phase 14 final report](phase-14-github-project-setup-report.md). It does not reproduce or replace Task scope, acceptance criteria, Definition of Done, dependencies, or evidence requirements.

For every row:

- Issue title is `[TASK-ID]` followed by the exact canonical H1 title;
- Issue body follows the concise template in the preparation plan and is populated from the canonical file;
- the relative path and a commit-pinned GitHub URL are included;
- Project Status is `Ready` for `READY`, `Backlog` for `READY WITH OPEN DEPENDENCIES`, and `Blocked` for `BLOCKED`;
- assignee, milestone, Sprint, estimates, dates, and story points remain empty.

## Published Task Issues

| Task ID | Canonical path | Parent Epic | Canonical status | Priority |
|---|---|---|---|---|
| `TASK-CANCELLATION-001` | `docs/09-management/implementation/epics/EPIC-CANCELLATION/tasks/TASK-CANCELLATION-001-persist-cancellation-process.md` | `EPIC-CANCELLATION` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-CANCELLATION-002` | `docs/09-management/implementation/epics/EPIC-CANCELLATION/tasks/TASK-CANCELLATION-002-enforce-atomic-cancel-ship-decision.md` | `EPIC-CANCELLATION` | BLOCKED | CRITICAL |
| `TASK-CANCELLATION-003` | `docs/09-management/implementation/epics/EPIC-CANCELLATION/tasks/TASK-CANCELLATION-003-originate-post-cancellation-effects.md` | `EPIC-CANCELLATION` | BLOCKED | CRITICAL |
| `TASK-CANCELLATION-004` | `docs/09-management/implementation/epics/EPIC-CANCELLATION/tasks/TASK-CANCELLATION-004-reconcile-cancellation-completion.md` | `EPIC-CANCELLATION` | BLOCKED | CRITICAL |
| `TASK-COMPLETION-001` | `docs/09-management/implementation/epics/EPIC-COMPLETION/tasks/TASK-COMPLETION-001-resolve-completion-checklists.md` | `EPIC-COMPLETION` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-COMPLETION-002` | `docs/09-management/implementation/epics/EPIC-COMPLETION/tasks/TASK-COMPLETION-002-persist-causal-completion-view.md` | `EPIC-COMPLETION` | BLOCKED | CRITICAL |
| `TASK-COMPLETION-003` | `docs/09-management/implementation/epics/EPIC-COMPLETION/tasks/TASK-COMPLETION-003-enforce-idempotent-completion.md` | `EPIC-COMPLETION` | BLOCKED | CRITICAL |
| `TASK-EXCHANGE-001` | `docs/09-management/implementation/epics/EPIC-EXCHANGE/tasks/TASK-EXCHANGE-001-persist-authorized-exchange.md` | `EPIC-EXCHANGE` | BLOCKED | HIGH |
| `TASK-EXCHANGE-002` | `docs/09-management/implementation/epics/EPIC-EXCHANGE/tasks/TASK-EXCHANGE-002-reserve-replacement-stock.md` | `EPIC-EXCHANGE` | BLOCKED | CRITICAL |
| `TASK-EXCHANGE-003` | `docs/09-management/implementation/epics/EPIC-EXCHANGE/tasks/TASK-EXCHANGE-003-fulfill-exchange-exactly-once.md` | `EPIC-EXCHANGE` | BLOCKED | CRITICAL |
| `TASK-EXCHANGE-004` | `docs/09-management/implementation/epics/EPIC-EXCHANGE/tasks/TASK-EXCHANGE-004-publish-exchange-outcomes.md` | `EPIC-EXCHANGE` | BLOCKED | HIGH |
| `TASK-IDENTITY-HARDENING-001` | `docs/09-management/implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-001-model-public-endpoint-abuse-threats.md` | `EPIC-IDENTITY-HARDENING` | READY | CRITICAL |
| `TASK-IDENTITY-HARDENING-002` | `docs/09-management/implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-002-implement-identity-rate-limiter.md` | `EPIC-IDENTITY-HARDENING` | BLOCKED | CRITICAL |
| `TASK-IDENTITY-HARDENING-003` | `docs/09-management/implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-003-harden-registration-login-responses.md` | `EPIC-IDENTITY-HARDENING` | READY WITH OPEN DEPENDENCIES | HIGH |
| `TASK-IDENTITY-HARDENING-004` | `docs/09-management/implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-004-revalidate-session-authorities.md` | `EPIC-IDENTITY-HARDENING` | READY | HIGH |
| `TASK-IDENTITY-HARDENING-005` | `docs/09-management/implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-005-instrument-identity-abuse-controls.md` | `EPIC-IDENTITY-HARDENING` | READY WITH OPEN DEPENDENCIES | HIGH |
| `TASK-INFRASTRUCTURE-READINESS-001` | `docs/09-management/implementation/epics/EPIC-INFRASTRUCTURE-READINESS/tasks/TASK-INFRASTRUCTURE-READINESS-001-resolve-staging-platform-decision.md` | `EPIC-INFRASTRUCTURE-READINESS` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-INFRASTRUCTURE-READINESS-002` | `docs/09-management/implementation/epics/EPIC-INFRASTRUCTURE-READINESS/tasks/TASK-INFRASTRUCTURE-READINESS-002-provision-isolated-staging.md` | `EPIC-INFRASTRUCTURE-READINESS` | BLOCKED | CRITICAL |
| `TASK-INFRASTRUCTURE-READINESS-003` | `docs/09-management/implementation/epics/EPIC-INFRASTRUCTURE-READINESS/tasks/TASK-INFRASTRUCTURE-READINESS-003-configure-edge-ip-rate-limit.md` | `EPIC-INFRASTRUCTURE-READINESS` | BLOCKED | CRITICAL |
| `TASK-INFRASTRUCTURE-READINESS-004` | `docs/09-management/implementation/epics/EPIC-INFRASTRUCTURE-READINESS/tasks/TASK-INFRASTRUCTURE-READINESS-004-configure-secrets-providers-webhooks.md` | `EPIC-INFRASTRUCTURE-READINESS` | BLOCKED | CRITICAL |
| `TASK-INFRASTRUCTURE-READINESS-005` | `docs/09-management/implementation/epics/EPIC-INFRASTRUCTURE-READINESS/tasks/TASK-INFRASTRUCTURE-READINESS-005-validate-staging-environment.md` | `EPIC-INFRASTRUCTURE-READINESS` | BLOCKED | CRITICAL |
| `TASK-MESSAGING-RELIABILITY-001` | `docs/09-management/implementation/epics/EPIC-MESSAGING-RELIABILITY/tasks/TASK-MESSAGING-RELIABILITY-001-define-publication-delivery-matrix.md` | `EPIC-MESSAGING-RELIABILITY` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-MESSAGING-RELIABILITY-002` | `docs/09-management/implementation/epics/EPIC-MESSAGING-RELIABILITY/tasks/TASK-MESSAGING-RELIABILITY-002-realign-identity-customer-event.md` | `EPIC-MESSAGING-RELIABILITY` | BLOCKED | HIGH |
| `TASK-MESSAGING-RELIABILITY-003` | `docs/09-management/implementation/epics/EPIC-MESSAGING-RELIABILITY/tasks/TASK-MESSAGING-RELIABILITY-003-standardize-durable-message-processing.md` | `EPIC-MESSAGING-RELIABILITY` | BLOCKED | CRITICAL |
| `TASK-MESSAGING-RELIABILITY-004` | `docs/09-management/implementation/epics/EPIC-MESSAGING-RELIABILITY/tasks/TASK-MESSAGING-RELIABILITY-004-implement-dlq-recovery-observability.md` | `EPIC-MESSAGING-RELIABILITY` | BLOCKED | HIGH |
| `TASK-MESSAGING-RELIABILITY-005` | `docs/09-management/implementation/epics/EPIC-MESSAGING-RELIABILITY/tasks/TASK-MESSAGING-RELIABILITY-005-validate-messaging-reliability.md` | `EPIC-MESSAGING-RELIABILITY` | BLOCKED | CRITICAL |
| `TASK-NOTIFICATION-001` | `docs/09-management/implementation/epics/EPIC-NOTIFICATION/tasks/TASK-NOTIFICATION-001-establish-notification-boundary.md` | `EPIC-NOTIFICATION` | READY WITH OPEN DEPENDENCIES | HIGH |
| `TASK-NOTIFICATION-002` | `docs/09-management/implementation/epics/EPIC-NOTIFICATION/tasks/TASK-NOTIFICATION-002-process-post-sale-notifications.md` | `EPIC-NOTIFICATION` | BLOCKED | HIGH |
| `TASK-NOTIFICATION-003` | `docs/09-management/implementation/epics/EPIC-NOTIFICATION/tasks/TASK-NOTIFICATION-003-integrate-recovery-email-provider.md` | `EPIC-NOTIFICATION` | BLOCKED | CRITICAL |
| `TASK-NOTIFICATION-004` | `docs/09-management/implementation/epics/EPIC-NOTIFICATION/tasks/TASK-NOTIFICATION-004-expose-authorized-operational-contact.md` | `EPIC-NOTIFICATION` | BLOCKED | HIGH |
| `TASK-NOTIFICATION-005` | `docs/09-management/implementation/epics/EPIC-NOTIFICATION/tasks/TASK-NOTIFICATION-005-validate-notification-reliability.md` | `EPIC-NOTIFICATION` | BLOCKED | HIGH |
| `TASK-OPERATIONS-READINESS-001` | `docs/09-management/implementation/epics/EPIC-OPERATIONS-READINESS/tasks/TASK-OPERATIONS-READINESS-001-define-operational-signals-and-ownership.md` | `EPIC-OPERATIONS-READINESS` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-OPERATIONS-READINESS-002` | `docs/09-management/implementation/epics/EPIC-OPERATIONS-READINESS/tasks/TASK-OPERATIONS-READINESS-002-implement-actionable-observability.md` | `EPIC-OPERATIONS-READINESS` | BLOCKED | CRITICAL |
| `TASK-OPERATIONS-READINESS-003` | `docs/09-management/implementation/epics/EPIC-OPERATIONS-READINESS/tasks/TASK-OPERATIONS-READINESS-003-resolve-backup-recovery-objectives.md` | `EPIC-OPERATIONS-READINESS` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-OPERATIONS-READINESS-004` | `docs/09-management/implementation/epics/EPIC-OPERATIONS-READINESS/tasks/TASK-OPERATIONS-READINESS-004-exercise-restore-and-reconciliation.md` | `EPIC-OPERATIONS-READINESS` | BLOCKED | CRITICAL |
| `TASK-OPERATIONS-READINESS-005` | `docs/09-management/implementation/epics/EPIC-OPERATIONS-READINESS/tasks/TASK-OPERATIONS-READINESS-005-exercise-rollout-rollback-incidents.md` | `EPIC-OPERATIONS-READINESS` | BLOCKED | HIGH |
| `TASK-ORDER-ALIGNMENT-001` | `docs/09-management/implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-001-evolve-canonical-order-lifecycle.md` | `EPIC-ORDER-ALIGNMENT` | READY | CRITICAL |
| `TASK-ORDER-ALIGNMENT-002` | `docs/09-management/implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-002-implement-authorized-fulfillment-transitions.md` | `EPIC-ORDER-ALIGNMENT` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-ORDER-ALIGNMENT-003` | `docs/09-management/implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-003-remove-delivery-fee-financial-authority.md` | `EPIC-ORDER-ALIGNMENT` | READY | CRITICAL |
| `TASK-ORDER-ALIGNMENT-004` | `docs/09-management/implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-004-record-versioned-delivery-acceptance.md` | `EPIC-ORDER-ALIGNMENT` | READY WITH OPEN DEPENDENCIES | HIGH |
| `TASK-ORDER-ALIGNMENT-005` | `docs/09-management/implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-005-align-order-consumers-and-regression.md` | `EPIC-ORDER-ALIGNMENT` | BLOCKED | HIGH |
| `TASK-PASSWORD-RECOVERY-001` | `docs/09-management/implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-001-resolve-recovery-security-decisions.md` | `EPIC-PASSWORD-RECOVERY` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-PASSWORD-RECOVERY-002` | `docs/09-management/implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-002-persist-recovery-lifecycle.md` | `EPIC-PASSWORD-RECOVERY` | BLOCKED | CRITICAL |
| `TASK-PASSWORD-RECOVERY-003` | `docs/09-management/implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-003-implement-neutral-recovery-request.md` | `EPIC-PASSWORD-RECOVERY` | BLOCKED | HIGH |
| `TASK-PASSWORD-RECOVERY-004` | `docs/09-management/implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-004-validate-and-consume-recovery-code.md` | `EPIC-PASSWORD-RECOVERY` | BLOCKED | CRITICAL |
| `TASK-PASSWORD-RECOVERY-005` | `docs/09-management/implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-005-reset-password-and-handle-sessions.md` | `EPIC-PASSWORD-RECOVERY` | BLOCKED | CRITICAL |
| `TASK-PASSWORD-RECOVERY-006` | `docs/09-management/implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-006-deliver-and-observe-recovery-email.md` | `EPIC-PASSWORD-RECOVERY` | BLOCKED | HIGH |
| `TASK-QUALITY-GATE-001` | `docs/09-management/implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-001-align-payment-slice-bootstrap.md` | `EPIC-QUALITY-GATE` | READY | CRITICAL |
| `TASK-QUALITY-GATE-002` | `docs/09-management/implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-002-align-modulith-event-registry-bootstrap.md` | `EPIC-QUALITY-GATE` | READY | CRITICAL |
| `TASK-QUALITY-GATE-003` | `docs/09-management/implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-003-establish-catalog-security-contract.md` | `EPIC-QUALITY-GATE` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-QUALITY-GATE-004` | `docs/09-management/implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-004-execute-backend-quality-gate.md` | `EPIC-QUALITY-GATE` | BLOCKED | CRITICAL |
| `TASK-REFUND-001` | `docs/09-management/implementation/epics/EPIC-REFUND/tasks/TASK-REFUND-001-validate-mercado-pago-refund-contract.md` | `EPIC-REFUND` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-REFUND-002` | `docs/09-management/implementation/epics/EPIC-REFUND/tasks/TASK-REFUND-002-resolve-refund-model-decisions.md` | `EPIC-REFUND` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-REFUND-003` | `docs/09-management/implementation/epics/EPIC-REFUND/tasks/TASK-REFUND-003-persist-refund-ledger.md` | `EPIC-REFUND` | BLOCKED | CRITICAL |
| `TASK-REFUND-004` | `docs/09-management/implementation/epics/EPIC-REFUND/tasks/TASK-REFUND-004-create-authorized-refund-obligation.md` | `EPIC-REFUND` | BLOCKED | CRITICAL |
| `TASK-REFUND-005` | `docs/09-management/implementation/epics/EPIC-REFUND/tasks/TASK-REFUND-005-execute-refund-provider-attempts.md` | `EPIC-REFUND` | BLOCKED | CRITICAL |
| `TASK-REFUND-006` | `docs/09-management/implementation/epics/EPIC-REFUND/tasks/TASK-REFUND-006-reconcile-refund-webhooks-and-recovery.md` | `EPIC-REFUND` | BLOCKED | CRITICAL |
| `TASK-REFUND-007` | `docs/09-management/implementation/epics/EPIC-REFUND/tasks/TASK-REFUND-007-align-refund-projections-and-legacy-status.md` | `EPIC-REFUND` | BLOCKED | HIGH |
| `TASK-RETURN-001` | `docs/09-management/implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-001-resolve-return-state-contract.md` | `EPIC-RETURN` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-RETURN-002` | `docs/09-management/implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-002-persist-return-items-and-quantities.md` | `EPIC-RETURN` | BLOCKED | CRITICAL |
| `TASK-RETURN-003` | `docs/09-management/implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-003-expose-customer-return-request.md` | `EPIC-RETURN` | BLOCKED | HIGH |
| `TASK-RETURN-004` | `docs/09-management/implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-004-process-receipt-inspection-resolution.md` | `EPIC-RETURN` | BLOCKED | CRITICAL |
| `TASK-RETURN-005` | `docs/09-management/implementation/epics/EPIC-RETURN/tasks/TASK-RETURN-005-originate-return-resolution-outcomes.md` | `EPIC-RETURN` | BLOCKED | CRITICAL |
| `TASK-SECURITY-VALIDATION-001` | `docs/09-management/implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-001-maintain-threat-control-evidence-matrix.md` | `EPIC-SECURITY-VALIDATION` | READY | CRITICAL |
| `TASK-SECURITY-VALIDATION-002` | `docs/09-management/implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-002-validate-identity-abuse-controls.md` | `EPIC-SECURITY-VALIDATION` | BLOCKED | CRITICAL |
| `TASK-SECURITY-VALIDATION-003` | `docs/09-management/implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-003-validate-authorization-boundaries.md` | `EPIC-SECURITY-VALIDATION` | BLOCKED | CRITICAL |
| `TASK-SECURITY-VALIDATION-004` | `docs/09-management/implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-004-validate-financial-authority-and-replay.md` | `EPIC-SECURITY-VALIDATION` | BLOCKED | CRITICAL |
| `TASK-SECURITY-VALIDATION-005` | `docs/09-management/implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-005-validate-webhook-trust-boundary.md` | `EPIC-SECURITY-VALIDATION` | BLOCKED | CRITICAL |
| `TASK-SECURITY-VALIDATION-006` | `docs/09-management/implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-006-validate-concurrency-fault-reconciliation.md` | `EPIC-SECURITY-VALIDATION` | BLOCKED | CRITICAL |
| `TASK-SECURITY-VALIDATION-007` | `docs/09-management/implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-007-assess-security-release-evidence.md` | `EPIC-SECURITY-VALIDATION` | BLOCKED | CRITICAL |
| `TASK-STOCK-COMPENSATION-001` | `docs/09-management/implementation/epics/EPIC-STOCK-COMPENSATION/tasks/TASK-STOCK-COMPENSATION-001-introduce-causal-stock-movements.md` | `EPIC-STOCK-COMPENSATION` | READY WITH OPEN DEPENDENCIES | CRITICAL |
| `TASK-STOCK-COMPENSATION-002` | `docs/09-management/implementation/epics/EPIC-STOCK-COMPENSATION/tasks/TASK-STOCK-COMPENSATION-002-compensate-cancelled-online-sale.md` | `EPIC-STOCK-COMPENSATION` | BLOCKED | CRITICAL |
| `TASK-STOCK-COMPENSATION-003` | `docs/09-management/implementation/epics/EPIC-STOCK-COMPENSATION/tasks/TASK-STOCK-COMPENSATION-003-reintegrate-inspected-return-stock.md` | `EPIC-STOCK-COMPENSATION` | BLOCKED | CRITICAL |
| `TASK-STOCK-COMPENSATION-004` | `docs/09-management/implementation/epics/EPIC-STOCK-COMPENSATION/tasks/TASK-STOCK-COMPENSATION-004-fulfill-exchange-stock-once.md` | `EPIC-STOCK-COMPENSATION` | BLOCKED | HIGH |

## Validation

Publication and final read-back validation confirmed:

- 74 rows and 74 unique Task IDs;
- every path exists at the publication baseline;
- every row matches the canonical Parent Epic, Status, and Priority;
- all Issue bodies are regenerated from the corresponding canonical Task immediately before creation;
- no equivalent remote Issue was created after this preparation.
