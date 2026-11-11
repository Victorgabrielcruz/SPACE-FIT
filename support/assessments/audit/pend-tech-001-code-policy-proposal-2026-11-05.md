# PEND-TECH-001 — proposta parcial da política de código

**Atualização histórica em 2026-11-06:** o owner escolheu explicitamente a alternativa A. A aprovação parcial está no [registro canônico](../../../docs/09-management/decisions/owner-recovery-code-policy-2026-11-06.md); o estado de espera, alternativas e instruções abaixo retratam 2026-11-05 e estão supersedidos somente nesse escopo. As pendências restantes continuam abertas.

## Estado e ponto de retomada

**PROPOSED / AGUARDANDO RESPOSTA DO OWNER**, registro em 2026-11-05 pelo AGENT-05 da entrevista já apresentada pelo coordenador. A pergunta assíncrona de PEND-TECH-001 ainda não foi respondida. A mensagem “Continue” apenas retomou o trabalho independente e não aprovou alternativa ou parâmetro.

Este arquivo é material de apoio, não decisão canônica, nova Task, nova pergunta, implementação ou alteração do commitment de Sprint. A fonte de estado permanece [pending-decisions](../../../docs/09-management/pending-decisions.md). A revogação automática de todas as sessões em PEND-TECH-002 já foi decidida e está no [registro canônico próprio](../../../docs/09-management/decisions/owner-recovery-session-policy-2026-11-05.md); não é reaberta aqui.

## Pergunta existente e alternativas

Escolher a política inicial do código de recuperação entre:

| Alternativa | Formato | Validade | Falhas e substituição | Estado |
|---|---|---|---|---|
| A — recomendação técnica enviada | 8 dígitos decimais, gerados de forma criptograficamente segura | 10 minutos | Até 5 falhas persistentes por processo; a quinta inutiliza o processo. Reenvio/substituição não renova o orçamento durante a validade original. | PROPOSED |
| B | 6 dígitos decimais, gerados de forma criptograficamente segura | 10 minutos | Mesma política de falhas, inutilização e ausência de renovação do orçamento. | PROPOSED |

Formulação para retomada da mesma entrevista: **qual alternativa, A ou B, o owner escolhe para essa política parcial?** Nenhuma seleção foi registrada. Não reenviar a pergunta nem presumir resposta a partir de uma instrução de continuidade.

## Fundamentação e limites

O [NIST SP 800-63B-4, issued recovery codes](https://pages.nist.gov/800-63-4/sp800-63b/events/#issued-recovery-codes) descreve ao menos seis dígitos decimais ou equivalente e exige throttling para esse mecanismo. A [OWASP Forgot Password Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Forgot_Password_Cheat_Sheet.html) descreve PINs de 6–12 dígitos e orienta geração segura, uso único, expiração e proteção contra abuso. Fontes primárias consultadas em 2026-11-05 na preparação da entrevista.

Os números propostos de 8 dígitos, 10 minutos e 5 falhas são **julgamento técnico proposto para o projeto**, não parâmetros impostos por essas fontes nem resultados de validação operacional/usabilidade. Em particular, não atribuir o TTL proposto de 10 minutos ao limite normativo de recovery por e-mail do NIST.

Com geração decimal uniforme, 8 dígitos fornecem 100 milhões de combinações e 6 dígitos, 1 milhão: A tem espaço de busca 100 vezes maior, ao custo de digitar dois caracteres adicionais. Sob cinco palpites distintos e uniformidade, a probabilidade por orçamento é aproximadamente `5 / 10^8` para A e `5 / 10^6` para B. Esse cálculo não representa o risco total do sistema: emissão repetida, canais comprometidos, vazamento, limites por identidade/IP e concorrência precisam de controles próprios e validação.

## Pendências preservadas

- Emissão após expiração ou esgotamento, inclusive quando e como um novo orçamento pode existir.
- Política completa de reenvio/substituição, intervalos e interação com mensagens atrasadas.
- Limites e janelas por identidade normalizada e por IP, operações cobertas e semântica de falha do limiter.
- Semântica concorrente de emissão, reenvio, validação e consumo, com estado persistente e compartilhado.
- Demais dependências de provider/proteção da entrega e suporte/admin, nos PENDs próprios.

Logo, uma resposta A/B resolve somente esta parte da entrevista. **Não encerra PEND-TECH-001, não conclui PASSWORD-RECOVERY-001 e não promove automaticamente PASSWORD-RECOVERY-002 ou qualquer outra Task para READY.** Depois de resposta explícita, o agente de consolidação deve registrar precisamente o que foi aprovado e preservar as pendências restantes; o próximo planning reavalia predecessores, AC e DoD.

Até a resposta, continuar apenas o trabalho independente autorizado. Este registro não autoriza código, migrations, parâmetros efetivos ou novas ações externas.
