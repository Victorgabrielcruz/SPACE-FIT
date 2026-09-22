# Phase 14 — GitHub Project Setup: Pre-Publication Preparation

## Classification and Status

- **Classification:** ASSESSMENT / PRE-PUBLICATION PLAN
- **Prepared on:** 2026-09-21
- **Preparation status:** APPROVED AND EXECUTED
- **Phase 14 status:** COMPLETE — see the [final publication report](phase-14-github-project-setup-report.md)
- **Remote publication:** EXECUTED AND VALIDATED on 2026-09-22
- **Phase 15:** NOT EXECUTED

This document preserves the read-only investigation, mapping, and proposal that the owner reviewed before publication. Its future-tense sections are historical pre-publication evidence. The authorized result and final read-back validation are recorded in [`phase-14-github-project-setup-report.md`](phase-14-github-project-setup-report.md). This document is not a canonical Task specification and does not replace [`task-index.md`](../../../docs/09-management/implementation/task-index.md), the [`epic-roadmap.md`](../../../docs/09-management/implementation/epic-roadmap.md), Epic overviews, or local `TASK-*.md` files.

## 1. Authority and Baseline

The preparation followed [`AGENTS.md`](../../../AGENTS.md) and used the Phase 13 package as its input:

- branch: `feat/estruct-front`;
- HEAD: `5719deae79f1dca2535495cf772b950eae91dd35`;
- HEAD subject: `docs: complete implementation planning phases 12 and 13`;
- remote: `origin https://github.com/Victorgabrielcruz/SPACE-FIT.git`;
- Phase 12 and Phase 13 artifacts are tracked at HEAD;
- working tree was clean before this preparation;
- no application code was changed;
- no remote GitHub resource was created, edited, closed, deleted, or reordered.

Graphify was used before broad repository inspection. The query over Phase 13 concepts succeeded against a graph with 11,990 nodes and located the Task index, Epics, Tasks, status, priority, dependency, security, risk, and release relationships. `graphify reflect --if-stale` could not run because the local launcher points to an unavailable Python 3.13 executable. This known local launcher limitation did not prevent graph queries or direct source validation. No graph update was required because no application code changed.

## 2. Validated Phase 13 Input

| Check | Result |
|---|---:|
| Epics | 15 |
| Tasks | 74 |
| Unique Task IDs | 74 |
| READY | 7 |
| READY WITH OPEN DEPENDENCIES | 17 |
| BLOCKED | 50 |
| CRITICAL priority | 55 |
| HIGH priority | 19 |
| Missing canonical Task paths | 0 |
| Unknown Parent Epic references | 0 |
| Invalid statuses | 0 |
| Invalid priorities | 0 |
| Unknown explicit Task references | 0 |
| Structural Task errors | 0 |

The source is the local Task Markdown. GitHub will contain operational projections only.

## 3. Existing GitHub State — Read-Only

### Repository resources

- Repository: `Victorgabrielcruz/SPACE-FIT` (private).
- Historical Issues: 80 issue records (`#2` through `#82`, excluding pull-request number gaps).
- Open Issues: 2.
  - `#48` — `Implementar Dashboard Operacional da Proprietária`.
  - `#82` — `[Payment] Plano de implementação do módulo de pagamento`.
- Closed Issues: 78.
- Existing Phase 12/13 equivalent Issues: 0 candidates found by Task/Epic ID and planning-title scan.
- Labels: 10 standard labels (`accessibility`, `bug`, `documentation`, `duplicate`, `enhancement`, `good first issue`, `help wanted`, `invalid`, `question`, `wontfix`).
- Milestones: 0.

The open Issues are legacy/unrelated operational records and must not be silently converted into Phase 13 Tasks. Issue `#82` explicitly describes an older Payment scope and does not replace the current Refund plan.

### Existing relevant Project

An existing relevant user Project was found and must be reconciled rather than duplicated:

- Project: `@Victorgabrielcruz's untitled project`;
- URL: `https://github.com/users/Victorgabrielcruz/projects/5`;
- visibility: private;
- default repository: `Victorgabrielcruz/SPACE-FIT`;
- current items: 80;
- current distribution: Backlog 3, Ready 0, In progress 0, In review 0, Done 77;
- current status options: Backlog, Ready, In progress, In review, Done;
- current fields: Status, Sub-issues progress, Priority, Size, Estimate, Start date, Target date;
- current Priority options: P0, P1, P2;
- current views: Backlog, Priority board, Team items, Roadmap, My items;
- enabled workflows observed: 7.

