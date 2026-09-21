# SPACE FIT — Guia e prompts para Google Stitch

Este arquivo adapta o briefing da SPACE FIT para o fluxo real do Google Stitch. O Stitch aceita prompt em linguagem natural e referências visuais; por isso, o conteúdo essencial do Brand Guide e do Design System está resumido dentro dos prompts. Os arquivos Markdown originais continuam sendo a fonte de verdade do projeto, mas seu conteúdo não deve depender de upload direto no Stitch.

## Arquivos para usar como referência visual

Envie, nesta ordem, quando o Stitch permitir anexar imagens:

1. `docs/10-client/assets/design-system.png` — referência visual principal; paleta, tipografia, fotografia, voz e componentes.
2. `docs/10-client/assets/logo-sem-fundo.png` — logo principal para superfícies claras.
3. `docs/10-client/assets/logo-com-fundo.png` — logo negativa para superfícies Space Navy.

Não envie código Java, arquivos do backend, testes, migrations, Postman ou documentação técnica dos módulos. Eles não ajudam a geração visual no Stitch.

Se o Stitch aceitar apenas uma imagem por geração, use primeiro `desing-system.png`. Na iteração seguinte, anexe a versão de logo adequada ao fundo da tela.

## Como usar

1. Acesse `https://stitch.withgoogle.com` e crie um projeto Web chamado `SPACE FIT — E-commerce`.
2. Anexe `desing-system.png` e cole o **Prompt 0 — contexto mestre**.
3. Gere primeiro a Home Desktop com o **Prompt 1**. Escolha a variação mais fiel à referência, não simplesmente a mais decorada.
4. Use a conversa do mesmo projeto para gerar a versão Mobile com o **Prompt 2**.
5. Continue no mesmo projeto, uma família de telas por vez, usando os Prompts 3 a 7. Isso preserva melhor o contexto visual.
6. Se uma geração se afastar da marca, use o **Prompt de correção de identidade** antes de continuar.
7. Ao concluir cada tela, exporte/copie para o Figma e exporte também o código gerado. Trate esse código como base visual, não como integração pronta com a API.

As telas da proprietária são um produto operacional separado. Depois de concluir ou estabilizar o storefront, use o guia [owner-prompts.md](./owner-prompts.md) em um segundo projeto do Stitch chamado `SPACE FIT — Gestão`.

Como o Stitch limita cada compartilhamento/exportação a 16 telas selecionadas, siga os lotes definidos em [`.stitch/EXPORT-BATCHES.md`](../../../../.stitch/EXPORT-BATCHES.md). O limite é por operação; não é necessário reduzir o escopo nem criar projetos duplicados.

## Prompt 0 — contexto mestre

Cole este prompt antes de pedir a primeira tela:

```text
Atue como Senior Product Designer e UI/UX Designer especializado em e-commerce de moda feminina. Você criará uma família consistente de interfaces web responsivas para a SPACE FIT, uma boutique brasileira de moda fitness feminina.

Use a imagem anexada do Brand/Design System como referência visual autoritativa. Preserve a identidade e a logo anexada; nunca redesenhe, reescreva, estilize, distorça ou substitua a marca. Quando não for possível inserir a logo real, reserve claramente sua área e use o asset anexado, sem tentar recriá-lo com texto.

POSICIONAMENTO
- Boutique de moda fitness feminina: moda + fitness + lifestyle.
- Sensação: elegante, feminina sem clichês, moderna, próxima e confiante.
- Deve parecer uma curadoria de moda com fotografia protagonista.
- Não deve parecer dashboard, SaaS, marketplace genérico, academia hardcore, bodybuilding ou loja de suplementos.

IDENTIDADE VISUAL OBRIGATÓRIA
- Cor principal Space Navy #13243A.
- Fundos White #FFFFFF e Off White #F7F5F0.
- Acento Champagne #D8B98A apenas em pequenos detalhes, nunca como CTA principal recorrente.
- Texto principal Black #171717; texto secundário acessível #646464.
- Borda clara #E9E7E2.
- Títulos editoriais: Cormorant Garamond, pesos 500 ou 600.
- Interface, navegação, preços, botões e formulários: Montserrat, pesos 400, 500 ou 600.
- Distribuição visual aproximada da página: 55% White/Off White, 30% Space Navy, 10% Black/Gray, 5% Champagne.
- Sem neon, glow, gradientes tecnológicos, vermelho de marca, sombras pesadas, excesso de pills, cards, bordas ou cantos arredondados.

LINGUAGEM VISUAL
- Muito respiro, alinhamentos precisos e composição editorial.
- Fotografia grande de mulheres reais usando moda fitness, com diversidade de corpos, tons de pele e momentos de movimento/lifestyle.
- Produto e look devem dominar a tela. Evite imagens genéricas de academia e estética de performance extrema.
- Cards de produto muito limpos, sem container ornamental: foto 4:5, nome, preço, parcelamento opcional, cores, badge e favorito.
- Ícones outline simples, consistentes e com traço elegante. Não usar emojis como ícones.
- Cantos retos por padrão. Radius 4px para controles, 8px para modal e 16px apenas em usos editoriais justificados.
- Sombras somente para overlays, drawers, menus e elementos sticky.

LAYOUT E RESPONSIVIDADE
- Desktop de referência: 1440px, grid de 12 colunas, gutter lateral 64px em telas grandes, conteúdo até 1280px e área editorial até 1440px.
- Mobile de referência: 390px, grid de 4 colunas e gutter lateral 16px.
- Mobile não é desktop encolhido: reorganize a hierarquia, use drawers, scroll horizontal controlado e CTA sticky quando adequado.
- Alvos de toque com pelo menos 44x44px.

TIPOGRAFIA E HIERARQUIA
- Display: Cormorant Garamond 48–88px, line-height apertado e até 3 linhas curtas.
- H1: Cormorant Garamond 40–64px.
- H2: Cormorant Garamond 32–48px.
- Body: Montserrat 16px/26px.
- Small: Montserrat 14px/21px.
- Preço: Montserrat 18–24px/600.
- Botões: Montserrat 13px/600, caixa alta, tracking discreto.
- Um H1 claro por página e uma ação principal dominante por contexto.

CONTEÚDO E VOZ
- Idioma pt-BR e moeda BRL no formato “R$ 129,90”.
- Use “sacola”, “favoritos”, “tamanho”, “cor” e “indisponível”.
- Voz próxima, leve, confiante, feminina e moderna; frases curtas, humanas e sem exagero.
- Slogan oficial: “O melhor pré treino é sempre um look novo.”
- Frase editorial: “Academia não é desfile de moda. Pois aqui a gente vai como se fosse.”
- Instagram: @space_fit_. Envio para todo o Brasil.
- Não invente frete grátis, porcentagem de desconto, prazo, avaliações, telefone, e-mail, endereço, política ou promessa de desempenho.

ACESSIBILIDADE E ESTADOS
- Meta WCAG 2.2 AA.
- Não usar Champagne sobre White para texto e não depender apenas de cor para estados.
- Inputs sempre com label visível; foco claro; nomes longos devem quebrar linha.
- Considere loading, empty, error, success, unavailable e tamanho esgotado.
- Evite autoplay, carrossel automático, parallax forte, bounce e animações acima de 400ms.

SISTEMA DE COMPONENTES
Mantenha consistentes: Announcement Bar, Header, Footer, Button, IconButton, Input, Search, Select, Checkbox, Radio, Badge, Chip, Color Swatch, Size Selector, Quantity Selector, Breadcrumb, Tabs, Accordion, Toast, Modal, Drawer, Skeleton, Pagination, Product Card, Category Card, Product Gallery, Product Grid, Price, Cart Item, Order Item, Order Status e Musas Space Fit.

Crie apenas a tela solicitada em cada mensagem. Preserve exatamente o mesmo sistema visual, header, footer, componentes e estilo fotográfico entre todas as gerações. Produza uma interface implementável, com conteúdo dinâmico e sem depender de tamanhos fixos de textos ou listas.
```

