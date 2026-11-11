# Space Fit — Arquitetura de Banco de Dados

> **Classificação documental:** CANONICAL para convenções de persistência; NEEDS REVIEW para o catálogo descritivo quando divergir das migrations atuais ou da baseline decidida. Flyway permanece a fonte de verdade estrutural.

## 1. Princípios

- PostgreSQL é o banco oficial.
- Flyway é a única fonte de verdade estrutural.
- Hibernate usa `ddl-auto=validate`.
- Cada módulo possui schema e migrations próprias.
- PKs são UUID, salvo sequences técnicas/números públicos.
- FKs existem dentro do módulo.
- IDs de outro módulo não recebem FK cross-schema.
- Dinheiro é `NUMERIC(19,2)`/`BigDecimal`.
- Timestamps de fato são `TIMESTAMPTZ`/`Instant`.
- Constraints protegem invariantes também contra concorrência/bypass.
- Nome de PK, FK, unique, check e index é explícito.

## 2. Schemas

| Schema | Módulo proprietário |
|---|---|
| `catalog` | Catalog |
| `storefront_content` | Storefront Content |
| `identity` | Identity |
| `customer` | Customer |
| `cart` | Cart |
| `orders` | Order |
| `payment` | Payment |
| `sales` | Sales |
| `reporting` | Reporting |
| `notification` | Notification |
| `shared` | infraestrutura técnica mínima/registry |

`order` não é usado como nome de schema/tabela por conflito semântico/reserved words; o módulo Java continua `order`.

## 3. IDs e números públicos

### UUID

- entities usam UUID;
- geração pode ocorrer no Java ou `gen_random_uuid()`, mas deve ser consistente;
- UUID não é número de pedido/etiqueta/venda;
- IDs são opacos na API.

### Números amigáveis

Sequences PostgreSQL separadas:

- `catalog.label_code_seq` → `SF-00001234` no contexto de etiqueta;
- `orders.order_number_seq` → `SF-00000128` no contexto de pedido;
- `sales.sale_number_seq` → `VD-00000128` (prefixo escolhido para distinguir venda balcão).

Lacunas após rollback são normais. Nunca usar `MAX()+1`, nunca reciclar número.

## 4. Referências entre módulos

Exemplo: `orders.customer_order.customer_id` guarda o UUID de Customer sem FK para `customer.customer`.

Justificativa:

- migration de Order não depende da ordem interna de Customer;
- ownership permanece explícito;
- evita joins/repositories cross-module como atalho;
- facilita evolução de schemas.

O application service valida a referência pela API pública antes de persistir. Snapshots preservam informação histórica. Jobs de reconciliação podem detectar referências órfãs sem transformar isso no fluxo normal.

## 5. Estratégia Flyway

### Localizações

```text
src/main/resources/db/migration/foundation
src/main/resources/db/migration/catalog
src/main/resources/db/migration/storefront-content
src/main/resources/db/migration/identity
src/main/resources/db/migration/customer
src/main/resources/db/migration/cart
src/main/resources/db/migration/order
src/main/resources/db/migration/payment
src/main/resources/db/migration/sales
src/main/resources/db/migration/reporting
src/main/resources/db/migration/notification
```

Todas são configuradas no Flyway. Versões são globalmente únicas, mesmo em diretórios distintos.

### Nome

Usar timestamp UTC e módulo:

```text
V202609010900__foundation_create_schemas.sql
V202609010910__catalog_create_core_tables.sql
V202609010920__identity_create_security_tables.sql
```

- nunca editar migration já aplicada;
- correção recebe nova migration;
- repeatable migration somente para views/functions realmente repeatable;
- seed de roles/permissions usa migration versionada e idempotência controlada;
- senha/OWNER não entram em migration.

### Validação

- CI executa migrations em PostgreSQL Testcontainers vazio;
- teste de upgrade parte da versão anterior relevante;
- application inicia com `ddl-auto=validate`;
- migrations não dependem de H2;
- schema history fica em local técnico definido e protegido.

## 6. Catálogo de tabelas

