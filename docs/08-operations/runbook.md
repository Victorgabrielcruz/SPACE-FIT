# Runbook operacional mínimo

## Estado e limites

Este runbook define uma resposta transversal mínima coerente com NFR-007/NFR-009 e ADR-007. Ele não comprova que produção, staging, alertas, contatos de plantão ou automações estejam configurados. Tempos, thresholds e canais de escalação permanecem pendentes.

Para incidentes específicos da cobrança atual, consulte [Payment rollout](payment-rollout.md). Para restore, siga [Backup e restauração](backup-restore.md).

## Princípios de segurança

1. preservar evidência antes de alterar estados;
2. não usar logs, métricas ou dashboards como autoridade financeira;
3. nunca repetir cegamente operação externa após timeout, 5xx, resposta vazia ou crash;
4. não editar diretamente histórico financeiro, de estoque ou de conclusão;
5. não expor secrets, tokens, payloads sensíveis ou PII desnecessária no registro do incidente;
6. pausar o menor conjunto de workers capaz de ampliar o dano, sem apagar a obrigação persistida;
7. retomar efeitos financeiros somente após reconciliação e autorização explícita.

## Registro mínimo do incidente

- início observado e período potencialmente afetado;
- ambiente e versão/commit implantado;
- correlation IDs e identificadores internos sanitizados;
- serviços, filas, banco, provider e operações afetadas;
- sintomas e alertas que dispararam a investigação;
- ações executadas, ator e timestamp;
- estado autoritativo antes/depois;
- itens que exigem reconciliação ou follow-up;
- evidências anexadas sem dados sensíveis.

## Triagem

| Classe | Verificações iniciais | Contenção segura |
|---|---|---|
| indisponibilidade HTTP | processo, proxy/TLS, banco, recursos do host e dependências | evitar restart repetitivo sem preservar logs; restaurar serviço sem executar migrations manuais |
| banco indisponível/inconsistente | conectividade, espaço, locks, migrations aplicadas e integridade | bloquear escrita/efeitos se a consistência for incerta; acionar restore apenas com decisão registrada |
| fila/DLQ/outbox/inbox/lease | backlog, idade, retries, consumidor, publicação e deduplicação | pausar consumidor causador; não reprocessar em massa sem idempotência e escopo comprovados |
| cobrança/webhook | Payment/Attempt local, provider, external reference, valor/moeda e sequência de eventos | impedir nova cobrança se resultado for ambíguo; reconciliar por consulta autoritativa |
| Refund futuro | Refund/Attempt/Allocation, saldo comprometido e provider | gate SEC-WO-001; nenhum retry manual cego; novos movimentos ficam bloqueados na ambiguidade |
| segurança/conta | sessões, auditoria, origem, authorization e possível exposição | revogar/limitar acesso apenas com escopo conhecido; preservar trilha; não divulgar detalhes ao atacante |
| backup/restore | último backup verificável, WAL, consistência, período perdido | manter workers financeiros pausados até concluir checklist de restore |

## Fluxo de resposta

1. **Detectar e registrar:** abrir registro do incidente com o estado observável disponível.
2. **Classificar autoridade:** identificar qual fonte é autoritativa para cada fato (banco local, provider, fila, objeto de storage).
3. **Conter:** interromper somente os efeitos que podem ampliar dano; não apagar backlog ou registros.
4. **Investigar:** correlacionar logs, IDs, estados persistidos e provider; declarar explicitamente incertezas.
5. **Recuperar:** usar operação idempotente e documentada; para ambiguidade financeira, consultar antes de mover.
6. **Validar:** confirmar invariantes e observar processamento por janela suficiente definida pela operação futura.
7. **Retomar:** registrar quem autorizou a retomada; liberar workers em ordem controlada.
8. **Encerrar:** preservar evidência, riscos residuais e ações necessárias; não marcar gate como resolvido sem testes.

## Condições de escalação obrigatória

- possibilidade de duplicidade, over-refund ou cobrança indevida;
- webhook inválido/falsificado com efeito de estado;
- obrigação financeira sem estado autoritativo determinável;
- suspeita de acesso indevido, vazamento de secrets/PII ou elevação de privilégio;
- restore necessário ou perda potencial de dados;
- fila/DLQ sem procedimento seguro de redrive;
- qualquer release blocker de SEC-WO-001 ou SEC-IDENT-001.

Responsabilidade funcional: **Owner / Technical Operator**, conforme a matriz canônica de publicações. O [catálogo operacional](monitoring.md) relaciona fluxos, fontes, responsáveis técnicos, lacunas e encaminhamento. Pessoas, contatos, substituição, canais, horários, tempos de resposta, thresholds e ferramentas concretas permanecem GAP / PENDING; não foram definidos pela Sprint 11. A conclusão documental de OPS001 não comprova roteamento, alerta ou exercício de incidente.
