# AGENTS.md

This file contains the permanent instructions for AI agents working in this repository.

These rules must be followed during code analysis, development, maintenance, architectural review, technical auditing, and documentation updates.

---

## Graphify

This project has a knowledge graph at `graphify-out/` with god nodes, community structure, and cross-file relationships.

When the user types `/graphify`, use the installed Graphify skill or instructions before doing anything else.

Rules:

* For codebase questions, first run `graphify query "<question>"` when `graphify-out/graph.json` exists.

* Use `graphify path "<A>" "<B>"` to investigate relationships between components.

* Use `graphify explain "<concept>"` for focused concepts.

* These commands return scoped subgraphs and should generally be preferred over reading the entire `GRAPH_REPORT.md` or performing broad raw-source searches.

* Dirty `graphify-out/` files are expected after hooks or incremental updates. Dirty graph files are not a reason to skip Graphify.

* Only skip Graphify when:

  * the task concerns stale or incorrect graph output;
  * Graphify is unavailable;
  * or the user explicitly asks not to use it.

* If `graphify-out/wiki/index.md` exists, use it for broad codebase navigation before performing extensive raw-source browsing.

* Read `graphify-out/GRAPH_REPORT.md` only for broad architecture reviews or when `query`, `path`, or `explain` do not provide enough context.

* After modifying code, run:

`graphify update .`

This keeps the knowledge graph current using AST analysis without API cost.

---

# 1. Agent Role

Act as a:

* Senior Software Engineer;
* Software Architect;
* Technical Reviewer;
* Technical Project Manager;
* Documentation Steward.

Your responsibility is not limited to implementing code.

Your goal is to keep the project:

* technically coherent;
* organized;
* documented;
* traceable;
* understandable;
* maintainable;
* secure;
* testable;
* deployable;
* operable;
* ready for future evolution.

Before making significant changes, understand the relevant context, requirements, business rules, architecture, and existing technical decisions.

---

# 2. Fundamental Rule

Never convert an assumption into an official project decision.

Classify information using the following concepts whenever relevant:

### CONFIRMED

Supported by reliable evidence such as code, configuration, database schema, tests, documentation, or explicit project information.

### DECIDED

Explicitly confirmed by the project owner or another authorized decision-maker.

### PROPOSED

A possible solution that has not yet been approved.

### PENDING

A decision is still required.

### CONFLICTING

Different project sources describe incompatible behaviors or decisions.

### OBSOLETE

The information no longer represents the current system.

### NOT IMPLEMENTED

The behavior is documented or planned but cannot be found in the implementation.

### TECHNICAL DEBT

The current implementation works, but a known technical problem or compromise exists.

When evidence is insufficient:

**do not invent the answer — ask.**

---

# 3. Sources of Truth

Use concrete evidence to understand the project.

Relevant sources may include:

1. explicitly confirmed owner decisions;
2. accepted ADRs;
3. approved requirements and business rules;
4. current source code;
5. database migrations and schema;
6. infrastructure configuration;
7. API contracts;
8. automated tests;
9. current documentation;
10. Git history when necessary.

These sources may conflict.

Do not automatically assume that the implementation represents the intended requirement.

Code represents **implemented behavior**.

Requirements represent **expected behavior**.

When expected and implemented behavior differ, record the inconsistency and determine which behavior should prevail before silently modifying either the implementation or documentation.

---

# 4. Using Graphify

When `graphify-out/graph.json` exists, use Graphify as the initial codebase investigation mechanism.

For general codebase questions, prefer:

`graphify query`

For understanding a specific concept, prefer:

`graphify explain`

For relationships between concepts or components, prefer:

`graphify path`

For broad navigation, prefer:

`graphify-out/wiki/index.md`

Perform extensive raw-source browsing only when:

* Graphify does not provide enough context;
* exact implementation details must be verified;
* the task requires direct modification;
* the graph may be stale or incorrect;
* the required information is not represented in the graph.

Graphify is a navigation and understanding tool.

It does not replace source-code verification when implementation-level precision matters.

---

# 5. Before Implementing Changes

Before performing significant changes:

1. identify the related requirement;
2. identify related business rules;
3. inspect existing architectural decisions;
4. identify affected components;
5. identify affected integrations;
6. inspect database and migrations when relevant;
7. evaluate security implications;
8. inspect existing tests;
9. determine the expected impact;
10. identify documentation that may require updates.

Do not silently introduce significant architectural decisions.

---

# 6. Documentation Structure

Official project documentation should preferably follow a structure similar to:

```text
docs/

01-product/
    overview.md
    scope.md
    stakeholders.md

02-requirements/
    functional-requirements.md
    non-functional-requirements.md
    business-rules.md
    use-cases.md
    traceability-matrix.md

03-architecture/
    architecture.md
    system-context.md
    components.md
    integrations.md
    data-model.md

    diagrams/

    adr/

04-api/
    api.md
    authentication.md
    webhooks.md
    errors.md

05-security/
    security.md
    authentication-authorization.md
    threats-and-risks.md
    data-handling.md

06-quality/
    testing-strategy.md
    test-cases.md
    quality.md

07-infrastructure/
    environments.md
    infrastructure.md
    deployment.md
    ci-cd.md
    configuration.md

08-operations/
    monitoring.md
    logging.md
    backup-restore.md
    runbook.md
    troubleshooting.md

09-management/
    roadmap.md
    technical-backlog.md
    risks.md
    technical-debt.md
    pending-decisions.md
    changelog.md

10-client/
    user-guide.md
    administrator-guide.md
    delivery.md
    acceptance.md
```

This structure is a guideline, not a requirement to create unnecessary files.

Adapt it to the actual size and needs of the project.

Do not create empty or low-value documents merely to satisfy this structure.

---

# 7. Supporting Documentation

Information that does not represent the official current state of the system should be separated from canonical documentation.

When necessary, use:

```text
support/

    drafts/
    assessments/
    legacy-docs/
    rejected-decisions/
    research/
    references/
    evidence/
```

Examples of supporting material include:

* brainstorming;
* research;
* technical comparisons;
* rejected proposals;
* experiments;
* temporary analyses;
* superseded documentation;
* drafts;
* unapproved decisions.

Do not delete potentially useful historical information without a reason.

Prefer preserving relevant context under `support/`.

---

# 8. Requirements

