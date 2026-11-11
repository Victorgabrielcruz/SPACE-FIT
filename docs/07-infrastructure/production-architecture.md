# Space Fit - arquitetura minima economica de producao e comparativo AWS

Status: decisao arquitetural aprovada, ainda nao provisionada  
Data-base: 2026-09-19  
Regiao: Amazon Lightsail em Sao Paulo (`sa-east-1`); demais servicos AWS em `sa-east-1`

## 1. Resumo executivo

A decisao aprovada para o primeiro ambiente de producao e manter o monolito modular e
o PostgreSQL ja adotados pelo projeto na arquitetura de menor custo validada:

```text
Cliente
  -> Cloudflare Free (DNS, proxy, CDN, WAF basico e rate limiting)
  -> VPS Linux 2 vCPU / 4 GiB / 80 GB
       |-- Caddy ou Nginx: TLS e frontend estatico
       |-- Spring Boot Java 21
       `-- PostgreSQL 18
  -> Cloudflare R2 privado (imagens e midia)
  -> Backblaze B2 separado (backup PostgreSQL/WAL)
  -> AWS SNS/SQS (eventos e filas) e SES (e-mail)
```

EC2, RDS, CloudFront, AWS WAF, S3 e Vercel Pro permanecem documentados como comparativo
e caminho alternativo, mas nao fazem parte da implantacao inicial aprovada.

Decisoes:

- banco oficial: PostgreSQL, preservando JPA, Flyway, transacoes, locks e schemas;
- producao inicial: uma instancia Amazon Lightsail Linux em Sao Paulo, plano de
  US$ 24/mes, com 2 vCPU, 4 GiB de RAM, 80 GB SSD e 2 TB de transferencia em Sao Paulo;
- banco inicial: PostgreSQL 18 autogerenciado na mesma VPS, com backup/WAL externo;
- frontend: build estatico servido pelo reverse proxy da propria VPS, sem Vercel Pro;
- borda: Cloudflare Free, complementada por limites no reverse proxy e na aplicacao;
- imagens e midia: bucket privado Cloudflare R2;
- backup: bucket privado Backblaze B2 em provedor/conta separados;
- mensageria e e-mail: manter SNS/SQS e SES pelo custo inicial proximo de zero;
- DNS autoritativo gerenciado pela Cloudflare depois da delegacao no Registro.br;
- entrada publica preferencial: mesmo dominio com `/api/v1/...`; `api.dominio.com.br`
  continua possivel sem mudar o backend;
- load balancer: **nao provisionar nem cobrar no inicio**; apenas preservar o ponto de
  insercao e ativar quando os gatilhos da secao 10.5 forem atingidos;
- custo esperado com todas as camadas recomendadas: ate US$ 28,89/mes,
  aproximadamente R$ 152,33/mes com a provisao do dominio, antes de tributos e
  spread; a fatura prudencial com margem de 10% e R$ 167,56/mes;
- sem Redis, Aurora, DynamoDB, Kubernetes, ECS ou Multi-AZ no primeiro momento.

Limites conscientemente aceitos nessa fase:

- VPS unica continua sendo ponto unico de indisponibilidade;
- deploy, reboot, falha do host ou manutencao podem interromper vendas;
- nao ha SLA de alta disponibilidade prometido;
- metas iniciais de engenharia: RPO de ate 15 minutos e RTO de ate 2 horas, ambas
  dependentes de teste real de backup e restauracao antes do go-live;
- a passagem para Multi-AZ e para duas instancias de aplicacao deve ser acionada por
  impacto comercial medido, nao por previsao abstrata de escala.

## 2. Evidencias do sistema atual

Esta nao e uma escolha de banco greenfield. O backend existente usa:

- PostgreSQL como unica base suportada;
- Spring Data JPA e driver PostgreSQL;
- Flyway como fonte de verdade e `ddl-auto=validate`;
- uma transacao PostgreSQL unica no checkout para pedido, estoque, pagamento e
  carrinho;
- `SELECT ... FOR UPDATE`/lock pessimista para estoque;
- schemas por modulo, constraints, sequences e consultas relacionais;
- Spring Session JDBC;
- outbox e registro de publicacoes do Spring Modulith.

Essas caracteristicas tornam PostgreSQL a alternativa de menor risco e menor custo
total de mudanca.

## 3. Avaliacao das opcoes de banco

Ha uma divergencia a corrigir antes do deploy: `code/back/spacefit/compose.yaml` usa
`postgres:18-alpine`, enquanto `DOCKER.md` ainda mostra PostgreSQL 16. O ambiente local,
os testes e o RDS devem usar a mesma major. Como o RDS oferece PostgreSQL 18 e o Compose
ja esta nessa major, a decisao recomendada e padronizar em PostgreSQL 18 e atualizar a
documentacao antiga, desde que Flyway, JDBC e toda a suite passem contra a minor do RDS.

| Opcao | Veredito | Motivo |
|---|---|---|
| PostgreSQL na mesma VPS | **Decisao aprovada para o inicio, com risco aceito** | Menor custo direto, mas aplicacao e banco falham juntos; disputam CPU/RAM/IO; equipe assume patch, backup, PITR, restore e monitoramento. |
| RDS PostgreSQL Single-AZ | Alternativa AWS futura | Mantem compatibilidade e oferece operacao, backup/PITR e manutencao gerenciados, mas eleva o custo fixo do MVP. Continua havendo indisponibilidade em falha de AZ/manutencao. |
| RDS PostgreSQL Multi-AZ | Evolucao futura | Melhor disponibilidade, mas duplica aproximadamente a parcela de compute/storage do banco e nao se justifica antes de existir requisito claro de RTO/SLA. |
| Aurora PostgreSQL Serverless | Nao adotar agora | Mais componentes e custo/variabilidade sem beneficio material para carga pequena e continuamente disponivel. Reavaliar com carga muito variavel ou necessidades de escala/failover do Aurora. |
| DynamoDB | Inviavel sem reescrita | Nao oferece JOINs nem o modelo relacional usado; exigiria redesenhar acesso, persistencia, sessoes, transacoes e testes. |
| SQLite | Inviavel para producao | Nao atende com seguranca a concorrencia, locks e operacao transacional do e-commerce atual. |
| PostgreSQL gerenciado externo | Alternativa economica possivel | Pode reduzir preco promocional, mas adiciona fornecedor, egress, latencia, residencia de dados e integracao operacional. Nao e a escolha inicial. |

### 3.1 Trade-off aceito do banco na mesma VPS

O acesso local elimina uma ida de rede, mas o motivo principal da decisao e custo, nao
ganho relevante de desempenho. Para esta loja, indices, queries em lote, pool correto e
ausencia de N+1 sao mais importantes. Colocar tudo no mesmo host cria contencao de
memoria, CPU e disco; por isso a VPS minima possui 4 GiB e exige limites e monitoramento.

### 3.2 Se o menor custo absoluto for obrigatorio

O PostgreSQL autogerenciado pode ser usado temporariamente em uma `t4g.medium`, com
aceite formal de indisponibilidade e perda potencial desde o ultimo ponto recuperavel.
Nesse caso sao obrigatorios:

- volume EBS gp3 dedicado e criptografado para os dados, nunca instance store;
- versao do PostgreSQL fixada e atualizacoes planejadas;
- backup nativo PostgreSQL com WAL/PITR para destino externo ao host;
- snapshots EBS como camada adicional, nao como unico backup;
- restauracao automatizada testada periodicamente;
- porta 5432 sem exposicao publica;
- limites de memoria/CPU dos containers e reserva para o sistema operacional;
- monitoramento de disco, memoria, CPU credits, conexoes, lag do backup e falhas;
- plano documentado para migrar ao RDS antes de a indisponibilidade afetar vendas.

Sem esses controles, o banco no EC2 nao e considerado producao segura.

## 4. Rede, dominio e entrada da API

### 4.1 Dominio

DNS nao roteia caminhos. Portanto, o Registro.br consegue apontar hosts, mas nao
decidir que `/api` vai para a AWS.

Configuracao aprovada no modelo economico:

- `dominio.com.br` e `www.dominio.com.br` -> Cloudflare -> VPS;
- frontend estatico e API compartilham o mesmo origin/reverse proxy;
- API Spring permanece versionada em `https://dominio.com.br/api/v1/...`;
- `api.dominio.com.br` pode ser adicionado depois apontando para a mesma entrada.