Existing historical items, fields, views, and workflows will be preserved. Phase 14 will not delete or rewrite historical issue state.

## 4. Proposed Project Reconciliation

### Identity

- **Name:** `Spacefit — Implementation Control`
- **Description:** execution control for the repository's canonical implementation Epics and Tasks; local Markdown remains authoritative.
- **README:** link to the canonical roadmap, Task index, Epic overviews, and the rule that Issue content cannot replace local scope, acceptance criteria, Definition of Done, or evidence requirements.
- **Visibility:** remain private.
- **Default repository:** remain `Victorgabrielcruz/SPACE-FIT`.

### Status workflow

The existing Status field will be extended, not replaced:

`Backlog → Ready → In progress → In review → Testing → Done`

`Blocked` is a visible exceptional execution state, not a hidden queue.

Canonical planning status maps to the initial Project status as follows:

| Canonical Task status | Initial Project status | Rationale |
|---|---|---|
| READY | Ready | The Task has no recorded blocker preventing its full execution. |
| READY WITH OPEN DEPENDENCIES | Backlog | Work may start only within the Task's explicit boundary; the entire Task is not promoted to Ready. |
| BLOCKED | Blocked | The blocker remains visible and must be resolved from canonical evidence. |

Epic tracker Issues begin in `Backlog`; they are containers and progress summaries, not executable Tasks.

### Fields

| Field | Action | Values / use |
|---|---|---|
| Status | Extend existing | Add `Testing` and `Blocked`; preserve existing values. |
| Epic | Create single-select | The 15 canonical Epic IDs. |
| Priority | Extend existing | Add exact canonical values `CRITICAL` and `HIGH`; preserve P0/P1/P2 for historical items. |
| Type | Create single-select | `EPIC`, `TASK`. |
| Parent issue | Show built-in field | Native Epic-to-Task hierarchy. |
| Sub-issues progress | Preserve/show | Existing built-in progress field for Epic tracker Issues. |

`Risk` and `Requirement` are deliberately not duplicated as single-value fields: Tasks can reference multiple RISK/FR/NFR/PEND/CONF/TD records, and the canonical Markdown already preserves the complete traceability. `Sprint` is deferred to Phase 15 because no Sprint, dates, or iteration boundaries have been decided. Existing Size, Estimate, Start date, and Target date fields are preserved for historical items but will not be populated for Phase 13 Tasks.

### Views

Five additive views are proposed; existing views remain unchanged:

1. `Phase 13 — Execution`: board grouped by Status, filtered to Type = TASK.
2. `Phase 13 — Ready`: table filtered to Type = TASK and Status = Ready.
3. `Phase 13 — Blocked`: table filtered to Type = TASK and Status = Blocked, displaying blocker-related body context.
4. `Phase 13 — Epics`: table filtered to Type = EPIC with Sub-issues progress.
5. `Security & Release`: table using `security-critical` and `release-gate` labels, with Status, Epic, and Priority visible.

## 5. Epic Representation

Each of the 15 Epics will receive one concise tracker Issue:

- title: `[EPIC-ID] Epic title`;
- Type: `EPIC`;
- Epic field: matching canonical Epic ID;
- Status: `Backlog`;
- body: canonical `overview.md` path, commit-pinned link, concise objective, dependency/gate summary, and authority notice;
- child relationship: its canonical Task Issues become native sub-issues.

GitHub's native parent/sub-issue capability provides navigation and progress without copying the Epic overview. The 15 Epic tracker Issues are operational containers; the local overview remains canonical.

## 6. Task Issue Plan

Exactly 74 Task Issues are proposed, one per canonical Task. Titles use `[TASK-ID] title`. No Task is merged into a legacy Issue and no legacy Issue is silently repurposed. The complete per-Task proposal is recorded in the [`phase-14-github-issue-manifest.md`](phase-14-github-issue-manifest.md).

The body remains intentionally concise:

```text
Canonical specification:
- <repository-relative path>
- <commit-pinned repository URL>

Parent Epic:
<EPIC-ID>

Status:
<canonical planning status>

Priority:
<canonical priority>

Dependencies:
<canonical compact summary / Task IDs>

Blockers:
<canonical compact summary>

Release impact:
<canonical compact summary>

Security relevance:
<canonical compact summary and applicable work-order IDs>

Execution note:
The local TASK Markdown is the canonical specification for scope,
acceptance criteria, Definition of Done and required evidence.
```

Each Issue will carry both the repository-relative path and a stable link pinned to baseline commit `5719deae79f1dca2535495cf772b950eae91dd35`. Later canonical changes must be reflected operationally without turning the Issue into an independent specification.

No assignee, milestone, Sprint, date, estimate, story point, or velocity value will be added.

## 7. Dependency and Blocker Representation

The canonical dependency paragraph remains in every Task Issue. Native GitHub `blocked by` relationships will be used only for normalized `HARD`, `HARD EPIC`, and `HARD/DECISION` Task-to-Task dependencies that form an acyclic execution graph. SOFT, SECURITY, RELEASE, EXTERNAL, DECISION, ENVIRONMENT, INPUT, DELIVERY, and ARCHITECTURE relationships remain explicit in the Issue body; they are not automatically converted into hard blockers.

The normalized source contains 138 hard Task-to-Task edges. Three reciprocal pairs would create native blocking cycles:

1. `TASK-EXCHANGE-001` ↔ `TASK-RETURN-005`;
2. `TASK-NOTIFICATION-003` ↔ `TASK-PASSWORD-RECOVERY-006`;
3. `TASK-RETURN-005` ↔ `TASK-STOCK-COMPENSATION-003`.

All six canonical references remain in Issue bodies. To keep the native execution graph acyclic, these three reverse producer/consumer-contract edges will not become native blockers:

- `TASK-RETURN-005` blocked by `TASK-EXCHANGE-001`;
- `TASK-NOTIFICATION-003` blocked by `TASK-PASSWORD-RECOVERY-006`;
- `TASK-RETURN-005` blocked by `TASK-STOCK-COMPENSATION-003`.

The opposite implementation-order edges remain native blockers. The resulting plan has 135 native `blocked by` relations and passes a topological-cycle check across all 74 Tasks. This is an operational mapping decision only; it does not silently rewrite Phase 13 specifications.

Blocked Tasks remain in the Project with Status `Blocked`, canonical blocker text, and navigable Task/PEND/Epic/gate references. Resolving an Issue relation does not resolve a PEND, CONF, risk, TD, or security work order.

## 8. Labels and Cross-Cutting Traceability

Three minimal labels are proposed because they support cross-cutting operational filters that are not equivalent to the structured Epic/Status/Priority/Type fields:

| Label | Canonical assignment rule | Planned Task assignments |
|---|---|---:|
| `security-critical` | Task explicitly references `SEC-WO-001` or `SEC-IDENT-001`, or belongs to `EPIC-SECURITY-VALIDATION`. | 46 |
| `release-gate` | Task-index Release impact explicitly states a gate or `all release evidence`. | 11 |
| `external-dependency` | Task-index Dependencies explicitly contains `EXTERNAL`. | 11 |

No labels will duplicate Status, Epic, Priority, or Type.

The 17 PENDs, 12 CONFs, 18 risks, 3 TDs, `SEC-WO-001`, and `SEC-IDENT-001` remain traceable through Task bodies and canonical links. Separate Issues will not be created for each registry entry because that would create competing records without adding execution value. Security work orders remain open until implementation and real validation evidence satisfy their canonical closure criteria.

## 9. Publication Plan

This table records the plan approved before publication. Actual results, including the `Type` → `Plan Item` platform adaptation, appear in the final Phase 14 report.

