# Sprint 01 — Quality Gate e fundações imediatas de segurança

## 1. Sprint Identification

- **Sprint:** Sprint 01
- **Phase atual:** 17 — Sprint Review & Reconciliation, concluída nesta revisão
- **Estado atual:** `COMPLETED — PHASE 17 RECONCILED`; cinco Tasks committed `DONE`, sem equivaler a backend gate integral verde ou release readiness.
- **Baseline preservada:** Phase 15 — Sprint Planning; `PLANNED — PUBLISHED / PHASE 16 NOT AUTHORIZED` em 2026-09-22.
- **Timebox/datas:** `PENDING — decisão operacional do owner`; nenhuma duração, data ou velocity foi inferida.
- **Fonte canônica de escopo:** as especificações `TASK-*.md` ligadas abaixo.
- **Controle operacional remoto:** [GitHub Project Spacefit — Implementation Control](https://github.com/users/Victorgabrielcruz/projects/5), com [view Sprint 1 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/11).

As seções 3–22 preservam o plano aprovado e a fotografia da Phase 15, inclusive seus status e instruções prospectivas. A seção 2 registra a execução da Phase 16; a seção 23 é o relatório de revisão da Phase 17. Este documento não substitui as especificações canônicas nem o GitHub Project.

## 2. Status

### Baseline de planejamento — 2026-09-22

A Sprint foi aprovada pelo owner e publicada no GitHub Project em 2026-09-22. O estado `PLANNED — PUBLISHED / PHASE 16 NOT AUTHORIZED` registra a situação **na publicação da Phase 15**: aquela autorização não abrangia implementação, alteração de código, conclusão de Tasks, commit, push, PR, merge ou deploy. O backlog original da seção 6 permanece intacto como registro do compromisso inicial.

### Fotografia ao fim da execução — verificada em 2026-09-24

Esta fotografia documenta o fim da execução da Phase 16, comprovada pelas cinco Tasks e suas evidências. A [view Sprint 1 — Execution](https://github.com/users/Victorgabrielcruz/projects/5/views/11) continha exatamente as cinco Tasks comprometidas, todas então `In review`/`REVIEW`; esse estado não significava `DONE` nem liberação de produção. Os estados após a revisão constam da seção 23.

| Ordem original | Task / Issue | Estado atual Project / canônico | Evidência de execução |
|---|---|---|---|
| 1A | [TASK-QUALITY-GATE-001](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-001-align-payment-slice-bootstrap.md) / [#147](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/147) | `In review` / `REVIEW` | [Execução e testes de 2026-09-22](../../../support/evidence/testing/task-quality-gate-001-2026-09-22.md) |
| 1B | [TASK-QUALITY-GATE-002](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-002-align-modulith-event-registry-bootstrap.md) / [#148](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/148) | `In review` / `REVIEW` | [Execução e testes de 2026-09-22](../../../support/evidence/testing/task-quality-gate-002-2026-09-22.md) |
| 1C | [TASK-IDENTITY-HARDENING-001](../implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-001-model-public-endpoint-abuse-threats.md) / [#111](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/111) | `In review` / `REVIEW` | [Modelagem e validação documental de 2026-09-22](../../../support/evidence/security/task-identity-hardening-001-2026-09-22.md) |
| 1D | [TASK-IDENTITY-HARDENING-004](../implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-004-revalidate-session-authorities.md) / [#114](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/114) | `In review` / `REVIEW` | [Execução e testes de 2026-09-23](../../../support/evidence/security/task-identity-hardening-004-2026-09-23.md); persistida no commit `a94f990`. |
| 2 | [TASK-SECURITY-VALIDATION-001](../implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-001-maintain-threat-control-evidence-matrix.md) / [#163](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/163) | `In review` / `REVIEW` | [Matriz e validação documental de 2026-09-24](../../../support/evidence/security/task-security-validation-001-2026-09-24.md). |

As cinco execuções estão persistidas no Git: os commits `ddb1de9` (QG-001), `8841de3` (QG-002), `7037c37` (IDENTITY-001), `a94f990` (IDENTITY-004) e `2b4a67d` (SECURITY-VALIDATION-001) são ancestrais do HEAD da branch `feat/sprint-01`. O HEAD local e `origin/feat/sprint-01` coincidem em `1e7d46c`, que reconciliou esta fotografia operacional; o working tree estava limpo antes da Phase 17. O resultado atual está na seção 23. Nenhum PEND, risco ou gate de release foi encerrado por estas execuções.

## 3. Baseline

### Git e repositório

- branch verificada antes do planejamento: `feat/estruct-front`;
- HEAD verificado: `bd226b858db77ff892c1203b69bda0e6c0c73c66` (`docs: complete GitHub project setup phase 14`);
- remote: `origin = https://github.com/Victorgabrielcruz/SPACE-FIT.git`;
- working tree inicial: limpo;
- a Phase 14 está versionada no HEAD;
- nenhuma alteração de application code, migration/schema ou infraestrutura foi realizada nesta preparação.

### Inventário canônico e projeção remota

| Elemento | Baseline confirmada |
|---|---:|
| Epics canônicos | 15 |
| Tasks canônicas / IDs únicos | 74 / 74 |
| `READY` | 7 |
| `READY WITH OPEN DEPENDENCIES` | 17 |
| `BLOCKED` | 50 |
| `CRITICAL` | 55 |
| `HIGH` | 19 |
| Epic tracker Issues / Task Issues | 15 / 74 |
| Itens publicados na Phase 14 | 89 |
| Relações parent/sub-issue | 74 |
| Relações HARD canônicas / nativas acíclicas | 138 / 135 |

Na publicação da Phase 15, o Project remoto mantinha 7 Tasks em `Ready`, 17 em `Backlog`, 50 em `Blocked` e 15 Epics em `Backlog`. O campo operacional equivalente a Type é `Plan Item`, com valores `EPIC` e `TASK`. As labels `security-critical`, `release-gate` e `external-dependency`, bem como as cinco views da Phase 14, permanecem presentes. As três arestas reversas que produziriam ciclos permanecem somente no contrato Markdown/body e não devem ser recriadas como dependências nativas:

- `TASK-RETURN-005` ← `TASK-EXCHANGE-001`;
- `TASK-NOTIFICATION-003` ← `TASK-PASSWORD-RECOVERY-006`;
- `TASK-RETURN-005` ← `TASK-STOCK-COMPENSATION-003`.

A publicação da Phase 15 acrescentou somente o campo single-select `Sprint`, a opção `Sprint 1`, a atribuição das cinco Tasks comprometidas e a view `Sprint 1 — Execution`. Naquela publicação, os status continuavam `Ready`; Priority, Epic, Plan Item, labels, dependências, assignees e milestones não foram alterados.

### Evidência de qualidade

A execução backend de 553 testes, com 514 passes, 38 errors, 1 failure e 0 skipped, e a execução frontend de 70/70 são evidências **HISTÓRICAS**. Nenhuma suíte foi reexecutada na Phase 15. As causas históricas são 33 errors de bootstrap/migrations de Payment em JPA slices, 5 errors de `event_publication` e 1 failure Catalog com 403 esperado versus 400 observado, ainda `UNVERIFIED`.

### Graphify

Graphify foi consultado antes da leitura dirigida das fontes. O grafo orientou a localização dos componentes de Quality Gate, Identity, Order e Security Validation. A limitação `TD-003` permanece: ausência de relação SQL no grafo não prova ausência no banco ou nas migrations; alterações futuras de dados exigem inspeção SQL direta.

## 4. Sprint Goal

Remover as duas causas estruturais conhecidas responsáveis pelos 38 errors históricos do backend e estabelecer as fundações imediatas de segurança de Identity, com threat model dos endpoints públicos, revogação/revalidação de sessões após redução de privilégios e rastreabilidade atualizada entre ameaça, controle e evidência.

O Sprint Goal não promete o backend gate completo verde: o failure Catalog permanece no candidato condicional `TASK-QUALITY-GATE-003`, e a execução integral permanece em `TASK-QUALITY-GATE-004`, atualmente `BLOCKED`.

## 5. Planning Principles

- Priorizar hard dependencies, Quality Gate, segurança, capacidade de desbloqueio e evidência verificável.
- Não converter `READY` em seleção automática.
- Não comprometer Task `BLOCKED`.
- Não comprometer uma Task `READY WITH OPEN DEPENDENCIES` quando sua conclusão depender de decisão ainda inexistente.
- Não inventar velocity, story points, horas, datas ou capacidade quantitativa.
- Manter Markdown como fonte canônica; GitHub Project é somente projeção operacional.
- Não resolver PEND, risco, conflito ou Security Work Order por inferência.
- Concluir integralmente cada Task comprometida segundo sua especificação individual; não reduzir escopo para caber no timebox ainda indefinido.

## 6. Committed Sprint Backlog

“Committed” neste documento significa **escopo aprovado para a Sprint**, não autorização de execução.

| Ordem | Task | Título | Epic | Prioridade | Status na Phase 15 | Motivo da inclusão | Dependências | Lane | Início imediato? | Desbloqueia | Relevância de segurança | Evidência esperada |
|---:|---|---|---|---|---|---|---|---|---|---|---|---|
| 1A | [TASK-QUALITY-GATE-001](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-001-align-payment-slice-bootstrap.md) | Alinhar bootstrap de Payment nos JPA test slices | EPIC-QUALITY-GATE | CRITICAL | READY | Remove a maior causa conhecida do gate histórico (33 errors) e restaura feedback confiável para mudanças posteriores. | ENVIRONMENT: Docker/Testcontainers; sem HARD interno. | A — Backend Quality Gate | Sim, após verificar o ambiente local. | Parte do HARD de QG-004; reduz risco de Order/Payment futuro. | Indireta: evidencia mappings e migrations sem ocultá-los. | Testes slice afetados passando; contexto carrega mappings/migrations reais; ausência de mudança destrutiva em migration de produção. |
| 1B | [TASK-QUALITY-GATE-002](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-002-align-modulith-event-registry-bootstrap.md) | Alinhar event registry nos contextos modulares | EPIC-QUALITY-GATE | CRITICAL | READY | Remove os 5 errors históricos restantes de bootstrap estrutural e habilita validações modulares confiáveis. | SOFT: MESSAGING-RELIABILITY-001; sem HARD interno. | A — Backend Quality Gate | Sim. | Parte do HARD de QG-004 e base para Messaging Reliability. | Indireta: reduz risco de esconder entrega dupla, sem decidir PEND-TECH-010. | Testes afetados passando com `event_publication` disponível; produção não depende de fixture artificial; registros de execução. |
| 1C | [TASK-IDENTITY-HARDENING-001](../implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-001-model-public-endpoint-abuse-threats.md) | Modelar ameaças dos endpoints públicos de Identity | EPIC-IDENTITY-HARDENING | CRITICAL | READY | Produz a evidência-base para controles de abuso e password recovery sem inventar parâmetros. | SOFT: EPIC-PASSWORD-RECOVERY; EXTERNAL: evidência de ameaça/operação. | B — Identity Security | Sim. | IDENTITY-HARDENING-002/003/005 e SECURITY-VALIDATION-002 futuros. | Direta: SEC-IDENT-001, RISK-SEC-001 e RISK-SEC-003–008. | Matriz de ativos, atores, fronteiras, abusos, controles, evidências e risco residual; parâmetros permanecem PENDING. |
| 1D | [TASK-IDENTITY-HARDENING-004](../implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-004-revalidate-session-authorities.md) | Revogar ou revalidar sessões após redução de privilégios | EPIC-IDENTITY-HARDENING | HIGH | READY | Trata o gap confirmado RISK-SEC-002 com capacidade já existente e escopo independente do password reset. | Sem HARD; PEND-TECH-002 fica fora do escopo para reset. | B — Identity Security | Sim. | SECURITY-VALIDATION-003 e confiabilidade de administração de usuários. | Direta: least privilege e autoridade de sessão. | Teste de integração com sessão anterior à mudança; authority removida deixa de operar; auditoria sanitizada; comportamento de falha/concurrency documentado. |
| 2 | [TASK-SECURITY-VALIDATION-001](../implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-001-maintain-threat-control-evidence-matrix.md) | Manter matriz threat → control → evidence | EPIC-SECURITY-VALIDATION | CRITICAL | READY | Impede que controles e resultados da Sprint percam rastreabilidade ou sejam confundidos com fechamento de gate. | SOFT: todos os capability Epics; sincroniza com IDH-001/004 e evidências de QG. | C — Security Evidence | Sim para inventário; consolidação após as Lanes A/B. | Validações futuras de Identity e security release evidence. | Direta: preserva SEC-WO-001 e SEC-IDENT-001 sem encerrá-los. | Linhas com owner, controle, teste, resultado datado ou gap e risco residual; links para evidência real; nenhum gate fechado sem prova. |

Quantidade comprometida na Phase 15: **5 Tasks** — 4 `CRITICAL` e 1 `HIGH`; todas estavam canonicamente `READY` na publicação. Os estados atuais constam da seção 2.

## 7. Conditional Candidates

Conditional candidate não é compromisso, não recebe Sprint 1 no Project durante a publicação inicial e não pode consumir capacidade silenciosamente.

| Task | Status | Condições cumulativas para possível entrada | Motivo de não comprometer agora |
|---|---|---|---|
| [TASK-QUALITY-GATE-003](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-003-establish-catalog-security-contract.md) | READY WITH OPEN DEPENDENCIES | (1) evidência canônica determinar inequivocamente 403 ou 400, **ou** owner resolver explicitamente a precedência; (2) backlog comprometido permanecer integralmente concluível; (3) Sprint Plan e Project serem reconciliados após autorização; (4) nenhum escopo ser reduzido. | É necessária para desbloquear QG-004, mas a causa do failure continua `UNVERIFIED` e sua conclusão pode depender de decisão. Investigação pode informar a decisão, mas não transforma a Task em compromisso. |

Quantidade condicional: **1 Task**.

## 8. Explicitly Deferred Tasks

Total explicitamente não comprometido: **68 Tasks** — 2 `READY`, 16 `READY WITH OPEN DEPENDENCIES` e todas as 50 `BLOCKED`. O candidato condicional acima também não integra o compromisso inicial.

### `READY` adiadas apesar da prioridade

| Task | Motivo do adiamento |
|---|---|
| [TASK-ORDER-ALIGNMENT-001](../implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-001-evolve-canonical-order-lifecycle.md) | É foundational e será prioridade de Sprint seguinte, mas envolve lifecycle persistente, migration compatível e inspeção SQL direta. Iniciá-la enquanto as duas causas estruturais do gate permanecem abertas reduziria a confiabilidade da evidência. |
| [TASK-ORDER-ALIGNMENT-003](../implementation/epics/EPIC-ORDER-ALIGNMENT/tasks/TASK-ORDER-ALIGNMENT-003-remove-delivery-fee-financial-authority.md) | Tem grande superfície em dados, API, frontend, Payment/Refund e release legal. Deve seguir com baseline de testes restaurada e coordenação com ORDER-ALIGNMENT-001; PEND-LEGAL-001/002 continuam release gates. |

### `READY WITH OPEN DEPENDENCIES` não selecionadas

| Task(s) | Motivo objetivo |
|---|---|
| `TASK-CANCELLATION-001` | Depende do Epic Order Alignment e decisões de Completion/locks; conclusão não é autônoma. |
| `TASK-COMPLETION-001` | Requer decisão do owner em PEND-TECH-008 e contratos consumidores. |
| `TASK-IDENTITY-HARDENING-003` | Conclusão pública depende de IDH-001 e do controle IDH-002, ainda `BLOCKED`. |
| `TASK-IDENTITY-HARDENING-005` | Thresholds dependem de PEND-OPS-001 e dos controles de Identity ainda não implementados. |
| `TASK-INFRASTRUCTURE-READINESS-001` | Exige decisão do owner/cloud em PEND-INFRA-001; não há trabalho funcional de infraestrutura nesta fase/Sprint proposta. |
| `TASK-MESSAGING-RELIABILITY-001` | Inventário parcial não justifica compromisso cuja conclusão requer PEND-TECH-010. |
| `TASK-NOTIFICATION-001` | Contrato final depende de PEND-TECH-003/010 e provider/canal. |
| `TASK-OPERATIONS-READINESS-001` | Ownership e thresholds finais dependem de PEND-OPS-001 e operação real. |
| `TASK-OPERATIONS-READINESS-003` | Requer PEND-OPS-002, infraestrutura e validação legal/privacidade de retenção. |
| `TASK-ORDER-ALIGNMENT-002` | HARD em ORDER-ALIGNMENT-001 e publicação depende de PEND-TECH-010. |
| `TASK-ORDER-ALIGNMENT-004` | Conteúdo e release dependem de validação legal; tem SOFT em ORDER-ALIGNMENT-003. |
| `TASK-PASSWORD-RECOVERY-001` | Prepara decisão, mas só conclui com owner e evidência para PEND-TECH-001/002. |
| `TASK-REFUND-001` | Depende de documentação/conta/sandbox oficial e autorização externa. |
| `TASK-REFUND-002` | Depende do contrato oficial de REFUND-001 e decisões de segurança/modelo. |
| `TASK-RETURN-001` | Requer owner e PEND-TECH-007; release também depende de validação legal. |
| `TASK-STOCK-COMPENSATION-001` | Modelo final depende de PEND-TECH-007/009 e introduz migration antes de seus contratos consumidores. |

### `BLOCKED`

As 50 Tasks canonicamente `BLOCKED` permanecem fora do compromisso. Isso inclui [TASK-QUALITY-GATE-004](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-004-execute-backend-quality-gate.md), que é target explícito de desbloqueio, não trabalho comprometido. O inventário completo e seus blockers permanece no [task-index](../implementation/task-index.md).

## 9. Dependency Graph

```mermaid
flowchart LR
  QG1[QG-001 READY] -->|HARD futuro| QG4[QG-004 BLOCKED]
  QG2[QG-002 READY] -->|HARD futuro| QG4
  QG3[QG-003 CONDITIONAL] -->|HARD futuro| QG4
  QG4 -->|gate confiável| FUTURE[Expansion work futura]

  ID1[IDENTITY-001 READY] -->|HARD futuro| ID2[IDENTITY-002 BLOCKED]
  ID1 -. synchronization .-> SEC1[SECURITY-001 READY]
  ID4[IDENTITY-004 READY] -. evidence .-> SEC1
  ID4 -->|HARD futuro| SEC3[SECURITY-003 BLOCKED]
  SEC1 -->|traceability| SEC2[Security validations futuras]
```

Este diagrama preserva os status na baseline da Phase 15; os status atuais constam da seção 2. As setas sólidas representam relações canônicas relevantes; as tracejadas representam sincronização de execução dentro da Sprint. O subgrafo não cria nenhuma relação nativa nova nem nenhum ciclo operacional.

### Classificação das dependências da Sprint

| Task | Interna | Já satisfeita | Externa / blocker | Futura |
|---|---|---|---|---|
| QG-001 | Nenhuma HARD | Código, migrations e testes existentes | ENVIRONMENT: Docker/Testcontainers deve ser verificado no início da Phase 16 | QG-004 |
| QG-002 | Nenhuma HARD | Estrutura Modulith existente | Nenhum blocker decisório; PEND-TECH-010 não é resolvido aqui | MESSAGING-RELIABILITY-001/002 e QG-004 |
| IDENTITY-001 | Sincroniza com SECURITY-001 | Requisitos/riscos canônicos | Evidência operacional externa pode limitar risco residual, sem bloquear o modelo | IDENTITY-002/003/005 e SECURITY-002 |
| IDENTITY-004 | Sincroniza evidência com SECURITY-001 | Capacidade `invalidateAllForPrincipal` confirmada | Nenhum blocker para role/status atual; PEND-TECH-002 é fora de escopo | SECURITY-003 |
| SECURITY-001 | Consolida resultados de IDENTITY-001/004 | Matriz canônica já existe | Fechamento global depende de controles/evidências futuras; isso não impede a atualização incremental | SECURITY-002–007 |

## 10. Execution Order

1. Confirmar, na futura Phase 16 autorizada, ambiente local de teste e baseline observável sem declarar a evidência histórica como atual.
2. Iniciar em paralelo QG-001, QG-002, IDENTITY-001, IDENTITY-004 e o inventário inicial de SECURITY-001.
3. Concluir as correções e evidências dirigidas de QG-001/QG-002; este é o primeiro ponto de sincronização.
4. Concluir o threat model de IDENTITY-001 e a prova de revogação/revalidação de IDENTITY-004; este é o segundo ponto de sincronização.
5. Consolidar as evidências reais na SECURITY-001, preservando gaps, PENDs e risco residual.
6. Verificar os critérios de encerramento da Sprint. QG-003 só entra pelo change control explícito; QG-004 permanece fora até seus três HARD estarem satisfeitos.

## 11. Parallel Execution Lanes

- **Lane A — Backend Quality Gate:** QG-001 e QG-002 iniciam em paralelo e convergem em evidência dirigida das 38 causas históricas.
- **Lane B — Identity Security:** IDENTITY-001 e IDENTITY-004 podem iniciar em paralelo; a primeira modela ameaças, a segunda trata RISK-SEC-002 sem depender dos parâmetros de recovery.
- **Lane C — Security Evidence:** SECURITY-001 pode iniciar pelo inventário, mas só conclui após absorver os outputs e resultados datados das Lanes A/B.

### Synchronization points

- **SP-1 — Bootstrap:** QG-001 e QG-002 satisfazem seus próprios acceptance criteria e testes dirigidos.
- **SP-2 — Identity:** IDENTITY-001 e IDENTITY-004 produzem threat/control/test/result/risk residual verificáveis.
- **SP-3 — Integração da Sprint:** SECURITY-001 referencia a evidência real; nenhum gap é marcado como controlado sem execução; os cinco DoDs estão satisfeitos.

## 12. Quality Gate Strategy

A Sprint prioriza restaurar o gate antes da expansão funcional. QG-001 e QG-002 atacam as causas históricas dos 38 errors; não autorizam esconder mappings, excluir testes, editar migrations aplicadas ou criar fixture divergente de produção.

QG-003 é condicional porque o contrato 403 versus 400 pode exigir decisão. QG-004 permanece `BLOCKED` e não pode ser declarado concluído nesta Sprint por planejamento. Um backend gate completo só poderá ser afirmado após execução atual apropriada, preservada como evidência, e depois de todos os HARD de QG-004 satisfeitos. O frontend 70/70 também permanece evidência histórica até nova execução na fase apropriada.

## 13. Security Considerations

- `SEC-WO-001` permanece `OPEN / RELEASE BLOCKER`; nenhuma Task desta Sprint o encerra.
- `SEC-IDENT-001` permanece obrigatório e não satisfeito. IDENTITY-001 contribui para o threat model, e IDENTITY-004 produz evidência sobre authorities atuais, mas o fluxo completo de recovery continua ausente.
- `RISK-SEC-002` é tratado por IDENTITY-004; só poderá mudar de estado após controle implementado e evidência aceita.
- `RISK-SEC-003`–`RISK-SEC-008` devem permanecer com suas classificações canônicas; IDENTITY-001 os modela sem presumir mitigação.
- `RISK-SEC-007` também se relaciona ao candidato QG-003; o status 403/400 não deve ser escolhido para fazer teste passar.
- Não há testes adversariais nesta Phase 15. Testes futuros devem respeitar ambiente local/isolado/mock/sandbox autorizado.

## 14. Pending Decisions Affecting Sprint

Nenhum dos 17 PENDs bloqueia o início das cinco Tasks comprometidas dentro dos limites canônicos abaixo. Eles continuam abertos e afetam trabalho futuro ou release.

| PEND | Efeito sobre Sprint 1 | Tipo de bloqueio preservado | Origem da resolução |
|---|---|---|---|
| PEND-TECH-001 | IDENTITY-001 pode modelar ameaças, mas não definir números; password recovery/rate limiting ficam fora. | Implementação/validação/conclusão futura | Owner + evidência de segurança/usabilidade |
| PEND-TECH-002 | Não bloqueia IDENTITY-004 para role/status atuais; bloqueia a semântica de sessões após password reset. | Implementação/conclusão futura | Owner + desenho/testes de atomicidade |
| PEND-TECH-003 | Sem efeito no compromisso; bloqueia provider/canal de recovery. | Implementação/validação futura | Owner + documentação/provider |
| PEND-TECH-004 | Sem efeito no compromisso; bloqueia modelo final de Refund. | Implementação futura | Owner + contratos canônicos |
| PEND-TECH-005 | Sem efeito no compromisso; bloqueia integração/validação real de Refund. | Implementação/validação/release | Documentação oficial + ambiente/provider |
| PEND-TECH-006 | Sem efeito no compromisso; bloqueia identidade idempotente, recovery e retenção de Attempts. | Implementação/conclusão futura | Owner + evidência técnica/provider |
| PEND-TECH-007 | Mantém Return/Stock Compensation fora da Sprint. | Implementação/conclusão/release futura | Owner + validação legal quando aplicável |
| PEND-TECH-008 | Mantém Completion/Cancellation posterior fora da Sprint. | Implementação/conclusão futura | Owner + contratos consumidores |
| PEND-TECH-009 | Mantém trabalhos multiagregado/locks fora da Sprint. | Implementação/validação futura | Evidência arquitetural + owner |
| PEND-TECH-010 | Não bloqueia o bootstrap atual de QG-002; bloqueia matriz/semântica futura de entrega. | Implementação/conclusão futura | Decisão arquitetural explícita |
| PEND-OPS-001 | IDENTITY-001 pode registrar necessidade, mas não thresholds; observabilidade final fica fora. | Validação/conclusão/release futura | Operação real + owner operacional |
| PEND-OPS-002 | Sem efeito no compromisso; Operations/restore ficam fora. | Implementação/validação/release futura | Owner + infraestrutura |
| PEND-DATA-001 | Sem efeito no compromisso; retenção/privacidade futuras permanecem abertas. | Release futura | Jurídico/fiscal/contábil + owner |
| PEND-LEGAL-001 | Mantém release de Order/pós-venda fora; contribui para adiar ORDER-001/003. | Release | Validação jurídica/owner |
| PEND-LEGAL-002 | Mantém responsabilidades externas e release fora; contribui para adiar ORDER-001/003. | Release | Validação jurídica/contratual/owner |
| PEND-INFRA-001 | Não bloqueia testes locais; bloqueia staging e validações de ambiente. | Validação/release futura | Owner/cloud/provider |
| PEND-SEC-001 | Não bloqueia documentação/implementação isolada; bloqueia produção de Refund. | Release blocker | SEC-WO-001 completo + owner |

Se a investigação de QG-003 não encontrar precedência normativa inequívoca, deverá registrar uma decisão pendente; não poderá escolher 400 ou 403 por conveniência.

## 15. External Dependencies

- disponibilidade local de Docker/Testcontainers para QG-001, a confirmar na Phase 16;
- evidência operacional/de ameaça para risco residual de IDENTITY-001, sem autorização para inventar parâmetros;
- decisão de duração/calendário da Sprint para eventual uso de um campo GitHub `Iteration`;
- todas as dependências provider, cloud, jurídica, fiscal, contábil e owner associadas aos trabalhos adiados permanecem externas e abertas.

## 16. Risks

| Risco de planejamento/execução | Tratamento |
|---|---|
| Evidência histórica ser tratada como estado atual | Exigir resultados datados da execução da Phase 16; esta Phase 15 não executou testes. |
| Correção do gate mascarar mappings/migrations | Preservar critérios de QG-001/QG-002 e revisar evidência contra configuração real. |
| QG-003 ser promovida sem decisão | Mantê-la condicional e aplicar change control. |
| SECURITY-001 ser confundida com fechamento de gate | Registrar gaps e risco residual; SEC-WO-001/SEC-IDENT-001 continuam abertos. |
| Scope creep para Order, recovery, infra ou provider | Manter 68 Tasks adiadas e 1 condicional fora do compromisso inicial. |
| Capacidade desconhecida | Não criar datas/estimativas; owner deve definir timebox e confirmar que as cinco Tasks cabem integralmente. |
| SQL ausente no Graphify | Preservar TD-003 e exigir inspeção direta quando Order/migrations entrarem em Sprint futura. |
| Divergência Markdown × GitHub | Atualizar primeiro a fonte canônica aprovada; reconciliar o Project sem alterar prioridade/status/dependências por conveniência. |

Os riscos canônicos [RISK-FIN-001–006, RISK-OPS-001, RISK-DATA-001, RISK-SEC-001–008, RISK-ARCH-001 e RISK-LEGAL-001](../risks.md) permanecem com seus estados. Nenhum foi aceito ou encerrado por este plano.

## 17. Evidence Required

- logs/resultados datados dos testes dirigidos de QG-001 e QG-002;
- prova de que mappings/migrations reais continuam carregados e que nenhuma migration aplicada foi reescrita;
- threat model e matriz de IDENTITY-001 ligados a requisitos/riscos/PENDs;
- testes de sessão anterior e posterior à redução de privilégio, incluindo negação da authority removida e auditoria sanitizada;
- atualização incremental da [security evidence matrix](../../06-quality/security-evidence-matrix.md), distinguindo arquivo de teste de resultado executado;
- `git diff --check`, testes relevantes, validações de build/lint aplicáveis e `graphify update .` após qualquer mudança de application code na Phase 16;
- links de evidência nos `TASK-*.md` correspondentes antes de alterar uma Task para `DONE` em fase autorizada.

## 18. Sprint Completion Criteria

A Sprint só pode ser encerrada quando:

1. as cinco Tasks comprometidas satisfizerem integralmente acceptance criteria e Definition of Done individuais;
2. QG-001 e QG-002 possuírem execução atual, determinística e preservada que trate as 33 + 5 causas históricas;
3. IDENTITY-001 não tiver inventado parâmetros e documentar claramente riscos/gaps residuais;
4. IDENTITY-004 provar que a sessão aberta antes da redução não mantém a authority removida;
5. SECURITY-001 rastrear controles e evidências reais sem fechar SEC-WO-001 ou SEC-IDENT-001 indevidamente;
6. nenhuma Task `BLOCKED` tiver sido executada como compromisso nem nenhum PEND tiver sido resolvido por inferência;
7. documentação, testes e Graphify estiverem reconciliados conforme o Definition of Done das Tasks;
8. qualquer mudança de escopo tiver seguido o change control;
9. a evidência histórica continuar identificada como histórica onde não houver reexecução atual.

O encerramento desta Sprint não implica release readiness, backend gate integral verde, fechamento de Security Work Order ou autorização de produção.

## 19. GitHub Project Mapping

### Estado remoto na publicação da Phase 15

A publicação autorizada foi concluída e validada:

1. campo single-select `Sprint` criado no Project;
2. opção `Sprint 1` criada;
3. `Sprint 1` atribuído somente aos cinco Task items comprometidos;
4. [view `Sprint 1 — Execution`](https://github.com/users/Victorgabrielcruz/projects/5/views/11) criada com filtro `plan-item:TASK sprint:"Sprint 1"`;
5. view validada com exatamente cinco itens e colunas `Status`, `Sprint`, `Priority`, `Epic` e `Plan Item`;
6. view `Phase 13 — Ready` preservada com seu filtro e layout anteriores;
7. ordem detalhada e lanes preservadas neste Markdown, sem score, story points, datas ou assignees.

O single-select foi usado porque não há decisão canônica de data/duração. Um campo nativo `Iteration` exigiria calendário; sua criação permanece fora do escopo até decisão operacional explícita. O GitHub não substitui os critérios e a ordem canônica deste documento.

**Itens remotos afetados:** 5 Task items, 1 novo campo, 1 opção e 1 view. Nenhuma Issue foi criada, os 15 Epics não foram alterados e o candidato condicional não recebeu Sprint.

**Campos preservados sem alteração:** status canônico/projetado, Priority, Epic, Plan Item, labels, dependencies, parent/sub-issue relations, assignees e milestones.

## 20. Handoff original to Phase 16 — registro histórico

Na publicação da Phase 15, outra autorização ainda era necessária para executar a Phase 16. As instruções abaixo registram o handoff original; a execução atual e suas evidências constam da seção 2.

- trabalhar somente nas cinco Tasks comprometidas, respeitando a ordem, lanes e especificações canônicas;
- investigar QG-003 apenas como candidato condicional, sem implementá-la ou incluí-la sem change control;
- executar testes e produzir evidência requerida pelas Tasks autorizadas;
- atualizar documentação afetada e Graphify após application code.

O executor futuro **não pode assumir**:

- que a evidência histórica ainda representa o estado atual;
- que QG-003 ou QG-004 integram a Sprint;
- que qualquer PEND, risco, conflito, SEC-WO-001 ou SEC-IDENT-001 foi resolvido;
- que as Tasks Order estão autorizadas;
- que o timebox, datas, velocity, assignees, provider, cloud, contrato legal ou parâmetros de segurança foram decididos;
- que aprovação da publicação da Phase 15 autoriza implementação.

## 21. Change Control

- Entrada, saída ou substituição de Task requer aprovação explícita do owner e atualização prévia deste documento.
- O Project remoto deve ser reconciliado somente depois da fonte canônica.
- Descoberta técnica vira evidência, bug, risco, conflito, dívida ou decisão pendente conforme sua natureza; não vira escopo automaticamente.
- QG-003 só pode ser promovida se todas as condições da seção 7 forem satisfeitas.
- Uma Task comprometida não pode ter seu escopo reduzido silenciosamente para caber na Sprint.
- Alterar status para `IN_PROGRESS`, `DONE` ou equivalente pertence à execução autorizada, não a esta preparação.

## 22. Final Planning Conclusion

A seleção de cinco Tasks é coerente, paralelizável e controlada: primeiro restaura as duas causas estruturais conhecidas do backend gate, trata um gap confirmado de privilégio de sessão, produz o threat model necessário para os próximos controles de Identity e preserva a rastreabilidade de segurança. A opção deliberada de não iniciar Order nesta Sprint reduz risco de acumular migrations e mudanças financeiras amplas sobre um gate historicamente não confiável.

Na conclusão da Phase 15, o plano estava aprovado e publicado no Project, com a fonte canônica local preservada; a Phase 16 ainda não estava autorizada naquele momento. O estado atual consta da seção 2.

## 23. Phase 17 — Sprint Review & Reconciliation (2026-09-24)

### Resultado frente ao plano

O objetivo original está na seção 4 e o compromisso original de **cinco Tasks** permanece na seção 6. A Phase 16 terminou sua execução: as cinco receberam alterações persistidas em Git e evidência individual; nenhuma Task candidata ou adiável foi executada como compromisso. Após decisão explícita do owner sobre o critério documental de `SECURITY-VALIDATION-001` e confirmação da revisão humana de `IDENTITY-HARDENING-004`, a revisão registra **5 COMPLETED, 0 PARTIAL, 0 NOT STARTED, 0 BLOCKED, 0 FAILED VALIDATION e 0 CANCELLED** entre as cinco. Os critérios da seção 18 foram satisfeitos **para o escopo committed**, e a Sprint 1 está concluída. Isso não torna o backend gate integral verde nem autoriza release.

| Task committed | Resultado Phase 17 | Estado canônico / Project / Issue | Critérios de aceite, DoD e motivo |
|---|---|---|---|
| [QG-001](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-001-align-payment-slice-bootstrap.md) | COMPLETED | `DONE` / `Done` / #147 closed | Os cinco slices carregam migrations reais de Payment; os 33 erros históricos de bootstrap não reapareceram nos testes dirigidos nem na execução atual. Sem migration de produção alterada. Critérios e DoD atendidos, com [evidência individual](../../../support/evidence/testing/task-quality-gate-001-2026-09-22.md). |
| [QG-002](../implementation/epics/EPIC-QUALITY-GATE/tasks/TASK-QUALITY-GATE-002-align-modulith-event-registry-bootstrap.md) | COMPLETED | `DONE` / `Done` / #148 closed | Os cinco contextos modulares carregam `event_publication` pela migration Order real; 24/24 testes dirigidos e 4/4 de publicação passaram. Sem desabilitar infraestrutura, mudar migration de produção ou decidir `CONF-011`/`PEND-TECH-010`. Critérios e DoD atendidos, com [evidência individual](../../../support/evidence/testing/task-quality-gate-002-2026-09-22.md). |
| [IDENTITY-HARDENING-001](../implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-001-model-public-endpoint-abuse-threats.md) | COMPLETED | `DONE` / `Done` / #111 closed | O [modelo](../../05-security/identity-public-endpoint-threat-model.md) contém 20 ameaças e 15 cenários especificados, com fronteiras, controles/owners e lacunas; não escolhe thresholds ou provedor. Revisão documental satisfaz os critérios e DoD da Task, sem alegar execução adversarial ou fechamento de `SEC-IDENT-001`. [Evidência individual](../../../support/evidence/security/task-identity-hardening-001-2026-09-22.md). |
| [IDENTITY-HARDENING-004](../implementation/epics/EPIC-IDENTITY-HARDENING/tasks/TASK-IDENTITY-HARDENING-004-revalidate-session-authorities.md) | COMPLETED | `DONE` / `Done` / #114 closed | A implementação revoga sessões após mudança efetiva de roles; testes cobrem sessão prévia, falha de invalidação e auditoria sanitizada. Os 25 testes dirigidos passaram. Após revisão da implementação/evidência e apresentação do limite de requisições em andamento, o owner confirmou o comportamento em 2026-09-24, completando a revisão humana do DoD. `RISK-SEC-002` permanece aberto para risco residual e validação transversal. [Evidência e adendo](../../../support/evidence/security/task-identity-hardening-004-2026-09-23.md). |
| [SECURITY-VALIDATION-001](../implementation/epics/EPIC-SECURITY-VALIDATION/tasks/TASK-SECURITY-VALIDATION-001-maintain-threat-control-evidence-matrix.md) | COMPLETED | `DONE` / `Done` / #163 closed | A [matriz](../../06-quality/security-evidence-matrix.md) cobre os 42 critérios, distingue `S/I/T/V`, preserva gaps e não fecha gates. `IDENT-A12` continua sem Task específica de implementação. O owner aprovou explicitamente concluir **a Task documental** com essa lacuna registrada; critério e Target State foram precisados, após a classificação inicial `PARTIAL`. Validação de completude e links passou, sem Task retroativa, controle implementado, risco aceito ou gate liberado. [Evidência e adendo da decisão](../../../support/evidence/security/task-security-validation-001-2026-09-24.md). |

Os cinco itens comprovados seguiram `Review → Testing → Done` no Project; a automação do GitHub fechou as Issues correspondentes. A view `Sprint 1 — Execution` conserva **exatamente cinco itens**, todos `Done`. `TASK-QUALITY-GATE-003` não entrou na Sprint nem recebeu `Sprint 1`.

### Testes, gates e evidências

- A baseline da Phase 15 de **553 testes, 38 errors e 1 failure** permanece histórica. QG-001 eliminou os 33 errors de Payment; QG-002 eliminou os 5 de `event_publication`, conforme registros dirigidos datados e configuração verificada.
- A [verificação local da Phase 17](../../../support/evidence/testing/phase-17-sprint-01-2026-09-24.md) produziu 150 XML Surefire com **576 testes, 1 failure, 0 errors e 0 skipped**. Os grupos dirigidos de QG-001, QG-002 e IDENTITY-004 permanecem verdes. O failure único é `CatalogEndpointSecurityTest.customerCannotCreateProducts`: 403 esperado, 400 observado. O backend gate integral está **vermelho**.
- O comando Maven foi interrompido após gerar os XML porque o fork Surefire ficou preso no encerramento e Hikari perdeu conexões com os contêineres; não há exit code 0 do comando completo. Os XML sustentam as contagens, e esse limite não foi escondido.
- Frontend **70/70 verde apenas como evidência histórica**; não reexecutado na Phase 17. A validação documental da matriz encontrou 42 IDs únicos e links relativos válidos. A aprovação do critério documental não resolve a implementação pendente de `IDENT-A12`.
- `graphify update .` terminou com exit code 0 na Phase 17 e regenerou o grafo de código (**12.584 nodes, 33.971 edges, 499 communities**). A extração de 41 arquivos SQL continua limitada pela falta de `tree_sitter_sql` (`TD-003`); migrations relevantes foram inspecionadas diretamente. A atualização AST não equivale a extração semântica dos documentos nem a validação de controles de segurança.

### Segurança, desvios e trabalho descoberto

`SEC-WO-001` continua **OPEN / release blocker** de Refund e `SEC-IDENT-001` continua obrigatório antes de recovery em produção. A matriz registra os 42 critérios como especificados e não declara os controles futuros implementados, testados ou validados. `RISK-SEC-002` permanece aberto apesar da mitigação revisada, pois requisições já em andamento não são canceladas e falta validação transversal. Não houve mudança arquitetural, de produto, contrato de API ou migration nesta Phase; a aprovação explícita do owner alterou somente o critério de conclusão documental, sem criar fluxo ou Task nesta Sprint.

Permanecem **17 PENDs**: `PEND-TECH-001`–`010`, `PEND-OPS-001/002`, `PEND-DATA-001`, `PEND-LEGAL-001/002`, `PEND-INFRA-001` e `PEND-SEC-001`. Permanecem **18 riscos**: `RISK-FIN-001`–`006`, `RISK-SEC-001`–`008`, `RISK-OPS-001`, `RISK-DATA-001`, `RISK-ARCH-001` e `RISK-LEGAL-001`. Nenhum foi aceito, resolvido ou encerrado nesta revisão. Não surgiu novo ID de PEND, risco, bug ou dívida: o failure Catalog, `TD-003` e a lacuna `IDENT-A12` já estavam registrados. `CONF-009` foi atualizado somente para refletir o uso implementado da porta de sessão após mudança de roles; a política de password reset segue pendente.

### Carry-over e condição para seguir

- `RISK-SEC-002`: manter a validação transversal e avaliar o risco residual das requisições já em andamento; a confirmação da Task não equivale a aceite do risco.
- `IDENT-A12`: manter visível a ausência de Task específica para implementar o procedimento suporte/admin e tratá-la em planejamento futuro autorizado. A conclusão de `SECURITY-VALIDATION-001` não fecha essa lacuna nem o gate `SEC-IDENT-001`.
- `TASK-QUALITY-GATE-003` continua **necessária condicionalmente** para esclarecer 403 × 400. Só poderá entrar em Sprint mediante evidência normativa inequívoca ou decisão explícita do owner, capacidade/escopo preservados, change control e atualização prévia de plano/Project. Não foi executada nesta Phase. `TASK-QUALITY-GATE-004` continua `BLOCKED` por sua dependência HARD de QG-003 e pelo gate backend vermelho.
- Permanecem bloqueadas as validações de release de Refund/recovery, dependências legais, provider, infraestrutura, Operations e as demais Tasks `BLOCKED` conforme o [task index](../implementation/task-index.md). As Tasks adiadas da seção 8 não foram promovidas.

**Prontidão:** o escopo committed da Sprint 1 está concluído e reconciliado, permitindo planejar uma próxima Sprint em fase/autorização própria. O backend gate integral permanece vermelho, `TASK-QUALITY-GATE-003` continua condicional e os gates de release seguem abertos. Nenhum planejamento da Sprint 2 ou Phase 18 foi iniciado aqui. As confirmações do owner nesta continuidade limitaram-se ao critério documental de `SECURITY-VALIDATION-001` e à revisão do comportamento de `IDENTITY-HARDENING-004`; não houve commit, push ou mudança arquitetural/de produto.

## Referências

- [AGENTS.md](../../../AGENTS.md)
- [Epic roadmap](../implementation/epic-roadmap.md)
- [Global task index](../implementation/task-index.md)
- [Pending decisions](../pending-decisions.md)
- [Conflicts](../conflicts.md)
- [Security requirements](../../05-security/security-requirements.md)
- [Security evidence matrix](../../06-quality/security-evidence-matrix.md)
- [Risks](../risks.md)
- [Technical debt](../technical-debt.md)
- [Phase 14 report](../../../support/assessments/audit/phase-14-github-project-setup-report.md)
- [Phase 15 report](../../../support/assessments/audit/phase-15-sprint-planning-report.md)
