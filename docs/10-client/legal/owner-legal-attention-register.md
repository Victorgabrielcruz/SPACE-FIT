# SPACE-FIT — Atenções para Owner, Cliente e Validação Jurídica

**Este documento não é o contrato definitivo e não substitui validação jurídica.**

## Finalidade e estado

Checklist permanente de revisão anterior à operação definitiva, separado das [responsabilidades decididas](contract-responsibility-baseline.md). Fonte: [decisão do owner em 2026-09-30](../../09-management/decisions/owner-legal-engineering-decision-2026-09-30.md). Itens abaixo PENDING / RELEASE GATE não impedem desenvolvimento ou homologação; outros PENDs técnicos/segurança/dados/infra/operação continuam bloqueando seu escopo próprio. Não fechar gates apenas por aceite do cliente.

| Atenção | Baseline autorizada e revisão necessária |
| --- | --- |
| Direito de arrependimento | Baseline: sete dias corridos após entrega confirmada, ainda não toda implementada. Conferir contagem, timezone, encerramento, entrega contestada e outros direitos aplicáveis; não inventar cutoff na engenharia sem decisão aplicável |
| Inspeção × Refund | Recebimento/inspeção antes dos refunds dos fluxos definidos está aprovado para homologação; revisar compatibilidade jurídica antes de operação definitiva |
| Entrega | Rever condições, custos adicionais, comunicação ao consumidor, operador logístico e responsabilidades; exclusão da automação não é decisão de exclusão de direitos |
| Aceite versionado | Evidência da informação apresentada/versão/instante; não representa renúncia automática de direitos; conteúdo provisório não é juridicamente validado |
| Chargeback | Negócio DECIDED: operação financeira do lojista; SpaceFit software/suporte técnico. Instrumento contratual deve documentar a distinção e passar por revisão |
| Logística | Negócio DECIDED: SpaceFit não executa entrega física; execução lojista/operador. Responsabilidades operacionais precisam estar claras no contrato |
| Falhas do software | Avaliar separadamente cobrança duplicada por bug, valor incorreto, autorização incorreta, perda de dados, webhook incorreto e inconsistência diretamente causada pelo software; controles/testes/evidência não são dispensados |
| Homologação | Regras atuais autorizadas; registrar aceite/feedback do cliente. Mudanças solicitadas exigem decisão e análise de impacto posteriores |

## Checklist para futura operação definitiva

- [ ] Homologação do cliente e alterações rastreáveis concluídas.
- [ ] Regras consumeristas, sete dias/contagem/timezone/encerramento e outros direitos revisados.
- [ ] Refund, inspeção, prazos/procedimentos e casos excepcionais validados.
- [ ] Entrega, custos, comunicação e operador/responsabilidades revisados.
- [ ] Aviso/aceite final versionado corresponde à informação apresentada e preserva direitos indisponíveis.
- [ ] Contrato contempla as nove cláusulas da baseline e possui redação validada.
- [ ] Chargebacks/contestações e suporte técnico delimitados.
- [ ] Logística física e responsabilidade por defeito próprio do software distinguidas.
- [ ] Privacidade, minimização, retenção e tratamento de dados validados (PEND-DATA-001 e demais fontes aplicáveis).
- [ ] Gates de segurança financeira/Identity, infraestrutura, operação, backup e integrações satisfeitos com evidência.
- [ ] PEND-LEGAL-001 e componente jurídico de PEND-LEGAL-002 validados formalmente para o release aplicável.
- [ ] Phase 18 autorizada separadamente e decisão de release registrada.

Não executar Phase 18 neste registro. RELEASE NOT READY permanece até autorização e avaliação próprias. [PENDs](../../09-management/pending-decisions.md), [riscos](../../09-management/risks.md) e [segurança](../../05-security/security-requirements.md) preservam seus estados; este checklist não substitui essas fontes.
