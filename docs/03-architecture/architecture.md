# Space Fit — Arquitetura do Backend

> **Classificação documental:** CANONICAL para as diretrizes arquiteturais gerais. Trechos ligados a Order, entrega, Refund e pós-venda que contrariem a baseline decidida devem ser lidos como CONFLICTING e acompanhados em [`conflicts.md`](../09-management/conflicts.md). Requisitos e ADRs aceitos prevalecem para o comportamento-alvo; código, migrations e testes continuam sendo a evidência do comportamento implementado.

## 1. Propósito

Este documento é a visão arquitetural principal do backend Space Fit. Ele define limites, decisões e regras que todos os módulos devem seguir. Detalhes de domínio ficam nos documentos `TECHNICAL.md` de cada módulo; tarefas executáveis ficam nos respectivos `TASKS.md`.

O Space Fit atende e-commerce e operação de loja física em uma única aplicação, priorizando simplicidade operacional, segurança, consistência de estoque, baixo acoplamento e evolução incremental.

## 2. Stack oficial

| Área | Tecnologia/decisão |
|---|---|
| Linguagem | Java 21 |
| Aplicação | Spring Boot |
| Modularização | Spring Modulith |
| Segurança | Spring Security |
| Persistência | Spring Data JPA |
| Validação | Bean Validation |
| Banco | PostgreSQL |
| Migrations | Flyway |
| Build | Maven |
| Boilerplate | Lombok, usado com cautela em entidades |
| Contêineres | Docker e Docker Compose |
| Mensageria externa permitida | AWS SNS e AWS SQS, exclusivamente |
| Datas | `java.time` (`Instant`, `LocalDate`, `LocalDateTime` quando semanticamente correto) |
| Dinheiro | `BigDecimal`; `double` e `float` são proibidos |

O desenho da aplicação permanece independente da plataforma, mas a implantação
inicial de produção na AWS, seus limites e o orçamento estão definidos em
[`production-architecture.md`](../07-infrastructure/production-architecture.md). Recursos ainda não
provisionados não devem ser pressupostos pelo código fora dos adapters e profiles
explicitamente documentados.

## 3. Estilo arquitetural

### 3.1 Decisão

O backend é obrigatoriamente um **monólito modular**. Todos os módulos rodam na mesma JVM, são empacotados no mesmo artefato Spring Boot e usam a mesma instância PostgreSQL. Não serão criados microserviços.

### 3.2 Justificativa

- o domínio e a equipe ainda estão em formação;
- transações de checkout e estoque se beneficiam de um único banco;
- deploy, observabilidade e testes permanecem simples;
- fronteiras de módulo reduzem acoplamento sem o custo distribuído;
- Spring Modulith torna dependências e eventos verificáveis;
- módulos podem evoluir internamente sem contratos de rede prematuros.

### 3.3 Diagrama de contexto

```plantuml
@startuml
title Space Fit - Contexto do Backend

actor Customer
actor Owner

rectangle "SPACE FIT\nSpring Boot Modular Monolith" as App {
  component Catalog
  component Identity
  component CustomerModule as CustomerM
  component Cart
  component Order
  component Payment
  component Sales
  component Reporting
  component Notification
}

database "PostgreSQL" as DB
cloud "AWS SNS" as SNS
queue "AWS SQS" as SQS
rectangle "WhatsApp\n(redirecionamento por URL no MVP)" as WA

Customer --> App : REST /api/v1
Owner --> App : REST /api/v1/admin
App --> DB
App --> SNS : eventos externos selecionados
SNS --> SQS : subscriptions
SQS --> App : consumers idempotentes
App --> WA : prepara link/mensagem\nsem chamar API oficial
@enduml
```

### 3.4 Diagrama de módulos