## Prompt 1 — Home Desktop 1440px

```text
Com base no contexto mestre e na referência anexada, crie a Home Desktop da SPACE FIT em 1440px.

Estrutura, nesta ordem:
1. Announcement bar Space Navy com “ENVIAMOS PARA TODO O BRASIL”.
2. Header elegante com logo oficial centralizada; navegação NOVO, CONJUNTOS, MACACÕES, TOPS, LEGGINGS e SHORTS; busca, conta, favoritos e sacola.
3. Hero editorial de grande impacto com fotografia de moda fitness feminina protagonista, H1 “Seu treino começa no look.”, apoio curto e CTA primário “VER NOVIDADES”. Garanta contraste real sobre a foto.
4. Categorias com imagens 4:5: Conjuntos, Macacões, Tops, Leggings e Shorts. Use composição editorial, não cinco cards pesados.
5. Novidades com Product Grid de 4 colunas e Product Cards limpos. Use nomes plausíveis apenas como conteúdo demonstrativo, preços em BRL e sem promoções inventadas.
6. Banner editorial Space Navy com a frase “Academia não é desfile de moda. Pois aqui a gente vai como se fosse.” e detalhe Champagne discreto.
7. Mais vendidos com fotografia dominante.
8. Seção “Musas Space Fit” com grid editorial assimétrico: uma imagem destaque em 6–7 colunas e conteúdos menores ao lado. Texto: “Nossas musas inspiram, usam e mostram que é real. Você também pode ser.”
9. Social/Instagram @space_fit_ com mosaico visual leve.
10. Benefícios objetivos, sem prometer o que não existe: compra fácil, escolha do look e envio para todo o Brasil.
11. Newsletter com label visível e CTA claro, sem inventar cupom.
12. Footer Space Navy com logo negativa, slogan, SHOP, AJUDA, SOCIAL e “Enviamos para todo o Brasil.”

Use container de conteúdo de 1280px, áreas editoriais até 1440px, 12 colunas e gutters laterais de 64px. Dê bastante respiro vertical. Não compacte a página e não transforme todas as seções em cards.
```

## Prompt 2 — Home Mobile 390px

```text
Agora crie a versão Mobile 390px da mesma Home, preservando identidade, conteúdo, fotografia e componentes.

Adapte de verdade para mobile:
- announcement bar compacto;
- header com menu, logo oficial, busca e sacola, todos com alvo mínimo de 44px;
- hero com crop mobile específico, texto legível e CTA confortável;
- categorias em scroll horizontal ou grid editorial coerente;
- Product Grid com 2 colunas e gap de 12px;
- banner editorial com 64px de padding vertical;
- Musas Space Fit em composição vertical com destaque primeiro e conteúdos secundários em scroll controlado;
- Instagram em grid compacto;
- SHOP e AJUDA do footer como accordions;
- preservar safe area e evitar qualquer scroll horizontal acidental.

Não apenas reduza o desktop. Reordene conteúdo, reduza texto secundário e mantenha fotografia e compra como prioridades.
```

## Prompt 3 — Catálogo Desktop e Mobile

