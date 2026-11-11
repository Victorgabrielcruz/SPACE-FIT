# Sprint15 — lifecycle persistente isolado de password recovery

2026-11-06, AGENT-16 Phase16 concluída; Task PASSWORD-RECOVERY-002/#142 em **REVIEW local para AGENT-17**. Baseline HEAD histórico3f0d874 + diffs13/14 revisados e decisões aprovadas; sem SHA novo, commit, push, GitHub alterado, deploy, provider ou exposição pública. [Manifesto15](sprint-15-source-manifest.json): nove fontes/testes/migration; os19 hashes dos manifestos13/14 conferem, sem sobreposição funcional. [Contrato técnico](../../../docs/03-architecture/password-recovery-lifecycle.md) registra escopo, algoritmo e limites.

## Quatro AC e evidência executada

| AC original | Implementação e testes |
| --- | --- |
| Código não persiste em texto puro quando evitável | RecoveryCode de8dígitos via SecureRandom, classe efêmera redigida/zerável; BCrypt12+salt do encoder Identity existente, sem hash rápido puro/chave/serviço novo. `secureCodeAndStableIntentionRetryDoNotExposeOrReconstructPlaintext` verifica formato, representação armazenada, redaction, retry sem segredo e preservação de senha/lockout/sessão preexistente. Nenhum código/plaintext/email bruto novo em schema, logs ou evidências |
| Constraints impedem estado inválido | Migration aditiva com FK principal/processo, índice único corrente, CHECK de prazo original/falhas/hash/consumo, versão/metadata únicos e triggers contra redução de falhas/renovação de prazo/reativação/reescrita de consumo e quota. `constraintsProtectBudgetOriginalDeadlineUniqueCurrentAndAppendOnlyQuota`; rotação e tentativa incorreta preservam original10min/5falhas |
| Concorrência respeita policy | Duas instâncias reais do repositório com DataSources/transaction managers/conexões PostgreSQL separados, sem lock em memória. `twoRepositoriesWithIndependentConnectionsSerializeSameAndDifferentIntentions`, `concurrentConsumptionHasOneWinnerAndRollbackPreservesSingleUse`, rotação, quota móvel entre processos, intervalo60s, negação sem prolongar, quinta falha e criação após original10min. `unavailableAuthoritativeControlFailsClosedForIssuanceAndConsumption` torna a âncora indisponível e comprova ausência de fallback. Desativação concorrente é revalidada após row lock do principal |
| Migration aplica em PostgreSQL | `PasswordRecoveryMigrationTest` aplica16Identity anteriores, insere usuário histórico, aplica17ª nova e compara todos os campos do usuário/preservação de tabelas vazias. IdentityDatabaseMigrationTest atualizado de16→17 e exige as três tabelas sem remover checks anteriores. Bootstrap real na suíte completa |

Os12 cenários de lifecycle estão em `src/test/java/com/spacefit/identity/infrastructure/persistence/PasswordRecoveryLifecycleIntegrationTest.java`. Fronteiras microsegundo60s/10min/15min exercitam queries/constraints PostgreSQL com Clock controlado no construtor restrito a infraestrutura/testes; produção usa clock_timestamp() depois dos locks e novamente depois do BCrypt. `exactExpiryAndExpiryReachedDuringSlowComparisonBothRejectConsumption` faz a comparação ultrapassar o prazo e prova rejeição/ausência de consumed_at. `issuanceRollbackDoesNotConsumeQuotaOrLeaveAnotherCurrentProcess` e rollback do consumo provam atomicidade local.

Snapshot.OPEN é estado armazenado, não prova de validade ou grant. Somente consumo transacional decide; este recorte não troca senha nem revoga sessões. Intenção é metadata de quota/idempotência, sem payload/obrigação completa de Notification. Retry retorna recibo estável, sem recuperar plaintext do hash. Futuro006 deverá tratar conteúdo protegido e unidade de entrega apropriada antes de disponibilizar o fluxo.

## Cinco itens de DoD e comandos