### 6.1 Catalog

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `catalog.category` | id, name, description, image_url, image_alt, parent_id, active, created_at, updated_at | PK; self-FK RESTRICT; check self-parent/image metadata; unique sibling name case-insensitive; idx parent/active |
| `catalog.product` | id, category_id, name, description, brand, price, promotional_price, active, featured, version, created_at, updated_at | FK category; checks money; idx category/status/name; índice parcial `(created_at DESC, id ASC) WHERE active`; optimistic version |
| `catalog.product_variant` | id, product_id, sku, color, size, barcode, cost, price, active, version | FK product; unique sku; unique barcode quando não nulo; checks money; idx product/status |
| `catalog.product_image` | id, product_id, url, position, is_primary | FK product; unique product/position; partial unique primary; checks |
| `catalog.stock` | id, product_variant_id, quantity, reserved_quantity, minimum_stock, updated_at | unique FK variant; checks `>=0` e reserved<=quantity |
| `catalog.stock_reservation` | id, reference_type, reference_id, status, created_at, consumed_at, released_at | unique reference; status check; idx status/created |
| `catalog.stock_reservation_item` | id, reservation_id, product_variant_id, quantity | FK reservation; unique reservation/variant; check positive; idx variant |
| `catalog.stock_movement` | id, product_variant_id, type, quantity, previous_quantity, new_quantity, previous_reserved_quantity, new_reserved_quantity, reference_type, reference_id, reason, created_by, created_at | immutable; checks; idx variant/date, reference, type/date |
| `catalog.label` | id, code, barcode, product_variant_id, active, created_at | unique code/barcode/variant; FK variant |

Detalhes estão em `docs/catalog/TECHNICAL.md`.

### 6.2 Storefront Content

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `storefront_content.home_page_configuration` | id, logical_key, version, created_at/by, updated_at/by | singleton lógico por unique; optimistic version |
| `storefront_content.home_section` | id, home_page_id, type, title, enabled, position | FK interna; unique home/type e home/position; checks de tipo/posição |
| `storefront_content.storefront_media` | id, storage_id, original_file_name, content_type, size_bytes, width, height, sha256, created_at/by | storageId opaco e unique; checks de tipo, tamanho, dimensão e hash |
| `storefront_content.hero_banner` | conteúdo editorial, media IDs, link, janela/status, priority, focal point, version, audit | FKs somente para mídia interna; checks de publicação/link/focal point; índices público/admin |
| `storefront_content.musa_fit_feature` | conteúdo editorial, media IDs, link, janela/status, position, focal point, version, audit | FKs somente para mídia interna; checks e unique parcial de posição não arquivada; índices público/admin |
| `storefront_content.featured_category_slot` | id, home_page_id, category_id, position, created_at/by | FK interna apenas para Home; categoryId externo sem FK cross-schema; unique home/category e home/position |

A configuração estrutural singleton e suas quatro seções são o único seed. Não há conteúdo comercial demonstrativo.

### 6.3 Identity

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `identity.app_user` | id, email, password_hash, active, failed_login_attempts, locked_until, last_login_at, created_at, updated_at, version | unique lower(email); not blank; idx active/locked |
| `identity.role` | id, code, description, active | unique code |
| `identity.permission` | id, code, description | unique code |
| `identity.user_role` | user_id, role_id, assigned_at, assigned_by | composite PK/FKs internas |
| `identity.role_permission` | role_id, permission_id | composite PK/FKs internas |
| `identity.audit_log` | id, user_id, action, resource_type, resource_id, timestamp, correlation_id, metadata JSONB | append-only; idx actor/time, resource, action/time |
| `identity.spring_session` | campos exigidos pelo Spring Session | índices por expiry/principal; migration compatível com versão |
| `identity.spring_session_attributes` | session primary id, attribute name/bytes | FK session cascade conforme schema oficial |

`audit_log.user_id` pode referenciar app_user com política RESTRICT/SET NULL conforme retenção; usuário normalmente é desativado, não apagado.

### 6.4 Customer

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `customer.customer` | id, user_id, full_name, phone, active, created_at, updated_at, version | unique user_id externo; checks; idx active/name |
| `customer.address` | id, customer_id, label, recipient_name, postal_code, street, number, complement, neighborhood, city, state, country, is_primary, created_at, updated_at | FK customer; partial unique primary por customer; idx customer |

Endereço usa colunas explícitas para validação/consulta. Pedido faz snapshot; alteração posterior não muda histórico.