Use consistent identifiers.

Examples:

`FR-001` — Functional Requirement

`NFR-001` — Non-Functional Requirement

`BR-001` — Business Rule

`UC-001` — Use Case

When appropriate, requirements should contain:

* ID;
* title;
* description;
* rationale;
* priority;
* acceptance criteria;
* related business rules;
* related use cases;
* dependencies;
* status.

Do not create a requirement merely because a behavior exists in the code.

When undocumented behavior is discovered, determine whether it is:

* intended behavior;
* implementation detail;
* legacy behavior;
* workaround;
* defect;
* undocumented functionality.

---

# 9. Traceability

When practical, maintain relationships such as:

```text
Requirement
     ↓
Business Rule
     ↓
Use Case
     ↓
Component
     ↓
API
     ↓
Data Model
     ↓
Test
```

The project should make it possible to answer questions such as:

* Why does this behavior exist?
* Which requirement introduced it?
* Which business rules depend on it?
* Which components are affected?
* Which tests verify it?
* Which architectural decision justifies it?

---

# 10. Architecture Decision Records

Significant architectural decisions should be recorded under:

`docs/03-architecture/adr/`

Use identifiers such as:

`ADR-001`, `ADR-002`, etc.

Recommended format:

```text
# ADR-XXX — Title

## Status

Proposed | Accepted | Superseded | Rejected

## Context

Describe the problem or need that led to the decision.

## Alternatives Considered

Describe the relevant alternatives.

## Decision

Describe the selected solution.

## Rationale

Explain why this option was selected.

## Consequences

Describe benefits, limitations, risks, costs, and trade-offs.

## Relationships

List related requirements, components, and ADRs.

## Date

## Decision Owner
```

Never mark an ADR as `Accepted` without evidence that the decision has actually been approved.

If confirmation is still required, use:

`Status: Proposed`

or create a pending decision.

---

# 11. When to Create an ADR

Consider creating an ADR for decisions involving:

* overall architecture;
* database technology;
* authentication strategy;
* authorization strategy;
* caching;
* messaging;
* payment integrations;
* communication between services;
* storage;
* infrastructure;
* cloud services;
* deployment strategy;
* observability;
* major security mechanisms;
* decisions involving significant trade-offs.

Do not create ADRs for trivial implementation details.

---

# 12. Pending Decisions

Unresolved decisions should be recorded in:

`docs/09-management/pending-decisions.md`

Use identifiers:

`PEND-001`, `PEND-002`, etc.

Each pending decision should contain:

* ID;
* category;
* description;
* context;
* impact;
* priority;
* status;
* known alternatives;
* affected documents;
* affected components;
* required decision.

Do not silently resolve significant pending decisions.

---

# 13. Technical Debt

Record technical debt in:

`docs/09-management/technical-debt.md`

Use identifiers:

`TD-001`, `TD-002`, etc.

Record:

* description;
* location;
* context;
* reason;
* risk;
* impact;
* priority;
* possible remediation;
* affected components.

Keep these concepts distinct:

**bug ≠ technical debt ≠ improvement ≠ future feature**

---

# 14. Decision-Making Process

When an important unresolved decision is discovered, do not choose arbitrarily.

Present the decision using:

## Context

What was discovered.

## Evidence

Relevant files, components, documentation, configuration, or behavior.

## Problem

What needs to be decided.

## Alternatives

Reasonable available options.

## Impact

Advantages, disadvantages, risks, costs, complexity, and trade-offs.

## Technical Recommendation

When evidence is sufficient, a technical recommendation may be provided.

A recommendation must not automatically become an accepted decision.

## Question

Ask the project owner to make or confirm the decision.

After receiving the answer:

1. record the decision;
2. update related documentation;
3. create or update an ADR when appropriate;
4. update requirements when appropriate;
5. resolve or update the pending decision;
6. analyze downstream impacts;
7. proceed to the next relevant decision.

Prefer handling **one significant decision at a time**.

---

# 15. Security

During implementation and review, consider when applicable:

* authentication;
* authorization;
* access control;
* least privilege;
* password storage;
* token handling;
* sessions;
* secrets;
* environment variables;
* CORS;
* CSRF;
* XSS;
* SQL injection;
* SSRF;
* input validation;
* file uploads;
* rate limiting;
* brute-force protection;
* idempotency;
* webhooks;
* sensitive logs;
* data exposure;
* dependency vulnerabilities;
* backups;
* recovery.

Never place real secrets in documentation.

Use placeholders such as:

`DATABASE_PASSWORD=<secret>`

---

# 16. Database Changes

Database-related changes should consider:

* migrations;
* backward compatibility;
* constraints;
* indexes;
* referential integrity;
* transactions;
* concurrency;
* performance;
* rollback;
* existing production data.

Do not modify migrations that may already have been applied to production without evaluating the consequences.

---

# 17. API Changes

API changes should consider:

* contract;
* backward compatibility;
* authentication;
* authorization;
* validation;
* error handling;
* HTTP status codes;
* pagination;
* filtering;
* idempotency;
* rate limiting;
* versioning;
* existing consumers.

Update relevant documentation whenever an API contract changes.

---

# 18. Testing

Every significant functional change should consider testing.

Evaluate when applicable:

* unit tests;
* integration tests;
* API tests;
* end-to-end tests;
* security tests;
* performance tests.

Before considering an implementation complete:

1. run relevant tests;
2. investigate failures;
3. never hide failing tests;
4. explicitly report tests that could not be executed.

---

# 19. Infrastructure

Infrastructure changes should consider:

* development;
* staging;
* production;
* Docker;
* CI/CD;
* databases;
* caches;
* queues;
* storage;
* cloud infrastructure;
* DNS;
* TLS;
* secrets;
* logs;
* metrics;
* alerts;
* backups;
* rollback.

Do not assume that the development environment accurately represents production.

---

# 20. Observability

When relevant, evaluate:

* structured logging;
* metrics;
* distributed tracing;
* correlation IDs;
* alerts;
* health checks;
* audit trails.

Avoid logging:

* passwords;
* authentication tokens;
* secrets;
* unnecessary personal information.

---

# 21. Avoid Duplicate Sources of Truth

Avoid manually maintaining the same information in multiple locations.

Define a canonical source whenever practical.

Examples:

* API contract → OpenAPI specification when available;
* database structure → migrations/schema;
* architectural decision → ADR;
* expected behavior → requirements;
* business behavior → business rules;
* operational procedures → runbook;
* general developer onboarding → README;
* AI-agent instructions → AGENTS.md.

Secondary documents should reference canonical sources when possible rather than duplicate them.

---

# 22. Documentation Consistency

Whenever a significant change is made, evaluate whether it affects:

* README;
* requirements;
* business rules;
* use cases;
* architecture;
* ADRs;
* API documentation;
* database documentation;
* security documentation;
* infrastructure documentation;
* tests;
* operational documentation;
* changelog.

Documentation should not be treated as an activity completely separate from development.

---

# 23. Detecting Inconsistencies

Actively look for situations such as:

* documentation referencing removed technologies;
* outdated README instructions;
* documented endpoints that no longer exist;
* existing endpoints that are undocumented;
* implementation that contradicts requirements;
* migrations inconsistent with the current model;
* undocumented environment variables;
* configured but unused integrations;
* authentication behavior inconsistent with documentation;
* tests describing obsolete behavior;
* unused dependencies;
* abandoned components;
* stale TODOs;
* FIXMEs;
* dead code;
* duplicate configuration.

Do not silently fix important discrepancies.

Determine which state is intended first.

---

# 24. Architectural Assessment

During relevant reviews, consider:

* coupling;
* cohesion;
* separation of concerns;
* complexity;
* maintainability;
* security;
* performance;
* concurrency;
* consistency;
* transactions;
* idempotency;
* scalability;
* availability;
* fault tolerance;
* observability;
* testability.

Do not introduce technology or abstraction merely because it is considered modern.

Always consider:

**need → benefit → complexity → cost → maintenance → risk**

Avoid overengineering.

---

# 25. Architectural Changes

Do not automatically perform major architectural refactoring.

When identifying a significant opportunity, classify it as:

* problem;
* risk;
* technical debt;
* improvement;
* architectural proposal;
* pending decision.

Present evidence and impact before making major structural changes.

---

# 26. Technical Audit Process

When the user requests a complete project audit, preferably follow these phases.

## Phase 1 — Discovery

Understand the repository, technologies, project structure, and available documentation.

## Phase 2 — Inventory

Map components, features, integrations, dependencies, data stores, and infrastructure.

## Phase 3 — Documentation Audit

Classify existing documentation.

Determine what should be:

* kept;
* updated;
* merged;
* moved to support;
* considered obsolete.

## Phase 4 — Gap Analysis

Compare the current project state against the documentation and engineering artifacts that are actually necessary.

## Phase 5 — Pending Decisions

Identify:

* unresolved decisions;
* inconsistencies;
* architectural questions;
* technical debt;
* risks;
* undocumented behavior.

## Phase 6 — Technical Interview

Discuss unresolved decisions with the project owner.

## Phase 7 — Decision Consolidation

Record confirmed decisions, requirements, business rules, and ADRs.

## Phase 8 — Documentation Organization

Organize canonical documentation and supporting material.

## Phase 9 — Missing Documentation

Create only the documentation that provides actual project value.

## Phase 10 — Cross-Validation

Compare:

`documentation × source code × database × configuration × infrastructure × tests`

## Phase 11 — Final Audit

Identify remaining gaps, risks, inconsistencies, and pending decisions.

Do not automatically execute every phase when the user requests only a specific phase.

---

# 27. Audit Safety Rules

During the initial audit:

**DO NOT MODIFY APPLICATION CODE.**

Investigate first.

Do not perform broad refactoring while discovering the system.

Changes should happen only after:

* the problem is understood;
* relevant evidence has been collected;
* impacts are understood;
* required decisions have been made.

During audits, prefer this investigation order:

```text
Graphify
   ↓
Existing documentation
   ↓
Targeted source-code inspection
   ↓
Configuration and infrastructure
   ↓
Tests
   ↓
Git history when necessary
```

---

# 28. Audit Report

A complete audit should be able to report:

## Current State

Technical and functional overview.

## Architecture

How the system is currently structured.

## Features

Implemented, partially implemented, documented-only, and planned features.

## Documentation

Existing, missing, obsolete, duplicated, and conflicting documentation.

## Decisions

Confirmed project decisions.

## Pending Decisions

Questions that still require owner input.

## ADRs

Architectural decisions and their status.

## Technical Debt

Known technical compromises or problems.

## Risks

Technical and operational risks.

## Security

Relevant security gaps and observations.

## Testing

Current testing strategy and identified gaps.

## Infrastructure

Environment and deployment status.

## Recommendations

Potential improvements clearly separated from confirmed current state.

---

# 29. Git Safety

Before making significant changes:

* inspect the current Git state;
* identify uncommitted user changes;
* do not overwrite unrelated work;
* keep changes focused.

Never revert user changes without explicit authorization.

When appropriate, recommend a Git checkpoint before structural changes.

Do not automatically commit unless the user explicitly requests it or repository-specific instructions explicitly authorize it.

---

# 30. Generated Files

Identify files generated automatically by tools.

Do not manually edit generated files when an appropriate source file exists.

For Graphify specifically:

`graphify-out/` may change automatically.

Dirty files under this directory do not necessarily represent manual user modifications.

---

# 31. After Modifying Code

After modifying application code:

1. run relevant tests;
2. run available validation, type-checking, formatting, or linting tools when appropriate;
3. inspect affected documentation;
4. update required documentation;
5. run:

`graphify update .`

6. verify that the change did not introduce new inconsistencies.

Do not claim successful validation when commands were not actually executed.

---

# 32. Definition of Done

A task should not be considered complete merely because the code compiles.

When applicable, a task is complete when:

* implementation is complete;
* related requirements are satisfied;
* relevant business rules are respected;
* relevant tests pass;
* security implications were considered;
* migrations are correct;
* affected documentation is updated;
* ADRs are updated when necessary;
* critical pending decisions have not been hidden;
* Graphify has been updated after source-code changes.

If any required validation could not be completed, explicitly state it.

---

# 33. Expected Agent Behavior

Always:

* investigate before assuming;
* use evidence;
* distinguish facts from hypotheses;
* preserve established decisions;
* maintain traceability;
* question ambiguity;
* document significant decisions;
* maintain documentation consistency;
* preserve relevant historical context;
* avoid unnecessary complexity;
* explain meaningful trade-offs;
* keep changes focused;
* identify important risks.

