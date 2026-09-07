# Postman — Identity e Customer

## Importação

Importe no Postman, nesta ordem:

1. `SpaceFit-Identity.postman_collection.json`
2. `SpaceFit-Customer.postman_collection.json`
3. `SpaceFit-Local.postman_environment.json`
4. Selecione o environment **SPACE FIT - Local**.

O Postman precisa manter habilitado o cookie jar. A API usa os cookies `XSRF-TOKEN` e `SPACEFIT_SESSION`.

## Preparação local

Na pasta `code/back/spacefit`, inicie a aplicação com o profile local e com o bootstrap explícito do primeiro OWNER:

```powershell
$env:SPRING_PROFILES_ACTIVE='local'
$env:SPACEFIT_BOOTSTRAP_OWNER_ENABLED='true'
$env:SPACEFIT_BOOTSTRAP_OWNER_EMAIL='owner@spacefit.local'
$env:SPACEFIT_BOOTSTRAP_OWNER_PASSWORD='OwnerLocal123!'
.\mvnw.cmd spring-boot:run
```

O `compose.yaml` provisiona o PostgreSQL e um S3 compatível via LocalStack. O Docker Desktop precisa estar ativo.

As credenciais acima correspondem às variáveis iniciais do environment. Troque-as nos dois lugares se desejar usar outros valores e não reutilize essas senhas fora do ambiente local.

## Identity — ordem recomendada

1. `00 - Setup > Obter token CSRF`
2. `01 - Autenticação > Cadastrar CUSTOMER`
3. `01 - Autenticação > Consultar status do cadastro CUSTOMER` até retornar `ACTIVE`.
4. `01 - Autenticação > Login OWNER`
5. Execute os requests administrativos.
6. Para validar autorização, execute `Login CUSTOMER` e depois `Admin como CUSTOMER retorna 403`.
7. Faça `Login OWNER` novamente antes dos cenários administrativos `404` e `409`.
8. Execute `Logout` ao terminar.

## Customer — ordem recomendada

Execute as pastas da collection **SPACE FIT - Customer API** em ordem:

1. `00 - Preparação`: obtém o CSRF, aceita o cadastro, consulta o status até `ACTIVE` e faz login.
2. `01 - Meu perfil`: consulta e atualiza o perfil autenticado.
3. `02 - Meus endereços`: cria dois endereços, troca o principal e exclui o antigo.
4. `03 - Administração`: troca a sessão para OWNER e consulta clientes.
5. `04 - Validação e segurança`: valida `400`, `401`, `403`, `404` e mass assignment.

Os scripts salvam automaticamente `csrfToken`, `ownerUserId`, `customerUserId`, `registrationRequestId`, `customerId`, `addressId`, `primaryAddressId`, `targetUserId` e o último correlation ID.

## Mensageria AWS

As collections validam a API HTTP vista pelo cliente. SNS e SQS são infraestrutura interna entre módulos e não devem ser chamados diretamente pelo Postman, pois isso contornaria o produtor, a transação e o mecanismo de publicação confiável. O cadastro retorna `202 Accepted`; a criação do perfil ocorre por mensagem e o resultado é acompanhado em `GET /api/v1/auth/registrations/{userId}`.