### 6.5 Cart

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `cart.cart` | id, customer_id, status, converted_order_id, created_at, updated_at, version | partial unique active por customer; status check; idx customer/status |
| `cart.cart_item` | id, cart_id, product_variant_id, quantity, created_at, updated_at | FK cart; unique cart/variant; check quantity>0; idx variant |

`customer_id`, `product_variant_id` e `converted_order_id` são IDs externos sem FKs cross-module.

### 6.6 Order

**Implementação atual (Sprint 4, Task 001):** `orders.checkout_order` e
`orders.checkout_order_item` são as tabelas Flyway existentes. A migration
`V202609281900__order_canonical_lifecycle.sql` adiciona `IN_PREPARATION`,
`SHIPPED`, `DELIVERED`, timestamps, IDs de ator e correlação por transição.
O evento Payment aprovado, sob lock da linha, grava `IN_PREPARATION` e
`payment_resolved_at`; o rejeitado grava `CANCELLED`. `PAID` e `CANCELLED`
anteriores são identificados por `legacy_lifecycle=true` e não recebem
timestamps/atores fabricados. Orders pendentes anteriores seguem o fluxo novo
quando seu Payment for resolvido. O histórico `PAID` fica legível, sem ser
reclassificado automaticamente como enviado ou entregue. O rollback de
aplicação exige binário compatível com os estados novos ou roll-forward;
reverter a migration destrutivamente não é seguro após novas transições.
Transições autorizadas de envio/entrega e projeções finais pertencem às
Tasks 002/005. A tabela de desenho abaixo permanece NEEDS REVIEW onde seus
nomes/colunas divergem das migrations executáveis.

**Finanças de entrega (Task 003):** a migration aditiva
`V202609282000__order_delivery_finance_compatibility.sql` mantém a coluna
`delivery_fee` e o `total` anteriores. Ela marca linhas com taxa positiva como
`legacy_delivery_fee=true` e exige taxa zero quando esse marcador é falso.
Novos checkouts não escrevem o marcador: persistem `delivery_fee=0.00` e
`total=subtotal` para `PICKUP` e `DELIVERY`; Payment recebe o mesmo total.
Linhas históricas não são reprecificadas. A constraint anterior
`total=subtotal+delivery_fee` permanece válida e protege ambos os formatos.
Rollback para binário que volta a cobrar taxa quebraria a nova constraint;
roll-forward ou binário compatível é necessário antes de reativar escrita.

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `orders.customer_order` | id, order_number, customer_id, payment_id, status, payment_status, fulfillment_type, subtotal, discount, delivery_fee, total, cost_total_snapshot, created_at, updated_at, completed_at, version | unique number/payment; checks money/status; idx customer/date,status/date |
| `orders.order_item` | id, order_id, product_variant_id, product_name, variant_description, sku, quantity, unit_price, total_price, unit_cost_snapshot | FK order; checks quantity/money; idx order/variant |
| `orders.delivery_address_snapshot` | id, order_id, recipient_name, postal_code, street, number, complement, neighborhood, city, state, country | unique FK order; somente DELIVERY |
| `orders.order_ticket` | id, order_id, ticket_number/version, issued_at | unique order; FK order |
| `orders.pickup_code` | id, order_id, ciphertext, iv, failed_attempts, locked_until, used_at, created_at | unique FK order; checks; dados sensíveis |

`order_number` é público. `payment_status` é snapshot operacional sincronizado por evento; Payment continua fonte do pagamento.

### 6.7 Payment

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `payment.payment` | id, reference_type, reference_id, provider, status, amount, currency, failure_code, created_at, updated_at, version | unique reference; checks amount/status; idx status/date |
| `payment.payment_attempt` | id, payment_id, client_request_id, method, status, external_order_id, external_payment_id, failure_code, provider_expires_at, created_at, updated_at, version | FK interna; unique payment/client request; partial unique external order; idx payment/status/date |
| `payment.provider_instruction` | attempt_id, ciphertext, iv, expires_at, created_at | unique FK attempt; ciphertext obrigatório; remoção após consumo/expiração |

Referência genérica suporta `ORDER` e `COUNTER_SALE` sem FK ou dependência de módulo. Uma Payment por referência pode possuir múltiplas PaymentAttempt. Token efêmero nunca entra em coluna plaintext, Outbox ou histórico permanente.

