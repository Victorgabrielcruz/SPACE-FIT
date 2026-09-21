# Phase 8 — Relatório de organização da documentação

## Estado

`PHASE 8: COMPLETE` em 2026-09-21.

Este relatório registra somente organização documental. Nenhum requisito foi implementado, nenhuma decisão pendente foi resolvida e nenhuma Phase 9–18 foi iniciada.

## 1. Summary

A documentação foi separada entre fontes canônicas em `docs/` e material não canônico em `support/`. A baseline consolidada nas Phases 6–7 foi preservada; documentos antigos não foram tratados automaticamente como verdade atual. Relatórios históricos, propostas não implementadas, checklists antigos, evidências datadas, referências didáticas e documentos conflitantes foram classificados e movidos para áreas próprias.

O mapa em `docs/README.md` agora define a precedência das fontes. O mapa em `support/README.md` explica as classificações e limita o uso dos materiais de suporte. Não houve renumeração de FR, NFR, BR, ADR, PEND, CONF ou identificadores de segurança.

## 2. Resulting Documentation Structure

```text
docs/
├── README.md
├── 01-product/
│   ├── brand-guide.md
│   └── mvp-scope.md
├── 02-requirements/
│   ├── business-rules.md
│   ├── functional-requirements.md
│   ├── non-functional-requirements.md
│   └── traceability-matrix.md
├── 03-architecture/
│   ├── architecture.md
│   ├── components.md
│   ├── data-model.md
│   ├── events.md
│   ├── messaging.md
│   ├── adr/
│   └── frontend/storefront-home.md
├── 05-security/
│   ├── security-architecture.md
│   └── security-requirements.md
├── 07-infrastructure/
│   ├── production-architecture.md
│   └── integrations/mercado-pago-checkout.md
├── 08-operations/
│   └── payment-rollout.md
├── 09-management/
│   ├── conflicts.md
│   ├── pending-decisions.md
│   └── decisions/phase-6-decision-register.md
└── 10-client/
    ├── design-system.md
    ├── mvp-solution-overview.md
    └── assets/

support/
├── README.md
├── assessments/
│   ├── audit/
│   └── product/
├── drafts/
│   ├── backend/modules/
│   └── infrastructure/
├── evidence/
│   ├── generated/
│   └── testing/
├── legacy-docs/
│   ├── backend/modules/
│   ├── frontend/
│   └── implementation-plans/
└── references/
    ├── backend/modules/
    └── design-tools/stitch/
```

Diretórios antigos que ficaram vazios foram removidos. O placeholder vazio `docs/diagramas/.gitkeep` também foi removido; nenhum conteúdo documental foi descartado.

## 3. Canonical Documentation

As fontes canônicas atuais ficaram definidas assim:

| Assunto | Fonte canônica |
|---|---|
| Escopo do MVP | `docs/01-product/mvp-scope.md` |
| Identidade da marca | `docs/01-product/brand-guide.md` |
| Comportamento esperado | `docs/02-requirements/functional-requirements.md` e `non-functional-requirements.md` |
| Regras de negócio | `docs/02-requirements/business-rules.md` |
| Rastreabilidade existente | `docs/02-requirements/traceability-matrix.md` |
| Decisões arquiteturais aceitas | `docs/03-architecture/adr/` |
| Diretrizes arquiteturais gerais | `docs/03-architecture/*.md`, dentro do escopo declarado nos avisos adicionados |
| Segurança e release gates | `docs/05-security/` |
| Arquitetura de produção aprovada | `docs/07-infrastructure/production-architecture.md` |
| Operação atual de Payment | `docs/08-operations/payment-rollout.md` |
| Decisões explícitas da proprietária | `docs/09-management/decisions/phase-6-decision-register.md` |
| Pendências ainda abertas | `docs/09-management/pending-decisions.md` |
| Divergências esperado × implementado | `docs/09-management/conflicts.md` |
| Visão para cliente e design | `docs/10-client/` |

Os documentos arquiteturais gerais continuam canônicos apenas para diretrizes não contraditas. Trechos associados ao modelo antigo de Order/pickup, delivery fee, `PaymentStatus.REFUNDED` e pós-venda permanecem `CONFLICTING/NEEDS REVIEW`; requisitos, ADRs e o registro de conflitos prevalecem para o comportamento-alvo.

## 4. Supporting Documentation

