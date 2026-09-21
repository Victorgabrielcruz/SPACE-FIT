# Phase 7 — Relatório de consolidação das decisões

> **Classificação documental:** ASSESSMENT / HISTORICAL. Este relatório registra o resultado da Phase 7; as fontes canônicas atuais são os requisitos, regras de negócio, ADRs, decisões pendentes e conflitos referenciados por ele.

## Resultado

A Phase 6 está encerrada e suas decisões aprovadas agora formam uma baseline estruturada. O novo requisito de recuperação de senha foi incluído sem inventar seus parâmetros de segurança. Nenhuma decisão adicional de produto é necessária antes da continuidade da organização documental e do desenho técnico.

## Artefatos produzidos

- registro consolidado das decisões da Phase 6;
- requisitos funcionais e não funcionais;
- regras de negócio e matriz inicial de rastreabilidade;
- sete ADRs aceitos com base em decisões explícitas da proprietária;
- requisitos de segurança com os gates da SEC-WO-001 e do threat model da recuperação de senha;
- registro de conflitos fundamentado no código-fonte, migrations e documentação existentes;
- visão inicial do MVP voltada ao cliente;
- registro explícito das decisões ainda dependentes de evidência.

## Avaliação da recuperação de senha

### Capacidade atual confirmada

- senhas usam `PasswordInput`, com validação entre 12 e 64 caracteres e representação textual protegida;
- valores persistidos de senha são hashes, e BCrypt com força 12 está configurado por `DelegatingPasswordEncoder`;
- sessões são mantidas server-side pelo Spring Session JDBC;
- `SessionPort.invalidateAllForPrincipal` e `SpringSessionAdapter` conseguem revogar todas as sessões de um principal identificado por e-mail.

### Lacuna confirmada

A documentação atual de Identity classifica explicitamente o reset de senha como funcionalidade futura/fora do escopo, e nenhum endpoint, processo ou persistência de código de recuperação foi encontrado.

### Conclusão consolidada

A funcionalidade está `DECIDED / NOT IMPLEMENTED`. Tamanho do código, expiração, tentativas, intervalo de reenvio e thresholds de rate limiting permanecem legitimamente pendentes. Revogar todas as sessões após reset bem-sucedido é a recomendação técnica de segurança suportada pela infraestrutura atual, mas a política formal permanece registrada como pendência técnica/de segurança, não como decisão inventada.

## Conflitos materiais identificados

1. a documentação de Order/pickup conflita com o ciclo simplificado de entrega;
2. o schema e o comportamento atuais de delivery fee no checkout/Payment conflitam com o acordo externo de entrega aprovado;
3. o modelo atual de Payment contém `REFUNDED` legado, enquanto a fonte de verdade aprovada são entidades Refund;
4. o ledger de estoque atual não possui `ONLINE_SALE_REVERSAL` e `EXCHANGE_FULFILLMENT`;
5. CancellationProcess, Return, Exchange, Refund, Allocations e selos de Completion não estão implementados;
6. recuperação de senha está ausente, e a documentação antiga a classifica como futura.

## Resumo das classificações

- **DECIDED:** baseline de negócio/produto registrada no catálogo de decisões e nos ADRs.
- **NOT IMPLEMENTED:** novas capacidades de Cancellation, Refund, Return, Exchange e recuperação de senha.
- **CONFLICTING:** delivery fee, ciclo de pickup, estado legado de Refund no Payment e documentos de escopo do reset de senha.
- **OPEN / RELEASE BLOCKER:** SEC-WO-001.
- **PENDING:** somente detalhes dependentes de evidência técnica, do provedor, operacional, de retenção ou jurídica.
- **POST-MVP:** retry automático, dashboard operacional, logística reversa, ajustes financeiros de Exchange e outras capacidades expressamente adiadas.

## Próxima fase segura

O repositório está preparado para a Phase 8 de organização da documentação. Arquivos conflitantes existentes deverão ser classificados ou movidos para support, ou atualizados com referências canônicas, depois da verificação das alterações do usuário e do histórico Git. A implementação da aplicação deve aguardar a fase apropriada e os desenhos detalhados relevantes; a produção de Refund continua condicionada à SEC-WO-001.
