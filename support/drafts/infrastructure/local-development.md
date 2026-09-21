# Space Fit — Docker e Execução Local

> **Classificação documental:** DRAFT / NOT IMPLEMENTED. Os arquivos-alvo descritos aqui não foram encontrados integralmente; este material não é instrução canônica de execução local.

## 1. Objetivo

Padronizar build e execução local da API e PostgreSQL. Esta documentação descreve os arquivos que serão implementados depois; não adiciona imagem AWS nem infraestrutura de produção.

## 2. Topologia

```plantuml
@startuml
title Space Fit - Docker Compose local

node "Docker Host" {
  node "spacefit-api" {
    component "Spring Boot\nJava 21" as API
  }
  database "spacefit-db\nPostgreSQL" as DB
  folder "named volume\nspacefit_db_data" as VOL

  API --> DB : JDBC :5432
  DB --> VOL
}

actor Developer
Developer --> API : localhost:8080
@enduml
```

Três services compõem o ambiente local completo:

- `spacefit-api`;
- `spacefit-db`;
- `localstack`, limitado à simulação do S3 para imagens do catálogo.

Não adicionar Redis, Elasticsearch ou simulações de SNS/SQS. O profile local usa a mesma outbox PostgreSQL e um transporte em processo para mensagens; somente o armazenamento S3 é simulado pelo LocalStack.

## 3. Arquivos-alvo

```text
code/back/spacefit/
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── .env.example
├── pom.xml
├── mvnw
├── mvnw.cmd
└── src/
```

Se o repositório já usar `compose.yaml`, escolher um nome canônico durante a implementação e atualizar comandos/documentação de modo atômico. Para atender esta especificação, o nome de referência é `docker-compose.yml`.

## 4. Dockerfile multi-stage

Exemplo conceitual:

```dockerfile
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml ./
RUN mvn -B -q -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app

RUN groupadd --system spacefit \
    && useradd --system --gid spacefit --home-dir /app spacefit

COPY --from=build --chown=spacefit:spacefit \
  /workspace/target/*.jar /app/spacefit.jar

USER spacefit
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/spacefit.jar"]
```

Regras:

- Java 21 em build/runtime;
- stage runtime sem Maven/source;
- usuário não-root;
- versão/tag de imagem fixada de forma reproduzível, não `latest` em CI/produção;
- testes rodam antes do image build no pipeline; `-DskipTests` evita duplicação no layer de package;
- JAR único e nome previsível;
- não copiar `.env`, `.git`, docs desnecessários ou target local;
- não inserir senha/URL/credencial em `ARG`/layer;
- parâmetros JVM por `JAVA_TOOL_OPTIONS` no ambiente.

O exemplo deve ser ajustado ao nome real do JAR sem usar wildcard ambíguo se o build gerar mais de um artefato.

## 5. Docker Compose

Exemplo de especificação:

```yaml
services:
  spacefit-db:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: ${SPACEFIT_DB_NAME}
      POSTGRES_USER: ${SPACEFIT_DB_USER}
      POSTGRES_PASSWORD: ${SPACEFIT_DB_PASSWORD}
    ports:
      - "${SPACEFIT_DB_PORT:-5432}:5432"
    volumes:
      - spacefit_db_data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${SPACEFIT_DB_USER} -d ${SPACEFIT_DB_NAME}"]
      interval: 5s
      timeout: 3s
      retries: 20
    restart: unless-stopped

  spacefit-api:
    build:
      context: .
      dockerfile: Dockerfile
    environment:
      SPRING_PROFILES_ACTIVE: local
      SPRING_DATASOURCE_URL: jdbc:postgresql://spacefit-db:5432/${SPACEFIT_DB_NAME}
      SPRING_DATASOURCE_USERNAME: ${SPACEFIT_DB_USER}
      SPRING_DATASOURCE_PASSWORD: ${SPACEFIT_DB_PASSWORD}
      SPACEFIT_ALLOWED_ORIGINS: ${SPACEFIT_ALLOWED_ORIGINS}
      SPACEFIT_EXTERNAL_MESSAGING_ENABLED: "false"
      PICKUP_CODE_ENCRYPTION_KEY: ${PICKUP_CODE_ENCRYPTION_KEY}
      JAVA_TOOL_OPTIONS: ${JAVA_TOOL_OPTIONS:--XX:MaxRAMPercentage=75.0}
    ports:
      - "${SPACEFIT_API_PORT:-8080}:8080"
    depends_on:
      spacefit-db:
        condition: service_healthy
    healthcheck:
      test: ["CMD-SHELL", "wget -q -O - http://localhost:8080/actuator/health/readiness || exit 1"]
      interval: 10s
      timeout: 5s
      retries: 20
      start_period: 30s
    restart: unless-stopped

volumes:
  spacefit_db_data:
```

