# Requisitos de segurança e gates de liberação

## SEC-WO-001 — Validação de segurança de Cancellation, Return e Refund

- **Estado:** OPEN
- **Impacto na liberação:** BLOQUEIA a entrada em produção dos fluxos capazes de produzir Refund.
- **Não bloqueia:** consolidação documental, implementação, staging isolado ou apresentação ao cliente.

### Entregáveis obrigatórios

1. threat model cobrindo cliente → pedido → cancelamento/Return → pagamento/provedor/webhook → Refund → estoque → notificação → auditoria;
2. ativos, atores, fronteiras de confiança, cenários de abuso, controles e riscos residuais;
3. revisão explícita de IDOR/BOLA, manipulação de parâmetros, mass assignment, elevação de privilégio, Refund duplicado/over-refund, replay, races, webhooks falsos/duplicados/fora de ordem, falhas parciais, secrets e logs sensíveis;
4. testes determinísticos unitários, de integração, persistência, concorrência e idempotência;
5. testes com mock/sandbox do provedor somente em ambientes autorizados;
6. evidências de reconciliação, crash/restart e fault injection;
7. rastreabilidade `AMEAÇA → REQUISITO DE SEGURANÇA → CONTROLE → TESTE → RESULTADO DA EXECUÇÃO → RISCO RESIDUAL`;
8. evidências do gate de liberação para toda invariante crítica.

### Release blockers explícitos

- Refund duplicado ou restituição externa duplicada;
- over-refund sob concorrência real;
- autoridade do cliente sobre valor, Payment ou identidade do provedor;
- IDOR/BOLA em Cancellation, Return ou dados/ações de Refund;
- retry cego após timeout ou resultado ambíguo;
- falso negativo de reconciliação (`RISK-FIN-006`);
- obrigação financeira perdida após crash/restart;
- webhook inválido ou falsificado alterando estado financeiro;
- Completion prematuro;
- compensação ou reintegração de estoque duplicada;
- incapacidade de reconciliar estado local com o provedor.

## SEC-IDENT-001 — Threat model da recuperação de senha

- **Estado:** OBRIGATÓRIO ANTES DE A IMPLEMENTAÇÃO SER CONSIDERADA PRONTA PARA PRODUÇÃO

O inventário e a matriz de ameaças de endpoints públicos estão em [Threat model dos endpoints públicos de Identity](identity-public-endpoint-threat-model.md). Esse artefato modela controles, owners de capability, evidência esperada e risco residual; não satisfaz sozinho este gate, pois implementação e evidência de execução permanecem necessárias.

O desenho deve analisar pelo menos:

- enumeração de contas por conteúdo, status, tempo de resposta ou efeitos colaterais da entrega;
- entropia do código, força bruta, adivinhação online e abuso distribuído;
- representação segura em repouso e comparação segura/constante;
- replay, envio duplo, validação concorrente e reutilização do código;
- reenvio/emissão concorrente e invalidação de processos anteriores;
- esgotamento de tentativas e rate limiting entre múltiplas instâncias da aplicação;
- comprometimento do e-mail, entrega atrasada e risco de destinatário incorreto;
- CSRF quando aplicável, fixation e manutenção de sessões após reset;
- bypass da política de senha e mass assignment;
- vazamento de código, senha, e-mail ou estado de recuperação em auditoria/logs;
- race entre validação bem-sucedida, troca da senha e outro validador;
- abuso de caminhos de suporte ou administrativos.

### Controles obrigatórios

- geração criptograficamente segura do código;
- processo server-side de curta duração e uso único;
- ausência de persistência do código em texto puro quando isso puder ser evitado;
- resposta pública genérica e comportamento observável consistente;
- contadores de tentativa persistentes e expiração server-side;
- limitação de solicitação, reenvio e validação;
- consumo atômico junto da substituição da senha;
- invalidação de códigos de recuperação substituídos conforme a política desenhada;
- auditoria sanitizada e eventos de segurança estruturados;
- aplicação da política de senha vigente;
- decisão e evidências de teste para revogação das sessões ativas.

### Parâmetros intencionalmente pendentes

Quantidade de dígitos/alfabeto, duração da expiração, limite de tentativas, intervalo de reenvio e thresholds de rate limiting não estão decididos. Eles exigem justificativa de segurança, avaliação de usabilidade e testes; valores não devem ser copiados arbitrariamente do desenho obsoleto de pickup-code.

## Restrições de ambiente

Testes adversariais e de integração com o provedor devem ocorrer somente localmente, em infraestrutura isolada, mocks ou sandbox oficial explicitamente autorizado para este projeto. Produção e transações reais de terceiros estão excluídas.
