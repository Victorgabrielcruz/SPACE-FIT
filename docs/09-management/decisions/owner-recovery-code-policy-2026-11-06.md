# Owner decision — Política parcial do código de recuperação

## Estado e fonte

**DECIDED PARCIALMENTE pelo owner em 2026-11-06.** Na entrevista de `PEND-TECH-001`, o owner respondeu explicitamente **“8 dígitos, 10 minutos, 5 falhas (recomendado)”**. A [proposta de 2026-11-05](../../../support/assessments/audit/pend-tech-001-code-policy-proposal-2026-11-05.md) permanece como histórico da fundamentação e alternativas; não substitui este registro canônico.

## Escopo aprovado

- Código de **8 dígitos decimais**, gerado de forma criptograficamente segura.
- Validade de **10 minutos**.
- Orçamento de **até 5 falhas persistentes por processo**, compartilhado entre múltiplas instâncias. A quinta falha inutiliza o processo, sem bloqueio indefinido da conta.
- Reenvio ou substituição do código **não renova o orçamento durante a validade original**.

São parâmetros escolhidos para o projeto; não são valores impostos pelas fontes normativas citadas na proposta, nem prova de segurança operacional ou usabilidade.

## Resposta posterior — substituição no reenvio, 2026-11-06

O owner respondeu explicitamente **“Substituir; só o mais recente vale (recomendado)”** à pergunta seguinte de PEND-TECH-001. Essa resposta acrescenta as seguintes regras à aprovação parcial anterior, sem substituí-la:

- Existe **um único processo ativo por identidade**.
- Cada reenvio autorizado gera um código novo e invalida o anterior; somente o código mais recente pode ser válido.
- O reenvio **não reinicia o orçamento de cinco falhas nem estende os dez minutos originais**.
- Emissões e reenvios concorrentes não criam processos paralelos.
- Processo consumido ou esgotado não pode ser reativado por reenvio.

Na segunda resposta, “autorizado” ainda não fixava intervalo, limite ou permissão de nova emissão; a terceira resposta abaixo resolve esse escopo por identidade. A implementação futura deve provar a serialização segura da substituição, a rejeição do código anterior e a preservação do orçamento/prazo compartilhados, sem aceitar consumo duplicado.

## Terceira resposta — quota por identidade e falha segura, 2026-11-06

O owner respondeu explicitamente **“3 envios/15 min e regras acima (recomendado)”** à pergunta com o seguinte escopo:

- Intervalo mínimo de **60 segundos** e até **3 novas intenções duráveis de e-mail em janela móvel de 15 minutos por identidade**, com controle compartilhado entre processos e instâncias.
- Emissão inicial e reenvio contam nessa quota. Retry técnico da **mesma intenção** não conta novamente; não pode ser apresentado como nova intenção para renovar limites.
- Processo expirado ou esgotado somente pode ser substituído após os **10 minutos originais**, respeitando a quota. Requisições negadas não prolongam a espera.
- Se o controle autoritativo estiver indisponível, **não emitir nem substituir código, nem autorizar validação/reset por fallback ilimitado**. Preservar resposta/comportamento neutros sobre a existência da conta e não comunicar reset bem-sucedido sem resultado seguro.
- Mera solicitação de recuperação não bloqueia login/conta nem revoga sessões. A política de revogação após reset bem-sucedido continua em PEND-TECH-002.

O risco residual de um atacante consumir a quota e atrasar a recuperação foi exposto na pergunta. A escolha não é dispensa de validação, aceite genérico de risco ou waiver de release gate. Os valores acima são decisão do projeto, não números atribuídos a OWASP/NIST nem prova de usabilidade ou operação.

## Ajuste de planejamento aprovado — lifecycle isolado, 2026-11-06

O owner respondeu explicitamente **“Liberar somente lifecycle isolado (recomendado)”** à proposta focal de dependência de `TASK-PASSWORD-RECOVERY-002`.

Para essa Task, o vínculo integral com conclusão de `PASSWORD-RECOVERY-001` e fechamento de `PEND-TECH-001` é substituído pela **aprovação das políticas aplicáveis ao lifecycle isolado**, registrada nas respostas anteriores. O recorte permite somente domínio, persistência, migration e testes locais. Endpoints, envio de e-mail, reset e exposição produtiva ficam excluídos.

`PASSWORD-RECOVERY-001` e `PEND-TECH-001` continuam abertos para edge/IP. Provider, controle de IP e demais gates permanecem obrigatórios nos respectivos fluxos e na exposição/produção; não são dispensados por esse recorte. Políticas do código, processo único/rotação, quota por identidade, nova emissão/falha segura e sessões permanecem inalteradas.

Esta aprovação reconcilia a dependência de planejamento; não é evidência de implementação, não marca a Task DONE e não a promove automaticamente a READY. AGENT-15 deve verificar entradas, escopo, dependências aplicáveis e critérios antes de atribuir readiness ou uma Sprint.

## Pendências preservadas

`PEND-TECH-001` continua **PENDING — decisões parciais registradas**: controle no edge/IP ainda não foi decidido. A terceira resposta resolve intervalo/quota por identidade, substituição após expiração/esgotamento e falha segura no escopo descrito; não escolhe tecnologia de limiter, parâmetros de login/cadastro ou provider de e-mail (`PEND-TECH-003`). Invariantes e parâmetros aprovados ainda exigem implementação, integração e prova concorrente; nenhum limite adicional é presumido.

A [política de sessões de PEND-TECH-002](owner-recovery-session-policy-2026-11-05.md) permanece DECIDED: invalidar todas as sessões e exigir login normal após reset seguro. Provider/entrega, suporte/admin e demais PENDs mantêm seu escopo.

## Impacto e validação futura

`PASSWORD-RECOVERY-001` permanece READY WITH OPEN DEPENDENCIES, com decisões restantes abertas. A liberação focal da dependência de `PASSWORD-RECOVERY-002` foi aprovada acima, mas seu status aguarda a verificação de entrada do AGENT-15; não há promoção automática. `PASSWORD-RECOVERY-003/004` mantêm seus próprios predecessores e bloqueios. Nenhuma Task é concluída por esta aprovação.

A futura implementação deve demonstrar expiração server-side, contador persistente compartilhado, inutilização na quinta falha, ausência de renovação indevida do orçamento, quota móvel por identidade compartilhada, distinção entre intenção nova e retry técnico, espera não prolongada por negação e falha segura sob indisponibilidade/concorrência. Este registro não implementa código, migrations ou parâmetros efetivos, nem encerra `SEC-IDENT-001` ou qualquer release gate. **NOT IMPLEMENTED / NOT VALIDATED; RELEASE NOT READY.**

## Relações

[PENDs](../pending-decisions.md), [ADR-006](../../03-architecture/adr/ADR-006-password-recovery-by-email-code.md), FR-011, NFR-012, BR-030 e [Epic Password Recovery](../implementation/epics/EPIC-PASSWORD-RECOVERY/overview.md).
