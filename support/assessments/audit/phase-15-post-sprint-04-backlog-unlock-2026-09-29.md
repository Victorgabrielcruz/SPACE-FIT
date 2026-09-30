# Phase 15 — Reentrada após Sprint 4: análise de desbloqueio do backlog (2026-09-29)

## Escopo e baseline

Esta reentrada analisa a fronteira de dependências; não cria Sprint 5, executa Task, decide PEND ou reavalia release. `AGENTS.md`, Graphify, [task-index](../../../docs/09-management/implementation/task-index.md), 79 especificações, Epic roadmap, ADRs, PENDs, riscos, GitHub Project, planos/evidências das Sprints 1–4 e código focal de mensageria foram cruzados. As especificações são a fonte de escopo, o Project/Issues são a fonte de execução e os planos preservam o histórico.

- Baseline limpa: `feat/sprint-04`, upstream `origin/feat/sprint-04`; HEAD local, upstream e `git ls-remote` de origin iguais a `0c887383c0e8a83fd2665e2a4a7a96fc27c0da3b`. A Phase 17 da Sprint 4 está nesse commit; o [plano](../../../docs/09-management/sprints/sprint-04.md) registra conclusão formal.
- Project `Phase 13 — Execution`: 79 Tasks, 11 Done, 0 Ready, 16 Backlog (`READY WITH OPEN DEPENDENCIES`), 52 Blocked. As 79 especificações têm 79 IDs únicos; suas classificações coincidem com as 79 linhas do task-index, sem divergência. As views históricas mostram Sprint 1 5/5, Sprint 2 3/3, Sprint 3 1/1 e Sprint 4 2/2 Done; nenhuma foi alterada.
- Done: `IDENTITY-HARDENING-001/004`, `ORDER-ALIGNMENT-001/003`, `PAYMENT-CHECKOUT-001`, `QUALITY-GATE-001/002/003/004/005` e `SECURITY-VALIDATION-001`. As demais 68 são as 16 na fronteira abaixo e 52 Blocked no task-index.
- [Phase 18 histórica](../../../docs/09-management/release-readiness.md): `RELEASE NOT READY`. A suíte final da Sprint 4, 600 backend e 70 frontend verdes conforme [Phase 17](../../evidence/testing/phase-17-sprint-04-2026-09-29.md), não comprova gates posteriores.

## Fronteira: 16 Tasks com dependências abertas

`READY WITH OPEN DEPENDENCIES` admite apenas o trabalho preparatório descrito na Task. Não equivale a `READY` nem a autorização para afirmar seu DoD. Onde a Task diz que um gate é só de release, isso não o converte em predecessor HARD de implementação.

