# Sprint 15 — Lifecycle persistente isolado de password recovery

## Status, baseline e objetivo

COMPLETED — PHASE17 RECONCILED LOCALLY em 2026-11-06. Reconciliação GitHub PENDING/NOT VERIFIED. Worktree `.worktrees/sprint-12`, branch `feat/sprint-12`, HEAD histórico `3f0d8747a55eae7c9616ff463b9b204e41a6ef7b` mais diffs13/14 revisados e decisões documentais posteriores. [Review14](../../../support/evidence/testing/phase-17-sprint-14-2026-11-06.md), [manifesto14](../../../support/evidence/testing/sprint-14-source-manifest.json) e [manifesto13](../../../support/evidence/testing/sprint-13-source-manifest.json) identificam a entrega precedente; nenhum SHA novo é inventado. Preservar diff/decisões, checkout principal dirty e histórico; sem reset, commit, push, alteração remota ou deploy.

Objetivo: persistir e provar localmente o lifecycle seguro do recovery com segredo protegido, expiração, tentativas, single-use e quota por identidade, sem expor ou integrar o fluxo público.

## Commitment único e critérios de entrada

| Task | Issue existente | Resultado esperado |
| --- | --- | --- |
| [PASSWORD-RECOVERY-002](../implementation/epics/EPIC-PASSWORD-RECOVERY/tasks/TASK-PASSWORD-RECOVERY-002-persist-recovery-lifecycle.md) | [#142](https://github.com/Victorgabrielcruz/SPACE-FIT/issues/142) | Domínio, persistence/repository, migration aditiva e testes locais. Nenhum endpoint, envio de e-mail, reset ou exposição produtiva. |

AGENT-15 verificou a [aprovação explícita do recorte](../decisions/owner-recovery-code-policy-2026-11-06.md) e sua consolidação por AGENT-07. A dependência integral de001/PEND001 foi substituída pelo owner pelas políticas aplicáveis ao lifecycle; não se declara001 Done nem PEND001 fechado. A Task002 não tem outro predecessor HARD nesse recorte. Entradas satisfeitas: BLOCKED→READY para esta Sprint, mantendo todos os AC/DoD abertos e estado NOT IMPLEMENTED. Backlog técnico local79:22 Done/1 Ready/9 com dependências abertas/47 Blocked. GitHub PENDING/NOT VERIFIED. Não se inventam duração/capacidade.

## Fontes e políticas que devem ser comprovadas

Task002 e [Epic](../implementation/epics/EPIC-PASSWORD-RECOVERY/overview.md); FR011, NFR001/002/004/008/012/013, BR029/030, UC009, ADR006, SEC-IDENT001, PEND001, CONF008/010 e TD003. Graphify consultado; SQL e detalhes exatos devem ser verificados diretamente. NormalizedEmail existente define normalização de identidade; migrations Identity e IdentityDatabaseMigrationTest/IdentityTransactionalIntegrationTest oferecem padrões reais de bootstrap/persistência.

- Código criptograficamente seguro de oito dígitos; validade original10min e até cinco falhas persistentes compartilhadas por processo. Quinta falha inutiliza processo, sem bloquear login/conta.
- Um processo ativo por identidade; reenvio autorizado substitui código, invalidando anterior, sem renovar validade nem orçamento. Consumo/esgotamento não é reativado por reenvio. Concorrência não cria processos paralelos nem consumo duplicado.
- Intervalo mínimo60s, até três novas intenções duráveis por janela **móvel**15min por identidade, compartilhadas entre processos/instâncias. Inicial/reenvio contam; retry da mesma intenção tem identidade estável e não conta novamente.
- Processo expirado/esgotado só pode ser substituído após10min originais, respeitando quota. Negação não prolonga espera. Controle autoritativo indisponível não autoriza emissão/substituição/validação/consumo por fallback ilimitado. Não alterar login/conta ou sessões por mera solicitação.

Esses valores vêm do owner, não de defaults técnicos. As políticas públicas complementares, IP/edge, limiter genérico login/cadastro, provider e gates permanecem abertos nos escopos próprios.

## Sequência e limites para AGENT-16

1. Conferir diff/manifestos13/14 antes de editar; ler Task/decisão/ADR006/threat model e migrations Identity reais. Reutilizar fronteiras de domínio/persistência existentes, sem framework genérico ou tecnologia externa nova por suposição.
2. Implementar domínio e repositório transacional isolados com unicidade, contadores/quota compartilhados, identidade estável do processo/intenção e controle concorrente. Tempo/normalização seguem backend; testar através de fixtures/portas locais, sem endpoint.
3. Persistir representação protegida do segredo, minimizando dados. Considerar baixa entropia do código na revisão de proteção em repouso; não registrar código, e-mail bruto ou segredo em logs/audit. Escolha rotineira pode reutilizar primitiva segura existente; necessidade de nova chave/serviço/decisão arquitetural deve ser apresentada antes de introdução.
4. Metadata persistente de intenção prova quota/idempotência do lifecycle. **Não equivale à entrega durável completa de Notification**, nem autoriza guardar código plaintext para futuro envio, montar payload/consumer/provider ou declarar e-mail enviado. Integração/proteção do conteúdo de entrega permanece nas Tasks003/006/Notification. Validação/consumo do domínio prova estado/single-use; não implementa endpoint004, troca de senha005 ou revogação de sessões, mesmo com política002 aprovada.
5. Migration nova aditiva, constraints/índices, upgrade real com dados existentes e documentação de rollback. Não editar aplicada nem definir TTL/retenção/descarte destrutivo por omissão; preservar quota/histórico necessários entre processos. Atualizar schema/segurança/evidência e `graphify update .` após código.

## Validação, riscos e critérios de saída

Quatro AC existentes: segredo protegido, constraints contra estado inválido, concorrência conforme política e migration PostgreSQL aplicável. Testes unitários e PostgreSQL real: expiração/fronteiras temporais, cinco falhas, código anterior inválido após rotação, prazo/orçamento invariantes, processo único concorrente, single-use/rollback, quota móvel entre processos/conexões, intervalo60s, retry mesma intenção, criação após10min e efeito nulo de negação sobre espera. Provar fail-closed sob falha do controle, sem fallback; nenhuma manipulação de conta/sessão/login neste escopo.

Reutilizar Testcontainers/PostgreSQL18.6 com Podman/DockerAPI existente, Java24 target21/Maven local; verificar disponibilidade atual. Focais primeiro, regressão backend adequada a Identity/migrations/segurança, arquitetura modular e compatibilidade histórica. SQL exige inspeção direta porque Graphify não o extrai. Não aceitar skips como prova nem alegar cobertura pública/provider.

Provar quota/unicidade através de duas instâncias de repositório/conexões reais; lock em memória ou teste apenas entre threads não demonstra distribuição. Proteger timestamps e precisão PostgreSQL nos limites60s/10min/15min. Verificar expectativas existentes de quantidade de migrations Identity após migration aditiva sem enfraquecer checks. Segredo não aparece em schema como plaintext, logs, toString ou artefatos de evidência.

BUG-TEST-001 permanece OPEN: Sprint14 verde668/167 é evidência anterior do comando com propriedade efêmera `-Dspring.datasource.hikari.connection-timeout=1000`, sem alteração de config produtiva. Registrar comando/alcance real, diferenciando focais, regressão parametrizada e qualquer tentativa vanilla. Falhas anteriores não desaparecem. Não corrigir teardown alheio ou reduzir segurança/asserts para obter verde.

DoD: escopo isolado implementado, quatro AC e cinco itens DoD comprovados, migrations/contratos/segurança validados, documentos/Graphify atualizados e evidência de versão/diff/manifesto/comandos/números/exit codes/falhas preservada. AGENT-17 revisa separadamente antes de nova Sprint. Proteção de segredo, concorrência, rollback e boundaries são riscos centrais; novas decisões relevantes exigem evidência e pergunta ao owner.

Phase15: entradas/decisão/escopo conferidos e promoção focal READY documentada; nenhum código ou teste de aplicação nesta fase. Execução/review, resultados, carry-over e discovered work pendentes. Sem ampliar escopo para001/003/004/005/006 ou fechar SEC-IDENT001/PENDs. **RELEASE NOT READY.** Próximo agente: AGENT-16.

Checks Phase15 executados: `git diff --check` exit0 (avisos de normalização LF/CRLF preservados);252 links locais dos seis documentos de planejamento válidos; inventário normalizado79/22Done/1Ready/9dependências abertas/47Blocked;19/19 hashes de fonte dos manifestos13/14 conferem. Esses checks não são testes de aplicação ou aceite de implementação.


## Resultado Phase16 — entrega a AGENT-17

002 em REVIEW local,quatro AC/cinco itens técnicos de DoD comprovados na [evidência](../../../support/evidence/testing/sprint-15-recovery-lifecycle.md). Focais21 antes do reforço de elegibilidade e22 finais passaram; fixture de sessão adicionada depois foi validada na integral. Regressão final681testes/169suítes,zero failures/errors/skips,Maven exit0 com `-Dspring.datasource.hikari.connection-timeout=1000` efêmero só de teste. Nenhuma falha de teste nesta Sprint; warnings de teardown preservados e BUG-TEST-001 OPEN. Sem frontend/provider/endpoint/reset/sessões executados.

Migration nova17ªIdentity preserva usuário histórico e acrescenta três tabelas; expectativa anterior16→17 atualizada sem remover checks. Nove arquivos de fonte/teste/migration identificados por manifesto próprio;19hashes13/14 intactos. Tempo DB após lock e pós BCrypt, User→âncora e testes multi-instância/conexão,quota móvel/rotação/consumo/failclosed/rollback comprovados. Graphify exit0,13986nós/37926arestas/569comunidades,47self-loops conhecidos/zero endpoints inválidos/51SQL sem parser/sem refresh semântico completo de docs.

Contrato/schema/API interna/FR011/conflitos/Epic/Task/índice/estado e cobertura parcial de segurança atualizados. Gate global SEC-IDENT001 não alterado. Retenção/provider/IP/suporte e integrações públicas não decididos/dispensados. Sem novos requisitos,Task,debt ou Sprint adicionados; sem commit/push/GitHub/deploy/release. Próximo AGENT-17 revisa e reconcilia antes de novo planning. RELEASE NOT READY.

## Phase17 — review separada, 2026-11-06

[Review formal local](../../../support/evidence/testing/phase-17-sprint-15-2026-11-06.md): uma Task committed/uma COMPLETED, zero partial/blocked/failed validation no commitment. Quatro AC/cinco DoD do recorte isolado atendidos;28 hashes e XMLs681/169 conferidos, sem código alterado ou repetição de testes verdes. Integral exit0 com Hikari1000ms efêmero, sem alegar vanilla verde ou BUG-TEST-001 corrigido. Limites de baixa entropia offline/custo BCrypt, snapshot não-grant e intenção não-entrega permanecem explícitos.

Backlog79:23 Done/0 Ready/9 com dependências abertas/47 Blocked; só002 muda status.003/004/005/006/007 conservam blockers/AC próprios. Sem carry-over do commitment, nova Task ou Sprint criada. Próximo AGENT-15 tria bloqueios; não criar Sprint vazia. Aprovação de suporte orientativo consolidada em paralelo pelo AGENT-07 não implementa procedimento/validação007. Gate SEC-IDENT-001 permanece literalmente obrigatório antes de produção, RELEASE NOT READY. Sem commit/push/remoto/deploy.
