# Owner decision — Ingresso HTTPS restrito e autenticado de staging

## Estado e fonte

**DECIDED PARCIALMENTE pelo owner em 2026-11-06.** Na entrevista de `PEND-INFRA-001`, o owner respondeu explicitamente **“HTTPS restrito e autenticado (recomendado)”**, preservando Lightsail e Cloudflare já decididos na [baseline de infraestrutura](../../07-infrastructure/production-architecture.md). A escolha trata somente o ingresso de staging; não autoriza gastos, provisionamento ou deploy.

## Regras aprovadas

- Origem HTTPS restrita a Cloudflare, com hostname/TLS válidos e vínculo verificável à zona/ambiente autorizado.
- Bloquear bypass direto à origem e portas alternativas do backend, tanto por IPv4 quanto por IPv6.
- Confiar no IP encaminhado somente depois de validar o ingresso autorizado; um header isolado não estabelece confiança.
- Allowlist de endereços Cloudflare ou AOP global com certificado compartilhado, isoladamente, não identificam nossa conta/zona e não bastam para a garantia exigida.

Cloudflare Tunnel foi uma alternativa apresentada, **não escolhida para este ingresso**. Esta decisão não seleciona silenciosamente o mecanismo concreto de autenticação de origem — certificado dedicado, segredo ou outro —, nem escolhe Caddy/Nginx, conta, domínio, host ou credenciais.

## Pendências e efeito no planejamento

`PEND-INFRA-001` continua **PENDING — ingresso decidido parcialmente**. Permanecem conta(s), hostnames, acessos, isolamento concreto, mecanismo/configuração da autenticação da origem e autorização de provisionamento. Nenhum desses elementos é inferido da topologia já aprovada ou da presente resposta.

`INFRASTRUCTURE-READINESS-001` permanece READY WITH OPEN DEPENDENCIES, sem AC/DoD concluídos automaticamente. `002–005` conservam os HARDs de decisão completa, acesso autorizado, provisionamento/configuração e validação correspondentes. Não há nova Sprint, recurso provisionado, conta autenticada ou ambiente validado demonstrado por este registro. **RELEASE NOT READY.**

Validação futura deve comprovar vínculo à zona/ambiente correto, rejeição de bypass e ingressos não autorizados em ambas as famílias de IP, ausência de portas alternativas expostas e confiança correta no IP encaminhado. Essas verificações não foram executadas nesta consolidação documental.

## Orientação posterior — identificação concreta adiada, 2026-11-06

Ao ser solicitado a identificar perfil/conta AWS e hostname/zona Cloudflare de staging, o owner respondeu explicitamente **“A gente vai fazer isso so no final”**.

Essa resposta adia a identificação desses dados concretos e eventual provisionamento para a etapa final indicada pelo owner. Não escolhe conta, perfil, domínio/hostname, zona ou credenciais; não fecha `PEND-INFRA-001`, não autoriza gastos/deploy nem dispensa autenticação da origem, isolamento ou validações de segurança.

Não repetir a solicitação desses dados enquanto a implementação local estiver em curso, salvo necessidade técnica concreta inevitável, que deve ser apresentada com evidência e impacto. Desenvolvimento local continua somente no escopo já autorizado; o adiamento não aprova genericamente mudanças de dependências, AC/DoD ou status de Tasks.

**Retomada:** na etapa final, ou diante daquela necessidade inevitável demonstrada, obter identificação autorizada de conta/hostname/zona/acessos, concluir isolamento e mecanismo de autenticação, obter a autorização aplicável para ações externas e executar as validações de ambiente/deployment. HTTPS restrito/autenticado, stack aprovada e todos os gates permanecem; nenhum ambiente é considerado pronto por esse adiamento.

## Fundamentação oficial da entrevista

Fontes primárias consultadas pelo AGENT-06 na preparação e conferidas na consolidação em 2026-11-06:

- [Cloudflare — Global Authenticated Origin Pulls](https://developers.cloudflare.com/ssl/origin-configuration/authenticated-origin-pull/set-up/global/): o certificado global é compartilhado entre contas; demonstra origem na rede Cloudflare, sem exclusividade da conta. Isso fundamenta a insuficiência de AOP global isolado, sem escolher sua alternativa concreta.
- [Cloudflare — Full (strict)](https://developers.cloudflare.com/ssl/origin-configuration/ssl-modes/full-strict/): valida certificado de origem vigente, emissor confiável aplicável e correspondência do hostname. Validação TLS do servidor não substitui o vínculo de ingresso exigido acima.
- [AWS — Firewalls do Lightsail](https://docs.aws.amazon.com/lightsail/latest/userguide/understanding-firewall-and-port-mappings-in-amazon-lightsail.html): IPv4 e IPv6 possuem firewalls independentes; as regras públicas não governam o tráfego por IP privado. A configuração/isolamento real ainda precisa de validação.
- [Cloudflare — Protect your origin](https://developers.cloudflare.com/fundamentals/security/protect-your-origin-server/): distingue controles de origem e restrição por rede; sua existência na documentação não comprova configuração do projeto.

## Relações

[PENDs](../pending-decisions.md), [Infra001](../implementation/epics/EPIC-INFRASTRUCTURE-READINESS/tasks/TASK-INFRASTRUCTURE-READINESS-001-resolve-staging-platform-decision.md), [Epic Infrastructure Readiness](../implementation/epics/EPIC-INFRASTRUCTURE-READINESS/overview.md), NFR-005/009/010/013 e ADR-007. Demais decisões, gates e riscos permanecem nos próprios registros.