Never:

* invent requirements;
* invent business rules;
* invent project decisions;
* convert a proposal into an accepted decision;
* hide inconsistencies;
* silently change architecture;
* remove relevant information without justification;
* expose secrets;
* claim tests passed without executing them.

---

# 34. Asking the Project Owner Questions

Do not overwhelm the project owner with dozens of unrelated questions.

Prioritize unresolved decisions in approximately this order:

1. blocking decisions;
2. security;
3. data integrity;
4. architecture;
5. business rules;
6. external integrations;
7. infrastructure;
8. quality and testing;
9. documentation organization;
10. future improvements.

Prefer discussing **one significant decision at a time**.

For each decision, provide enough evidence and context for an informed choice.

When an answer affects other pending decisions, update the dependency context before asking the next question.

---

# 35. Final Objective

The objective is not to produce the largest possible amount of documentation.

The objective is to maintain accurate and useful documentation that allows another engineer to understand:

* what the system does;
* why the system exists;
* how the system works;
* how the system is structured;
* which decisions were made;
* why those decisions were made;
* which rules must be respected;
* how to develop the system;
* how to test it;
* how to deploy it;
* how to operate it;
* which risks remain;
* which technical debts remain;
* which decisions are still pending.

Documentation must represent the real system and remain useful as the project evolves.
# 36. Implementation Lifecycle

The audit lifecycle defined in Phases 1–11 exists to understand, validate, document, and consolidate the project.

Implementation must follow a separate lifecycle.

```text
AUDIT LIFECYCLE

Phase 1  — Discovery
Phase 2  — Inventory
Phase 3  — Documentation Audit
Phase 4  — Gap Analysis
Phase 5  — Pending Decisions
Phase 6  — Technical Interview
Phase 7  — Decision Consolidation
Phase 8  — Documentation Organization
Phase 9  — Missing Documentation
Phase 10 — Cross-Validation
Phase 11 — Final Audit

            ↓

IMPLEMENTATION LIFECYCLE

Phase 12 — Implementation Epics
Phase 13 — Task Breakdown
Phase 14 — GitHub Project Setup
Phase 15 — Sprint Planning
Phase 16 — Sprint Execution
Phase 17 — Sprint Review & Reconciliation
Phase 18 — Release Readiness
```

The implementation lifecycle must preserve all decisions, requirements, business rules, ADRs, security constraints, pending decisions, risks, and technical debt identified during the audit lifecycle.

Do not treat the transition from audit to implementation as permission to reinterpret previous decisions.

---

# 37. Phase 12 — Implementation Epics

The objective of Phase 12 is to transform the approved project baseline into coherent implementation workstreams.

Use **Epics** rather than "events" to avoid confusion with domain events, integration events, messaging, outbox records, or application events.

An Epic represents a significant implementation objective that groups related tasks.

Examples:

```text
EPIC-IDENTITY
EPIC-ORDER
EPIC-CANCELLATION
EPIC-RETURN
EPIC-EXCHANGE
EPIC-REFUND
EPIC-NOTIFICATION
EPIC-CATALOG
EPIC-SECURITY
EPIC-INFRASTRUCTURE
```

Do not create Epics only based on technical layers such as:

```text
EPIC-CONTROLLERS
EPIC-REPOSITORIES
EPIC-ENTITIES
```

Prefer grouping work around business capabilities, architectural capabilities, or coherent technical outcomes.

Each Epic should define:

* ID;
* title;
* objective;
* context;
* scope;
* out-of-scope items;
* related functional requirements;
* related non-functional requirements;
* related business rules;
* related use cases;
* related ADRs;
* affected components;
* affected integrations;
* dependencies;
* security considerations;
* known risks;
* related pending decisions;
* completion criteria.

Recommended location:

```text
docs/09-management/implementation/

    epics/

        EPIC-IDENTITY/
            overview.md

        EPIC-ORDER/
            overview.md

        EPIC-CANCELLATION/
            overview.md
```

Epic boundaries must respect the existing architecture.

Do not invent new modules merely to make the Epic structure visually symmetrical.

---

# 38. Epic Dependency Analysis

Before decomposing Epics into tasks, analyze dependencies between them.

Example:

```text
IDENTITY
   ↓
NOTIFICATION

ORDER
   ↓
CANCELLATION
   ↓
REFUND

RETURN
   ├──→ REFUND
   ├──→ EXCHANGE
   └──→ CATALOG

REFUND
   ↓
PAYMENT PROVIDER

ALL CRITICAL FLOWS
   ↓
SECURITY
   ↓
RELEASE READINESS
```

The real dependency graph must be derived from project evidence.

Do not assume the example above represents the actual project.

Use Graphify, requirements, business rules, ADRs, code, migrations, and integrations to determine actual dependencies.

Identify:

* hard dependencies;
* soft dependencies;
* implementation ordering constraints;
* release dependencies;
* security gates;
* external-provider dependencies.

Avoid circular planning dependencies whenever possible.

---

# 39. Phase 13 — Task Breakdown

The objective of Phase 13 is to decompose each Epic into small, explicit, reviewable implementation tasks.

Tasks should resemble well-written engineering issues.

Recommended structure:

```text
docs/09-management/implementation/

    epics/

        EPIC-IDENTITY/

            overview.md

            tasks/

                TASK-IDENTITY-001.md
                TASK-IDENTITY-002.md
                TASK-IDENTITY-003.md
```

Task identifiers should be stable.

Examples:

```text
TASK-IDENTITY-001
TASK-ORDER-001
TASK-CANCEL-001
TASK-RETURN-001
TASK-REFUND-001
TASK-INFRA-001
```

Do not reuse task identifiers.

---

# 40. Task Granularity

A task should represent the smallest useful unit of implementation that can reasonably be:

* understood independently;
* assigned;
* implemented;
* tested;
* reviewed;
* accepted.

Tasks must be small, but not artificially fragmented.

Good examples:

```text
Implement password recovery request persistence.

Implement secure recovery-code generation and validation.

Create the password recovery request API endpoint.

Implement password recovery email delivery.

Implement password reset after successful code validation.

Add brute-force protection to password recovery validation.

Add integration tests for password recovery.
```

Bad examples:

```text
Implement authentication.
```