| Task | HARD concluído / restante | SOFT, decisão, gate e tipo do bloqueio restante |
| --- | --- | --- |
| `CANCELLATION-001` | Epic Order Alignment parcialmente concluído / 002, 004, 005 pendentes para o contrato final do Epic | `PEND-TECH-008/009` (checklist e lock global); modelo básico pode iniciar, conclusão depende do contrato de estados/Order; segurança financeira e efeitos posteriores têm gates próprios. |
| `COMPLETION-001` | Nenhum predecessor de Task | `PEND-TECH-008`, decisão do owner, e contratos de Cancellation/Return/Refund/Stock/Notification ainda ausentes; inventário pode iniciar, checklist aprovado não. |
| `IDENTITY-HARDENING-003` | Matriz da 001 Done / nenhum HARD explícito | `IDENTITY-HARDENING-002` é dependência SECURITY e segue Blocked por parâmetros/semântica de falha; corrida e constraints podem iniciar, controle público integrado não está pronto. |
| `IDENTITY-HARDENING-005` | Nenhum HARD explícito | 002–004 são SOFT (004 Done); sinais podem ser instrumentados, mas endpoints/limiter/recovery incompletos e `PEND-OPS-001` impede thresholds/alertas finais; `OPERATIONS-READINESS-002` é gate de release. |
| `INFRASTRUCTURE-READINESS-001` | Nenhum HARD de Task | `PEND-INFRA-001`: owner, plataforma/isolamento/acessos/contas de staging. Comparação de opções pode iniciar; decisão e provisionamento não existem. |
| `MESSAGING-RELIABILITY-001` | QG-002 Done como base / nenhum HARD explícito | `PEND-TECH-010`: classificação por publicação e DLQ/recovery requer aprovação; inventário pode iniciar, matriz final não. |
| `NOTIFICATION-001` | Nenhum HARD explícito | `MESSAGING-RELIABILITY-001`/`PEND-TECH-010` e `PEND-TECH-003` (canal/provedor de e-mail). Boundary/payload podem ser analisados; transporte/contrato final pendem. |
| `OPERATIONS-READINESS-001` | Nenhum HARD explícito | Owner operacional, fontes das capabilities e `PEND-OPS-001`; catálogo de sinais pode iniciar, owners/escalation/thresholds finais carecem de decisão/evidência. |
| `OPERATIONS-READINESS-003` | Nenhum HARD explícito | `PEND-OPS-002` (tecnologia, escopo, RPO/RTO/retention), `PEND-DATA-001` (validação legal/fiscal/contábil) e capacidades da infraestrutura; `CONF-012` impede aceitar números do desenho como compromisso. |
| `ORDER-ALIGNMENT-002` | 001 Done / nenhum HARD restante | `MESSAGING-RELIABILITY-001` é dependência arquitetural, não HARD inventado; `PEND-TECH-010` impede o AC de evento com mecanismo único. Transições core podem iniciar, Task inteira não. |
| `ORDER-ALIGNMENT-004` | Nenhum HARD; relação SOFT com 003 satisfeita | `PEND-LEGAL-001/002` são validação externa de conteúdo e release, não decisão de engenharia. Persistência/versão pode ser desenhada, mas aceite real e evidência E2E não podem ser afirmados sem política governada. |
| `PASSWORD-RECOVERY-001` | Nenhum HARD | `PEND-TECH-001/002` exigem decisão do owner com threat model/usabilidade para parâmetros de código e revogação/atomicidade de sessões; preparar opções não fecha a Task. |
| `REFUND-001` | Nenhum HARD | Contrato oficial atual do produto/API, conta/sandbox e autorização para qualquer ensaio; pesquisa documental pode iniciar, integração ou produção não. `PEND-TECH-005` permanece aberto até evidência oficial. |
| `REFUND-002` | `REFUND-001` ainda aberto como input HARD | `PEND-TECH-004/006/009`, provider evidence e decisão owner/security; diagramas/opções podem iniciar, modelo final não. |
| `RETURN-001` | Nenhum HARD; Order 001 Done informa estado, mas `DELIVERED` operacional ainda falta | `PEND-TECH-007` (atores, estados, motivos, inspeção/resolução) requer owner; `PEND-LEGAL-001/002` são gates externos de release. |
| `STOCK-COMPENSATION-001` | Nenhum HARD | `PEND-TECH-007/009` definem causa Return e ordem global de locks; tipos conhecidos podem ser modelados, autorização final e regressão causal não. |

Nenhuma das 16 foi promovida. Há casos de trabalho preparatório tecnicamente possível, mas nenhum conjunto com todos os blockers do DoD resolvidos e status canônico `READY`. Os 52 `BLOCKED` continuam individualmente classificados no task-index; não foram reatribuídos à Sprint 4 ou a uma Sprint futura.

## PEND-TECH-010, Messaging e Order

O [ADR-004](../../../docs/03-architecture/adr/ADR-004-durable-event-delivery-boundaries.md) **já decidiu**: registro Spring Modulith para publicações internas duráveis; outbox para transporte externo; exatamente um mecanismo por publicação, entrega ao menos uma vez e efeitos idempotentes. As alternativas globais registradas eram memória apenas, mecanismo único indiscriminado, ou separação semântica; a última foi aceita. PEND-TECH-010 **não reabre esse princípio**: falta aplicar a classificação a cada publicação crítica, owner/payload/dedupe/retry/DLQ/recovery e tratar compatibilidade de mensagens em trânsito.

Fato atual: `RegisterCustomerAccount` e o handler Customer publicam via `BusinessMessagePublisher`/outbox entre módulos internos; `OrderPaymentEventListener` recebe aprovação/rejeição de Payment com `@ApplicationModuleListener`. `CONF-011` é drift de classificação; a auditoria não provou que a **mesma** publicação já passa pelos dois mecanismos. `RISK-ARCH-001` permanece aberto. `MESSAGING-RELIABILITY-001` exige matriz aprovada e atualização do PEND; não tem outro predecessor HARD aberto, mas precisa do inventário de publicações presentes/futuras. Resolver o PEND **permite concluir a matriz após revisão**; não conclui automaticamente a Task.