O reverse proxy faz o roteamento por caminho: `/api/*` segue para Spring Boot e os
demais caminhos entregam o frontend. DNS continua roteando apenas nomes, nao paths.

### 4.2 Alternativa AWS: CloudFront, WAF e EC2 sem load balancer

A configuracao e viavel sem Application Load Balancer, desde que:

- a EC2 use Elastic IP para origem estavel;
- o Security Group aceite 443 somente da managed prefix list de origens CloudFront;
- a origem use TLS valido ate a EC2; ACM publico nao e anexado diretamente a EC2, por
  isso o reverse proxy precisa de certificado compativel;
- a origem valide um mecanismo adicional de autenticacao do CloudFront, para impedir
  bypass por outra distribuicao;
- porta 22 permaneça fechada; administracao via AWS Systems Manager Session Manager;
- IMDSv2 seja obrigatorio, com instance profile de menor privilegio;
- health/readiness, reinicio automatico e deploy com rollback sejam configurados;
- a EC2 permaneça stateless, exceto caches descartaveis.

A EC2 pode ficar em subnet publica para ter saida HTTPS ao Mercado Pago e aos servicos
externos sem NAT Gateway. Ter IP publico nao significa aceitar entrada publica: o
Security Group e a validacao de origem fazem essa separacao. Uma subnet privada com
NAT Gateway seria mais isolada, mas adicionaria custo fixo desproporcional para o MVP.

Regras WAF iniciais:

- AWS Managed Rules - Common Rule Set;
- AWS Managed Rules - Known Bad Inputs;
- regra rate-based, afinada com testes para login, checkout, webhook e API geral.

Shield Standard ja acompanha CloudFront. Shield Advanced nao e economicamente adequado
para esta loja no inicio.

## 5. S3 no comparativo AWS

Esta secao se aplica somente se a alternativa AWS/S3 for adotada. Na decisao aprovada,
usar R2 conforme a secao 10.3. Controles minimos do comparativo S3:

- S3 Block Public Access em conta e bucket;
- Object Ownership `Bucket owner enforced`, sem ACLs;
- criptografia em repouso e TLS em transito;
- IAM da EC2 limitado aos buckets e prefixos necessarios;
- bucket policy com `aws:SourceArn`/`aws:SourceAccount` quando houver acesso por
  principal de servico;
- versionamento e lifecycle para versoes antigas e multipart uploads incompletos;
- logs e eventos de auditoria em destino criptografado e com retencao definida;
- validacao de MIME, assinatura, tamanho e nome gerado pelo servidor nos uploads.

S3 Standard e adequado ao volume inicial. Intelligent-Tiering nao traz beneficio claro
para muitas imagens pequenas e acessadas com frequencia.

## 6. Seguranca e operacao minimas

- TLS em todos os saltos; HSTS e demais security headers no CloudFront;
- CORS com allowlist exata do frontend; sem wildcard com cookies;
- cookies `Secure`, `HttpOnly` e `SameSite` coerente com o uso de subdominio;
- nenhum segredo, token, senha ou chave no repositorio, AMI ou user data;
- credenciais AWS temporarias por instance profile; nunca access keys estaticas;
- credencial do banco e valores de origem tratados pelo fluxo oficial de gestao de
  segredos do projeto antes da implementacao;
- Session Manager em vez de SSH e log de sessao criptografado;
- EBS, RDS, S3, logs e backups criptografados;
- CloudTrail habilitado e logs protegidos;
- CloudWatch com retencao explicita, mascaramento e alarmes;
- alertas de CPU/memoria/disco da EC2, status check, credit balance, 5xx, latencia,
  bloqueios WAF, conexoes/CPU/storage do RDS, backup e DLQs;
- AWS Budget com alertas em US$ 50, US$ 80 e US$ 120;
- teste de restauracao antes do go-live e depois de mudancas relevantes;
- LGPD: minimizar PII, definir retencao, restringir acesso e evitar payload de
  pagamento nos logs.

O pacote de instrucoes `aws-secrets-manager` exigido pelas regras do projeto nao esta
instalado neste ambiente. Por isso este documento registra a exigencia, mas nao define
procedimento operacional de criacao ou leitura de segredos.

## 7. Orcamento mensal

### 7.1 Premissas

- precos publicos On-Demand, Linux, sem Savings Plans/Reserved Instances;
- 730 horas por mes;
- regiao de Sao Paulo;
- 50 GB/mes entregues pelo CloudFront;
- 1 milhao de requisicoes HTTPS/mes no CloudFront e WAF;
- WAF com um Web ACL e tres regras;
- S3 Standard: 20 GB, 100 mil GET e 5 mil PUT/mes;
- CloudWatch: reserva de US$ 3/mes;
- SNS/SQS: reserva de US$ 0,10/mes;
- trafego de origem, impostos, suporte AWS e excesso de logs nao incluidos;
- conversao ilustrativa pela PTAX venda de 2026-09-18: R$ 5,1575/US$;
- dominio: reserva de R$ 40/ano, a confirmar no Registro.br no pagamento;
- Vercel Pro: US$ 20/mes para um assento, com US$ 20 de credito de uso incluido.

### 7.2 Cenarios AWS nao escolhidos

| Item | PostgreSQL na EC2 | RDS `db.t4g.micro` | RDS `db.t4g.small` |
|---|---:|---:|---:|
| EC2 | US$ 39,13 (`t4g.medium`) | US$ 19,56 (`t4g.small`) | US$ 19,56 (`t4g.small`) |
| EBS gp3 da EC2 | US$ 7,60 (50 GB) | US$ 3,04 (20 GB) | US$ 3,04 (20 GB) |
| IPv4 publico | US$ 3,65 | US$ 3,65 | US$ 3,65 |
| Banco gerenciado + 20 GB gp3 | - | US$ 29,20 | US$ 54,75 |
| Snapshot EBS estimado | US$ 2,04 | incluido no limite de backup RDS assumido | incluido no limite de backup RDS assumido |
| WAF | US$ 8,60 | US$ 8,60 | US$ 8,60 |
| CloudFront | US$ 7,70 | US$ 7,70 | US$ 7,70 |
| S3 | US$ 0,90 | US$ 0,90 | US$ 0,90 |
| Logs + SNS/SQS (reserva) | US$ 3,10 | US$ 3,10 | US$ 3,10 |
| **Total AWS estimado** | **US$ 72,72** | **US$ 75,76** | **US$ 101,31** |
| **AWS em BRL pela PTAX** | **R$ 375,05** | **R$ 390,71** | **R$ 522,48** |
| **AWS + Vercel Pro + dominio** | **R$ 481,53/mes** | **R$ 497,19/mes** | **R$ 628,96/mes** |

Os totais em reais nao incluem spread cambial, IOF e tributos. O custo real varia com
trafego, logs, backups e cambio. Estes cenarios nao sao a decisao inicial; permanecem
como referencia de migracao. No comparativo AWS, o cenario central equilibra operacao e
custo. A diferenca estimada contra banco na mesma EC2 e de apenas US$ 3,04/mes sob estas
premissas, porque separar o banco permite reduzir a EC2 de `t4g.medium` para `t4g.small`.

### 7.3 Custo fixo do servidor EC2 na alternativa AWS

Com o PostgreSQL fora da maquina, o servidor considerado e `t4g.small`, com 2 vCPU
burstable, 2 GiB de RAM e arquitetura Arm64. O custo mensal fixo fica:

| Componente do servidor | Calculo | Custo mensal |
|---|---:|---:|
| Instancia `t4g.small` Linux | US$ 0,0268 x 730 h | US$ 19,56 |
| Volume raiz EBS gp3 de 20 GB | US$ 0,152 x 20 GB | US$ 3,04 |
| IPv4 publico | US$ 0,005 x 730 h | US$ 3,65 |
| Reserva para 20 GB de snapshot | US$ 0,068 x 20 GB | US$ 1,36 |
| **EC2 completa** | | **US$ 27,61 / R$ 142,42** |