| Grupo | Classificação | Justificativa |
|---|---|---|
| `support/assessments/audit/` | ASSESSMENT / HISTORICAL | Relatórios das Phases 7 e 8 registram o resultado de uma fase, mas não substituem as fontes canônicas produzidas. |
| `support/assessments/product/` | ASSESSMENT / LEGACY | O inventário OUSE FLOW é datado de 2026-09-12, usa nome/escopo anterior e antecede a baseline da Phase 6. |
| `support/drafts/backend/modules/` | DRAFT / NOT IMPLEMENTED | Notification e Reporting foram descritos, mas os módulos não foram encontrados no código atual. |
| `support/drafts/infrastructure/` | DRAFT / NOT IMPLEMENTED | O documento de Docker descreve arquivos-alvo que não existem integralmente. |
| `support/evidence/testing/` | EVIDENCE / HISTORICAL | A validação de Payment registra comandos e resultados de 2026-09-13; não comprova versões futuras nem fecha SEC-WO-001. |
| `support/evidence/generated/` | GENERATED / OBSOLETE | Índice antigo do corpus documental foi preservado fora da árvore canônica. |
| `support/legacy-docs/backend/modules/` | LEGACY / CONFLICTING | Identity e Order preservam escopos anteriores incompatíveis com FR-011/ADR-006 e ADR-001/BR-032. |
| `support/legacy-docs/frontend/` | LEGACY / CONFLICTING | O contrato anterior do checkout inclui premissas de entrega/fulfillment superadas. |
| `support/legacy-docs/implementation-plans/` | LEGACY | Checklists antigos misturam concluído, pendente e planejado e não são o backlog canônico das Phases 12–18. |
| `support/references/backend/modules/` | SUPPORT / REFERENCE / NEEDS REVIEW | Documentos técnicos e didáticos úteis misturam comportamento, intenção e evolução; código/migrations/testes continuam sendo a evidência do implementado. |
| `support/references/design-tools/stitch/` | SUPPORT / REFERENCE | Prompts e instruções de ferramenta auxiliam design, mas não definem requisitos ou decisões. |

## 5. Files Moved

| Origem | Destino | Justificativa |
|---|---|---|
| `docs/architecture/ARCHITECTURE.md` | `docs/03-architecture/architecture.md` | Arquitetura canônica; alteração prévia do usuário preservada antes dos ajustes de links/classificação. |
| `docs/architecture/MODULES.md` | `docs/03-architecture/components.md` | Componentes e dependências. |
| `docs/architecture/DATABASE.md` | `docs/03-architecture/data-model.md` | Modelo e convenções de dados. |
| `docs/architecture/EVENTS.md` | `docs/03-architecture/events.md` | Catálogo arquitetural de eventos. |
| `docs/architecture/MESSAGING.md` | `docs/03-architecture/messaging.md` | Arquitetura de mensageria. |
| `docs/architecture/SECURITY.md` | `docs/05-security/security-architecture.md` | Conteúdo de segurança. |
| `docs/architecture/AWS_MINIMUM_PRODUCTION.md` | `docs/07-infrastructure/production-architecture.md` | Decisão aprovada de infraestrutura; alteração prévia do usuário preservada. |
| `docs/architecture/DOCKER.md` | `support/drafts/infrastructure/local-development.md` | Draft não implementado integralmente. |
| `docs/brand/space-fit-brand.md` | `docs/01-product/brand-guide.md` | Identidade canônica do produto. |
| `docs/frontend/design-system.md` | `docs/10-client/design-system.md` | Referência canônica de experiência e interface. |
| `docs/frontend/storefront-home.md` | `docs/03-architecture/frontend/storefront-home.md` | Documentação técnica da implementação da Home. |
| `docs/frontend/payment-checkout.md` | `support/legacy-docs/frontend/payment-checkout.md` | Contrato anterior conflitante. |
| `docs/frontend/TASKS.md` | `support/legacy-docs/implementation-plans/frontend/admin.md` | Checklist anterior, não backlog canônico. |
| `docs/frontend/{desing-system,logo-sem-fundo,logo-com-fundo}.png` | `docs/10-client/assets/{design-system,logo-sem-fundo,logo-com-fundo}.png` | Assets canônicos; correção do nome `desing-system`. |
| `docs/stitch/GOOGLE-STITCH-GUIDE.md` | `support/references/design-tools/stitch/storefront-guide.md` | Referência de ferramenta. |
| `docs/stitch/GOOGLE-STITCH-OWNER-PROMPTS.md` | `support/references/design-tools/stitch/owner-prompts.md` | Referência de ferramenta. |
| `docs/OUSE-FLOW-Funcionalidades.docx` | `support/assessments/product/ouse-flow-functional-inventory-2026-09-12.docx` | Inventário histórico e anterior à baseline. |
| `docs/graphify-out/cache/stat-index.json` | `support/evidence/generated/legacy-doc-stat-index.json` | Cache gerado e obsoleto dentro de `docs/`. |
| `docs/09-management/phase-6-decision-register.md` | `docs/09-management/decisions/phase-6-decision-register.md` | Registro canônico de decisões, separado de relatórios. |
| `docs/09-management/phase-7-consolidation-report.md` | `support/assessments/audit/phase-7-consolidation-report.md` | Relatório histórico, não fonte duplicada de verdade. |
| `docs/back/{cart,catalog,customer,storefront-content}/ESPECIFICACAO_TECNICA.md` | `support/references/backend/modules/<módulo>/detailed-reference.md` | Referências didáticas declaradamente complementares/duplicadas. |
| `docs/back/identity/ESPECIFICACAO_TECNICA.md` | `support/legacy-docs/backend/modules/identity/detailed-reference.md` | Referência detalhada do escopo anterior. |
| `docs/back/{cart,catalog,customer,favorites,payment,sales,storefront-content}/TECHNICAL.md` | `support/references/backend/modules/<módulo>/technical.md` | Referências úteis que exigem reconciliação antes de voltar a ser canônicas. |
| `docs/back/identity/TECHNICAL.md` | `support/legacy-docs/backend/modules/identity/technical.md` | Conflito explícito sobre recuperação de senha. |
| `docs/back/order/TECHNICAL.md` | `support/legacy-docs/backend/modules/order/technical.md` | Modelo de Order/pickup superado. |
| `docs/back/{notification,reporting}/TECHNICAL.md` | `support/drafts/backend/modules/<módulo>/technical-proposal.md` | Propostas sem módulo implementado encontrado. |
| `docs/back/*/TASKS.md` | `support/legacy-docs/implementation-plans/backend/<módulo>.md` | Checklists anteriores, incompatíveis com o lifecycle futuro de Epics/Tasks. |
| `docs/back/payment/MERCADO_PAGO_SETUP.md` | `docs/07-infrastructure/integrations/mercado-pago-checkout.md` | Configuração de integração. |
| `docs/back/payment/OPERATIONS.md` | `docs/08-operations/payment-rollout.md` | Runbook operacional. |
| `docs/back/payment/VALIDATION.md` | `support/evidence/testing/payment-validation-2026-09-13.md` | Evidência datada de validação. |

