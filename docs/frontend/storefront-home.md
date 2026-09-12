# Home do storefront

## Organização

- `pages/HomePage.tsx`: carregamento, erro, navegação e links diretos para seções.
- `features/home/useHome.ts`: coordena a API da home e a seleção de produtos em destaque, com cancelamento de requisições.
- `features/home/home-model.ts`: prepara navegação e imagens da curadoria sem modificar a resposta da API.
- `features/home/HomeSections.tsx`: compõe as seções na ordem publicada pelo back e insere os blocos editoriais complementares.
- `components/common/Reveal.tsx`: animação de entrada por seção, com suporte a movimento reduzido e foco por teclado.
- `styles/pages/home/sections/`: estilos locais de cada seção; navegação em `styles/layout/` e movimento em `styles/global/`.

## Conteúdo e integrações

Hero, categorias, lançamentos e musas consomem `GET /api/v1/storefront/home`. Seções sem conteúdo não recebem dados fictícios. Os favoritos editoriais consomem produtos marcados como destaque via `GET /api/v1/products?featured=true&size=3`; não representam um ranking de vendas.

A galeria social reutiliza imagens da curadoria publicada e leva ao perfil da marca. Não é um feed conectado à API do Instagram. Manifesto e benefícios são textos editoriais do front.

As musas respeitam ordem, publicação, imagens desktop/mobile, enquadramento e destino do botão definidos pelo back. A primeira é o destaque editorial. As demais ficam em grade no desktop e trilho horizontal no celular; coleções extensas têm rolagem própria, sem descartar registros recebidos.

## Cadastro de musas no admin

Em **Storefront > Musas**, cadastre nome e foto. Subtítulo, depoimento e botão para o look são opcionais. É possível enviar a imagem no próprio formulário, conforme a permissão de mídia. Descrição acessível, imagem mobile e enquadramento ficam em opções recolhidas.

Salve antes de publicar. Agendamento é opcional; publicação, arquivamento e reordenação usam os endpoints existentes e controle de versão. Musas arquivadas continuam disponíveis para consulta. A publicação depende também de a seção estar habilitada na configuração da home.

## Newsletter

`POST /api/v1/newsletter/subscriptions` recebe `{ "email": "cliente@example.com", "consent": true }` e retorna `204`. O cliente compartilhado mantém a proteção CSRF. O back valida e normaliza o endereço e registra consentimento, versão e origem, sem revelar se o e-mail já estava cadastrado.

A migration `V202609111200__newsletter_subscriptions.sql` cria o schema `newsletter`; o backend atualizado deve ser reiniciado para aplicar o Flyway. Esta entrega registra inscrições, mas não envia campanhas. Confirmação por e-mail, cancelamento de inscrição e provedor de disparo precisam ser implementados antes de operar campanhas.

## Limites e validação

Esta entrega se restringe à home e ao gerenciamento editorial de musas. As páginas de catálogo, produto, desejos, sacola e conta não são implementadas pela home. O coração do card mantém o estado local já existente; não há persistência de favoritos nesta entrega.

Verificações: `corepack pnpm typecheck`, `corepack pnpm lint`, `corepack pnpm test` e `corepack pnpm build` em `code/front`. No back, executar `NewsletterSubscriptionControllerTest`, `NewsletterSubscriptionIntegrationTest`, `IdentitySecurityConfigurationTest` e `ArchitectureVerificationTest`. O teste de persistência usa PostgreSQL via Testcontainers.

Revisão visual realizada em desktop e 390 px, com dados de teste isolados: zero, uma e doze musas, rolagem, erro e nova tentativa de inscrição, e formulário simplificado. Nenhum conteúdo de teste é publicado pela aplicação.