```plantuml
@startuml
title Space Fit - Monólito Modular

package "com.spacefit" {
  [catalog]
  [identity]
  [customer]
  [cart]
  [order]
  [payment]
  [sales]
  [reporting]
  [notification]
  [shared]
}

[identity] --> [customer] : criação de conta comercial
[cart] --> [catalog] : consulta produto/preço
[order] --> [customer] : cliente/endereço
[order] --> [cart] : obter e concluir carrinho
[order] --> [catalog] : validar, reservar, consumir/liberar
[order] --> [payment] : criar pagamento pendente
[sales] --> [catalog] : localizar/baixar estoque
[sales] --> [payment] : registrar/processar pagamento
[reporting] --> [catalog] : consulta atual de estoque baixo

[catalog] ..> [shared]
[identity] ..> [shared]
[customer] ..> [shared]
[cart] ..> [shared]
[order] ..> [shared]
[payment] ..> [shared]
[sales] ..> [shared]
[reporting] ..> [shared]
[notification] ..> [shared]
@enduml
```

Setas representam dependências de compilação síncronas permitidas. Consumo por mensagem externa não cria acesso ao código interno do publisher.

## 4. Módulos

```text
com.spacefit
├── catalog
├── identity
├── customer
├── cart
├── order
├── payment
├── sales
├── reporting
├── notification
└── shared
```

- `catalog`: categorias, produtos, variantes, imagens, etiquetas, estoque, reservas e movimentos.
- `identity`: credenciais, sessões, roles, permissions e auditoria administrativa.
- `customer`: perfil comercial e endereços do cliente.
- `cart`: carrinho autenticado e itens ainda não reservados.
- `order`: checkout, pedido online, snapshots, ticket, entrega e retirada.
- `payment`: pagamentos desacoplados por provider; o MVP exige Mercado Pago real para checkout de Order, sujeito aos gates de validação e release. Fake permanece para testes/ambientes isolados e CounterSale.
- `sales`: venda presencial/balcão sem checkout, incluindo correção e exclusão lógica exclusivas desse canal.
- `reporting`: projeções gerenciais, dashboard e relatórios básicos.
- `notification`: preparação de WhatsApp e envio assíncrono de recibos/alertas por e-mail à loja.
- `shared`: contratos técnicos realmente transversais; não contém domínio de negócio genérico.

Ownership, APIs e dependências completas estão em [`components.md`](./components.md).

## 5. Estrutura interna padrão

Cada módulo segue a estrutura conceitual:

```text
module/
├── domain/
├── application/
├── infrastructure/
└── api/
```

### `domain`

- entidades, aggregates e value objects;
- enums e máquina de estados;
- invariantes e serviços de domínio;
- exceptions sem conhecimento de HTTP;
- interfaces de repository somente quando forem linguagem do domínio.

### `application`

- casos de uso e orchestration;
- limites `@Transactional`;
- comandos, consultas e portas internas;
- autorização de caso de uso quando a regra não puder depender apenas da URL;
- publicação de eventos após mudanças válidas.

### `infrastructure`

- JPA, repositories Spring Data e queries;
- locks e detalhes PostgreSQL;
- adapters SNS/SQS;
- hashing, criptografia e providers externos;
- configurações internas.

### `api`

- REST controllers;
- request/response DTOs;
- Bean Validation de formato;
- mappers e documentação do contrato HTTP.

Controllers não acessam repositories e não implementam regras de domínio.

## 6. DDD pragmático

O projeto usa conceitos de DDD para clareza, não para multiplicar camadas vazias.

- aggregates protegem invariantes que precisam de consistência transacional;
- value objects são criados quando encapsulam validação/semântica real;
- IDs externos de outros módulos são armazenados como UUIDs, sem importar entidades;
- um aggregate não contém grafo JPA gigante nem coleções `EAGER`;
- serviços de domínio existem apenas para regras que não pertencem naturalmente a uma entidade;
- repositories são internos e orientados aos aggregates/casos de uso;
- DTO, entidade JPA e evento são conceitos diferentes.

Lombok não deve usar `@Data` em entidades JPA. `equals`, `hashCode` e `toString` não percorrem relacionamentos lazy.

## 7. Fronteiras com Spring Modulith

Cada package-base é um application module. Subpackages são internos por padrão. APIs públicas ficam:

- no package-base do módulo; ou
- em subpackage explicitamente anotado com `@NamedInterface`.

Eventos consumíveis por outro módulo ficam em named interface pública específica, sem expor entidades.

Regras obrigatórias:

1. Outro módulo nunca importa repository, entity ou service interno.
2. API pública retorna records/DTOs imutáveis, não entidades JPA.
3. Dependências permitidas são declaradas e verificadas.
4. `ApplicationModules.verify()` roda na suíte.
5. Cada módulo possui pelo menos um teste `@ApplicationModuleTest` relevante.
6. Não existe ciclo entre módulos.

Exemplo proibido:

```text
OrderService -> ProductRepository
```

Exemplo permitido:

```text
CheckoutService -> CatalogCheckoutApi -> Catalog application service
```

## 8. Comunicação entre módulos

### 8.1 Regra de escolha

| Necessidade | Mecanismo | Exemplo |
|---|---|---|
| Resposta imediata/invariante crítica | API Java pública síncrona | Checkout consulta preço e reserva estoque |
| Reação local pós-commit sem resposta imediata | Evento Spring Modulith | PaymentApproved aciona confirmação do pedido |
| Trabalho durável, eventual e isolável | SQS | chamada ao Mercado Pago, projeção de reporting e preparação de notification |
| Mesmo evento para consumidores independentes | SNS com subscriptions SQS | OrderConfirmed para Reporting e Notification |

Mensageria não substitui uma chamada Java simples. O custo de consistência eventual, duplicidade, retry e operação deve ser justificado.

### 8.2 Fluxo de checkout escolhido

O checkout usa orquestração no módulo Order:

1. autentica e identifica o Customer;
2. valida `cartItemIds` e obtém do Cart API um snapshot somente das linhas selecionadas;
3. valida Customer/endereço pelo Customer API;
4. consulta variantes, preços, custos e disponibilidade em lote somente para a seleção pelo Catalog API;
5. calcula valores no backend;
6. cria número e snapshot do Order;
7. reserva no Catalog somente o estoque selecionado, com locks em ordem determinística;
8. cria Payment `PENDING` pelo Payment API; Payment resolve o provider para o novo Order por um gate explícito de configuração e disponibilidade, persistindo a escolha;
9. converte a seleção: o Cart original CONVERTED retém somente itens comprados e os demais são copiados para um sucessor ACTIVE;
10. confirma a transação;
11. Fake pode ser processado por handler local pós-commit;
12. no Checkout Transparente, o frontend tokeniza/escolhe o método e solicita uma PaymentAttempt separada;
13. Payment persiste a tentativa `QUEUED` e a Outbox, retornando `202` sem chamar o Mercado Pago na request;
14. SNS/SQS aciona o worker, que chama a Orders API com idempotência;
15. PaymentApproved ou PaymentRejected conduz o restante de forma idempotente; webhook reconcilia o resultado definitivo.

Validação, criação do pedido, reserva, criação do pagamento pendente e divisão/conversão do
Cart participam da mesma transação PostgreSQL do monólito. Se qualquer etapa falhar, o checkout
inteiro é revertido; não sobra pedido inconsistente nem item desmarcado perdido. Cart não reserva
estoque e a seleção de checkbox não é persistida.

### 8.3 Limite síncrono e processamento SQS

Reserva e criação de Order/Payment exigem resposta imediata e permanecem na mesma transação PostgreSQL. A SQS não entra nessa transação. Ela começa depois que uma PaymentAttempt e sua Outbox são confirmadas, isolando latência, timeout e indisponibilidade da API externa. O cliente recebe `202 Accepted` e acompanha o estado pelo Order; Pix recebe QR Code quando o worker concluir a criação da cobrança.

Mensagens são at-least-once. `attemptId` é simultaneamente chave de deduplicação interna, `X-Idempotency-Key` e `external_reference` no Mercado Pago. DLQ é falha técnica e não autoriza rejeitar/cancelar o pedido. O webhook pode vencer corrida com o worker e sempre reconcilia pela Orders API antes de mudar estado.

## 9. Eventos e consistência

- Eventos representam fatos no passado: `PaymentApproved`, não `ApprovePayment`.
- O aggregate muda estado antes da publicação.
- Eventos internos relevantes usam Event Publication Registry do Spring Modulith.
- Listeners críticos são idempotentes e transacionais.
- Falha de listener não desfaz a transação original já confirmada; a publicação fica incompleta para retry.
- Externalização para SNS ocorre somente após commit.
- Mensagens SQS são at-least-once; duplicidade é esperada.
- O consumidor registra `eventId` em tabela própria na mesma transação da projeção.
- Não há garantia global de ordenação em Standard Queue; `aggregateId`, `version` e estado atual protegem contra evento obsoleto.