Todos os 52 movimentos foram verificados com SHA-256 antes e depois; os hashes foram idênticos no momento da movimentação.

## 6. Files Merged

Nenhum documento foi mesclado. A consolidação semântica já realizada na Phase 7 foi preservada, e a Phase 8 evitou reescrever conteúdo histórico para aparentar uma única narrativa.

## 7. Legacy / Obsolete / Superseded

- Order técnico anterior: `LEGACY / CONFLICTING` por ticket/PickupCode e máquina de estados superada.
- Identity técnico anterior: `LEGACY / CONFLICTING` por excluir recuperação de senha agora decidida.
- Checkout frontend anterior: `LEGACY / CONFLICTING` por premissas de delivery fee/fulfillment.
- Checklists `TASKS.md`: `LEGACY`; não representam execução oficial nem autorizam Phases 12–18.
- Inventário OUSE FLOW: `ASSESSMENT / LEGACY`; preservado como fotografia de 2026-09-12.
- Índice `docs/graphify-out/cache/stat-index.json`: `GENERATED / OBSOLETE`; preservado como evidência gerada.
- A formulação anterior que previa Refund antes do retorno físico continua `SUPERSEDED` no registro da Phase 6; nenhum documento a reativou.

## 8. Duplicate Sources of Truth

- `ESPECIFICACAO_TECNICA.md` declarava complementar `TECHNICAL.md`; ambos foram retirados da árvore canônica e mantidos como referência/legado.
- Checklists por camada duplicavam parcialmente estado de implementação e planejamento; foram retirados da gestão canônica.
- O relatório da Phase 7 repetia conclusões registradas em requisitos, ADRs, conflitos e pendências; foi classificado como avaliação histórica.
- Prompts Stitch resumiam Brand Guide e Design System; ficaram como referência e agora apontam para os assets canônicos.
- O DOCX OUSE FLOW repetia um inventário de funcionalidades anterior; foi preservado como assessment, não como catálogo canônico.

Não houve descarte nem escolha silenciosa entre fontes conflitantes.

## 9. Conflicts