O comando do healthcheck deve existir na imagem runtime. Se `wget` não existir, usar um healthcheck Java/shell disponível ou instalar apenas o mínimo necessário. Actuator pode expor somente health/readiness; não expor env/config/beans publicamente.

## 6. `.env.example`

Somente nomes e valores locais de exemplo:

```dotenv
SPACEFIT_DB_NAME=spacefit
SPACEFIT_DB_USER=spacefit
SPACEFIT_DB_PASSWORD=change-me-for-local-only
SPACEFIT_DB_PORT=5432
SPACEFIT_API_PORT=8080

SPACEFIT_ALLOWED_ORIGINS=http://localhost:5173
SPACEFIT_EXTERNAL_MESSAGING_ENABLED=false

# Gere um valor local no formato exigido pelo adapter; não reutilize em produção.
PICKUP_CODE_ENCRYPTION_KEY=replace-with-local-development-key

SPACEFIT_OWNER_BOOTSTRAP_ENABLED=false
SPACEFIT_OWNER_BOOTSTRAP_EMAIL=
SPACEFIT_OWNER_BOOTSTRAP_PASSWORD=

JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75.0
```

Regras:

- `.env.example` é versionado e não contém credencial real;
- `.env` está no `.gitignore` e `.dockerignore`;
- produção fornece secrets pelo mecanismo do ambiente, não por arquivo versionado;
- credenciais AWS não aparecem no compose local;
- chave de PickupCode real não pode mudar sem plano de rotação/decriptação dos pedidos ativos;
- bootstrap OWNER fica desabilitado por padrão.

## 7. `.dockerignore`

Conteúdo mínimo conceitual:

```text
.git
.gitignore
.env
.idea
.vscode
target
*.log
docker-compose*.yml
docs
```

Não ignorar `pom.xml`, source, Maven wrapper se usado, ou arquivos necessários ao build. Se Compose precisar ser copiado por alguma etapa (normalmente não), ajustar conscientemente.

## 8. Inicialização

```bash
docker compose up -d
```

ou, quando a imagem precisa ser reconstruída:

```bash
docker compose up -d --build
```

Fluxo esperado:

1. PostgreSQL inicia e fica healthy;
2. API conecta;
3. Flyway aplica migrations;
4. JPA valida schema;
5. application modules iniciam;
6. readiness fica `UP`;
7. endpoints passam a receber tráfego.

Se migration falhar, API não deve ficar ready nem continuar com schema parcial ignorado.

Comandos operacionais locais:

```bash
docker compose ps
docker compose logs -f spacefit-api
docker compose stop
docker compose down
```

`docker compose down -v` apaga o volume e todos os dados locais; só executar quando explicitamente desejado.

## 9. Profiles

### `local`

- external messaging false;
- Reporting/Notification por listener local;
- logs legíveis, sem segredo;
- CORS local allowlisted;
- Secure cookie pode ser relaxado somente para HTTP local por configuração explícita;
- FakePaymentProvider atende o checkout enquanto faltar configuração Mercado Pago; a implementação Mercado Pago faz parte do MVP e passa a ser selecionada quando a configuração estiver completa e válida.

### `test`

- Testcontainers PostgreSQL preferencial;
- relógio/provider injetáveis;
- nenhum AWS real;
- migrations reais.