O envelope e catálogo ficam em [`events.md`](./events.md), e a operação de mensageria em [`messaging.md`](./messaging.md).

## 10. Transações e concorrência

### 10.1 Princípios

- `@Transactional` fica na camada application.
- Consultas usam `readOnly=true` quando apropriado.
- Chamadas de rede não permanecem dentro de transação longa.
- Locks são adquiridos em ordem determinística.
- Constraints de banco complementam, não substituem, as regras do domínio.

### 10.2 Estoque

Mutações carregam `Stock` com `PESSIMISTIC_WRITE`/`SELECT ... FOR UPDATE`. Em pedido com múltiplas variantes, IDs são ordenados antes dos locks para evitar deadlock. Disponibilidade é reavaliada depois do lock.

```text
availableQuantity = quantity - reservedQuantity
```

Reserva é rastreada por referência de negócio. Confirmação consome a reserva uma vez; rejeição/cancelamento libera uma vez.

### 10.3 Optimistic locking

Aggregates administrativos com edição concorrente, como Product e Customer, podem usar `@Version` quando conflito silencioso seria prejudicial. A API converte conflito em `409`. Estoque usa lock pessimista por ser uma disputa direta de saldo.

## 11. Persistência

- PostgreSQL é a única base suportada.
- Cada módulo possui schema/tabelas próprias.
- FKs são usadas dentro do mesmo módulo.
- Referências entre módulos são UUIDs sem FK cross-schema; a API pública valida existência.
- Flyway é a fonte de verdade.
- Hibernate usa `ddl-auto=validate`.
- `create`, `create-drop` e `update` são proibidos em produção.
- IDs internos são UUID.
- números públicos usam sequences próprias e formato amigável.
- dinheiro usa `NUMERIC(19,2)` e `BigDecimal`.
- timestamps de fatos usam `TIMESTAMPTZ`/`Instant`.
- snapshots preservam preço/custo/endereço históricos.

Detalhes estão em [`data-model.md`](./data-model.md).

## 12. Segurança

Segurança é aplicada no backend por três camadas:

1. `SecurityFilterChain` protege rotas e autenticação;
2. `@PreAuthorize`/authorities protegem casos de uso críticos;
3. queries e regras aplicam ownership (`customerId` do principal, nunca do request).

- Cadastro público sempre cria role CUSTOMER.
- DTO público nunca aceita role, permission, cost, profit, stock ou status interno.
- `/api/v1/admin/**` exige authorities administrativas.
- Ocultar botão no frontend não concede proteção.
- 401 significa não autenticado; 403 significa autenticado sem autorização.
- PickupCode é criptografado, não é logado e possui proteção de tentativas.
- Operações administrativas críticas geram AuditLog.

Veja [`security-architecture.md`](../05-security/security-architecture.md).

## 13. API REST

- versão `/api/v1`;
- recursos públicos sob rotas de catálogo/auth;
- recursos do CUSTOMER autenticado sob `/api/v1/...` com ownership;
- administração sob `/api/v1/admin/...`;
- JSON e DTOs específicos;
- entidades JPA nunca são serializadas;
- `201` em criação, `204` quando não há corpo, `409` em conflito de estado/concorrência;
- paginação usa contrato estável, não serialização interna de `Page`;
- correlation ID entra/retorna por `X-Correlation-Id`.

O frontend nunca envia preço confiável. Requests de item contêm `productVariantId` e `quantity`; o backend resolve preço, custo e disponibilidade.

## 14. Tratamento de erros

Um `@RestControllerAdvice` transversal mapeia exceptions sem expor SQL/stack trace:

```json
{
  "timestamp": "2026-09-01T17:00:00Z",
  "status": 404,
  "error": "PRODUCT_NOT_FOUND",
  "message": "Product not found",
  "path": "/api/v1/products/10",
  "correlationId": "d2f4440b-a010-40c2-9f4d-a047988f8ff5",
  "fieldErrors": []
}
```