Os conflitos `CONF-001` a `CONF-011` continuam abertos com as mesmas classificações. A organização não os resolveu. As referências de `CONF-001` e `CONF-008` foram atualizadas para os novos caminhos e os documentos conflitantes receberam avisos explícitos.

Conflitos materiais ainda vigentes incluem:

- ciclo antigo de Order/pickup × fulfillment simplificado;
- delivery fee implementada × acordo externo de entrega;
- `PaymentStatus.REFUNDED` legado × ledger de Refund decidido;
- movimentos de estoque ausentes;
- Cancellation, Return, Exchange, Refund e Completion não implementados;
- recuperação de senha decidida, mas não implementada;
- divisão semântica de mensageria ainda por auditar.

## 10. Broken References

Foram atualizados links relativos, caminhos textuais e referências em:

- documentos arquiteturais movidos;
- Brand Guide e Design System;
- guias Stitch e assets;
- referências técnicas de backend;
- runbook, evidência e setup de Payment;
- `infra/aws/README.md`;
- `code/front/README.md`;
- metadado documental `ref` de `infra/aws/spacefit-messaging.yaml`.

A checagem de 63 links locais em 74 arquivos Markdown autorais encontrou `0` links quebrados. A busca por caminhos antigos autorais não encontrou referências reais remanescentes; ocorrências dentro de novos caminhos como `support/legacy-docs/frontend/` são falsos positivos de substring.

Após a solicitação do owner, os artefatos ativos de navegação em `graphify-out/` foram reconstruídos pelo fluxo próprio `graphify update .`. A validação posterior encontrou `0` caminhos-fonte inexistentes entre os 1.201 `source_file` distintos do grafo; nenhum artefato ativo foi corrigido por busca/substituição manual. Caches internos, snapshots datados e memória de aprendizado continuam podendo registrar caminhos históricos por finalidade de cache/auditoria e não são tratados como fontes atuais de navegação.

## 11. Missing Documentation for Phase 9

Somente as lacunas documentais confirmadas abaixo devem ser avaliadas na Phase 9:

1. casos de uso canônicos com IDs `UC-*`;
2. registro canônico de riscos `RISK-*`, consolidando riscos hoje espalhados sem inventar severidade ou aceite;
3. registro canônico de dívida técnica `TD-*`, separado de bugs, conflitos e funcionalidades futuras;
4. reconciliação ou substituição das referências técnicas por módulo hoje em `support/references/backend/modules/`, com estado explícito de implementação;
5. documentação canônica de API/autenticação/erros somente para contratos estáveis e verificados;
6. estratégia de testes e matriz de evidências de segurança exigida por NFR-013/SEC-WO-001;
7. runbook operacional mínimo transversal, monitoramento/alertas e backup/restore exigidos pela baseline, sem antecipar thresholds, RPO/RTO ou tecnologia ainda pendentes;
8. completar a matriz de rastreabilidade com UC, ADR, API, dados e testes quando essas fontes existirem;
9. documentação de ambientes/staging após resolver PEND-INFRA-001 e detalhes associados.

Esses documentos não foram criados nesta fase.

## 12. Pending Decisions

Continuam abertas as 17 pendências registradas em `docs/09-management/pending-decisions.md`:

- PEND-TECH-001 a PEND-TECH-010;
- PEND-OPS-001 e PEND-OPS-002;
- PEND-DATA-001;
- PEND-LEGAL-001 e PEND-LEGAL-002;
- PEND-INFRA-001;
- PEND-SEC-001.

Nenhuma recomendação foi promovida a decisão. `PEND-SEC-001` permanece `OPEN / RELEASE BLOCKER`.

## 13. Risks / Technical Debt

- **Risco documental:** documentos arquiteturais gerais ainda contêm trechos conflitantes; avisos e precedência foram adicionados, mas a reconciliação de conteúdo pertence à Phase 9 e ao alinhamento futuro da implementação.
- **Limitação de cobertura Graphify:** a reconstrução atualizou `graph.json`, `GRAPH_REPORT.md`, `graph.html`, `manifest.json` e os rótulos. O Graphify informou que 41 arquivos SQL não contribuíram para o grafo porque o parser opcional `tree_sitter_sql` não está instalado; isso não afeta a correção dos caminhos documentais, mas limita a cobertura estrutural de SQL.
- **Retenção histórica do Graphify:** caches internos, snapshots datados, o sidecar convertido do DOCX e `.graphify_learning.json` podem preservar caminhos antigos como histórico operacional. Os artefatos ativos `graph.json` e `manifest.json` não contêm esses caminhos como fontes exatas, e todos os seus `source_file` resolvem para arquivos existentes.
- **Dívida documental candidata:** documentação técnica por módulo mistura estado implementado, plano e evolução. Ela foi classificada como `SUPPORT / NEEDS REVIEW`, não convertida automaticamente em `TD-*` porque ainda não existe avaliação/decisão canônica para cada caso.
- **Limitação de validação do DOCX:** o conteúdo foi extraído estruturalmente e classificou o arquivo como assessment legado; o render visual falhou porque `soffice.exe` não está disponível no runtime. O DOCX não foi editado.

