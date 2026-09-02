# Customer Module — Implementation Tasks

## 1. Customer-Domain

- [x] Criar `Customer` com userId externo único, perfil, status, timestamps e version.
- [x] Criar `Address` com campos brasileiros e ownership.
- [x] Criar `PhoneNumber`, `PostalCode`, `BrazilianState` e `AddressSnapshot`.
- [x] Implementar atualização de perfil sem campos administrativos.
- [x] Implementar uma única Address primary.
- [x] Implementar primeira address primary e fallback ao remover principal.
- [x] Impedir checkout de Customer inativo.

## 2. Customer-Application

- [x] Implementar `CreateCustomerForUser` idempotente.
- [x] Implementar get/update do perfil próprio.
- [x] Implementar add/list/get/update/delete address.
- [x] Implementar `SetPrimaryAddress` transacional.
- [x] Implementar Customer/Address views para checkout.
- [x] Implementar lista/detalhe administrativo paginado.

## 3. Customer-Infrastructure

- [x] Criar adapters JPA internos de Customer e Address.
- [x] Implementar queries sempre com customerId para self-service.
- [x] Implementar lock/estratégia concorrente de primary.
- [x] Configurar mappers explícitos e Clock.

## 4. Customer-API

- [x] Criar requests/responses de perfil/endereço/admin.
- [x] Implementar `GET/PUT /api/v1/customers/me`.
- [x] Implementar CRUD em `/api/v1/customers/me/addresses`.
- [x] Implementar PATCH de endereço principal.
- [x] Implementar GETs `/api/v1/admin/customers`.
- [x] Garantir que DTOs não aceitem userId/customerId/active/role.

## 5. Customer-Database

- [x] Criar schema `customer` via Flyway.
- [x] Criar tabela customer com unique user_id externo.
- [x] Criar address com FK interna e checks.
- [x] Criar índice único parcial de endereço principal.
- [x] Criar índices de busca administrativa conhecidos.
- [x] Validar mappings com Hibernate validate/Testcontainers.

## 6. Customer-Events

- [x] Criar contrato `CustomerCreated v1` sem PII desnecessária.
- [x] Publicar somente depois da criação confirmada.
- [x] Não criar eventos de update sem consumer.

## 7. Customer-Security

- [ ] Proteger self-service por permissions own.
- [ ] Resolver currentCustomer pelo principal, não pelo request.
- [ ] Retornar 404 para recurso de outro customer.
- [ ] Proteger admin por CUSTOMER_READ_ALL.
- [ ] Revisar responses/logs para minimização de PII.

## 8. Customer-Validation

- [ ] Validar nome, telefone, CEP, UF e limites.
- [ ] Rejeitar país diferente de BR no MVP.
- [ ] Não fingir validação de existência do CEP.
- [ ] Validar recipient/street/number/neighborhood/city.

## 9. Customer-Tests

- [ ] Testar regras Customer/Address unitariamente.
- [ ] Testar um perfil por userId e idempotência.
- [ ] Testar primary/fallback e concorrência.
- [ ] Testar Customer A acessando Address B bloqueado.
- [ ] Testar DTO mass assignment.
- [ ] Testar CUSTOMER/admin authorities.
- [ ] Testar repositories/unique partial no PostgreSQL.
- [ ] Testar controllers 400/401/403/404/409.
- [ ] Executar module/architecture tests.

## 10. Customer-Integration

- [ ] Expor `CustomerRegistrationApi` para Identity.
- [ ] Expor `CustomerQueryApi` para Order.
- [ ] Garantir que APIs públicas retornem records, não entities.
- [ ] Testar rollback conjunto de cadastro Identity+Customer.
- [ ] Testar snapshot de endereço usado pelo Order.

## 11. Customer-Definition of Done

- [ ] Perfil e endereços próprios funcionam com ownership seguro.
- [ ] Identity cria Customer sem acesso ao repository.
- [ ] Order obtém snapshots válidos sem importar entity.
- [ ] Um único endereço principal é garantido sob concorrência.
- [ ] Sem dados pessoais desnecessários no schema/eventos/logs.
- [ ] Migrations/testes/Modulith passam.
- [ ] Documentação está atualizada.