| Status | Uso |
|---:|---|
| 400 | JSON/formato/Bean Validation inválido |
| 401 | credencial ausente/inválida |
| 403 | falta de authority ou ownership |
| 404 | recurso inexistente ou ocultado por ownership |
| 409 | estado, unicidade, estoque ou concorrência |
| 422 | regra semanticamente inválida quando não for conflito; usar com parcimônia |
| 500 | falha inesperada, detalhe apenas no log |

## 15. Auditoria e observabilidade

AuditLog registra ações administrativas de negócio, não substitui log técnico. Campos mínimos: actor userId, ação, tipo/ID do recurso, timestamp, correlationId e metadata allowlisted.

Nunca registrar:

- senha/hash;
- cookie/session ID;
- PickupCode ou chave de criptografia;
- payload completo de pagamento;
- dados pessoais desnecessários;
- credenciais AWS.

Logs estruturados incluem `correlationId`, `eventId`, `module` e identificador de recurso quando seguro. A escolha de plataforma de observabilidade está fora do escopo; CloudWatch não é pressuposto.

## 16. Docker

O artefato usa Dockerfile multi-stage com Java 21 e usuário não-root. Docker Compose inicia apenas:

- `spacefit-api`;
- `spacefit-db` (PostgreSQL).

Mensageria externa fica desabilitada no profile local; a outbox entrega aos handlers pelo transporte local. O profile AWS troca somente o transporte por SNS/SQS, preservando contratos e idempotência, sem dupla entrega.

O desenho anterior de Docker e execução local foi classificado como draft não implementado em [`local-development.md`](../../support/drafts/infrastructure/local-development.md).

## 17. Shared mínimo

Permitido em `shared`:

- `EventEnvelope` e metadados de correlation;
- abstração de `Clock`/tempo técnico;
- contrato comum de erro/paginação HTTP;
- contratos técnicos `CurrentActor` e `AuditApi`; Identity fornece a implementação e possui o AuditLog;
- tipos técnicos de idempotência/messaging, sem regras de negócio.

Proibido:

- `BaseService`, `GenericRepository` ou `Utils` genéricos;
- entidades de Product, User, Order ou Payment;
- enum de status compartilhado entre domínios;
- DTO “universal”;
- regras de preço/estoque;
- mover código para shared apenas para resolver ciclo.

## 18. Ordem de implementação

1. Foundation/Architecture: dependências, schemas, erro, correlation, segurança-base, Modulith e Docker.
2. Catalog: produto, variante, estoque, movimento, reserva e etiqueta.
3. Identity: usuário, sessão, roles, permissions e audit.
4. Customer: perfil/endereço e integração de cadastro.
5. Cart: carrinho autenticado e integração com catálogo.
6. Order: aggregate, snapshots, fulfillment, ticket e checkout até pagamento pendente.
7. Payment: core, PaymentAttempt, provider Fake e Checkout Transparente/Orders API opcional.
8. Checkout completo: confirmação/rejeição, consumo/liberação e testes concorrentes.
9. Notification: WhatsApp preparado e e-mails operacionais idempotentes para compra confirmada/estoque baixo.
10. Sales/POS: venda balcão sem checkout, baixa de estoque e correções/exclusões compensadas.
11. Reporting: projeções, dashboard, faturamento, custo e lucro estimado.
12. SNS/SQS em profile AWS: externalização, fila payment-processing, demais filas, DLQs e testes de contrato.

O ajuste em relação à ordem sugerida é separar a fundação do transporte AWS: primeiro o comportamento correto funciona localmente; depois o adapter externo é habilitado sem alterar regras de domínio.

## 19. Decisões registradas

