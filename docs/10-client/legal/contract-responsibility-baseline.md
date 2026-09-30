# SPACE-FIT — Baseline de Cláusulas e Responsabilidades Contratuais

**Este documento não é o contrato definitivo e não substitui validação jurídica.**

## Estado e fonte

DECIDED pelo owner em 2026-09-30. [Registro canônico da decisão](../../09-management/decisions/owner-legal-engineering-decision-2026-09-30.md). Regras funcionais pseudo-validadas para engenharia, demonstração e homologação; validação jurídica definitiva continua release gate. Este documento registra o que foi decidido, não afirma aprovação jurídica.

## Natureza e pagamentos

SpaceFit fornece/configura software e integração técnica diretamente para o lojista. A conta usada no provedor de pagamento pertence ao próprio lojista. Valores das vendas não transitam por SpaceFit, VByte ou conta pessoal do desenvolvedor; não são custodiados, recebidos para repasse nem intermediados financeiramente pela SpaceFit no modelo atual. Backend permanece autoridade para valor, beneficiário e estados financeiros. Não autoriza movimentar contas reais nesta execução.

## Chargebacks, contestações e suporte técnico

Chargebacks e contestações comerciais das vendas são tratados na operação financeira/comercial do lojista com consumidor, provedor, banco/emissor e bandeira aplicáveis. O fornecimento do software não implica assunção do prejuízo comercial pela SpaceFit. Suporte pode fornecer paymentId/orderId, timestamps, histórico, estados do provedor, webhooks, evidências de entrega, rastreabilidade e conciliação, respeitando autorização/privacidade. Isso não declara implementadas capacidades futuras nem cria novas Tasks.

## Logística e defeito próprio do software

SpaceFit não executa entrega física. Lojista e/ou operador logístico contratado executam a entrega conforme o caso; software pode registrar status, tracking, timestamps, confirmações/evidências/comprovantes conforme capacidades aprovadas. Responsabilidade operacional física não é atribuída automaticamente ao fornecedor do software. Responsabilidade por defeito diretamente atribuível ao próprio software é questão distinta, a tratar no contrato, sem afastar direitos legalmente indisponíveis.

## Baseline funcional para homologação

[Requisitos](../../02-requirements/functional-requirements.md) e [regras de negócio](../../02-requirements/business-rules.md) permanecem canônicos; DECIDED não significa IMPLEMENTED:

| Tema | Baseline preservada |
| --- | --- |
| Cancelamento pré-envio | Cliente cancela pedido inteiro em IN_PREPARATION sem aprovação manual; cancel × ship: primeiro commit válido vence |
| Pós-envio | Return, Exchange, Refund ou fluxo excepcional aplicável após SHIPPED |
| Arrependimento | Solicitação pelo sistema; sete dias corridos após entrega confirmada; entrega ausente/contestada/inadequada leva à análise operacional |
| Troca | Loja autoriza substituição equivalente após recebimento/inspeção; sem diferença de preço automatizada no MVP |
| Refund | Valores históricos; recebimento→inspeção→refund nos fluxos de devolução atualmente definidos |
| Entrega | Condições/eventual custo combinados diretamente com a loja no modelo aprovado; custo externo não automatizado |
| Aviso/aceite | Checkout apresenta informação e registra versão/instante server-side; texto provisório de homologação versionável pode ser substituído preservando evidência histórica |
| Exceções | Contato com a loja, registro e auditoria; não inventar resolução de casos ambíguos |

Cliente pode solicitar mudanças na homologação; tratar posteriormente como decisão/requisito/impacto/implementação rastreáveis. Não antecipar escopo nem alterar as regras silenciosamente.

## Cláusulas obrigatórias no futuro instrumento contratual

Licenciamento, fornecimento, prestação de serviços ou instrumento equivalente deverá explicitar:

1. SpaceFit fornece software e integração técnica.
2. Conta de pagamento pertence ao lojista.
3. Dinheiro das vendas não transita por SpaceFit/VByte/desenvolvedor.
4. SpaceFit não custodia valores das vendas.
5. Chargebacks/contestações comerciais são tratados na operação do lojista e participantes financeiros aplicáveis; fornecimento do software não assume automaticamente seu prejuízo.
6. SpaceFit não executa logística física.
7. Lojista/operador logístico executam e respondem operacionalmente pela entrega conforme o caso.
8. Defeito diretamente atribuível ao software é tratado separadamente.
9. Nenhuma cláusula é tentativa de afastar direitos legalmente indisponíveis.

Redação/validação profissional permanece PENDING / RELEASE GATE. [Registro de atenção](owner-legal-attention-register.md) acompanha o que revisar antes da operação definitiva. PEND-LEGAL-001 não bloqueia engenharia; PEND-LEGAL-002 tem negócio DECIDED e redação jurídica PENDING. Nenhum deles autoriza release.
