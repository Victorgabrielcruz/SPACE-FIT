# Password recovery — lifecycle isolado da Sprint15

## Autoridade e limites

Implementação de PASSWORD-RECOVERY-002 no recorte [aprovado pelo owner](../09-management/decisions/owner-recovery-code-policy-2026-11-06.md). Políticas canônicas continuam nesse registro; este documento descreve somente sua implementação técnica. Sem endpoint, email/provider, reset, revogação de sessões, limiter genérico de login/cadastro ou exposição produtiva. Recovery001/PEND001 permanecem abertos para edge/IP e os demais fluxos conservam seus gates. [ADR006](adr/ADR-006-password-recovery-by-email-code.md) e [threat model](../05-security/identity-public-endpoint-threat-model.md) permanecem autoridades de segurança; implementação local não fecha SEC-IDENT001.

## Domínio, identidade e persistência

`PasswordRecoveryRepository` é uma porta interna em Identity. `issue(NormalizedEmail,intentionId)` resolve o principal canônico já existente/ativo pelo índice normalizado de usuário, sem duplicar e-mail nas novas tabelas. A elegibilidade ativa é reavaliada na aquisição do row lock do principal; `consume` também bloqueia/revalida esse principal antes da âncora. Não altera senha, active, lockout/login, roles ou sessões. Respostas internas UNKNOWN_IDENTITY/LIMITED/TERMINAL não são contrato HTTP neutro; Request003 deverá mapear o fluxo público sem enumeração e com os demais controles.

Migration aditiva `identity/V202611061200__identity_password_recovery_lifecycle.sql` cria:

| Tabela | Papel e invariantes |
| --- | --- |
| recovery_identity | PK/FK principal_id; âncora de serialização compartilhada entre instâncias |
| recovery_process | identidade/processo, principal FK, criação/expiração originais, hash BCrypt, versão do código, falhas, consumo e ponteiro is_current. Índice parcial único por principal corrente; CHECK da validade original exata e faixa de falhas; trigger impede renovar prazo, reduzir falhas, reativar histórico ou reescrever consumo |
| recovery_intention | identidade técnica estável, processo/principal FK composta, versão e issued_at; UNIQUE(processo,versão), índice principal/tempo e trigger append-only. Metadata de quota/idempotência, sem código/payload de entrega |

Estados OPEN/EXHAUSTED/CONSUMED são derivados das falhas/consumed_at. **Snapshot.State.OPEN não comprova validade temporal nem autorização**: processo pode estar expirado ou não corrente. Somente decisão transacional `consume`, com principal ativo/controle disponíveis e relógio atual, pode consumir; snapshot não é grant de reset. Processo consumido/esgotado não é reativado. Processo seguinte tem outra identidade e só nasce após a validade original, sujeito à mesma quota histórica.

## Concorrência, tempo e quota

Ordem local: principal User → recovery_identity → processo corrente, na mesma transação PostgreSQL. Não usa lock em memória. Principal permanece bloqueado durante decisão local, inclusive para rejeitar desativação que venceu enquanto outra operação esperava; nenhum provider é chamado. BCrypt é CPU local e pode alongar a transação; risco de capacidade/exposição pública permanece nos controles futuros, sem benchmark operacional presumido.

Produção usa `clock_timestamp()` após os locks, nunca tempo de começo da transação. Amostra novamente após geração/hashing ou comparação BCrypt; código cujo prazo termina durante a comparação não pode ser consumido. Timestamps são truncados a microssegundos, precisão PostgreSQL. O construtor com Clock controlado é restrito ao package de infraestrutura/testes, sem input HTTP ou configuração produtiva alternativa.

Janela móvel é `(agora-15min, agora]`: intenção exatamente no limite antigo deixa de contar. Intervalo mínimo permite emissão em lastIssuedAt+60s, sem antes disso. Última intenção e quota consultam histórico de todos os processos do principal; processo novo não renova quota. Negação não insere intenção nem atualiza tempo, e retry da mesma intenção retorna seu recibo persistido sem gerar código/hash, processo ou quota nova. ID de intenção usado por outro principal é conflito interno. Fronteiras exatas e duas instâncias/repos/conexões são testadas em PostgreSQL real.

Falha do banco/âncora/controle propaga erro e aborta operação; não existe fallback permissivo para emitir, substituir ou consumir. Falha de consumo incorreto é resultado persistido, não exception que desfaz automaticamente seu contador. Quinta falha inutiliza o processo sem alterar login/conta. Consumo correto é único; a porta participa de transação existente via REQUIRED para futura composição, mas não implementa troca de senha/sessões.

## Representação e transporte do segredo

`RecoveryCode` usa SecureRandom para oito dígitos, preserva zeros iniciais, redige toString e oferece char[] copiável/zerável via close. A geração de substituto verifica diferença do código anterior; falha de geração encerra com segurança em vez de manter loop ilimitado. Não usa PasswordInput de senha, cuja política12–64 caracteres não se aplica ao código.

`RecoveryCodeProtection` reutiliza o PasswordEncoder BCrypt12 com salt configurado em Identity. Schema/domínio exigem representação protegida reconhecida; não há hash rápido puro, plaintext persistido, chave nova ou serviço externo. Salt/hash lento dificultam busca offline, mas **10^8 possibilidades continuam baixa entropia**; expiração/limite online não tornam um dump resistente a todo atacante offline. Esta entrega não aceita esse risco em produção nem prova capacidade/segurança global. O [OWASP Forgot Password](https://cheatsheetseries.owasp.org/cheatsheets/Forgot_Password_Cheat_Sheet.html) orienta proteção de tokens/PINs e o [NIST SP800-63B](https://pages.nist.gov/800-63-4/sp800-63b.html) descreve armazenamento salgado com esquema de password hashing para segredos de consulta curtos; não se afirma conformidade de e-mail, BCrypt ou valores do projeto com todo o padrão. São fundamentos para reaproveitamento técnico com limites, não dispensa de threat model.

Somente emissão nova retorna segredo efêmero ao chamador interno, que deve fechá-lo. Retry retorna recibo sem segredo: **hash não permite reconstruir plaintext perdido**. Metadata persistida não é obrigação completa de Notification nem prova de e-mail enviado. Futuro006 deverá compor proteção/persistência do conteúdo de entrega e transação adequada antes de disponibilizar o fluxo; a arquitetura atual permite transação externa, sem implementá-la. Não montar outbox de código plaintext. Limpeza char[] é melhor esforço; não se promete apagar todas as cópias internas da JVM/encoder.

## História, rollback e evidência

Não altera migrations aplicadas, usuários/senhas/sessões históricos ou dados financeiros. Nenhum prazo de retenção/TTL/limpeza foi escolhido; metadata/quota histórica não é purgada. Invalidar hash antigo por rotação é semântica do código, não purge de história. Remoção futura exige decisão e estratégia próprias. Rollback transacional deixa estado/consumo/intenção/quota consistentes. Rollback de aplicação preserva tabelas/histórico; desabilitar invocações do novo boundary se necessário, sem apagar dados para reemitir. Sem exposição produtiva autorizada.

[Plano15](../09-management/sprints/sprint-15.md), Task002 e evidência de execução acompanham o aceite; arquitetura/modularidade, upgrade com usuário histórico, quotas, rotação, microfronteiras temporais, single-use, rollback e indisponibilidade são validados localmente. A regressão não substitui controles públicos/IP/provider ou readiness de release.
