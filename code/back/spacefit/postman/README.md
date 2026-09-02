# Postman — Identity

## Importação

Importe no Postman, nesta ordem:

1. `SpaceFit-Identity.postman_collection.json`
2. `SpaceFit-Local.postman_environment.json`
3. Selecione o environment **SPACE FIT - Local**.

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

O `compose.yaml` provisiona o PostgreSQL local. O Docker Desktop precisa estar ativo.

As credenciais acima correspondem às variáveis iniciais do environment. Troque-as nos dois lugares se desejar usar outros valores e não reutilize essas senhas fora do ambiente local.

## Ordem recomendada

1. `00 - Setup > Obter token CSRF`
2. `01 - Autenticação > Cadastrar CUSTOMER`
3. `01 - Autenticação > Login OWNER`
4. Execute os requests administrativos.
5. Para validar autorização, execute `Login CUSTOMER` e depois `Admin como CUSTOMER retorna 403`.
6. Faça `Login OWNER` novamente antes dos cenários administrativos `404` e `409`.
7. Execute `Logout` ao terminar.

Os scripts da collection salvam automaticamente `csrfToken`, `ownerUserId`, `customerUserId`, `customerId`, `targetUserId` e o último correlation ID.

## Observação sobre o módulo Customer

O endpoint de cadastro chama `CustomerRegistrationApi`. Enquanto o módulo Customer ainda não fornecer a implementação concreta desse contrato, o cadastro end-to-end — e o start da aplicação completa — permanecerá dependente dessa próxima implementação. A collection já está preparada para o contrato definitivo.