| Verificação | Resultado |
| --- | --- |
| Escopo aprovado | Domínio/porta/repository/migration e testes locais; somente002, sem endpoints/email/reset/sessões ou limiter genérico/IP/retention |
| Compile Java24.0.2 target21 | `mvnw.cmd -q -DskipTests compile`,exit0 |
| Focais iniciais |21testes/4suítes,zero failures/errors/skips,exit0; [resumo](sprint-15-focal-initial-summary.json). Depois fortalecido lock do principal e teste de desativação |
| Focais finais |22testes/4suítes,zero failures/errors/skips,exit0; [resumo](sprint-15-focal-summary.json). Fixture de sessão preexistente foi acrescentada depois, e validada na integral final |
| Regressão final | **681testes/169suítes,0failures/0errors/0skipped,exit0**; [resumo completo](sprint-15-backend-summary.json). Comando exato `mvnw.cmd -q -Dspring.datasource.hikari.connection-timeout=1000 clean test`; propriedade efêmera só de teste, não alegação de vanilla verde |
| Migrations/segurança/arquitetura | Upgrade histórico real, constraints, elegibilidade/concorrência/single-use/rollback, segredo protegido e ArchitectureVerificationTest PASS; SQL inspecionado diretamente |
| Documentação/rastreabilidade | Contrato técnico, schema/API interna, FR011/CONF008010/Epic/Task/índice/Sprint/estado e cobertura parcial de threat model/matriz/SEC-IDENT001 atualizados; gate literal preservado |
| Graphify update . |exit0,13986nós/37926arestas/569comunidades,zero endpoints inválidos;47self-loops já conhecidos.51SQL sem parser tree_sitter_sql; sem refresh semântico integral de docs. [Resumo](sprint-15-graphify-summary.json) |
| Frontend/provider/público |Não executados: nenhuma fonte frontend, endpoint/provider ou reset/sessões neste escopo |

Não houve teste de aplicação falho nesta Sprint. Consulta Podman inicial no sandbox foi negada pelo lockfile fora do workspace; consulta elevada confirmou máquina existente Running, sem reset/reconfiguração, e testes reais executaram. Avisos Hikari de conexões fechadas e Surefire de encerramento do fork permanecem; Maven retornou0, XMLs finais sem erros/skips e BUG-TEST-001 continua OPEN. Não alegar correção de teardown ou readiness operacional.

## Proteção e riscos residuais

Representação BCrypt12 é reaproveitamento técnico dentro da primitiva existente. Salt/hash lento dificultam busca offline, mas10^8 possibilidades continuam baixa entropia e limites online não protegem todo dump offline. Sem aceite genérico de risco ou dispensa de gate. Não usar PasswordInput de12–64 caracteres para código de8. Código não é serializado como record; toString redigido e cópias char[] são limpas em melhor esforço. Não se promete apagar todas as cópias internas da JVM/encoder. O custo BCrypt dentro de transação curta pode afetar capacidade e precisa ser avaliado no fluxo público/edge; não se introduziu benchmark ou parâmetro operacional inventado.

Ordem local de locks é User ativo→âncora Recovery→processo. A emissão não muda conta/lockout/senha/sessões; desativação que venceu é reavaliada após espera. Quinta falha inutiliza recovery, sem bloquear login. Quota e original prazo não são renovados em troca de processo/intenção; negação não grava timestamp. Retenção/TTL/limpeza não escolhidos; metadata histórica não foi purgada. Invalidar hash antigo por rotação é semântica do processo, não purge. Rollback de aplicação preserva tabelas/dados; suspender invocações se necessário, sem remover migration com dados ou apagar histórico para reemitir.

## Handoff

Entregáveis: nove arquivos do manifesto15, contrato/data-model/API interna, evidência por AC/DoD e resumos, estado REVIEW e Graphify. Gate SEC-IDENT001 preservado literalmente; cobertura PARTIAL só para lifecycle. Recovery001/PEND001/IP, provider003, suporte/admin e integrações003–007 permanecem nos próprios escopos. Pesquisa005 e decisões anteriores são trabalhos independentes, não commitment15. Nada foi publicado remotamente.

Próximo AGENT-17: revisar plano/decisão×4AC/5DoD×nove hashes15/dezenove anteriores×fonte/SQL/XMLs/segurança/docs/Graphify. Reavaliar dependências somente depois do aceite, sem promover automaticamente Tasks ou dispensar IP/provider. Nenhuma nova Sprint começou; nenhuma Phase18 ou release executada. RELEASE NOT READY.