Após a matriz aprovada e `MESSAGING-RELIABILITY-001` Done: `MESSAGING-RELIABILITY-002` (QG-002 já Done) e 003 perdem seu predecessor HARD comum; 003 ainda distingue semântica específica de Refund (`PEND-TECH-006`). `ORDER-ALIGNMENT-002` perde a dependência arquitetural de eventos, mas ainda exige implementação/testes de autorização, concorrência e API. `NOTIFICATION-001` ainda depende do provedor/política `PEND-TECH-003`. `INFRASTRUCTURE-READINESS-002` usa a topologia de Messaging como entrada arquitetural, mas continua dependente de decisão/acesso de staging. As Tasks 004/005 de Messaging, `ORDER-ALIGNMENT-005`, Notification, Cancellation, Refund e Completion são aproximadas indiretamente, não desbloqueadas de imediato.

`ORDER-ALIGNMENT-002` tem HARD 001 satisfeito. Seu AC exige evento por mecanismo único, logo não está plenamente Ready. `ORDER-ALIGNMENT-004` é a mais curta das três pendentes do Epic em número de implementações predecessoras, mas requer governança da política e gates legais para evidência completa. `ORDER-ALIGNMENT-005` requer HARD 001–004 (somente 001/003 Done) e Messaging 001: depende de ambas as linhas e não é candidata imediata. O [Epic #93](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/93) permanece Open, 2/5 subissues completed.

## PEND-INFRA-001, staging e checkout

A [arquitetura inicial de produção](../../../docs/07-infrastructure/production-architecture.md) foi aprovada **como desenho não provisionado**; não decide automaticamente a topologia, isolamento e ownership de staging. O primeiro blocker da cadeia é `PEND-INFRA-001`/decisão do owner e acesso autorizado. `INFRASTRUCTURE-READINESS-001` pode preparar comparação, custos, riscos, isolamento, acesso, contas, domínio, secrets e limites de dados sintéticos sem criar recursos. Isso é trabalho preparatório dentro da Task já canônica, não uma nova Task e nem evidência de staging.

Sequência condicionada: decisão e 001 Done → 002 (HARD 001, entrada arquitetural Messaging 001, acesso cloud) → 004 (HARD 002, contas/provedores/webhooks/segredos próprios de staging) e 003 (HARD 001/002, parâmetros edge) → 005 (HARD 002/003/004 e QG-004, este Done; sinais operacionais) → `PAYMENT-CHECKOUT-002` (HARD `PAYMENT-CHECKOUT-001` Done e Infra 004/005, sandbox/webhook de teste autorizado) → 003 (HARD 002 e jornada storefront completa). A 005 **não** depende de Payment Checkout 002/003, evitando ciclo. A 004 não depende de contrato Refund para configurar a cobrança original; `PEND-TECH-005` é específico de Refund.

Decidir PEND-INFRA-001 remove o blocker de escolha, **não** comprova provisionamento, contas, secrets, provider operacional, staging validado ou checkout E2E. IaC/versionamento pode ser planejado após topologia aprovada; 002 só pode ser Done com recursos realmente provisionados/isolados e evidência redigida. Nenhuma configuração, deploy, credencial ou chamada de provider ocorreu nesta reentrada.

## Gates legais e alcance estrutural

`PEND-LEGAL-001` exige validação externa da política de troca/devolução/cancelamento/refund, limite do sétimo dia, avisos/exceções e não renúncia de direitos. `PEND-LEGAL-002` exige validação contratual de chargeback/contestações e responsabilidade por logística/entrega externa. São **release gates** em ADR-005/007 e NFR-011; o owner pode encomendar/aceitar a evidência especializada, mas não se infere parecer jurídico. A Task 004 pode modelar policy id/version, instante server-side, histórico, API e frontend antes do parecer; conteúdo aprovado e compras reais não. Return/Exchange/Cancellation/Refund e `PAYMENT-CHECKOUT-003` também preservam gates legais aplicáveis. `PEND-DATA-001` acrescenta retenção/privacidade por validação jurídica, fiscal e contábil.

| Blocker significativo | Desbloqueio direto condicionado | Aproximação indireta / Epics | Natureza do efeito |
| --- | --- | --- | --- |
| `PEND-TECH-010` + matriz 001 aprovada | `MESSAGING-RELIABILITY-001`; após Done, Messaging 002/003, Order 002 e boundary Notification 001 podem ser reavaliados | Order 005; Notification, Cancellation, Return, Refund, Completion, Security e topologia Infra | Maior alcance arquitetural transversal; decisão isolada não conclui implementações nem release. |
| `PEND-INFRA-001` + owner/acessos | Infra 001 e depois 002, sem pular provisionamento | Infra 003–005; Checkout 002→003; Operations, Identity edge e Security Validation | Maior alcance de ambiente/release; não é desbloqueio imediato de checkout. |
| `PEND-LEGAL-001/002` com parecer | Conteúdo governado da Order 004; liberação jurídica condicionada | Order 005, Return/Exchange/Cancellation/Refund, checkout produtivo | Predominantemente gate externo/release; engenharia técnica delimitada pode precedê-lo. |
| `PEND-TECH-007/008/009` | Decisões de Return 001, Completion 001 e desenho concorrente de Stock/Cancellation | Return/Exchange/Refund/Completion e segurança financeira | Desbloqueio de contratos de domínio, ainda com grandes implementações downstream. |
| `PEND-TECH-001/002/003`, `PEND-SEC-002` | Recovery 001, boundary Notification e suporte/admin 007 conforme cada decisão | Identity, Notification, SEC-IDENT-001 | Segurança do recovery; nenhuma decisão substitui testes e controles. |
| `PEND-TECH-005/004/006` + evidência oficial | Refund 001 e depois 002 | Refund ledger/worker/webhook; Cancellation/Return/Completion | Contrato de provider/financeiro; SEC-WO-001 continua release blocker. |
| `PEND-OPS-001/002`, `PEND-DATA-001` | Operations 001/003 após owner e evidência competente | Alertas/restore/continuidade, Identity e demais gates | Principalmente operação e release; thresholds/RPO/RTO não podem ser inventados. |

“Desbloqueio direto” aqui é uma relação causal a **reavaliar**; não muda o status de Issue sem decisão registrada, predecessores concluídos e evidência do DoD.

## OWNER DECISIONS REQUIRED

Todas as perguntas abaixo seguem `PENDING` ou `PROPOSED`; nenhuma recomendação foi aceita nesta análise. Onde a fonte não enumera alternativas concretas, a Task de decisão deve prepará-las, e esta análise não as inventa.

| PEND | Pergunta concreta ao owner; alternativas já documentadas | Consequência técnica e Tasks afetadas |
| --- | --- | --- |
| `PEND-TECH-010` | Aprova a matriz que atribui **cada** publicação crítica à entrega interna Modulith ou à outbox externa, com owner, dedupe, retry, DLQ/recovery e plano de compatibilidade para Identity↔Customer? A separação semântica é aceita pelo ADR-004; memória apenas e mecanismo único indiscriminado foram considerados e preteridos. A alocação concreta continua PENDING. | Matriz aprovada permite concluir Messaging 001; depois 002/003 e eventos de Order 002/Notification 001. Recomendação técnica PROPOSED: começar pelas publicações implementadas e explicitar as futuras como reservadas, sem entrega dupla. |
| `PEND-INFRA-001` | Qual plataforma/topologia **de staging**, contas, isolamento, domínio, ownership/acesso, secret manager, contas sandbox/webhooks e dados sintéticos estão autorizados? Há desenho aprovado de produção, mas alternativas específicas de staging não estão formalizadas. | Infra 001→002/003/004/005 e Checkout 002→003; necessidade de acesso e recursos reais permanece. |
| `PEND-TECH-007` | Quais estados/transições, atores, motivos, inspeção e resoluções de Return estão aprovados? As opções detalhadas ainda precisam ser apresentadas na Return 001; logística reversa automática fica fora do MVP. | Return 001 e depois 002–005, Stock 001, Exchange e pós-venda. |
| `PEND-TECH-008` | Quais efeitos obrigatórios e opcionais compõem os checklists de Cancellation e Return Completion, com qual authority para cada resultado? A lista exata não está decidida; contratos dos Epics são entradas, não opções aprovadas. | Completion 001–003 e conclusão de Cancellation/Return. |
| `PEND-TECH-009` | Qual ordem global de locks vale nas transações entre Order, Cancellation/Return, Payment/Refund e Stock? A ordem concreta não está documentada como aprovada. | Cancellation 001/002, Stock 001, Refund 002 e validação concorrente transversal. |
| `PEND-TECH-001` | Qual comprimento/alfabeto, expiração, tentativas, reenvio, frequência e política de emissão concorrente do código de recovery são aprovados? As opções numéricas precisam ser preparadas com threat model/usabilidade; nenhum default legado está aprovado. | Password Recovery 001–004 e Identity limiter. |
| `PEND-TECH-002` | O reset revoga quais sessões e como senha, consumo do processo e revogação ocorrem atomicamente? Invalidar todas as sessões server-side é recomendação documentada, ainda não decisão. | Password Recovery 001/005 e SEC-IDENT-001. |
| `PEND-TECH-003` | Qual canal/provedor de e-mail e política durável de entrega do código de recovery serão usados? Alternativas de provedor ainda não foram aprovadas. | Notification 001/003 e Password Recovery 006. |
| `PEND-TECH-004` | Quais estados e transições exatos de Refund e RefundAttempt são aprovados sem contrariar o ledger já decidido no ADR-002? A Task Refund 002 deve apresentar alternativas depois do contrato oficial. | Refund 002–007 e SEC-WO-001. |
| `PEND-TECH-006` | Quais constraints, identidade idempotente, claim/lease, reconciliação e retenção de Attempts são aprovados após evidência oficial? A Task Refund 002 prepara alternativas; PaymentAttempt não equivale a RefundAttempt. | Refund 002–007, Messaging 003 em semântica específica e SEC-WO-001. |
| `PEND-OPS-001` | Quem responde por cada sinal crítico, e por qual medição/critério serão aprovados thresholds e alertas? Os valores não foram autorizados; Operations 001 deve preparar o catálogo. | Operations 001/002/005, Identity 005 e validação operacional de Messaging. |
| `PEND-OPS-002` | Qual tecnologia/escopo de backup, retenção e RPO/RTO são autorizados para a infraestrutura escolhida? Os números do desenho não são compromisso (`CONF-012`); retenção também exige `PEND-DATA-001` e parecer competente. | Operations 003/004/005, restore seguro e release. |
| `PEND-SEC-002` | Suporte apenas orienta o recovery comum ou terá ação administrativa estritamente autorizada e auditada, sem ler/reusar segredo? São as duas alternativas documentadas; nenhuma aceita. | Password Recovery 007 e evidência `IDENT-A12` de SEC-IDENT-001. |

`PEND-LEGAL-001/002` e `PEND-DATA-001` requerem **validação especializada externa**, não uma escolha técnica substitutiva do owner. `PEND-TECH-005` requer documentação oficial do produto/API de Refund e eventual sandbox autorizado. `PEND-SEC-001` continua release blocker financeiro, não uma decisão que esta análise possa fechar.

## Backlog Unlock Plan e resultado

1. No lifecycle atual, preparar a pergunta e matriz de `PEND-TECH-010` usando `MESSAGING-RELIABILITY-001`, ADR-004 e publicações atuais, sem executar a Task nesta Phase 15. Solicitar a decisão do owner; registrar aprovação ou pendência em PEND/ADR e preservar compatibilidade de mensagens em trânsito.
2. Em paralelo **apenas como preparação futura**, apresentar opções de staging para `PEND-INFRA-001`/Infra 001 e solicitar validação legal das políticas. Nenhuma dessas ações configura staging ou fecha release.
3. Após decisões/evidências, reavaliar as 79 specs, GitHub Project e predecessores HARD/SOFT/gates. Só criar Sprint 5 numa nova entrada da Phase 15 se ao menos uma Task canônica ficar plenamente `READY` e houver Goal/DoD coerentes. Não promover por simples contagem de dependências resolvidas.

**Pode existir Sprint 5 agora? NÃO.** São 0 Tasks `READY`; Project e fontes canônicas concordam. O próximo passo concreto recomendado é apresentar ao owner a matriz/pergunta de `PEND-TECH-010` para decisão explícita. Nenhuma Issue, status, Sprint, PEND ou risco foi alterado nesta análise. A Phase 18 histórica permanece `RELEASE NOT READY`.

## Nota de reconciliação documental

Esta reentrada corrigiu somente a descrição obsoleta de FR-001/FR-003 em `functional-requirements.md` e `traceability-matrix.md`, usando evidências persistidas da Sprint 4. FR-001/003 continuam parcialmente implementados; não foram declarados Done. Nenhum contrato, código, migration, teste, Sprint histórica ou decisão do owner mudou.
