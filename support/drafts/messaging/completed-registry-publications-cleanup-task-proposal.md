# PROPOSTA — Retenção e limpeza de publicações concluídas do Spring Modulith Registry

**Estado:** `PROPOSED`, sem ID canônico, Issue, status no Project ou atribuição de Sprint. Submeter ao owner para aprovação/decomposição conforme AGENTS.md §§39–44 e 70. Esta proposta não é uma 80ª Task e não autoriza implementação.

## Objetivo e fonte

Implementar e validar retenção configurável e remoção periódica **somente** de publicações concluídas do Spring Modulith Event Publication Registry, preservando publicações incompletas ou necessárias para retry/recovery. O requisito foi decidido pelo owner na resposta Q3 de `PEND-TECH-010` e está na [matriz canônica](../../../docs/03-architecture/event-publication-decisions.md#retenção-e-limpeza-de-publicações-concluídas). `ADR-004` determina Registry para obrigações internas duráveis.

## Lacuna do backlog

- `MESSAGING-RELIABILITY-001` é matriz/contrato e exclui código.
- `002` migra Identity↔Customer com compatibilidade de mensagens em trânsito.
- `003` trata claim/lease/inbox de transporte externo.
- `004` define DLQ, recuperação, métricas e runbook por publicação, mas não possui escopo ou AC de exclusão temporal segura de linhas concluídas do Registry.
- `005` valida mecanismos existentes, mas não implementa a política.

Logo, nenhuma Task canônica cobre integralmente **implementação, configuração, testes, validação e documentação operacional** desta obrigação. Ampliar 001 ou 004 silenciosamente violaria seus escopos/DoD. A limpeza durável de vínculos Catalog→Storefront após exclusão também exige atribuição/decomposição própria; esta proposta cuida da retenção do *registro de publicações concluídas*, não da implementação daquele handler.

## Escopo proposto

1. Confirmar a versão Spring Modulith declarada e avaliar primeiro os recursos oficiais/nativos de `CompletedEventPublications` / `EventPublicationRegistry`, sua semântica de completion e o modo de persistência adotado.
2. Introduzir configuração por ambiente para prazo de retenção e frequência de execução da limpeza, incluindo comportamento seguro para valor ausente/inválido; não embutir números de operação no código.
3. Executar remoção seletiva de registros `COMPLETED` mais antigos que o prazo aprovado. Preservar todos os registros incompletos, falhos, em replay ou necessários para recuperação; considerar transação, concorrência, múltiplas instâncias e restart.
4. Registrar métricas/logs sem payload ou segredo sensível para volume, idade e falha da rotina; alinhar sinais/alertas e procedimento de intervenção com `PEND-OPS-001`.
5. Documentar configuração, agendamento, verificação, falha, rollback/recovery e interação com backup/restore (`PEND-OPS-002`) e retenção/privacidade (`PEND-DATA-001`).

## Fora de escopo

Migrar publishers/listeners, processar publicações pendentes, alterar contratos de eventos, configurar broker ou staging, fixar prazo/frequência sem decisão, apagar histórico financeiro, reprocessar produção ou fechar `CONF-011`/`RISK-ARCH-001` por esta rotina.

## Dependências e decisões pendentes

- **Autorização:** owner aprovar a criação da Task canônica e seu vínculo ao Epic/Issue. Nenhum ID ou relação HARD é fixado por esta proposta.
- **Entrada técnica sugerida, a confirmar na decomposição:** matriz de `MESSAGING-RELIABILITY-001` revisada para identificar os fluxos internos e os estados de recovery. A implementação pode ser planejada separadamente; não se presume que 001 conclua a limpeza.
- **`PEND-DATA-001` PENDING:** prazo concreto e base de retenção por classe de dado devem receber validação jurídica/fiscal/contábil aplicável. Nenhum prazo é proposto como decidido.
- **`PEND-OPS-001` PENDING:** frequência e thresholds/alertas operacionais. Nenhuma frequência é proposta como decidida.
- **`PEND-OPS-002` PENDING:** objetivos e tecnologia de backup/restore; alinhar para evitar perda de recuperação ou retenção incompatível. Não é prova de cleanup implementado.

## Acceptance Criteria propostos

- Configuração por ambiente expressa prazo e frequência aprovados, com validação de valores e sem hardcode de política operacional.
- Rotina usa preferencialmente API nativa da versão adotada do Spring Modulith; qualquer alternativa customizada tem justificativa e compatibilidade documentadas.
- Apenas publicações concluídas elegíveis são removidas; incompletas/necessárias para retry ou recovery sobrevivem, inclusive sob concorrência e restart.
- Limite temporal é demonstrado com relógio controlado: registros antes/depois do cutoff e a execução repetida produzem resultado idempotente.
- Métricas/logs permitem detectar falha e volume/idade; nenhum payload sensível ou secret é exposto.
- Runbook explica configurar, observar, pausar, investigar e retomar a rotina, com alinhamento a `PEND-OPS-001/002` e `PEND-DATA-001`.

## Definition of Done proposto

Owner aprova Task e parâmetros obrigatórios no momento apropriado; implementação e testes de integração com persistência real passam; seleção temporal, segurança de incompletas, restart/concorrência, configuração inválida e regressão de recovery são verificadas; documentação operacional, rastreabilidade e evidência com SHA/ambiente/comandos/resultados são publicadas; Graphify é atualizado após código; nenhum PEND/risk é fechado sem sua evidência específica.

## Riscos e validação

Excluir cedo demais pode impedir replay/reconciliação; não excluir nunca faz a tabela crescer; agendamento concorrente pode disputar registros; modo `DELETE` imediato pode contrariar retenção positiva. Testes devem incluir estados `COMPLETED` e incompletos, fronteira temporal, execução repetida, falha entre seleção e exclusão, duas instâncias e restart. Segurança operacional exige privilégios mínimos e ausência de dados sensíveis em logs. A necessidade de alertas e metas depende dos PENDs operacionais, sem números inventados.