### 6.8 Sales

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `sales.counter_sale` | id, sale_number, actor_user_id, payment_id, status, subtotal, discount, total, cost_total_snapshot, payment_method, completed_at, created_at, updated_at, deleted_at, deletion_reason, version | unique number/payment; checks; idx date/status/actor; exclusão lógica |
| `sales.counter_sale_item` | id, sale_id, product_variant_id, product_name, variant_description, sku, quantity, unit_price, total_price, unit_cost_snapshot | FK sale; checks; idx sale/variant |

### 6.9 Reporting

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `reporting.sales_fact` | source_type, source_id, public_number, channel, status, business_date, revenue, cost, estimated_profit, items_count, aggregate_version, occurred_at, updated_at | unique source; checks money/status; idx date/channel/status |
| `reporting.sales_fact_item` | id, sales_fact_id, product_variant_id, product_name, sku, quantity, revenue, cost | FK fact; checks; idx variant/fact |
| `reporting.daily_sales_summary` | business_date, channel, revenue, cost, estimated_profit, sales_count, items_count, updated_at | PK date/channel; checks |
| `reporting.product_sales_summary` | product_variant_id, product_name, sku, quantity_sold, revenue, cost, updated_at | PK variant; idx quantity/revenue |
| `reporting.processed_message` | consumer_name, event_id, event_type, aggregate_id, processed_at | unique consumer/event; idx processed |
| `reporting.projection_checkpoint` | projection_name, status, last_event_at, rebuilt_at | PK name |

Projeções podem ser descartadas/reconstruídas por procedimento controlado. Não são fonte oficial de Order/Sale.

### 6.10 Notification

| Tabela | Colunas principais | Constraints/índices essenciais |
|---|---|---|
| `notification.prepared_notification` | id, event_id, type, channel, customer_id, reference_type, reference_id, template_version, content, status, created_at, updated_at | unique event/type/channel; idx customer/reference/status |
| `notification.processed_message` | consumer_name, event_id, event_type, aggregate_id, processed_at | unique consumer/event |
| `notification.email_delivery` | id, notification_id, recipient, status, attempt_count, provider_message_id, last_error_code, next_retry_at, sent_at, created_at, updated_at | unique notification; idx status/retry |

`content` preparado não inclui PickupCode. Telefone e e-mail operacional da loja são configuração, não tabelas obrigatórias. O registro de entrega permite idempotência/retry sem transformar Notification em fonte oficial da compra.

### 6.11 Shared/Modulith

| Tabela | Responsabilidade |
|---|---|
| tabelas oficiais Event Publication Registry | publicação/completion/retry local |
| tabelas técnicas adicionais somente se justificadas | correlation não exige persistência; não criar por antecipação |

Nomes/colunas do registry devem seguir a versão do Spring Modulith, mas sua criação continua em migration Flyway versionada.

## 7. Tipos e convenções

| Java | PostgreSQL | Uso |
|---|---|---|
| UUID | `UUID` | identities |
| BigDecimal | `NUMERIC(19,2)` | BRL |
| Instant | `TIMESTAMPTZ` | fato global/auditoria |
| LocalDate | `DATE` | agregação por dia comercial |
| String curta | `VARCHAR(n)` | code/name com limite |
| Texto longo | `TEXT` | descrição/reason controlado |
| Enum Java | `VARCHAR(n)` + check | evolução explícita; evitar ordinal |
| boolean | `BOOLEAN` | status simples |
| metadata | `JSONB` | somente dados sem estrutura relacional necessária |

- não usar `TIMESTAMP WITHOUT TIME ZONE` para eventos globais;
- timezone de relatório diário é `America/Sao_Paulo`, convertido explicitamente a partir de Instant;
- `BigDecimal` define scale/rounding em regra de cálculo; banco não deve arredondar silenciosamente input inválido;
- enum persiste nome, nunca ordinal.

## 8. Integridade e exclusão

- registros históricos (Order, Payment, Sale, Movement, Audit) não são apagados por cascade de operação comum;
- Product/User/Customer usam desativação;
- ProductImage e CartItem podem ser removidos fisicamente conforme caso de uso;
- Category com filhos/produtos não é apagada; usa status;
- Stock e Label não desaparecem com variante;
- Order snapshots sobrevivem a desativação de produto/customer;
- `ON DELETE CASCADE` só em dependentes internos sem valor histórico, por exemplo atributos de sessão ou item de cart removido com cart por manutenção controlada;
- operações REST não expõem delete físico de histórico.