| Decisão | Alternativas | Escolha/justificativa |
|---|---|---|
| Deploy | microserviços ou monólito | Monólito modular; menor custo e transação local |
| Checkout | core assíncrono ou síncrono | Reserva/criação síncronas; tentativa do provider assíncrona via SQS e acompanhada por polling |
| Eventos locais | listener simples ou registry | Spring Modulith Event Publication Registry para retry pós-commit |
| AWS | tudo por fila ou uso seletivo | SNS/SQS em fluxos eventuais justificados; Payment usa fila própria para isolar chamada externa |
| Online/POS | Order único ou aggregates separados | Order online e CounterSale separado; lifecycles distintos, serviços centrais reutilizados |
| Autenticação | JWT ou sessão | Sessão server-side Spring Security no MVP; logout/revogação simples e menor superfície |
| Estoque | saldo no Product ou Variant | sempre por ProductVariant |
| Reservation | apenas contador ou referência | contador + StockReservation por referência para idempotência |
| Imagem | storage próprio ou URL | somente URL; S3 não permitido |
| Pagamento | Order acoplado ou provider | PaymentProvider; Fake padrão, Checkout Transparente via Orders API, PaymentAttempt e SQS |
| Banco | schema único informal ou ownership | schema/tabelas por módulo, sem FK cross-module |

## 20. Cenários obrigatórios de aceitação

Estes cenários atravessam módulos e devem existir como testes automatizados de segurança, integração ou concorrência, conforme o caso:

- [ ] `CUSTOMER` tenta cadastrar produto e recebe `403 Forbidden`.
- [ ] `CUSTOMER` tenta alterar estoque e recebe `403 Forbidden`.
- [ ] `CUSTOMER` tenta acessar o dashboard administrativo e recebe `403 Forbidden`.
- [ ] Customer A tenta acessar um Order pertencente ao Customer B e a operação é bloqueada sem revelar dados do pedido.
- [ ] Cadastro público tenta enviar `role = OWNER`; o campo não é aceito e a conta, quando válida, nasce exclusivamente como `CUSTOMER`.
- [ ] Cliente manipula preço no carrinho ou checkout; o backend ignora valores externos e utiliza o preço oficial do Catalog.
- [ ] Duas compras disputam a última unidade da mesma variante; apenas uma reserva é confirmada e o estoque não fica negativo.
- [ ] Pagamento recusado ou cancelado libera a reserva de estoque exatamente uma vez.
- [ ] `PaymentApprovedEvent` duplicado não confirma pedido nem consome estoque duas vezes.
- [ ] PickupCode incorreto não conclui a retirada e contabiliza a tentativa conforme a política de proteção.
- [ ] PickupCode correto conclui a retirada, invalida o código e registra auditoria.
- [ ] PickupCode já utilizado é rejeitado.
- [ ] `OWNER` ajusta estoque com sucesso e a operação gera `StockMovement` e `AuditLog` correlacionados.

## 21. Definition of Done global

- [ ] Código compila com Java 21 e build Maven reproduzível.
- [ ] Migrations Flyway criam/atualizam banco vazio e banco da versão anterior.
- [ ] Hibernate valida o schema sem criá-lo.
- [ ] Testes unitários, integração, controller, repository, segurança e concorrência passam.
- [ ] `ApplicationModules.verify()` e testes Modulith passam.
- [ ] Nenhum módulo acessa repository/entity interno de outro.
- [ ] Endpoints possuem autenticação, permission e ownership corretos.
- [ ] DTOs não expõem entidades nem aceitam mass assignment.
- [ ] Controllers não contêm regras de negócio.
- [ ] Operações críticas são transacionais e auditáveis.
- [ ] Consumidores/event handlers são idempotentes.
- [ ] Falhas e duplicidades de pagamento/estoque são cobertas por testes.
- [ ] Docker build funciona.
- [ ] `docker compose up -d --build` inicia API e PostgreSQL no profile local.
- [ ] Nenhuma credencial ou `.env` real está versionada.
- [ ] Apenas SNS/SQS são usados quando AWS estiver habilitada.
- [ ] Documentação e decisões permanecem coerentes com o código entregue.

## Coordenação multiagregado decidida em 2026-10-27

[Política canônica](../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md): Order → Return → Payment → Refund → RefundAttempt → Stock, somente recursos necessários, IDs ordenados, releitura/autorização/invariantes após lock. Nenhum provider sob lock; rollback integral e retry transitório limitado/seguro. Aplicável igualmente a HTTP, webhook, consumers, workers e reconciliação. Decisão não afirma migração global de todos os caminhos atuais.