| Resource | Action after approval | Count | Source | Remote effect |
|---|---|---:|---|---|
| Existing Project #5 | UPDATE | 1 | AGENTS.md; Phase 12/13 | Rename, add description/README; preserve privacy/default repo/history. |
| Status field options | UPDATE | 2 options | AGENTS.md workflow | Add `Testing`, `Blocked`. |
| Priority field options | UPDATE | 2 options | Canonical Tasks | Add `CRITICAL`, `HIGH`. |
| Project fields | CREATE | 2 | Epic/Task model | Add `Epic`, `Type`. |
| Project views | CREATE | 5 | Operational design | Add Execution, Ready, Blocked, Epics, Security & Release views. |
| Labels | CREATE | 3 | Cross-cutting canonical metadata | Add security-critical, release-gate, external-dependency. |
| Epic tracker Issues | CREATE | 15 | Epic overviews | One operational parent Issue per Epic. |
| Task Issues | CREATE | 74 | Canonical `TASK-*.md`; proposed Issue manifest | One concise operational Issue per Task. |
| Project items | ADD | 89 | New Epic and Task Issues | Add all new Issues to existing Project #5. |
| Parent/sub-issue relations | CREATE | 74 | Parent Epic | Attach each Task Issue to one Epic tracker Issue. |
| Native hard dependencies | CREATE | 135 | Normalized hard Task dependencies | Add acyclic `blocked by` relations. |
| Task Status values | SET | 74 | Canonical status mapping | 7 Ready, 17 Backlog, 50 Blocked. |
| Epic Status values | SET | 15 | Operational container rule | 15 Backlog. |
| Epic/Priority/Type metadata | SET | 89 items | Canonical Epic/Task metadata | Populate structured Project fields. |
| Label assignments | SET | 68 Task-label memberships | Canonical rules above | 46 security + 11 release + 11 external memberships; overlap allowed. |
| Assignees | NO ACTION | 0 | No assignment evidence | Remain empty. |
| Milestones | NO ACTION | 0 | No demonstrated need | None created. |
| Sprint/Iteration | NO ACTION | 0 | Phase 15 boundary | No Sprint created or assigned. |
| Estimates/dates/story points | NO ACTION | 0 | Phase 15 boundary/no evidence | None assigned. |
| Existing Issues/items | PRESERVE | 80 | Remote history | No silent migration, closure, or rewrite. |

## 10. Pre-Publication Validation

- 15 Epics: PASS.
- 74 Tasks: PASS.
- duplicate Task IDs: 0.
- missing canonical Task paths: 0.
- unknown Epic references: 0.
- invalid statuses: 0.
- invalid priorities: 0.
- explicit dependency references to unknown Tasks: 0.
- blocked Tasks preserved: PASS (50 map to Blocked).
- READY WITH OPEN DEPENDENCIES preserved: PASS (17 map to Backlog).
- security gates preserved: PASS (`SEC-WO-001`, `SEC-IDENT-001`).
- local canonical authority preserved: PASS.
- equivalent Phase 12/13 remote Issues detected: 0.
- relevant Project duplication avoided: PASS; existing Project #5 will be reconciled.
- Phase 15 executed: NO.
- application code changed: NO.
- remote mutation executed: NO.

## 11. Risks and Publication Prerequisites

1. **Project API scope:** the available repository credential supports read-only repository inspection but lacks `read:project`; authenticated browser access can see Project #5. Before publication, either Project-capable token scopes or controlled browser execution must be available.
2. **Existing automation:** seven workflows are enabled on Project #5. Their conditions must be rechecked immediately before publication so they do not override the initial 7/17/50 mapping.
3. **Historical Project content:** Project #5 already contains 80 items. New Phase 13 views must filter by Type to avoid conflating historical and canonical-plan work.
4. **Dependency cycles:** three reciprocal canonical pairs cannot be represented as mutual native blockers without making the execution graph circular. The body preserves all references; only 135 acyclic hard relations become native blockers.
5. **Baseline drift:** the commit-pinned links target the approved Phase 13 baseline. If HEAD changes before publication, the inventory and all generated bodies must be revalidated before any write.
6. **Dual-state drift:** GitHub execution status and local Task specification have different responsibilities. Scope, acceptance criteria, Definition of Done, dependencies, and evidence requirements must be changed locally first and then reconciled operationally.

## 12. Approval Boundary

Owner authorization is required before any remote mutation. Approval of this plan authorizes only the resources and effects in the Publication Plan. It does not authorize Phase 15, Sprint planning, assignees, estimates, dates, milestones, application implementation, commits, pushes, merges, or pull requests.

Phase 14 may be declared COMPLETE only after authorized publication/reconciliation and a final read-back validation of all created and updated remote resources.