## 9. Locks e isolamento

- isolamento padrão `READ COMMITTED` é suficiente com locks explícitos;
- Stock usa row lock pessimista;
- PickupCode valida com lock do Order/Pickup row;
- sequences resolvem números públicos concorrentes;
- uniques resolvem corrida de email, SKU, label e cart ativo;
- optimistic `version` detecta edição concorrente administrativa;
- multi-stock lock ordena UUIDs;
- timeout/deadlock vira conflito/retry controlado, nunca saldo negativo.

## 10. Índices

Criar índice quando atende query/caminho conhecido:

- todas as FKs internas de acesso frequente;
- external IDs usados em lookup;
- `(status, created_at)` para filas operacionais/listas;
- `(customer_id, created_at)` para pedidos;
- `(product_variant_id, created_at)` para movimentos;
- unique normalizado para email/SKU/code;
- índices parciais de principal/ativo quando úteis.

A consulta pública de lançamentos usa `ix_catalog_product_active_created_at`, criado pela migration
`V202609081300__catalog_add_new_arrivals_index.sql`, para sustentar o filtro de Product ativo, o corte temporal,
a ordenação `created_at DESC, id ASC` e o limite aplicado no banco.

Evitar:

- índice em toda coluna;
- duplicar índice criado por unique;
- GIN/pg_trgm antes de medir busca;
- índice em baixa cardinalidade isolada sem plano real;
- otimização baseada apenas em dados pequenos de teste.

Testes de repository críticos validam `EXPLAIN`/query behavior quando volume justificar.

## 11. Seed

Migration insere:

- roles CUSTOMER/OWNER;
- permissions documentadas;
- associações Role × Permission;
- tipos de referência somente se modelados como tabela de domínio (preferência enum/check no MVP).

Não insere:

- OWNER com senha;
- produto/categoria de demonstração em migration estrutural;
- cliente/pedido fake;
- credencial AWS/WhatsApp/criptografia.

## 12. Backup, retenção e dados pessoais

Estratégia operacional de backup não é definida por serviço AWS neste escopo. Ainda assim:

- migrations devem ser forward-only e testadas;
- alterações destrutivas usam expansão/migração/contração;
- dados pessoais aparecem apenas nos módulos que os possuem/snapshots exigidos;
- logs e eventos minimizam PII;
- política LGPD/retenção/anonimização será decisão futura jurídica/técnica;
- histórico comercial não é apagado sem avaliar obrigação legal.

## 13. Checklist de migration

### Evidência de aceite DELIVERY — Sprint 8

`V202609301500__order_delivery_acceptance.sql` acrescenta snapshot JSONB (`policyId`, `version`, `notice`, `provisional`, `acceptedAt` UTC ISO-8601) e UUIDs de actor/correlation a `orders.checkout_order`, sem FK cross-module. Instante do aceite é gerado pelo `Clock` do backend; timestamp da auditoria canônica permanece TIMESTAMPTZ. Histórico anterior continua NULL, sem backfill de consentimento fictício. Check valida snapshot completo/tipos e trigger exige aceite em novos DELIVERY, impede alteração de evidência/ownership/fulfillment e exclusão de Orders aceitos. Transições de status e dados financeiros legados não reescrevem aceite.

Order, aceite, auditoria `ORDER_DELIVERY_ACCEPTED` e Payment pendente usam a mesma transação. Lock de request serializa retries. `V202609301510__identity_add_delivery_acceptance_audit_action.sql` amplia apenas vocabulário do audit append-only, preservando ações anteriores. Correção futura deve ser aditiva, sem apagar evidência. Reversão de aplicação para versão sem aceite deve suspender novos DELIVERY ou receber correção compatível; manter schema/evidências, nunca remover dados para contornar constraints. Retenção/cleanup permanecem fora desta Task e sob os gates próprios.