```text
Crie a família de telas de Catálogo da SPACE FIT: Desktop 1440px e Mobile 390px, mantendo exatamente o design system e os componentes da Home aprovada.

Desktop:
- H1 “Todos os produtos”, breadcrumb e introdução editorial curta.
- Barra com contagem de resultados e ordenação.
- Sidebar de filtros em 3 colunas e Product Grid em 4 colunas.
- Filtros por Categoria, Tamanho, Cor, Preço e Disponibilidade usando accordion, checkbox e swatches acessíveis.
- Product Cards com foto 4:5, favorito, badge discreto quando aplicável, nome, preço, parcelamento opcional e cores.
- Paginação clara, sem aparência administrativa.

Mobile:
- 2 colunas de produtos com gap de 12px.
- Botões “FILTRAR” e “ORDENAR”; filtros abrem Drawer de tela adequada, com aplicar e limpar.
- Header compacto e navegação preservada.

Inclua variações visuais separadas para:
1. carregamento com skeleton preservando o grid;
2. busca/filtro vazio com “Ainda não encontramos um look com esses filtros.” e CTA “LIMPAR FILTROS”;
3. erro com “Não conseguimos carregar seus looks agora. Tente novamente.” e CTA “TENTAR NOVAMENTE”.
```

## Prompt 4 — Produto Desktop e Mobile

```text
Crie a página de detalhe de produto da SPACE FIT em Desktop 1440px e Mobile 390px, usando os mesmos componentes aprovados.

Use como produto demonstrativo “Macacão Aura” na cor Space Navy, sem inventar desconto, avaliação ou benefício técnico não comprovado.

Desktop:
- breadcrumb Home > Macacões > Macacão Aura;
- galeria em 7 colunas com imagens editoriais 4:5, frente, costas e detalhe do tecido;
- painel de compra em 5 colunas, podendo ficar sticky;
- H1, preço em BRL, parcelamento apenas como texto demonstrativo claramente substituível;
- Cor com label explícita e swatches;
- Tamanho com opções mínimas 44x44px, estado selecionado e um tamanho esgotado visível/disabled;
- link “GUIA DE MEDIDAS”;
- quantidade;
- favorito;
- CTA dominante “ADICIONAR À SACOLA” em Space Navy;
- cálculo/consulta de entrega sem prometer prazo;
- accordions: Descrição, Composição, Cuidados e Trocas;
- Produtos relacionados em 4 colunas.

Mobile:
- galeria com swipe e indicador acessível;
- informações essenciais logo após a imagem;
- CTA de compra sticky respeitando safe area;
- accordions e relacionados em 2 colunas ou scroll controlado.

Mostre também o estado em que o tamanho selecionado está esgotado, com a mensagem “Este tamanho está esgotado no momento.”, e o estado de produto indisponível com “Esse look saiu de cena por enquanto.”
```

## Prompt 5 — Sacola e Checkout

```text
Crie o fluxo de Sacola e Checkout da SPACE FIT em Desktop 1440px e Mobile 390px.

SACOLA
- Priorize um Cart Drawer elegante sobre a página atual.
- Inclua imagem do produto, nome, cor, tamanho, quantidade, preço, remover, subtotal e CTA “IR PARA O CHECKOUT”.
- Inclua estado vazio: “Sua sacola está esperando o próximo look.” e CTA “VER NOVIDADES”.
- Mobile pode usar drawer/tela quase inteira e deve respeitar safe area.

CHECKOUT
- Visual mais funcional e minimalista que a Home, ainda coerente com a marca.
- Etapas visíveis: Identificação, Entrega, Pagamento, Revisão e Confirmação.
- Desktop com formulário principal e resumo do pedido bem hierarquizado; Mobile em coluna única, resumo recolhível quando apropriado.
- Labels sempre visíveis, mensagens de validação no contexto, preservação dos dados em caso de erro.
- Não invente provedor de pagamento, frete grátis, prazo, desconto, política ou selo de segurança.
- Crie a confirmação com título editorial curto, resumo do pedido e próximos passos objetivos; sem confete.
```

## Prompt 6 — Autenticação, Conta, Pedidos e Favoritos