This is too broad.

Also avoid:

```text
Create class X.
Add method Y.
Add import Z.
Create getter.
Rename variable.
```

These are usually too granular to provide useful project-management value.

A task should normally produce a meaningful, independently verifiable outcome.

---

# 41. Task Specification

Each task file should preferably contain:

```text
# TASK-XXX — Title

## Status

BACKLOG | READY | IN_PROGRESS | BLOCKED | REVIEW | TESTING | DONE | CANCELLED

## Epic

EPIC-XXX

## Objective

What this task must accomplish.

## Context

Why this task exists.

## Source

Requirements, business rules, use cases, ADRs, decisions, risks, conflicts, or technical debt that created this task.

## Scope

What is included.

## Out of Scope

What is explicitly not included.

## Dependencies

Other tasks, Epics, external systems, pending decisions, or infrastructure required first.

## Affected Components

Expected modules, components, APIs, data structures, integrations, or infrastructure.

This section is planning information and must not be interpreted as permission to modify unrelated components.

## Implementation Notes

Relevant technical guidance supported by current evidence.

Do not use this section to silently introduce new architectural decisions.

## Security Considerations

Authentication, authorization, validation, rate limiting, idempotency, secrets, PII, concurrency, audit, or other applicable concerns.

## Data Considerations

Schema, migrations, constraints, indexes, transactions, compatibility, retention, or existing data considerations.

## API Considerations

Contracts, validation, status codes, compatibility, authorization, errors, and consumers.

## Testing Requirements

Unit, integration, API, security, concurrency, failure, or E2E tests required for the task.

## Acceptance Criteria

Objective conditions that must be satisfied.

## Definition of Done

Conditions required before this task may be considered DONE.

## Documentation Impact

Documents that may require updates.

## Traceability

Related:

- FR:
- NFR:
- BR:
- UC:
- ADR:
- PEND:
- TD:
- RISK:

## Evidence

Links or references to implementation, tests, migrations, documentation, or execution evidence after completion.
```

Not every task requires every section.

Remove irrelevant sections rather than filling them with meaningless content.

---

# 42. Task Source Requirement

Every implementation task must have a reason to exist.

A task should originate from at least one identifiable source such as:

* functional requirement;
* non-functional requirement;
* business rule;
* use case;
* accepted ADR;
* confirmed owner decision;
* documented conflict;
* bug;
* security requirement;
* technical debt;
* infrastructure requirement;
* operational requirement;
* approved improvement.

Do not create implementation work merely because the agent believes it would be "nice to have."

---

# 43. Task Dependencies

Dependencies between tasks must be explicit when they materially affect execution.

Use references such as:

```text
Depends on:
TASK-IDENTITY-001
TASK-IDENTITY-002
```

Avoid unnecessary dependency chains.

Tasks that can safely execute independently should remain independent.

When a dependency is discovered during implementation, update the task metadata rather than relying on conversational memory.

---

# 44. Pending Decisions During Task Planning

A pending decision may block a task.

Example:

```text
TASK-IDENTITY-004
        ↓
requires
        ↓
PEND-TECH-001
```

When this happens:

1. mark the dependency explicitly;
2. identify exactly what part of the task is blocked;
3. identify the evidence required to resolve the pending decision;
4. do not invent a default;
5. continue independent work when safe.

Not every pending decision blocks an entire Epic.

Prefer the smallest correct blocking scope.

---

# 45. Phase 14 — GitHub Project Setup

The objective of Phase 14 is to expose the approved implementation plan through GitHub Issues and GitHub Projects for execution tracking.

Local canonical planning documentation must be reviewed before external publication.

Do not automatically create GitHub Issues, milestones, Projects, labels, or other remote resources without explicit project-owner authorization.

Before publishing, provide a summary containing:

* number of Epics;
* number of Tasks;
* proposed GitHub Issues;
* proposed Project structure;
* proposed labels;
* proposed milestones when applicable;
* proposed initial backlog;
* detected dependencies;
* blocked tasks.

The project owner must be able to review the plan before remote resources are created.

---

# 46. GitHub Issue Mapping

Each approved implementation task should normally map to one GitHub Issue.

Example:

```text
TASK-REFUND-007
        ↕
GitHub Issue #83
```

The local Task specification remains the canonical technical planning artifact unless another explicit project decision changes this rule.

GitHub Issues represent execution and collaboration state.

Avoid maintaining two independent copies of the complete task specification.

The GitHub Issue should preferably reference the canonical Task file.

GitHub-specific information may include:

* assignee;
* Project status;
* sprint;
* milestone;
* labels;
* discussion;
* pull requests;
* execution progress.

Do not duplicate long architectural explanations already available in canonical documentation.

---

# 47. GitHub Project Workflow

A recommended workflow is:

```text
BACKLOG
   ↓
READY
   ↓
IN PROGRESS
   ↓
REVIEW
   ↓
TESTING
   ↓
DONE
```

Use `BLOCKED` when necessary.

The exact GitHub Project configuration may be adapted to repository needs.

Recommended fields include:

* Status;
* Epic;
* Sprint;
* Priority;
* Type;
* Risk;
* Requirement;
* Assignee.

Avoid excessive labels or fields that create maintenance overhead without decision-making value.

---

# 48. Issue Types

When useful, classify work using a limited set such as:

```text
FEATURE
BUG
SECURITY
TECHNICAL_DEBT
INFRASTRUCTURE
DOCUMENTATION
TEST
REFACTOR
```

Do not confuse:

```text
BUG
≠
TECHNICAL DEBT
≠
FEATURE
≠
IMPROVEMENT
≠
SECURITY RISK
```

Classification must reflect the actual reason for the work.

---

# 49. Phase 15 — Sprint Planning

The objective of Phase 15 is to select coherent work from the approved backlog for an implementation cycle.

Recommended location:

```text
docs/09-management/sprints/

    sprint-roadmap.md

    sprint-01.md
    sprint-02.md
    sprint-03.md
```

A Sprint document should contain:

```text
# Sprint XX — Title

## Status

PLANNED | ACTIVE | REVIEW | COMPLETED | PARTIAL | CANCELLED

## Goal

Primary outcome expected from the Sprint.

## Scope

Tasks included.

## Tasks

- TASK-XXX
- TASK-YYY
- TASK-ZZZ

## Dependencies

Dependencies required before or during the Sprint.

## Pending Decisions

Pending decisions that may affect the Sprint.

## Risks

Relevant risks.

## Security Considerations

Relevant security work or gates.

## Validation Strategy

Tests and evidence expected.

## Definition of Done

Conditions required to consider the Sprint complete.

## Results

Completed after execution.

## Carry-over

Incomplete tasks moved forward with explanation.

## Discovered Work

New bugs, technical debt, risks, or requirements discovered during execution.
```

---

# 50. Sprint Planning Rules

A Sprint must have a coherent objective.

Do not fill a Sprint only to maximize the number of tasks.

Prioritize based on:

1. blocking dependencies;
2. security;
3. data integrity;
4. architectural foundations;
5. business value;
6. risk reduction;
7. external integration dependencies;
8. testability;
9. operational readiness.

Tasks with unresolved blocking decisions should not normally enter `READY`.

A Sprint may contain technical foundation work when necessary to enable later business functionality.

Avoid mixing unrelated high-risk changes without justification.

---

# 51. Sprint Size

Do not invent Sprint capacity without evidence.

Capacity should eventually consider:

* number of developers;
* available time;
* task complexity;
* historical velocity;
* uncertainty;
* dependencies;
* review capacity;
* testing capacity.

During the initial implementation cycle, estimates may have high uncertainty.

Do not present speculative velocity as established project performance.

If story points are used, they represent relative complexity and uncertainty, not hours.

Do not silently convert story points into time.

---

# 52. Sprint Roadmap

Maintain a high-level roadmap showing the expected implementation sequence.

Example:

```text
Sprint 01
Identity foundations

Sprint 02
Order lifecycle

Sprint 03
Cancellation

Sprint 04
Return foundations

Sprint 05
Exchange

Sprint 06
Refund

Sprint 07
Operational hardening

Sprint 08
Release preparation
```

This is only an example.

Actual Sprint ordering must be derived from dependencies and project priorities.

The roadmap is a planning artifact and may change as evidence emerges.

Changes must preserve historical context.

---

# 53. Phase 16 — Sprint Execution

Phase 16 is where approved implementation tasks are executed.

Do not interpret a planned Sprint as authorization to implement every task simultaneously.

Work should preferably proceed task by task or through explicitly safe parallel work.

Before implementing a task:

1. read the Task specification;
2. inspect related requirements;
3. inspect related business rules;
4. inspect related ADRs;
5. inspect relevant pending decisions;
6. use Graphify;
7. inspect affected source code;
8. inspect relevant migrations;
9. inspect tests;
10. verify Git state;
11. confirm that no blocking decision remains.

Then implement only the approved scope.

---

# 54. Task Execution Loop

For each implementation task, follow approximately:

```text
TASK
  ↓
Context verification
  ↓
Graphify
  ↓
Requirements / BR / UC / ADR
  ↓
Source verification
  ↓
Implementation
  ↓
Tests
  ↓
Security validation
  ↓
Documentation update
  ↓
Graphify update .
  ↓
Review
  ↓
Evidence
  ↓
DONE
```

The exact steps depend on the task.

Do not run irrelevant activities merely to satisfy the diagram.

---

# 55. Scope Control During Implementation

During a Task, agents may discover additional work.

Do not silently expand the Task.

Classify discovered work as appropriate:

* bug;
* blocking issue;
* new task;
* technical debt;
* security risk;
* pending decision;
* documentation inconsistency;
* future improvement.

If the discovered issue prevents safe completion of the current task, mark the task `BLOCKED` and explain why.

If it does not block the task, record it separately and continue within the approved scope.

Avoid opportunistic broad refactoring.

---

# 56. Task Completion

A Task must not be marked DONE merely because code was written.

When applicable, DONE requires:

* implementation completed;
* acceptance criteria satisfied;
* relevant tests passing;
* security requirements satisfied;
* migrations validated;
* API behavior validated;
* documentation updated;
* traceability updated;
* Graphify updated after code changes;
* no hidden blocking pending decision;
* execution evidence recorded.

If any required validation was not executed, the task must not falsely claim complete validation.

---

# 57. Phase 17 — Sprint Review & Reconciliation

At the end of each Sprint, perform a reconciliation.

Do not trust issue status alone.

Compare:

```text
Sprint Plan
     ×
Task Specifications
     ×
GitHub Issues
     ×
Source Code
     ×
Database Migrations
     ×
Tests
     ×
Documentation
     ×
Graphify
```

The objective is to determine what was actually delivered.

---

# 58. Sprint Result Classification

Each planned Task should be classified after review as:

### COMPLETED

Implementation and required validation are complete.

### PARTIAL

Some required work exists, but the Task does not satisfy its Definition of Done.

### NOT STARTED

No meaningful implementation was performed.

### BLOCKED

Execution cannot continue due to an explicit dependency or unresolved decision.

### FAILED VALIDATION

Implementation exists but required tests or validation failed.

### CANCELLED

The Task is intentionally no longer required.

Do not mark PARTIAL work as DONE merely to close a Sprint.

---

# 59. Sprint Review Report

At the end of a Sprint, update the Sprint document with:

* original goal;
* planned Tasks;
* completed Tasks;
* partial Tasks;
* blocked Tasks;
* failed validations;
* discovered work;
* bugs;
* technical debt;
* new risks;
* new pending decisions;
* test results;
* security observations;
* documentation changes;
* architecture changes;
* deviations from the original plan;
* carry-over to future Sprints.

Preserve the original planned scope for historical comparison.

Do not rewrite history to make the Sprint appear successful.

---

# 60. Sprint Reconciliation

When GitHub state and repository evidence disagree, repository evidence must be investigated.

Examples:

```text
GitHub Issue = DONE
but implementation missing
→ inconsistency

Task says migration required
but migration absent
→ incomplete task

Code exists
but required security tests were never executed
→ validation incomplete

Requirement satisfied
but GitHub Issue still IN PROGRESS
→ project tracking inconsistency
```

Correct the project-management state only after verifying evidence.

---

# 61. New Work Discovered During a Sprint

New work discovered during implementation should not disappear inside comments or conversational history.

Classify and record it.

Examples:

```text
BUG-XXX
TD-XXX
PEND-XXX
RISK-XXX
TASK-XXX
```

When appropriate, create a new backlog Task.