- [ ] Version global única e nome com módulo.
- [ ] Schema owner correto.
- [ ] PK/FK/unique/check nomeados.
- [ ] NOT NULL coerente com domínio.
- [ ] Índices sustentam queries conhecidas.
- [ ] Sem FK/repository cross-module.
- [ ] Dinheiro `NUMERIC`, nunca floating.
- [ ] Timestamp/timezone corretos.
- [ ] Roll-forward de correção planejado.
- [ ] Teste em PostgreSQL real.
- [ ] Hibernate validate passa.
- [ ] Nenhum secret/dado de produção.

## Sprint 12 — fundações persistentes

Cancellation tem intenção imutável em orders.cancellation_process, UNIQUE(order_id); Catalog adiciona vínculo ao movimento original e provenance causal sem reescrever histórico. [Contrato Cancellation](cancellation-contract.md) e [estoque causal](causal-stock-contract.md) documentam campos/constraints e limites.


## Sprint 13 — decisão local de Cancellation

Migration aditiva `order/V202611051200__order_cancellation_decision.sql`: `orders.cancellation_decision` tem `cancellation_id` PK/FK para intenção canônica, `confirmed_at`, `confirmed_by` e `correlation_id` obrigatórios, índice de recuperação timestamp/ID e trigger append-only. Não altera migrations aplicadas, intenção imutável ou Orders históricos. Aplicação grava decisão + estado/audit de Order na mesma transação sob lock; cancellationId é causa estável dos efeitos futuros. Não comprova execução/entrega desses efeitos. Ver [contrato](cancellation-contract.md) e [API](../04-api/api.md).

Rollback deve preservar decisões e Orders cancelados; não apagar histórico. Binário anterior ainda lê intenção, mas não representa confirmação local: após novos cancelamentos, usar versão compatível ou pausar comando/reconciliar antes de downgrade. Migration aditiva permanece com dados. Sem alteração de provider, dados produtivos ou infraestrutura.


## Sprint 14 — compensação sobre ledger existente

Sem migration nova. Boundary de compensação usa `orders.cancellation_process`/`cancellation_decision` como authority, reserva consumida Catalog por ORDER/orderId e ONLINE_SALE originais. `catalog.stock_movement` registra ONLINE_SALE_REVERSAL com referência CANCELLATION/cancellationId e original_movement_id; constraints causais/append-only existentes preservam unicidade/histórico. Balanço físico e lote de movimentos são transacionais sob locks determinísticos. Nenhuma FK nova entre módulos ou reescrita de reserva consumida. [Contrato interno](causal-stock-contract.md).


## Sprint15 — lifecycle isolado de recuperação

Migration nova aditiva Identity `V202611061200`: recovery_identity (âncora/FK principal), recovery_process (hash BCrypt12, validade original, versão/falhas/consumo e índice corrente único), recovery_intention (metadata append-only, FK processo/principal, versão única e índice quota principal/tempo). Não há plaintext ou cópia de e-mail, payload de entrega, endpoint/reset, retenção/TTL ou migration aplicada alterada. Usuários/senhas/sessões existentes preservados em upgrade real. [Contrato e rollback](password-recovery-lifecycle.md).

## Sprint 16 — fundação de Return

`order/V202611091200__order_return_foundation.sql` adiciona `orders.return_process`, `orders.return_item` e `orders.return_transition`. FKs compostas vinculam linha, processo e item do pedido original. O índice parcial sustenta o total de quantidades comprometidas e consumidas após o lock de Order. A trilha de transições é append-only. A migration preserva os snapshots históricos e começa com as tabelas de Return vazias. Em correção ou rollback da aplicação, preservar as tabelas e qualquer histórico escrito e aplicar ajustes aditivos. [Contrato interno de Return](return-foundation-contract.md).

## Sprint 17 — fatos administrativos de Return

`order/V202611101200` adiciona o diário append-only `orders.return_admin_operation`, com identidade global de comando, sequência de leitura, vínculo composto ao processo/linha/pré-requisito, campos estruturados por ação, motivo factual limitado a 280 caracteres nas ações aplicáveis e recebimento único por linha. `identity/V202611101210` acrescenta sete permissões, concessões somente ao OWNER e a ação de auditoria correspondente, preservando os vocabulários anteriores. Os upgrades preservam Orders, Returns, linhas, histórico e principals existentes. Correções posteriores são aditivas e conservam os fatos escritos. [Contrato administrativo](return-administration-contract.md).