```text
Crie uma família consistente de telas Desktop 1440px e Mobile 390px para:

1. Login: e-mail, senha, “ENTRAR”, “Esqueci minha senha” e link para cadastro.
2. Cadastro: nome, e-mail, senha, confirmação necessária e consentimentos sem caixas pré-marcadas.
3. Recuperação de senha: estado visual future-ready, sem prometer integração já existente.
4. Minha Conta: saudação simples e navegação para Perfil, Endereços, Pedidos e Favoritos.
5. Perfil e Endereços: formulários claros e humanos.
6. Pedidos: lista e detalhe com Order Item e timeline/status de pedido.
7. Favoritos: Product Grid usando o Product Card oficial e estado vazio “Seus favoritos começam aqui.” com CTA “VER NOVIDADES”.

A área da cliente deve parecer extensão da boutique, não dashboard SaaS. Evite cards de métricas, gráficos, menu corporativo, excesso de caixas e ícones grandes. Use navegação simples, tipografia editorial nos títulos e Montserrat nas tarefas.
```

## Prompt 7 — Biblioteca de componentes e estados

```text
Usando as telas aprovadas como fonte visual, crie uma prancha de UI Kit da SPACE FIT em fundo Off White, organizada e implementável.

Inclua: Button, IconButton, Input, Search, Select, Checkbox, Radio, Badge, Chip, Color Swatch, Size Selector, Quantity Selector, Breadcrumb, Tabs, Accordion, Toast, Modal, Drawer, Skeleton, Pagination, Product Card, Category Card, Product Gallery, Product Grid, Price, Header, Footer, Cart Item, Order Item, Order Status e Musas Space Fit.

Mostre, quando aplicável: Default, Hover, Active, Focus, Disabled, Loading, Error e Unavailable. Use os tokens do contexto mestre. Não invente novos tons de marca. Garanta alvo touch de 44px, labels visíveis, foco perceptível e contraste WCAG AA.

Organize a prancha por Foundations, Actions, Forms, Navigation, Feedback e E-commerce. Não transforme o UI Kit em uma interface de dashboard.
```

## Prompt de correção de identidade

Use quando uma tela ficar genérica ou fugir do Brand Guide:

```text
Revise esta tela sem alterar sua função ou conteúdo. Ela se afastou da identidade SPACE FIT.

Corrija obrigatoriamente:
- faça a fotografia e o produto dominarem a composição;
- remova aparência de dashboard, SaaS ou marketplace genérico;
- reduza cards, bordas, pills, sombras e cantos arredondados decorativos;
- restaure Space Navy #13243A como assinatura e CTA principal;
- use White/Off White como superfícies predominantes e Champagne apenas como detalhe;
- use Cormorant Garamond nos títulos editoriais e Montserrat na interface;
- aumente respiro e refine alinhamentos;
- mantenha a logo oficial anexada sem recriá-la;
- preserve responsividade, clareza de compra e contraste WCAG AA.

O resultado deve parecer uma boutique brasileira de moda fitness feminina: editorial, desejável, próxima e implementável.
```

## Prompt de revisão final

```text
Faça uma auditoria visual e corrija esta família de telas antes da exportação.

Verifique consistência entre Desktop 1440px e Mobile 390px; logo oficial; cores e tipografia; headers, footers e Product Cards; hierarquia de CTA; fotografia protagonista; grids e espaçamentos; textos em pt-BR; formatos de preço BRL; estados loading/empty/error/unavailable; labels, contraste e alvos touch; conteúdo dinâmico sem truncamentos; ausência de estética SaaS e de promessas comerciais inventadas.

Preserve o que já está correto. Faça somente correções que aumentem fidelidade ao Brand Guide, usabilidade, acessibilidade e consistência.
```

## O que exportar do Stitch

Para cada tela aprovada:

- versão Desktop 1440px;
- versão Mobile 390px;
- cópia para Figma ou export equivalente;
- código frontend gerado;
- uma captura PNG para comparação visual;
- registro do prompt final usado na geração.

O código exportado não deve ser conectado diretamente ao backend sem revisão. Antes da implementação, componentes, rotas, contratos de API, autenticação, estoque, preço e acessibilidade precisam ser reconciliados com a arquitetura real da SPACE FIT.