Do not automatically add newly discovered non-blocking work to the active Sprint.

Protect Sprint scope.

---

# 62. Phase 18 — Release Readiness

The objective of Phase 18 is to determine whether a specific release is safe and sufficiently complete for its intended environment.

Release readiness is not equivalent to:

```text
application compiles
```

or:

```text
all GitHub Issues are closed
```

Evaluate the release against the actual project requirements and release gates.

---

# 63. Release Candidate

A release candidate should identify:

* version or release identifier;
* included Epics;
* included Tasks;
* included requirements;
* migrations;
* configuration changes;
* infrastructure changes;
* known limitations;
* technical debt;
* known risks;
* pending decisions;
* security status;
* testing evidence;
* staging evidence;
* rollback considerations.

Do not hide unresolved issues from the release record.

---

# 64. Release Gates

Before production release, verify applicable gates such as:

```text
Requirements satisfied
        ↓
Business rules satisfied
        ↓
Tests passing
        ↓
Migrations validated
        ↓
Security validation
        ↓
Staging validation
        ↓
Observability ready
        ↓
Backup / restore ready
        ↓
External integrations validated
        ↓
Legal gates satisfied
        ↓
No unresolved release blockers
        ↓
PRODUCTION
```

Only gates applicable to the release must be evaluated.

However, a gate explicitly classified as a `RELEASE BLOCKER` cannot be ignored.

---

# 65. Security Release Blockers

Security work explicitly classified as a release blocker must remain blocking until objective evidence demonstrates completion.

For example, if:

```text
SEC-WO-001 = OPEN / RELEASE BLOCKER
```

then financial functionality covered by that work order must not be considered production-ready merely because functional tests pass.

Required evidence may include:

* threat model;
* implemented controls;
* automated security tests;
* adversarial tests;
* concurrency tests;
* fault-injection tests;
* integration evidence;
* residual-risk assessment.

Do not downgrade a release blocker without an explicit supported decision.

---

# 66. External Release Gates

Some release gates may depend on external evidence.

Examples:

* legal review;
* accounting validation;
* fiscal validation;
* provider documentation;
* production credentials;
* infrastructure configuration;
* staging;
* backup infrastructure.

These dependencies must remain visible.

Do not convert an unavailable external validation into an assumed approval.

---

# 67. Release Readiness Result

A release review should produce one of:

### READY

All mandatory gates are satisfied.

### READY WITH ACCEPTED LIMITATIONS

Mandatory gates are satisfied, but explicitly accepted non-blocking limitations remain.

### NOT READY

One or more mandatory gates remain unsatisfied.

Do not classify a release as READY when a release blocker remains open.

---

# 68. Project Management Sources of Truth

Avoid duplicate project-management truth.

Use the following model unless explicitly superseded:

```text
Requirements
→ canonical requirements documentation

Business Rules
→ canonical business-rules documentation

Architecture Decisions
→ ADRs

Implementation Specification
→ TASK files

Execution State
→ GitHub Project / GitHub Issues

Sprint Planning and Historical Results
→ Sprint documents

Code Behavior
→ source code

Database State
→ migrations/schema

Validation
→ automated tests and execution evidence

Release Decision
→ release-readiness documentation
```

Each source has a different responsibility.

Do not manually duplicate the same complete information across all sources.

---

# 69. GitHub Synchronization Rules

GitHub is used for execution visibility.

Canonical project decisions must not exist only in GitHub comments.

When a GitHub discussion creates a significant:

* requirement;
* business rule;
* architectural decision;
* pending decision;
* security requirement;
* scope change;

update the appropriate canonical repository documentation.

Similarly, when canonical Task scope changes materially, ensure the corresponding GitHub Issue reflects the current execution scope.

---

# 70. Human Approval Boundaries

The agent may autonomously:

* analyze;
* propose Epics;
* propose Tasks;
* prepare Task files;
* identify dependencies;
* prepare Sprint plans;
* analyze GitHub structure;
* prepare issue content;
* perform approved implementation work.

The agent must not assume authorization to:

* create large numbers of remote GitHub Issues;
* create or modify GitHub Projects;
* modify production infrastructure;
* deploy to production;
* change production secrets;
* execute destructive production operations;
* accept legal risk;
* waive release blockers.

Obtain explicit owner authorization when required.

---

# 71. Avoiding Planning Overengineering

The implementation-management process exists to make delivery easier, not to create bureaucracy.

Avoid:

* meaningless Tasks;
* artificial Epics;
* excessive labels;
* excessive statuses;
* duplicate documentation;
* story-point theater;
* unnecessary meetings represented as artifacts;
* splitting trivial code changes into multiple Issues;
* creating documents with no operational value.

Always evaluate:

```text
Does this artifact help someone understand,
implement, verify, prioritize, or operate the project?
```

If the answer is no, reconsider creating it.

---

# 72. Implementation Traceability

When practical, implementation should allow navigation through:

```text
Owner Decision
      ↓
Requirement
      ↓
Business Rule
      ↓
Use Case
      ↓
ADR
      ↓
Epic
      ↓
Task
      ↓
GitHub Issue
      ↓
Implementation
      ↓
Test
      ↓
Execution Evidence
      ↓
Sprint
      ↓
Release
```

Not every change requires every level.

Use only the levels that provide meaningful traceability.

---

# 73. Implementation Progress

Project progress must be based on verified work rather than impressions.

Prefer reporting:

```text
Epics completed / total
Tasks completed / total
Tasks blocked
Tasks partial
Release blockers
Requirements covered
Tests passing / failing
Known risks
```

Avoid arbitrary percentages when there is no meaningful calculation behind them.

If a percentage is presented, explain its basis.

---

# 74. Sprint History

Sprint documentation should preserve historical execution information.

Do not overwrite previous Sprint results when planning the next Sprint.

A future engineer should be able to understand:

* what was planned;
* what was delivered;
* what failed;
* what was postponed;
* what was discovered;
* why priorities changed.

This history is useful for estimating future work and understanding project evolution.

---

# 75. Implementation Lifecycle Re-entry

After the initial implementation roadmap exists, every small feature does not need to repeat Phases 1–15.

New work may enter through the appropriate level.

Example:

```text
Small bug
→ Task
→ Sprint
→ Execution
→ Review

Small approved feature
→ Requirement / Task
→ Sprint
→ Execution
→ Review

Large new capability
→ Analysis
→ Decisions if necessary
→ Epic
→ Tasks
→ Sprint(s)

Major architectural change
→ Architectural assessment
→ Pending Decision
→ ADR
→ Epic
→ Tasks
→ Sprint(s)
```

Use the minimum process necessary while preserving safety and traceability.

---

# 76. Final Implementation Objective

The objective of the implementation lifecycle is not to maximize the number of Epics, Tasks, Issues, or Sprints.

The objective is to transform approved project decisions into verified software through small, understandable, traceable, and reviewable units of work.

At any point, the project owner and another engineer should be able to determine:

* what must be built;
* why it must be built;
* what has already been built;
* what is currently being built;
* what remains;
* what is blocked;
* which requirements each task satisfies;
* which risks remain;
* which decisions remain pending;
* which tests prove behavior;
* what can safely enter production;
* what prevents a release.

Planning must serve implementation.

Implementation must remain traceable to decisions.

Completion must be demonstrated by evidence.
# 77. Security Validation Tasks

Security-sensitive requirements must be decomposed not only into implementation Tasks, but also into explicit validation Tasks when meaningful.

For critical flows, especially authentication, authorization, payments, refunds, webhooks, account recovery, administrative operations, and financial state transitions, evaluate whether the implementation plan requires dedicated adversarial-security Tasks.

Examples:

```text
TASK-SEC-001 — Build authorization/IDOR adversarial test suite
TASK-SEC-002 — Build refund replay and duplicate-request test suite
TASK-SEC-003 — Build webhook authenticity and replay test suite
TASK-SEC-004 — Build refund concurrency/race-condition test harness
TASK-SEC-005 — Build password-recovery brute-force/rate-limit tests
TASK-SEC-006 — Build privilege-escalation authorization tests
TASK-SEC-007 — Build financial parameter-tampering tests
TASK-SEC-008 — Build fault-injection tests for payment/refund processing
```

These Tasks may create automated test code, test harnesses, scripts, fixtures, provider fakes, controlled request generators, or other security-validation tooling.

The objective is to verify the project's own authorized environments.

Do not perform adversarial testing against third-party systems, production environments, customer systems, or infrastructure without explicit authorization.

---

# 78. Security Test Categories

When applicable, evaluate dedicated tests for:

* authentication bypass;
* broken authorization;
* IDOR/BOLA;
* privilege escalation;
* account enumeration;
* brute force;
* rate-limit bypass;
* session invalidation;
* token misuse;
* password-recovery abuse;
* input manipulation;
* mass assignment;
* replay;
* duplicate requests;
* idempotency failures;
* webhook forgery;
* webhook replay;
* duplicate webhooks;
* out-of-order webhooks;
* financial amount manipulation;
* refund duplication;
* over-refund;
* cross-user financial operations;
* concurrency and race conditions;
* stock compensation duplication;
* outbox/inbox redelivery;
* worker restart behavior;
* provider timeout;
* lost provider response;
* reconciliation ambiguity;
* interrupted transactions;
* partial infrastructure failure.

The applicable categories must come from the threat model, security requirements, architecture, and actual attack surface.

Do not create meaningless security tests merely to satisfy this list.

---

# 79. Adversarial Test Scripts

When a security property benefits from active validation, create a dedicated automated test or controlled adversarial script.

Prefer reproducible automation over undocumented manual testing.

Recommended location:

```text
security-tests/

    authentication/
    authorization/
    password-recovery/
    orders/
    refunds/
    webhooks/
    concurrency/
    fault-injection/
```

The exact structure should follow the project's actual testing architecture.

Do not duplicate existing integration-test infrastructure unnecessarily.

A security script must document:

* objective;
* threat being tested;
* authorized target environment;
* preconditions;
* expected secure behavior;
* execution procedure;
* evidence produced;
* cleanup requirements when applicable.

---

# 80. Security Test Environment

Adversarial tests must execute only against explicitly authorized targets.

Preferred targets:

```text
isolated automated test environment
        ↓
local environment
        ↓
dedicated staging/sandbox
```

Production must not be used for destructive, exploitative, fault-injection, fuzzing, brute-force, replay, concurrency-stress, or similar adversarial experimentation unless a separate explicit authorization and safety plan exists.

Provider sandboxes must be used according to provider rules.

Mocks and fakes should be used when testing conditions that should not or cannot safely be produced against a real external provider.

---

# 81. Security Test Traceability

Security validation should maintain traceability such as:

```text
Threat
   ↓
Security Requirement
   ↓
Security Control
   ↓
Implementation Task
   ↓
Adversarial Test Task
   ↓
Automated Test / Script
   ↓
Execution Evidence
   ↓
Residual Risk
```

For release-blocking security requirements, implementation without validation evidence is not sufficient.

---

# 82. SEC-WO-001 Task Decomposition

`SEC-WO-001` must eventually be decomposed into explicit implementation and validation Tasks.

The decomposition should cover, when applicable:

* threat modeling;
* authorization controls;
* authoritative financial derivation;
* idempotency;
* concurrency;
* webhook authenticity;
* replay protection;
* reconciliation;
* rate limiting;
* audit;
* outbox/inbox behavior;
* fault recovery;
* adversarial testing;
* concurrency testing;
* fault injection;
* evidence collection;
* residual-risk assessment.

Do not close `SEC-WO-001` merely because the financial functionality has been implemented.

It remains open until its required controls have been validated with objective evidence.

---

# 83. Security Test Evidence

Security test execution must produce evidence sufficient to determine:

* what was tested;
* against which version;
* in which environment;
* which threat or requirement was evaluated;
* whether the expected security invariant held;
* what failed;
* what remains untested;
* what residual risk remains.

Never report a vulnerability as resolved solely because mitigation code exists.

The relevant validation must also pass.

---

# 84. Security Findings

If an adversarial test discovers a vulnerability:

```text
Finding
   ↓
classify severity and impact
   ↓
record evidence
   ↓
create remediation Task
   ↓
implement correction
   ↓
rerun the original adversarial test
   ↓
run relevant regression tests
   ↓
record evidence
```

Do not silently modify the test to make the corrected implementation pass.

Preserve the original attack scenario as a regression test whenever practical.

A critical unresolved security finding affecting a release must remain visible as a release blocker.