## 14. Validation Performed

Verificações realmente executadas:

- leitura integral de `AGENTS.md` em quatro blocos;
- leitura integral da skill Graphify e do runbook de query;
- `git status --short`, `git diff --stat`, `git diff --check` e inspeção do diff pré-existente;
- `graphify reflect --if-stale` e leitura de `graphify-out/reflections/LESSONS.md`;
- extração de vocabulário do `graph.json` e `graphify query "documentation audit phase business rules functional security mvp client conflict pending support" --budget 3500`;
- inventário de Markdown, DOCX, PNG e artefatos documentais;
- leitura integral dos artefatos centrais das Phases 6–7, requisitos, BRs, rastreabilidade, ADRs, pendências, conflitos, segurança, escopo e documentação do cliente;
- inspeção estrutural do DOCX com `python-docx`;
- tentativa de render do DOCX, que falhou por ausência de LibreOffice/`soffice.exe`;
- hashes SHA-256 antes/depois para 52 movimentos;
- árvore final de `docs/` e `support/`;
- checagem de 63 links locais em 74 arquivos Markdown autorais: 0 quebrados;
- busca de referências para caminhos antigos;
- `graphify update .`: reconstrução de `graph.json`, `GRAPH_REPORT.md`, `graph.html`, `manifest.json` e rótulos, resultando em 9.291 nós, 26.552 arestas e 404 comunidades;
- validação dos `source_file` do grafo: 1.201 caminhos distintos e 0 arquivos-fonte inexistentes;
- contagem de IDs preservados: 13 FR, 13 NFR, 32 BR, 7 ADR, 11 CONF, 17 PEND, SEC-WO-001 e SEC-IDENT-001;
- nenhum teste de aplicação foi executado, por não ser necessário para movimentos documentais.

## 15. Git Diff Summary

Alterações realizadas pela Phase 8:

- 52 arquivos movidos e preservados;
- 1 placeholder vazio removido (`docs/diagramas/.gitkeep`);
- 2 mapas documentais criados/atualizados (`docs/README.md`, `support/README.md`);
- 1 relatório da Phase 8 criado;
- links, caminhos e avisos de classificação atualizados em documentos afetados;
- artefatos gerados de `graphify-out/` reconstruídos pelo Graphify para refletir os novos caminhos, sem edição manual;
- `code/front/README.md` e `infra/aws/README.md` alterados somente para referências documentais;
- `infra/aws/spacefit-messaging.yaml` alterado somente no metadado `ref`, de `docs/architecture/MESSAGING.md` para `docs/03-architecture/messaging.md`;
- nenhum arquivo em `src/`, migration, schema, teste ou configuração funcional foi alterado.

Alterações pré-existentes do usuário preservadas:

- `AGENTS.md` já estava modificado e não foi editado pela Phase 8;
- `docs/architecture/ARCHITECTURE.md`, movido para `docs/03-architecture/architecture.md`, já continha a referência à arquitetura mínima de produção;
- `docs/architecture/AWS_MINIMUM_PRODUCTION.md`, movido para `docs/07-infrastructure/production-architecture.md`, já era untracked e foi preservado.

Como os destinos ainda são untracked, `git diff --stat` isoladamente mostra as origens como deleções; `git status --short` e a árvore resultante devem ser lidos em conjunto. Após staging futuro, o Git poderá detectar a maioria dos movimentos como renames. Nenhum commit ou staging foi realizado.

## 16. Phase 8 Conclusion

**COMPLETE.**

A documentação oficial, histórica, de suporte, evidência, draft e legado está fisicamente separada e navegável. A baseline das Phases 6–7 continua rastreável; conflitos e pendências permanecem explícitos; nenhum identificador relevante foi perdido; links autorais estão íntegros; não houve implementação nem antecipação da Phase 9.

A Phase 8 termina aqui e requer revisão da proprietária antes de qualquer próxima fase.