Sem snapshot do volume raiz, o piso seria US$ 26,25/R$ 135,41. Manter o snapshot e a
estimativa do comparativo. Transferencia para usuarios, CloudFront, WAF, logs e S3 nao sao
custos da instancia EC2 e aparecem separadamente na fatura.

A `t4g.micro` custaria menos, mas oferece apenas 1 GiB de RAM. Isso nao deixa margem
segura para Linux, reverse proxy, runtime nativo da JVM, metaspace, heap e picos do
monolito Spring Boot. A `t4g.small` e o menor tamanho considerado quando o banco esta
no RDS. Configurar a familia T em modo `standard` limita surpresa com CPU credits, ao
custo de throttling se a carga permanecer alta; alarmar `CPUCreditBalance` e migrar de
familia/tamanho se houver consumo sustentado.

O backend ainda nao possui Dockerfile de producao no repositorio. Antes de escolher
Arm64 definitivamente, a imagem Java 21 e todas as dependencias/agentes precisam ser
construidos e testados para `linux/arm64`.

### 7.4 Custo do RDS separado

O RDS e outro recurso, nao esta incluido nos US$ 27,61 da EC2:

| Componente do RDS | Calculo | Custo mensal |
|---|---:|---:|
| `db.t4g.micro` Single-AZ | US$ 0,034 x 730 h | US$ 24,82 |
| 20 GB gp3 | US$ 0,219 x 20 GB | US$ 4,38 |
| **RDS inicial** | | **US$ 29,20 / R$ 150,60** |
| **EC2 + RDS** | | **US$ 56,81 / R$ 293,02** |

O RDS fica em subnets privadas, sem endpoint publico. Seu Security Group aceita 5432
somente do Security Group da EC2. `db.t4g.micro` tem 1 GiB de RAM e e uma classe de
entrada: limitar o HikariCP inicialmente a 5 conexoes, medir e subir para
`db.t4g.small` se memoria, creditos, conexoes ou latencia exigirem. O conjunto EC2 +
RDS `db.t4g.small` seria aproximadamente US$ 82,36/R$ 424,79 antes dos demais servicos.

### 7.5 Precos unitarios usados

| Recurso | Preco publico usado |
|---|---:|
| EC2 `t4g.small` Linux | US$ 0,0268/h |
| EC2 `t4g.medium` Linux | US$ 0,0536/h |
| EBS gp3 | US$ 0,152/GB-mes |
| Snapshot EBS standard | US$ 0,068/GB-mes |
| RDS PostgreSQL `db.t4g.micro` Single-AZ | US$ 0,034/h |
| RDS PostgreSQL `db.t4g.small` Single-AZ | US$ 0,069/h |
| RDS gp3 PostgreSQL Single-AZ | US$ 0,219/GB-mes |
| S3 Standard, primeiros 50 TB | US$ 0,0405/GB-mes |
| CloudFront South America, primeiros 10 TB | US$ 0,110/GB |
| CloudFront HTTPS | US$ 0,022 por 10 mil requisicoes |
| WAF | US$ 5/Web ACL + US$ 1/regra + US$ 0,60/milhao de requests |
| IPv4 publico | US$ 0,005/h |

Fontes consultadas em 2026-09-19:

- [AWS Price List - EC2 sa-east-1](https://pricing.us-east-1.amazonaws.com/offers/v1.0/aws/AmazonEC2/20260918212757/sa-east-1/index.csv)
- [AWS Price List - RDS sa-east-1](https://pricing.us-east-1.amazonaws.com/offers/v1.0/aws/AmazonRDS/20260917234246/sa-east-1/index.csv)
- [AWS Price List - S3 sa-east-1](https://pricing.us-east-1.amazonaws.com/offers/v1.0/aws/AmazonS3/20260918174747/sa-east-1/index.csv)
- [AWS Price List - CloudFront](https://pricing.us-east-1.amazonaws.com/offers/v1.0/aws/AmazonCloudFront/current/index.csv)
- [AWS WAF pricing](https://aws.amazon.com/waf/pricing/)
- [AWS public IPv4 pricing](https://aws.amazon.com/vpc/pricing/)
- [Amazon RDS for PostgreSQL](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/CHAP_PostgreSQL.html)
- [Amazon EBS pricing](https://aws.amazon.com/ebs/pricing/)
- [Amazon S3 pricing](https://aws.amazon.com/s3/pricing/)
- [Vercel pricing](https://vercel.com/pricing)
- [Registro.br - precos](https://registro.br/dominio/precos/)
- [Banco Central do Brasil - PTAX](https://www.bcb.gov.br/estabilidadefinanceira/historicocotacoes)

## 8. Gatilhos de evolucao

Reavaliar a arquitetura quando ocorrer qualquer um destes eventos:

- CPU, memoria, disco, I/O ou conexoes permanecerem proximos do limite durante carga
  real: primeiro otimizar e redimensionar verticalmente a VPS;
- uma unica VPS redimensionada deixar de atender a carga medida: separar PostgreSQL e
  preparar duas replicas de aplicacao;
- somente quando houver duas replicas necessarias: contratar o load balancer conforme
  a secao 10.5;
- crescimento do R2/B2 ou do trafego exceder as franquias: revisar cache, formatos,
  lifecycle, retencao e orcamento;
- indisponibilidade da VPS unica deixar de ser aceitavel para o negocio: abrir nova
  decisao arquitetural para alta disponibilidade, pois isto amplia custo e escopo.

## 9. Itens antes do go-live

- [ ] Executar teste de carga representando catalogo, login, checkout e administracao.
- [ ] Ajustar heap JVM, PostgreSQL e HikariCP para os 4 GiB compartilhados.
- [ ] Automatizar a VPS e seus controles com IaC/configuracao reproduzivel.
- [ ] Validar TLS, Cloudflare, reverse proxy e bloqueio de bypass da origem.
- [ ] Fechar SSH por senha e nunca expor 5432 para a Internet.
- [ ] Configurar backup/PITR, retencao e restauracao testada.
- [ ] Configurar rate limiting na Cloudflare, reverse proxy e aplicacao.
- [ ] Configurar monitoramento externo, alertas de recurso/backup e limites de custo.
- [ ] Validar CORS, cookies, CSRF, webhook e IP/cabecalhos atraves de toda a cadeia.
- [ ] Revisar LGPD, politica de privacidade e retencao de dados.
- [ ] Confirmar precos da VPS, R2, B2, AWS remanescente e Registro.br na contratacao.

## 10. Arquitetura economica aprovada

Status: decisao aprovada para o ambiente inicial, com risco operacional aceito.

A arquitetura adotada no lancamento e:

```text
Cliente
  -> Cloudflare Free (DNS, proxy, CDN e protecao basica)
  -> VPS Linux 2 vCPU / 4 GiB / 80 GB
       |-- Caddy ou Nginx: frontend estatico e TLS
       |-- Spring Boot Java 21
       `-- PostgreSQL 18
  -> backup PostgreSQL/WAL criptografado em Backblaze B2
```

Provedor aprovado: Amazon Lightsail em Sao Paulo. O bundle Linux com IPv4 publico
oferece 2 vCPU, 4 GiB e 80 GB SSD por US$ 24/mes. A tabela global mostra 4 TB de
transferencia, mas a regiao Sao Paulo inclui metade da franquia, ou seja, 2 TB/mes.
Lightsail
passou a oferecer sua linha completa na regiao de Sao Paulo em junho de 2026. Isso
remove a principal desvantagem da referencia anterior da DigitalOcean, que custava o
mesmo, mas exigia hospedar fora do Brasil.

Orcamento indicativo:

| Componente | Estimativa mensal |
|---|---:|
| Lightsail 2 vCPU/4 GiB/80 GB/2 TB em Sao Paulo | US$ 24,00 |
| Snapshot Lightsail, teto conservador de 80 GB | ate US$ 4,00 |
| R2, B2, SES e reserva SNS/SQS/observabilidade | US$ 0,89 |
| Cloudflare Free | US$ 0 |
| Vercel | US$ 0; frontend servido pela VPS |
| **Infraestrutura estimada** | **ate US$ 28,89 / aproximadamente R$ 149,00** |
| Dominio provisionado no orcamento | aproximadamente R$ 3,33/mes |
| **Total com dominio** | **aproximadamente R$ 152,33/mes** |

O snapshot custa US$ 0,05 por GB-mes efetivamente armazenado; US$ 4 e o teto simples
de 80 GB, e nao uma promessa de que todo o disco sera faturado. O valor usa a mesma
PTAX de referencia das demais tabelas e nao inclui tributos ou spread. Backblaze
publica US$ 6,95/TB-mes para B2; requests e eventual egress podem acrescentar centavos
ou poucos dolares dependendo do uso.

Controles obrigatorios para aceitar esta opcao:

- banco em volume persistente e separado dos arquivos temporarios da aplicacao;
- backup nativo PostgreSQL com WAL/PITR fora da VPS;
- snapshot do provedor apenas como segunda camada, nunca como unico backup;
- restauracao completa testada e cronometrada;
- limite de heap da JVM e memoria reservada ao PostgreSQL e ao sistema;
- origem nao exposta diretamente quando for possivel usar proxy/tunel seguro;
- sem SSH por senha; atualizacoes e reinicios planejados;
- monitoramento externo de disponibilidade, disco, memoria e expiracao do backup;
- aceite de que falha, manutencao ou bloqueio da VPS derruba frontend, API e banco.

### 10.1 Rate limiting e protecao contra bypass

A opcao de VPS nao pode depender apenas do plano gratuito da Cloudflare. O desenho
minimo usa tres camadas complementares:

1. Cloudflare Free: uma regra de rate limiting por IP, com janela de 10 segundos,
   aplicada a `/api/*`, alem das cinco regras WAF customizadas disponiveis no plano;
2. Caddy/Nginx: limites diferentes por endpoint, conexoes simultaneas e tamanho de
   body, antes de a requisicao consumir threads e heap da JVM;
3. Spring Boot: limites semanticos persistidos para identidade/cliente, alem do IP,
   cobrindo login, recuperacao de senha, cadastro, checkout, pagamento e upload.

Baseline inicial a validar com teste de carga:

| Escopo | Limite inicial | Chave principal |
|---|---:|---|
| API geral na Cloudflare | 100 requests/10 s | IP |
| API geral no reverse proxy | 10 requests/s, burst 20 | IP real validado |
| Login | 5 tentativas/15 min | conta normalizada + IP |
| Cadastro/recuperacao | 3 tentativas/15 min | destino normalizado + IP |
| Checkout/pagamento | 10 operacoes/min | customerId + IP |
| Upload administrativo | 20 operacoes/h | actorId |

Esses valores sao ponto de partida, nao SLA. Responder `429 Too Many Requests` com
`Retry-After`, registrar somente metadados permitidos e alarmar aumento de bloqueios.
Limite por IP isolado e insuficiente: NAT pode agrupar clientes legitimos e um atacante
pode distribuir enderecos. Por isso autenticacao, ownership, idempotencia e limites por
identidade continuam obrigatorios.

O cabecalho `CF-Connecting-IP` so pode ser aceito de faixas oficiais da Cloudflare.
A origem deve rejeitar conexoes diretas ou usar Cloudflare Tunnel; caso contrario um
atacante contorna todo o rate limiting da borda e pode forjar o cabecalho. Webhooks de
pagamento exigem assinatura, timestamp/replay protection e idempotencia; rate limiting
nao substitui autenticacao do webhook.

Complemento de staging em 2026-11-06: o owner [escolheu HTTPS restrito e autenticado](../09-management/decisions/owner-staging-ingress-2026-11-06.md), preservando Lightsail/Cloudflare. Esse registro qualifica o ingresso e a confiança no IP encaminhado para staging; Tunnel não foi escolhido para esse ingresso. A escolha concreta da autenticação, conta/hostnames/acessos/isolamento e autorização de provisionamento continuam pendentes; a baseline de produção acima não comprova implantação.

Alternativa com menos operacao: Railway para a aplicacao e Neon PostgreSQL gerenciado.
Railway cobra por recurso e o plano Hobby inclui US$ 5 de uso; Neon Launch cobra por
uso e publica gasto tipico de US$ 15/mes para carga intermitente de 1 GB. Um backend
Java com aproximadamente 2 GiB mais o Neon tende a ficar na faixa de US$ 30-40/mes,
aproximadamente R$ 155-206, antes do dominio. Neon possui regiao AWS Sao Paulo, mas a
aplicacao deve ficar na mesma regiao ou a latencia entre aplicacao e banco anula parte
do beneficio. Confirmar as regioes disponiveis do provedor da aplicacao antes de adotar.

Oracle Cloud Always Free pode reduzir compute a zero dentro das franquias Ampere A1,
mas disponibilidade e capacidade sao sujeitas a limitacoes. Eu usaria essa opcao para
homologacao ou no maximo um MVP pre-receita, nao como unico ambiente de uma loja que ja
recebe pedidos.

### 10.2 Custo fixo e custo por uso

A instancia de referencia e majoritariamente previsivel: os US$ 24 incluem 2 vCPU, 4 GiB,
80 GiB SSD e 2.000 GiB de transferencia mensal em Sao Paulo. O preco cresce se a maquina for
redimensionada, se a transferencia incluida for excedida, se snapshots/backups do
provedor crescerem ou se armazenamento externo crescer. B2 cresce com GB armazenado,
requests e egress. Para o volume inicial da loja, o total orcado de ate
US$ 28,89/R$ 152,33 e praticamente fixo, mas nao e uma tarifa ilimitada.

Comparacao usando Cloudflare Free e frontend servido pelo proprio servidor:

| Arquitetura | Base mensal | Natureza do custo |
|---|---:|---|
| Lightsail 4 GiB + PostgreSQL + snapshots/B2 | US$ 28,89 / R$ 152,33 | Quase fixa ate 2 TB de transferencia em Sao Paulo; snapshot e backup crescem com dados. |
| AWS EC2 `t4g.medium` + PostgreSQL na EC2 + B2 | US$ 52,56 / R$ 274,40 | Compute/disco/IP fixos; snapshots, creditos e transferencia podem crescer. |
| AWS EC2 `t4g.small` + RDS `db.t4g.micro` + B2 | US$ 56,95 / R$ 297,07 | Duas instancias fixas; backup excedente, creditos e transferencia podem crescer. |
| AWS completa com CloudFront/WAF/S3 + Vercel | cerca de US$ 95,76 / R$ 497,19 | Mistura de base fixa com requests, GB, logs e egress variaveis. |

Valores em reais incluem a reserva mensal do dominio e usam a PTAX declarada neste
documento; nao incluem tributos/spread. Na AWS, `t4g` e burstable: EC2 em modo
`unlimited` pode cobrar US$ 0,04 por vCPU-hora excedente em Sao Paulo; RDS PostgreSQL
T4g pode cobrar US$ 0,075 por vCPU-hora excedente. Configurar a EC2 em modo `standard`
remove essa surpresa, mas causa throttling quando os creditos acabam. RDS, CloudFront,
WAF, S3, CloudWatch e snapshots devem ter Budget/alarme, pois o consumo pode elevar a
fatura sem troca de plano.

### 10.3 Substituto barato para o Amazon S3

Na arquitetura de VPS, imagens e midias ficam no Cloudflare R2 Standard, nao no disco
local e nao no Amazon S3. Backups do PostgreSQL permanecem no Backblaze B2, em conta e
provedor separados, para que comprometimento ou bloqueio da Cloudflare/VPS nao elimine
simultaneamente o backup.

```text
uploads de catalogo/conteudo -> API -> bucket privado Cloudflare R2
leituras publicas             -> Cloudflare cache -> R2/API conforme politica
backup PostgreSQL + WAL       -> bucket privado Backblaze B2
```

O R2 oferece API compativel com S3. O backend atual ja usa AWS SDK e propriedades de
endpoint, regiao, bucket e credenciais para os dois tipos de midia; a migracao deve
ficar concentrada no adapter/configuracao, com testes de upload, download, assinatura,
cache e exclusao. Nao salvar objetos de negocio no filesystem da VPS.

Preco R2 Standard consultado em 2026-09-19:

- 10 GB-mes de storage gratis por mes;
- 1 milhao de operacoes Class A gratis por mes;
- 10 milhoes de operacoes Class B gratis por mes;
- egress para Internet gratuito;
- excedente: US$ 0,015/GB-mes, US$ 4,50/milhao Class A e
  US$ 0,36/milhao Class B.

Para uma loja pequena com menos de 10 GB de imagens e abaixo das franquias de requests,
o custo esperado do R2 e US$ 0. Com 20 GB armazenados, sem exceder as operacoes, apenas
10 GB seriam faturados: aproximadamente US$ 0,15/mes. Leituras em volume muito alto
podem passar a dominar o custo por Class B, mesmo com egress gratuito; cache correto e
metricas de operacao continuam necessarios.

O Amazon S3 tambem e barato neste volume: os 20 GB usados no orcamento custariam cerca
de US$ 0,90/mes com as requests assumidas. Portanto, trocar S3 por R2 economiza menos de
US$ 1/mes; o motivo principal e simplificar a arquitetura fora da AWS e obter egress
gratuito, nao resolver o maior item da fatura.

Controles minimos para R2/B2:

- buckets privados e acesso publico bloqueado por padrao;
- TLS, criptografia em repouso e menor privilegio por bucket/prefixo;
- URLs publicas somente por custom domain/cache ou mecanismo assinado/controlado;
- validacao de assinatura real do arquivo, MIME, tamanho e nome gerado pelo servidor;
- lifecycle para multipart uploads incompletos e versoes antigas;
- backup com retencao/imutabilidade adequada e teste de restauracao;
- credenciais fora do repositorio, imagem, Compose e logs, seguindo o fluxo oficial
  de gestao de segredos antes da implementacao.

### 10.4 Mensageria, topicos e envio de e-mail

Decisao recomendada: mesmo hospedando aplicacao, PostgreSQL e frontend na VPS, manter
Amazon SNS e Amazon SQS como a pequena parte AWS da arquitetura. Mensageria nao e o
item que esta encarecendo o sistema e remove-la agora economizaria praticamente zero,
mas reduziria o isolamento entre consumidores, a retencao independente e as DLQs.

O desenho hibrido fica assim:

```text
Spring Boot na VPS
  -> outbox transacional no PostgreSQL
  -> 1 topico SNS Standard: business-events-v1
       |-> SQS customer-registration + DLQ
       |-> SQS identity-registration + DLQ
       |-> SQS reporting + DLQ
       |-> SQS payment-processing + DLQ
       `-> SQS notification + DLQ
                            `-> modulo Notification -> EmailSender -> Amazon SES
```

O template `infra/aws/spacefit-messaging.yaml` ja cria o topico e as quatro primeiras
filas, com filtros por `eventType`, long polling, criptografia e DLQs. A fila
`notification` e sua DLQ aparecem no desenho de arquitetura, mas ainda nao existem no
template. Elas devem ser adicionadas antes de ativar Notification em producao. O
modulo Notification e seu adapter `EmailSender` tambem estao apenas especificados nas
tasks atuais, ainda nao implementados.

SNS/SQS transportam eventos entre componentes; eles nao devem ser usados como o
provedor de e-mail comercial. A fila Notification recebe fatos confirmados e o
consumer chama o `EmailSender`. Para o MVP, a recomendacao e Amazon SES no modo
**a la carte**, sem IP dedicado, Virtual Deliverability Manager ou plano mensal. Em
2026-09-19, a AWS publica US$ 0,10 por 1.000 e-mails enviados nesse modo; 1.000
e-mails/mes custariam aproximadamente R$ 0,52 pela PTAX deste documento, mais uma
fracao referente a anexos se houver. Recibos devem preferir links para objetos, nao
anexos pesados.

Estimativa de mensageria para o volume inicial:

| Componente | Franquia/preco relevante | Estimativa Space Fit |
|---|---:|---:|
| SNS Standard | primeiro 1 milhao de requests/mes gratuito | US$ 0 |
| SQS Standard | primeiro 1 milhao de requests/mes gratuito | US$ 0 |
| SES a la carte | US$ 0,10/1.000 enviados | US$ 0,10 para 1.000 e-mails |
| CloudWatch | alarme da DLQ de pagamento e futuros alarmes | reservar US$ 0,10-0,50 |
| Transferencia/KMS | depende de volume e configuracao | reservar centavos |
| **Reserva mensal recomendada** | volume de loja pequena | **US$ 0-1** |

Com cinco consumers usando long polling de 20 segundos continuamente, o pior caso de
polls vazios e aproximadamente 648 mil `ReceiveMessage` por mes. Ainda restam cerca de
352 mil requests da franquia SQS para recebimentos, exclusoes e outras operacoes. Se a
aplicacao crescer ou fizer polling agressivo, a conta passa a variar por uso; configurar
batching, long polling, metricas e AWS Budget evita surpresa. O SNS tambem cresce por
publicacoes/entregas depois da franquia.

O modo barato sem AWS continua possivel: selecionar o transporte `local` existente e
usar o outbox PostgreSQL. Ele preserva persistencia, retry e idempotencia para handlers
locais, mas todos rodam no mesmo processo, sem fila/DLQ isolada e sem escala separada.
No codigo atual, eventos sem handler local sao marcados como publicados; portanto essa
opcao so pode ir a producao depois de implementar todos os consumers necessarios,
dead-letter operacional no banco, alerta de mensagens `FAILED` e controle de claim
concorrente. Nao instalar Kafka, RabbitMQ ou Redis na VPS para este MVP: consumiriam
memoria e operacao sem entregar beneficio proporcional.

Controles de seguranca para o desenho hibrido:

- a VPS usa uma identidade AWS dedicada e de menor privilegio, limitada ao topico,
  filas e envio SES necessarios; nunca usar credencial root;
- credenciais nao entram em Git, Compose, imagem ou logs e exigem rotacao;
- policies SQS restringem `aws:SourceArn` e `aws:SourceAccount`, como o template atual;
- mensagens nao carregam senha, token de cartao, segredo, e-mail completo desnecessario
  ou outro dado sensivel; payloads devem ser pequenos e versionados;
- cada fila possui DLQ, retencao, alarme e procedimento manual de redrive;
- consumers continuam idempotentes porque SNS/SQS Standard trabalham com entrega
  pelo menos uma vez e podem redeliver;
- SES exige dominio verificado, SPF, DKIM, DMARC, tratamento de bounce/complaint e
  saida do sandbox antes do envio real.

Esta decisao acrescenta no maximo cerca de US$ 1 ao orcamento mensal inicial. Portanto,
a arquitetura Lightsail + R2 + B2 + SNS/SQS + SES, incluindo o teto conservador do
snapshot, permanece em **ate US$ 28,89/mes**, ou **R$ 152,33/mes** incluindo a provisao
mensal do dominio, antes de tributos e spread cambial.

### 10.5 Ponto de entrada para load balancer

**Decisao aprovada: o MVP nao tera load balancer ativo nem custo de load balancer.**
O desenho apenas preserva um ponto de insercao sem alterar a URL publica. A ativacao
ocorrera quando as metricas mostrarem que a VPS, mesmo otimizada e adequadamente
redimensionada, esta se aproximando do limite e uma segunda replica for necessaria.
O DNS continua na Cloudflare e apenas o origin muda nessa evolucao:

```text
Fase 1 - inicio
Cliente -> Cloudflare -> VPS unica

Fase 2 - escala/alta disponibilidade
Cliente -> Cloudflare -> Load Balancer gerenciado
                         |-> VPS de aplicacao A
                         `-> VPS de aplicacao B
                              -> PostgreSQL separado/gerenciado
                              -> R2, SNS/SQS e SES compartilhados
```

O balanceador deve ser contratado no mesmo provedor/regiao das VPS. Como referencia,
o Load Balancer HTTP regional da DigitalOcean parte de US$ 12/mes. O add-on de Load
Balancing da Cloudflare parte de US$ 5/mes e pode fazer health check/failover global,
mas nao substitui automaticamente um balanceador regional quando as duas aplicacoes
estao na mesma rede privada. Nenhum dos dois entra no custo inicial.

Se a aplicacao voltar para AWS, o ponto equivalente e:

```text
CloudFront/Cloudflare -> WAF na borda -> ALB -> EC2 A + EC2 B
                                             -> RDS PostgreSQL
```

Um AWS ALB nao deve ser planejado para balancear diretamente VPS publicas de outro
provedor. Nessa arquitetura hibrida usa-se o load balancer do provedor das VPS ou o
servico global da Cloudflare; ALB passa a fazer sentido quando os targets estiverem na
rede AWS.

Antes de adicionar a segunda instancia, o backend deve estar preparado:

- manter sessao compartilhada no PostgreSQL/Spring Session, sem sticky session;
- manter imagens no R2 e nunca no filesystem local;
- expor health/readiness check sem informacao sensivel;
- executar shutdown gracioso e retirar a instancia do balanceador antes do deploy;
- tornar outbox e jobs agendados seguros para multiplas replicas, com claim/lock
  atomico ou worker unico;
- manter consumers idempotentes porque mensagens podem ser entregues mais de uma vez;
- separar o PostgreSQL da VPS da aplicacao para obter disponibilidade real. Duas APIs
  apontando para um banco na primeira VPS ainda preservam esse servidor como ponto
  unico de falha;
- permitir no firewall das VPS apenas trafego originado da Cloudflare/load balancer e
  acesso administrativo controlado.

Gatilho aprovado para contratar o load balancer: necessidade comprovada de duas
replicas por aproximacao dos limites sustentados de CPU, memoria, I/O, conexoes ou
latencia da VPS. O patamar de alerta inicial e uso sustentado proximo de 70%, sempre
confirmado por teste de carga e metricas de producao. Deploy sem parada ou alta
disponibilidade, isoladamente, exigem nova aprovacao de custo; nao ativam o balanceador
automaticamente. Volume pequeno ou pico isolado nao justificam antecipar a despesa.

Fontes:

- [DigitalOcean Droplets](https://www.digitalocean.com/pricing/droplets)
- [DigitalOcean Load Balancers](https://www.digitalocean.com/pricing/load-balancers)
- [Cloudflare Free](https://www.cloudflare.com/plans/free/)
- [Cloudflare rate limiting - disponibilidade por plano](https://developers.cloudflare.com/waf/rate-limiting-rules/)
- [Cloudflare WAF custom rules - disponibilidade por plano](https://developers.cloudflare.com/waf/custom-rules/)
- [Backblaze B2 pricing](https://www.backblaze.com/cloud-storage/pricing)
- [Backblaze B2 S3-compatible API](https://www.backblaze.com/docs/cloud-storage-s3-compatible-api)
- [Cloudflare R2 pricing](https://developers.cloudflare.com/r2/pricing/)
- [Amazon SQS pricing](https://aws.amazon.com/sqs/pricing/)
- [Amazon SNS pricing](https://aws.amazon.com/sns/pricing/)
- [Amazon SES pricing](https://aws.amazon.com/ses/pricing/)
- [Railway pricing](https://railway.com/pricing)
- [Neon pricing](https://neon.com/pricing)
- [Neon regions](https://neon.com/docs/introduction/regions)
- [Oracle Cloud Free Tier](https://www.oracle.com/cloud/free/)

## 11. Pesquisa de provedores e orcamentos finais

Pesquisa concluida em 2026-09-19. Todos os totais usam a PTAX venda de
2026-09-18, R$ 5,1575/US$, e provisionam R$ 40/ano do Registro.br como
R$ 3,33/mes. Impostos, IOF e spread do meio de pagamento nao estao incluidos.

### 11.1 Provedores e modalidades avaliados

| Servico | Modalidades relevantes | Decisao |
|---|---|---|
| Servidor | Lightsail Linux: 2 GiB/2 vCPU/60 GB por US$ 12; 4 GiB/2 vCPU/80 GB por US$ 24; 8 GiB/2 vCPU/160 GB por US$ 44. Em Sao Paulo, as franquias de transferencia sao metade das globais: respectivamente 1,5 TB, 2 TB e 2,5 TB | **Lightsail 4 GiB em Sao Paulo.** E o menor plano com margem razoavel para JVM, PostgreSQL, proxy e sistema operacional no mesmo host. |
| Servidor alternativo | DigitalOcean Basic 4 GiB/2 vCPU/80 GB/4 TB por US$ 24; backup semanal acrescenta 20% | Nao escolhido: mesmo preco-base e sem a vantagem da regiao Sao Paulo usada pelo Lightsail. Continua como plano de contingencia. |
| PostgreSQL local | PostgreSQL 18 na instancia, sem mensalidade adicional | **Escolhido no lancamento.** Mais barato, com operacao, patch, PITR e restore sob responsabilidade da equipe. |
| PostgreSQL Neon | Launch sem minimo: US$ 0,106/CU-h e US$ 0,35/GB-mes; suspensao apos inatividade | Boa opcao gerenciada futura. Orquestrador, sessoes, outbox e health checks podem impedir a suspensao, portanto producao deve ser orcada como continuamente ativa. |
| PostgreSQL Lightsail | Standard 1 GiB por US$ 15 sem criptografia; Standard 2 GiB/80 GB criptografado por US$ 30; HA correspondente por US$ 60 | Rejeitar o plano de US$ 15 por nao criptografar dados. O plano de US$ 30 e a migracao gerenciada mais simples dentro do mesmo provedor. |
| PostgreSQL Supabase | Pro US$ 25, Micro coberto pelos creditos, 8 GB e backup diario; PITR a partir de US$ 100/mes | Nao escolhido: bom pacote, mas PITR torna-se caro e recursos adicionais do Supabase nao sao necessarios. |
| PostgreSQL RDS | Single-AZ `db.t4g.micro` + 20 GB: cerca de US$ 29,20/mes | Tecnicamente adequado e com melhor integracao AWS, mas EC2 + RDS custa quase o dobro do modelo aprovado. |
| Borda e DNS | Cloudflare Free US$ 0; Pro US$ 25 mensal ou US$ 20/mes no anual | **Free.** CDN, DNS, DDoS, WAF basico, cinco regras customizadas e uma regra de rate limiting, complementados no proxy e Spring. |
| Midia | R2 Standard: 10 GB, 1 milhao Class A e 10 milhoes Class B gratuitos; excedente de storage US$ 0,015/GB-mes; egress gratuito | **R2 Standard.** Nao usar Infrequent Access para imagens acessadas com frequencia. |
| Backup externo | Backblaze B2 pay-as-you-go a partir de US$ 6,95/TB-mes, sem minimo de arquivo/duracao e com egress gratuito ate 3 vezes o storage medio | **B2 em conta separada.** Storj tem minimo mensal de US$ 5 e Wasabi e voltado a volumes maiores, logo ambos perdem em 20 GB. |
| Mensageria | SNS/SQS Standard, primeiro 1 milhao de requests SQS/mes gratuito e primeiro 1 milhao de requests SNS/mes gratuito | **Manter.** Cinco polls longos continuos geram cerca de 648 mil receives vazios/mes, ainda dentro da franquia, mas envio, delete e redelivery tambem contam. |
| E-mail transacional | SES a la carte US$ 0,10/mil; Resend Free 3 mil/mes e 100/dia; Brevo Free 300/dia; Postmark Basic US$ 15/10 mil | **SES a la carte.** Nao contratar IP dedicado, VDM ou plano mensal no inicio. Resend e a alternativa mais simples caso a operacao do SES atrase. |
| Monitoramento externo | UptimeRobot Free: 50 monitores a cada 5 minutos; Better Stack Free: 10 monitores/heartbeats a cada 3 minutos e telemetria limitada | **UptimeRobot Free** para disponibilidade; metricas locais e alertas de backup/disco continuam obrigatorios. |
| Dominio | Registro.br: R$ 40 por um ano ou R$ 364 por dez anos | **Um ano inicialmente**, nameservers delegados a Cloudflare. DNS nao acrescenta mensalidade. |
| Load balancer | Lightsail US$ 18/mes; Cloudflare Load Balancing a partir de US$ 5/mes | **Nenhum no inicio.** Lightsail LB somente quando existirem duas instancias de aplicacao na mesma arquitetura. |

### 11.2 Premissas comuns dos orcamentos

O bloco comum usado abaixo e US$ 0,889/mes:

| Item | Premissa | US$/mes |
|---|---:|---:|
| R2 Standard | 20 GB, dos quais 10 GB faturados; operacoes dentro da franquia | 0,150 |
| B2 | 20 GB a US$ 6,95/TB, sem descontar eventual franquia | 0,139 |
| SES | 1.000 e-mails enviados | 0,100 |
| SNS/SQS e observabilidade AWS | reserva para excedentes pequenos | 0,500 |
| **Total comum** | | **0,889** |

O snapshot Lightsail foi estimado de modo conservador como 80 GB x
US$ 0,05/GB-mes = US$ 4. A AWS cobra os dados de snapshot efetivamente armazenados;
portanto, a parcela real pode ser menor. B2 protege banco e WAL; snapshot protege a
recuperacao rapida do host, mas nenhum dos dois substitui teste de restauracao.

### 11.3 Orcamentos comparados

| Cenario | Composicao principal | US$/mes | R$/mes com dominio | Variabilidade |
|---|---|---:|---:|---|
| Piso economico | Lightsail 4 GiB + PostgreSQL local + B2, sem snapshot do host | 24,89 | 131,70 | Baixa; recuperacao mais lenta e risco maior. |
| **Economico seguro recomendado** | Lightsail 4 GiB + PostgreSQL local + snapshot ate 80 GB + B2 | **28,89** | **152,33** | Baixa; storage, requests, e-mail e cambio podem crescer. |
| Hostinger KVM 1 promocional | 1 vCPU/4 GiB/50 GB, backup semanal e contrato de 24 meses | n/a | 37,91 | Baixa durante o contrato; apenas 1 vCPU fica abaixo do dimensionamento aprovado. |
| Hostinger KVM 2 promocional | 2 vCPU/8 GiB/100 GB, backup semanal e contrato de 24 meses | n/a | 51,91 | Baixa durante o contrato; pagamento antecipado e renovacao maior. |
| Hostinger KVM 2 na renovacao publicada | Mesma configuracao, renovacao atual de R$ 77,99/mes por 24 meses | n/a | 85,91 | A taxa de renovacao pode ser alterada pelo provedor. |
| DigitalOcean equivalente | Droplet 4 GiB + backup semanal de 20% + PostgreSQL local + B2 | 29,69 | 156,45 | Baixa; latencia/regiao precisam ser validadas. |
| Neon gerenciado continuamente ativo | Lightsail 2 GiB + snapshot de 60 GB + Neon 0,25 CU ativo 730 h + 1 GB | 35,58 | 186,86 | Media; compute do banco e por uso. |
| PostgreSQL Lightsail gerenciado | Lightsail 2 GiB + snapshot de 60 GB + banco criptografado 2 GiB | 45,89 | 240,01 | Baixa; operacao do banco e mais simples. |
| AWS modular | EC2 `t4g.small` + RDS `db.t4g.micro` + Cloudflare/R2/B2 | 57,70 | 300,92 | Media; credits, storage, logs e transferencia variam. |
| AWS completa anteriormente estudada | EC2 + RDS + CloudFront + WAF + S3 + Vercel Pro | 95,76 | 497,22 | Alta; varios medidores por request, GB e log. |

Existe um valor teorico de R$ 119,89/mes para Lightsail 2 GiB + Neon ativo somente
oito horas por dia. Ele nao e orcamento de producao: o backend pode acessar o banco
continuamente por sessao, outbox, jobs e consumidores, impedindo o scale-to-zero.

### 11.4 Recomendacao final aprovada

Adotar o cenario **Economico seguro recomendado**, com teto tecnico estimado de
R$ 152,33/mes pela PTAX informada. Reservar **R$ 170/mes no caixa** para absorver cerca
de 10% de spread/variacao, sem confundir essa reserva com preco contratado.

Configuracao inicial:

- Amazon Lightsail Sao Paulo, Linux, IPv4, 2 vCPU, 4 GiB, 80 GB SSD e 2 TB;
- PostgreSQL 18 local, porta 5432 privada, limites de memoria e pool pequeno;
- snapshot automatico Lightsail e backup PostgreSQL/WAL criptografado no B2;
- Cloudflare Free na borda e R2 Standard privado para midia;
- SNS/SQS Standard e SES a la carte;
- UptimeRobot Free e alertas internos para disco, memoria e falha de backup;
- Registro.br por um ano; frontend estatico servido pelo reverse proxy da instancia;
- nenhum load balancer, Vercel Pro, Redis, Kafka ou banco gerenciado no lancamento.

Migrar primeiro o banco para Lightsail Managed PostgreSQL criptografado ou Neon se a
equipe nao conseguir manter patch, backup, PITR e restore testados. Essa mudanca custa
aproximadamente R$ 88 ou R$ 35 adicionais por mes, respectivamente, sobre o cenario
recomendado sob estas premissas. Adicionar load balancer somente junto da segunda
instancia e da separacao do banco; antes disso ele nao remove o ponto unico de falha.

Fontes adicionais consultadas:

- [Amazon Lightsail pricing](https://aws.amazon.com/lightsail/pricing/)
- [Lightsail em Sao Paulo](https://aws.amazon.com/about-aws/whats-new/2026/06/amazon-lightsail-aws-regions/)
- [Lightsail snapshots](https://docs.aws.amazon.com/lightsail/latest/userguide/amazon-lightsail-faq-snapshots.html)
- [DigitalOcean backup pricing](https://docs.digitalocean.com/products/backups/details/pricing/)
- [Supabase pricing](https://supabase.com/pricing)
- [Neon usage-based pricing](https://neon.com/blog/new-usage-based-pricing)
- [Cloudflare plans](https://www.cloudflare.com/plans/)
- [Cloudflare R2 pricing](https://developers.cloudflare.com/r2/pricing/)
- [Backblaze B2 pricing](https://www.backblaze.com/cloud-storage/pricing)
- [Amazon SES pricing](https://aws.amazon.com/ses/pricing/)
- [Amazon SQS pricing](https://aws.amazon.com/sqs/pricing/)
- [Amazon SNS pricing](https://aws.amazon.com/sns/pricing/)
- [UptimeRobot pricing](https://uptimerobot.com/pricing/)
- [Better Stack pricing](https://betterstack.com/pricing)
- [Registro.br - pagamento de dominio](https://registro.br/ajuda/pagamento-de-dominio/)
- [Banco Central - ultima PTAX](https://ptax.bcb.gov.br/ptax_internet/consultarUltimaCotacaoDolar.do)

### 11.5 Cotacao Hostinger e trade-offs

Cotacao adicionada em 2026-09-19. A Hostinger possui localizacao VPS no Brasil, mas a
documentacao publica consultada nao identifica a cidade. A disponibilidade depende de
capacidade no momento da ativacao. Portanto, Brasil deve ser selecionado no checkout e
latencia para clientes, Mercado Pago e AWS `sa-east-1` deve ser medida antes do go-live.

#### Planos publicados

| Plano | Recursos | Oferta equivalente mensal | Total inicial de 24 meses | Renovacao publicada |
|---|---|---:|---:|---:|
| KVM 1 | 1 vCPU, 4 GiB, 50 GB NVMe, 4 TB | R$ 29,99 | R$ 719,76 | R$ 59,99/mes por 24 meses, total R$ 1.439,76 |
| **KVM 2** | **2 vCPU, 8 GiB, 100 GB NVMe, 8 TB** | **R$ 43,99** | **R$ 1.055,76** | **R$ 77,99/mes por 24 meses, total R$ 1.871,76** |
| KVM 4 | 4 vCPU, 16 GiB, 200 GB NVMe, 16 TB | R$ 59,99 | R$ 1.439,76 | R$ 149,99/mes por 24 meses, total R$ 3.599,76 |

O valor mensal anunciado e o total do contrato dividido por 24. A pagina informa que
todos os planos sao pagos antecipadamente e a pagina brasileira anuncia parcelamento
em ate 12 vezes. No KVM 2, isso representa R$ 1.055,76 comprometidos na compra ou cerca
de R$ 87,98 por parcela em 12 vezes, antes dos servicos externos. Cancelar o servico
nao deve ser interpretado como mensalidade sem fidelizacao economica; a devolucao
depende da politica de reembolso aplicavel.

O dominio gratuito anunciado nao foi descontado. A decisao continua sendo registrar o
`.com.br` diretamente no Registro.br para preservar titularidade, previsibilidade de
renovacao e independencia do provedor de infraestrutura.

#### Custo completo da arquitetura na Hostinger

O bloco externo permanece R$ 7,92/mes: R2, B2, SES, reserva SNS/SQS/observabilidade e
provisao do Registro.br. O backup semanal do VPS ja esta incluido. B2 continua
obrigatorio para PostgreSQL/WAL porque o backup do proprio provedor nao e independente
da conta Hostinger nem possui granularidade suficiente para o RPO de 15 minutos.

| Cenario Hostinger | Servidor | Externos e dominio | Total equivalente mensal | Desembolso do bloco de servidor |
|---|---:|---:|---:|---:|
| KVM 1, primeiros 24 meses | R$ 29,99 | R$ 7,92 | R$ 37,91 | R$ 719,76 na contratacao |
| KVM 1, renovacao publicada | R$ 59,99 | R$ 7,92 | R$ 67,91 | R$ 1.439,76 por mais 24 meses |
| **KVM 2, primeiros 24 meses** | **R$ 43,99** | **R$ 7,92** | **R$ 51,91** | **R$ 1.055,76 na contratacao** |
| **KVM 2, renovacao publicada** | **R$ 77,99** | **R$ 7,92** | **R$ 85,91** | **R$ 1.871,76 por mais 24 meses** |
| KVM 2, media dos primeiros 48 meses | R$ 60,99 | R$ 7,92 | **R$ 68,91** | pressupoe uma renovacao pelo preco hoje publicado |

Se o KVM 2 for parcelado em 12 vezes, o fluxo de caixa aproximado nos primeiros 12
meses e R$ 95,90/mes incluindo o bloco externo; no segundo ano permanece somente o
bloco externo ja pago separadamente. Isto e fluxo de caixa, nao custo mensal do
servico. Nos primeiros 24 meses, toda a arquitetura soma aproximadamente R$ 1.245,80.

Comparado ao Lightsail recomendado de R$ 152,33/mes, o KVM 2 economiza R$ 100,42/mes,
ou 65,92%, durante a promocao. Mesmo na renovacao atualmente publicada, o total de
R$ 85,91 continua R$ 66,42 abaixo do Lightsail. A comparacao nao e perfeitamente
simetrica: o Lightsail inclui snapshots diarios cobrados no orcamento, enquanto a
Hostinger inclui backup completo semanal com retencao curta.

#### Vantagens da Hostinger KVM 2

- preco em reais, reduzindo exposicao cambial do maior componente;
- 2 vCPU, 8 GiB e 100 GB NVMe, o dobro da memoria e mais disco que o Lightsail aprovado;
- localizacao no Brasil e franquia de 8 TB, sujeitas a confirmacao no checkout;
- IPv4 dedicado, firewall, mitigacao DDoS, rede de 1 Gbps e backup semanal incluidos;
- virtualizacao KVM e acesso root, permitindo o mesmo Docker/Java/PostgreSQL;
- API publica e painel simples; upgrade de plano sem redesenhar a aplicacao;
- custo de entrada e renovacao publicada menores que o Lightsail nas premissas atuais.

#### Desvantagens e riscos

- a oferta exige compromisso financeiro de 24 meses; o valor de R$ 43,99 nao e uma
  instancia mensal descartavel como o Lightsail;
- a renovacao publicada sobe 77,29%, de R$ 43,99 para R$ 77,99, e os termos permitem
  que o provedor altere a taxa de renovacao antes do proximo periodo;
- VPS e autogerenciada e o suporte e parcial: sistema operacional, PostgreSQL,
  seguranca, tuning, monitoramento e restauracao continuam com a equipe;
- backup padrao e semanal e mantem poucos pontos. A restauracao bloqueia o VPS, pode
  demorar horas e backups/snapshots de VPS nao podem ser baixados diretamente;
- a pagina brasileira atual diz que apenas um snapshot manual e mantido e expira em um
  dia; documentacao Hostinger mais antiga menciona prazo diferente. Confirmar no hPanel
  e nao depender desse snapshot como copia duravel;
- politica de CPU: 100% sustentado por mais de 180 minutos nao e suportado e pode
  causar reducao automatica de capacidade. Alarmar CPU e subir de plano antes disso;
- SLA publicado e 99,9%, mas a compensacao e credito de apenas 5% e possui varias
  exclusoes; nao transforma uma unica VPS em alta disponibilidade;
- a pesquisa oficial nao encontrou um load balancer regional gerenciado e uma rede
  privada equivalentes ao caminho Lightsail. Antes da fase com duas replicas, validar
  o produto disponivel ou usar Cloudflare Load Balancing/migrar de provedor;
- ecossistema de IaC, observabilidade, identidade e banco gerenciado e menos integrado
  que AWS. A API ajuda, mas deve ser testada antes de prometer recriacao automatica;
- aplicacao no Brasil acessando SNS/SQS/SES na AWS precisa de teste de latencia,
  timeout, retry e custo de transferencia, embora o volume inicial seja pequeno.

#### Veredito Hostinger

O KVM 1 e o menor custo absoluto, mas **nao substitui de forma equivalente** o tamanho
aprovado: possui apenas uma vCPU para Spring Boot, PostgreSQL, proxy, backup e sistema.
Pode servir para homologacao ou MVP de trafego comprovadamente baixo, nao como escolha
padrao sem teste de carga.

O **KVM 2 e o melhor custo-beneficio entre os provedores pesquisados**, desde que a
empresa aceite pagar/parcelar 24 meses e aceite um caminho de escala menos integrado.
Ele passa a ser a recomendacao financeira candidata, mas nao substitui automaticamente
a decisao aprovada pelo Lightsail ate haver confirmacao explicita do responsavel. Antes
da contratacao, executar teste de carga, confirmar localizacao Brasil, preco final com
tributos, politica de reembolso, renovacao, backup e recursos realmente exibidos no
checkout.

Fontes Hostinger:

- [Hostinger VPS Brasil - planos, recursos e renovacao](https://www.hostinger.com/br/servidor-vps)
- [Localizacoes de servidores Hostinger](https://support.hostinger.com/pt/articles/1583267-onde-estao-localizados-os-servidores-da-hostinger)
- [Backups e snapshots de VPS](https://www.hostinger.com/br/support/1583232-como-fazer-backup-ou-restaurar-um-servidor-vps-hostinger/)
- [Limite de uso de CPU do VPS](https://www.hostinger.com/br/support/6899741-o-que-e-o-limite-de-uso-da-cpu-na-vps-na-hostinger/)
- [Contrato, SLA e disposicoes de VPS](https://www.hostinger.com/br/legal/contrato-de-hospedagem)
- [Termos de renovacao e alteracao de taxas](https://www.hostinger.com/br/legal/termos-de-servico-universal)
- [Politica de reembolso](https://www.hostinger.com/br/legal/refund-policy)