### `aws`

- SNS/SQS habilitados;
- listeners locais equivalentes desabilitados;
- names/region/credentials por ambiente;
- nenhum recurso AWS além de SNS/SQS configurado pela aplicação;
- Fake provider permanece padrão; Mercado Pago exige credenciais/URL HTTPS, Outbox ativa e queue `payment-processing` provisionada.

### `prod`

- `ddl-auto=validate`;
- Secure cookie/HTTPS;
- nenhum bootstrap owner permanente;
- stack trace oculto;
- configuração externa obrigatória validada no startup.

Profiles podem ser compostos conscientemente (`prod,aws`), mas configurações mutuamente exclusivas devem falhar rápido.

## 10. Migrations e readiness

- uma instância aplica Flyway antes de aceitar tráfego;
- Flyway lock/history protege concorrência de startup;
- readiness só fica UP após migration e inicialização;
- liveness não deve depender de serviço externo transitório e causar restart loop;
- conexão PostgreSQL tem timeout/pool configurados;
- migration pesada usa estratégia expand/migrate/contract, não bloqueio imprevisível.

## 11. Build e testes

Pipeline mínimo:

```text
mvn verify
  ↓
Testcontainers + Modulith + Security tests
  ↓
docker build
  ↓
subir container + PostgreSQL efêmeros
  ↓
health/smoke test
```

- build Maven usa lock/repositório confiável;
- imagem recebe metadados de versão/commit sem segredo;
- não publicar `SNAPSHOT` como release final;
- scanner de imagem/dependência pode ser acrescentado sem mudar arquitetura.

## 12. Dados e volume

- volume nomeado preserva PostgreSQL local;
- API é stateless fora de sessão persistida no banco;
- não montar source em runtime de produção;
- backup do volume local é conveniência, não política de produção;
- reset de banco é ação explícita;
- timezone de container pode permanecer UTC; relatórios convertem para `America/Sao_Paulo` no domínio.

## 13. Logs

- stdout/stderr, sem arquivo interno como fonte principal;
- correlationId/module/eventId estruturados;
- não logar Authorization/Cookie/CSRF/password/PickupCode/chaves;
- mascarar bodies de endpoints sensíveis;
- Docker log rotation é configuração do host, não código de negócio;
- CloudWatch não é assumido.

## 14. Critérios de aceite

- [ ] Dockerfile possui stages de build/runtime Java 21.
- [ ] Runtime usa usuário não-root.
- [ ] Imagem não contém source, `.env` ou credenciais.
- [ ] Compose possui apenas API e PostgreSQL.
- [ ] Banco possui volume e healthcheck.
- [ ] API aguarda banco healthy e possui readiness.
- [ ] Flyway roda e Hibernate apenas valida.
- [ ] `.env.example` existe sem secrets reais.
- [ ] `.env` está ignorado.
- [ ] Profile local funciona sem AWS.
- [ ] External messaging false não duplica handlers.
- [ ] `docker compose up -d --build` inicia stack limpa.
- [ ] Restart preserva dados/sessões conforme esperado.
- [ ] Logs não expõem dados sensíveis.

## 15. S3 local para imagens de catálogo

O ambiente local inclui LocalStack somente com o serviço S3 habilitado. O bucket
`spacefit-local-images` é criado por `docker/localstack/init-s3.sh`, permanece
privado e persiste seus objetos no volume `spacefit_localstack_data`.

A API recebe JPEG/PNG por `multipart/form-data`, valida tamanho e assinatura,
grava o objeto via AWS SDK e salva no catálogo uma URL HTTP estável. Essa URL
aponta para a própria API, que faz a leitura do bucket privado. Assim, navegador
nenhum recebe credenciais do S3 e o frontend não depende do endpoint do LocalStack.

Em AWS, `application-aws.properties` remove o endpoint local e usa a cadeia de
credenciais temporárias do SDK. Bucket, região e URL pública são fornecidos pelo
ambiente, e o bucket deve ser criado por infraestrutura como código.
