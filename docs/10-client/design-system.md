# SPACE FIT — Frontend Design System

## Sobre este documento

Este documento transforma o [Brand Guide da SPACE FIT](../01-product/brand-guide.md) em regras concretas para o e-commerce. Ele é a referência para design, conteúdo, implementação frontend, revisão visual e geração de interface por agentes de IA.

Este arquivo é uma especificação, não uma implementação. Os exemplos CSS documentam contratos visuais; nenhum componente, página ou framework é criado nesta etapa.

> **Paleta vigente (12/09/2026):** a seção 2 e a [paleta oficial](../01-product/brand-guide.md#5-paleta-oficial) substituem referências históricas a Navy nas seções de componentes abaixo. White, Off White, Champagne, Gray e Black permanecem; Lilás e Lilás suave foram acrescentados.

### Escopo

- storefront responsivo da SPACE FIT;
- home, categoria/listagem, busca e produto;
- favoritos e cart drawer;
- componentes compartilhados;
- estados, acessibilidade, animação e integração futura com API;
- seção editorial `MusasSpaceFit`.

A especificação anterior do checkout de pagamento foi preservada como documento legado em [`payment-checkout.md`](../../support/legacy-docs/frontend/payment-checkout.md); ela não substitui a baseline atual de requisitos e ADRs. Área administrativa, autenticação e tecnologia de framework serão documentadas quando seus módulos forem definidos.

## 1. Direção de experiência

### 1.1 Resultado visual esperado

O frontend deve parecer uma **boutique brasileira de moda fitness feminina**: editorial, leve, confiante, próxima e claramente comprável. A fotografia cria desejo; a interface organiza a decisão sem disputar atenção.

Ordem de prioridade:

1. Produto.
2. Fotografia.
3. Espaço em branco.
4. Tipografia.
5. Clareza.
6. Conversão.

Conversão não significa adicionar mais elementos. Significa tornar produto, variação, preço, disponibilidade, entrega e ação fáceis de entender.

### 1.2 Princípios de UI

#### Produto antes da moldura

Fotos, nomes e preços são o conteúdo principal. Bordas, sombras e fundos existem somente quando ajudam a separar função ou estado.

#### Editorial, mas utilizável

Cormorant Garamond, grandes imagens e composições assimétricas criam moda. Montserrat, grid, contraste e controles previsíveis garantem compra.

#### Espaço é parte da identidade

O respiro não é área vazia a preencher. Ele constrói elegância e permite que cada look tenha presença.

#### Uma ação principal por contexto

Cada seção ou etapa deve ter um CTA dominante. Lilás suave colore os botões; Lilás marca hover e detalhes. Rosa Blush substitui o antigo Navy e Champagne permanece nos detalhes.

#### Mobile é o caso principal

A maioria das decisões deve funcionar primeiro em largura pequena, toque e conexão variável. Desktop amplia composição e fotografia; não define sozinho a estrutura.

#### Proximidade com precisão

Microcopy pode ser leve e fashion, mas informações de preço, estoque, erro, entrega e tamanho são objetivas.

### 1.3 Aparências proibidas

Não transformar o storefront em:

- dashboard, painel ou SaaS;
- marketplace genérico cheio de caixas;
- grade de cards com borda e sombra em todas as áreas;
- site esportivo agressivo, escuro, vermelho ou neon;
- interface tecnológica com glow, glassmorphism ou gradientes chamativos;
- composição “fofa” baseada em excesso de ornamentos e cantos totalmente arredondados.

### 1.4 Regras de forma

- Não aplicar `border-radius` por padrão a toda superfície.
- `4px` é o raio normal de controles e botões.
- `8px` é reservado a overlays e superfícies que precisam se destacar.
- `16px` aparece apenas em elementos editoriais ou grandes overlays quando a composição justificar.
- Imagens editoriais podem ser retas; não precisam parecer cards.
- Sombra é funcional, principalmente para header sticky, drawer, modal e toast.
- Bordas finas separam campos e conteúdo; não emolduram todas as seções.
- Pills são permitidas em chips, pequenos badges e status, nunca como linguagem dominante.

## 2. Design tokens

### 2.1 Fonte de verdade

Tokens semânticos devem ser usados por componentes. A paleta oficial está em [Brand Guide](../01-product/brand-guide.md#5-paleta-oficial). Mudanças de cor devem atualizar os tokens compartilhados e a loja.

Exemplo normativo:

```css
:root {
  /* Paleta oficial */
  --brand-blush: #F2D2D2;
  --brand-lilac: #B65CC5;
  --brand-lilac-soft: #D89BDD;
  --brand-champagne: #D8B98A;
  --brand-off-white: #F7F5F0;
  --brand-white: #FFFFFF;
  --brand-ink: #171717;
  --brand-gray: #747474;

  /* Variações de acessibilidade para texto pequeno e CTA */
  --brand-lilac-text: #7F2D91;

  /* Typography families */
  --font-display: "Cormorant Garamond", Georgia, "Times New Roman", serif;
  --font-body: "Montserrat", "Helvetica Neue", Arial, sans-serif;

  /* Base border */
  --border-light: #E9E7E2;

  /* Radius */
  --radius-sm: 4px;
  --radius-md: 8px;
  --radius-lg: 16px;
  --radius-pill: 999px;

  /* Semantic text colors */
  --text-primary: var(--brand-ink);
  --text-heading: var(--brand-ink);
  --text-muted: #646464;
  --text-subtle: var(--brand-gray);
  --text-inverse: var(--brand-ink);
  --text-on-photo: var(--brand-white);
  --text-link: var(--brand-lilac-text);
  --text-disabled: var(--text-muted);

  /* Semantic backgrounds */
  --background-page: var(--brand-white);
  --background-subtle: var(--brand-off-white);
  --background-inverse: var(--brand-blush);
  --background-accent: var(--brand-blush);
  --background-disabled: #F0EEE9;
  --background-overlay: rgba(23, 23, 23, 0.52);

  /* Semantic borders */
  --border-subtle: var(--border-light);
  --border-default: var(--brand-gray);
  --border-strong: var(--brand-ink);
  --border-focus: var(--brand-lilac-text);

  /* Functional colors — feedback only, não são cores da marca */
  --color-success: #2F6B4F;
  --color-success-background: #EDF6F0;
  --color-warning: #815700;
  --color-warning-background: #FFF6E2;
  --color-error: #963747;
  --color-error-background: #FCEEF1;
  --color-info: var(--brand-ink);
  --color-info-background: #EEF2F6;

  /* Spacing — base 4px */
  --space-0: 0;
  --space-0-5: 2px;
  --space-1: 4px;
  --space-2: 8px;
  --space-3: 12px;
  --space-4: 16px;
  --space-5: 20px;
  --space-6: 24px;
  --space-8: 32px;
  --space-10: 40px;
  --space-12: 48px;
  --space-16: 64px;
  --space-20: 80px;
  --space-24: 96px;
  --space-30: 120px;
  --space-32: 128px;

  /* Font weights */
  --font-regular: 400;
  --font-medium: 500;
  --font-semibold: 600;
  --font-bold: 700;

  /* Responsive typography */
  --font-size-display: clamp(3rem, 6vw, 5.5rem);
  --font-size-h1: clamp(2.5rem, 4.5vw, 4rem);
  --font-size-h2: clamp(2rem, 3.5vw, 3rem);
  --font-size-h3: clamp(1.625rem, 2.5vw, 2.125rem);
  --font-size-body: 1rem;
  --font-size-small: 0.875rem;
  --font-size-caption: 0.75rem;
  --font-size-price: 1.125rem;
  --font-size-button: 0.8125rem;
  --font-size-navigation: 0.8125rem;

  /* Line heights */
  --line-height-display: 0.96;
  --line-height-heading: 1.08;
  --line-height-body: 1.625;
  --line-height-small: 1.5;
  --line-height-control: 1.25;

  /* Letter spacing */
  --tracking-tight: -0.02em;
  --tracking-normal: 0;
  --tracking-label: 0.04em;
  --tracking-action: 0.08em;
  --tracking-navigation: 0.1em;

  /* Sombras neutras e sutis */
  --shadow-sm: 0 1px 3px rgba(23, 23, 23, 0.10);
  --shadow-md: 0 10px 30px rgba(23, 23, 23, 0.14);
  --shadow-lg: 0 24px 64px rgba(23, 23, 23, 0.20);
  --shadow-sticky: 0 4px 18px rgba(23, 23, 23, 0.08);

  /* Focus */
  --focus-ring: 0 0 0 2px var(--brand-off-white), 0 0 0 4px var(--brand-lilac-text);
  --focus-ring-inverse: 0 0 0 2px var(--brand-ink), 0 0 0 4px var(--brand-champagne);

  /* Z-index */
  --z-base: 0;
  --z-sticky: 100;
  --z-dropdown: 200;
  --z-overlay: 400;
  --z-drawer: 500;
  --z-modal: 600;
  --z-toast: 700;
  --z-tooltip: 800;

  /* Motion */
  --duration-fast: 120ms;
  --duration-normal: 180ms;
  --duration-slow: 260ms;
  --ease-standard: cubic-bezier(0.2, 0, 0, 1);
  --ease-enter: cubic-bezier(0, 0, 0.2, 1);
  --ease-exit: cubic-bezier(0.4, 0, 1, 1);

  /* Layout */
  --container-content: 1280px;
  --container-wide: 1440px;
  --container-text: 68ch;
  --gutter-mobile: 16px;
  --gutter-tablet: 24px;
  --gutter-desktop: 40px;
  --gutter-large: 64px;

  /* Interactive sizes */
  --control-sm: 36px;
  --control-md: 44px;
  --control-lg: 52px;
  --touch-target-min: 44px;
}
```

### 2.2 Uso de cores semânticas

| Token | Uso |
|---|---|
| `--text-primary` | Corpo, preço e informação funcional |
| `--text-heading` | Títulos e links de assinatura |
| `--text-muted` | Texto secundário acessível sobre White e Off White |
| `--text-subtle` | Texto secundário sobre White; evitar em texto normal sobre Off White |
| `--background-page` | Superfície principal e-commerce |
| `--background-subtle` | Alternância editorial e agrupamento leve |
| `--background-inverse` | Footer, announcement bar e banners navy |
| `--background-accent` | Rosa Blush em áreas de destaque |

`--text-muted: #646464` é um neutro operacional mais escuro que Gray. Gray oficial não deve ser usado em texto pequeno sobre Off White.

`--border-subtle` é exclusivo de divisórias decorativas cuja ausência não impede compreensão. Campos e controles usam `--border-default`, pois sua borda precisa permanecer identificável com contraste não textual suficiente.

### 2.3 Cores funcionais

Success, warning e error aparecem somente em feedback, validação e status. O error usa um tom berry fechado para evitar o vermelho agressivo como estética; ainda assim deve ser reconhecível por texto e ícone.

- nunca usar cor funcional em hero, campanha ou decoração;
- nunca comunicar erro/sucesso somente por cor;
- ícone e mensagem acompanham o estado;
- o Lilás continua sendo o acento de ação mesmo em telas com feedback.

### 2.4 Tipografia aplicada

| Estilo | Tamanho | Família/peso | Entrelinha | Uso |
|---|---|---|---:|---|
| Display | `48–88px` fluido | Cormorant 500 | `0.96` | Hero e campanha, até três linhas curtas |
| H1 | `40–64px` fluido | Cormorant 500/600 | `1.02–1.08` | Um título principal por página |
| H2 | `32–48px` fluido | Cormorant 500/600 | `1.08` | Seções editoriais |
| H3 | `26–34px` fluido | Cormorant 600 | `1.1` | Subseções |
| Body | `16px` | Montserrat 400 | `26px` | Descrição e conteúdo |
| Small | `14px` | Montserrat 400/500 | `21px` | Apoio, parcelamento e metadata |
| Caption | `12px` | Montserrat 500 | `18px` | Legenda curta; não usar para informação crítica isolada |
| Price | `18px` | Montserrat 600 | `24px` | Preço atual |
| Button | `13px` | Montserrat 600 | `16px` | Caixa alta, tracking `0.08em` |
| Navigation | `13px` | Montserrat 500/600 | `18px` | Caixa alta, tracking `0.1em` |

Regras:

- o browser pode aumentar texto a 200% sem sobreposição ou perda;
- tamanho mínimo funcional é `12px`, reservado a legenda não essencial;
- descrição de produto nunca usa `12px`;
- títulos não recebem caixa alta automaticamente;
- preço e controle nunca usam Cormorant Garamond;
- carregamento de webfont usa `font-display: swap` ou estratégia equivalente;
- reservar métricas/fallback para reduzir layout shift.

### 2.5 Espaçamento

- Escala baseada em `4px`; componentes usam preferencialmente múltiplos de 4.
- Espaço interno de controle: `12–20px` conforme tamanho.
- Entre título e subtítulo: `8–16px`.
- Entre bloco textual e CTA: `24–32px`.
- Entre seções de home: `48px` mobile, `72px` tablet, `96px` desktop e até `120px` large desktop.
- Espaçamento não deve ser reduzido só para exibir mais conteúdo “acima da dobra”.

### 2.6 Elevação

| Nível | Token | Aplicação |
|---|---|---|
| 0 | sem sombra | Conteúdo, produto, categorias e seções |
| 1 | `--shadow-sm` | Dropdown pequeno ou header após scroll |
| 2 | `--shadow-md` | Cart drawer, menu e toast |
| 3 | `--shadow-lg` | Modal focal |

Card de produto, categoria e banner não recebem sombra por padrão.

### 2.7 Z-index

Usar somente os tokens. Não criar valores como `9999` localmente.

```text
base < sticky < dropdown < overlay < drawer < modal < toast < tooltip
```

Um modal aberto torna drawers e conteúdo de fundo inertes. Tooltip não deve aparecer sobre modal se pertencer ao conteúdo inerte.

## 3. Grid e responsividade

### 3.1 Breakpoints mobile-first

| Faixa | Largura | Colunas | Gap | Gutter |
|---|---:|---:|---:|---:|
| Mobile | `0–767px` | 4 | `12px` | `16px` |
| Tablet | `768–1023px` | 8 | `20px` | `24px` |
| Desktop | `1024–1439px` | 12 | `24px` | `40px` |
| Large Desktop | `>=1440px` | 12 | `32px` | `64px` |

Breakpoints em `rem`, considerando base de 16px:

```css
/* Mobile é o padrão */
@media (min-width: 48rem) { /* Tablet: 768px */ }
@media (min-width: 64rem) { /* Desktop: 1024px */ }
@media (min-width: 90rem) { /* Large Desktop: 1440px */ }
```

Não usar breakpoint baseado em um aparelho específico. Adicionar um breakpoint intermediário somente quando o conteúdo quebrar, e documentá-lo.

### 3.2 Containers

| Container | Máximo | Uso |
|---|---:|---|
| Full bleed | Sem máximo | Hero, faixa navy, fotografia editorial |
| Wide | `1440px` | Home editorial e galerias amplas |
| Content | `1280px` | Header, listagem, PDP e footer interno |
| Text | `68ch` | Descrições, políticas e conteúdo editorial longo |

Padrão conceitual:

```css
.container {
  width: min(100% - (2 * var(--gutter-mobile)), var(--container-content));
  margin-inline: auto;
}
```

O gutter muda por breakpoint conforme os tokens. Full bleed pode encostar na viewport, mas texto e controles preservam safe area/gutter.

### 3.3 Comportamento responsivo

- Fluxo mobile é vertical e prioriza decisão imediata.
- Conteúdo não muda apenas de tamanho; pode mudar ordem, agrupamento e interação.
- Hover é aprimoramento de desktop, nunca requisito para descobrir ação.
- Tabelas comerciais viram blocos legíveis ou permitem scroll identificado; não comprimem colunas.
- Drawers mobile ocupam a largura necessária e respeitam `env(safe-area-inset-*)`.
- Imagens usam `srcset`/`sizes`, dimensões reservadas e recorte focal.
- Texto não fica sobre fotografia no mobile quando não houver contraste seguro.
- A navegação por teclado segue a ordem visual em todos os layouts.

## 4. Imagens e iconografia

### 4.1 Proporções

| Conteúdo | Proporção preferencial |
|---|---|
| Product card | `4:5` |
| Galeria de PDP | `4:5` por imagem |
| Category card | `3:4` ou `4:5`, consistente na mesma seção |
| Hero desktop | Full bleed, aproximadamente `16:7`, com altura controlada |
| Hero mobile | Asset dedicado `4:5` ou `3:4` |
| Musa editorial | Livre entre `4:5`, `3:4` e vertical longo dentro de layout definido |

- `object-fit: cover` é permitido em conteúdo editorial.
- Imagem de produto não deve cortar partes essenciais da peça; usar focal point ou `contain` quando necessário.
- Não esticar imagem para preencher proporção.
- Reservar `width`, `height` ou `aspect-ratio` evita layout shift.
- Texto e CTA permanecem HTML; não ficam gravados na imagem.

### 4.2 Iconografia

- estilo linear, simples e contemporâneo;
- stroke consistente entre `1.5px` e `2px` no tamanho de `20–24px`;
- cantos discretamente suaves, não caricatos;
- ícones padrão: busca, coração, conta, sacola, menu, fechar, chevron, seta e status;
- ícone nunca substitui label quando a ação não for universal;
- botões somente com ícone recebem `aria-label` e tooltip quando útil no desktop;
- não usar emoji como ícone de interface.

## 5. Estados interativos comuns

Todo componente interativo documenta e implementa os estados aplicáveis:

| Estado | Regra geral |
|---|---|
| Normal | Contraste, área clicável e hierarquia corretos |
| Hover | Mudança sutil de cor/linha/imagem; somente em ponteiro compatível |
| Active/pressed | Feedback imediato por cor e deslocamento de até `1px`; sem animação elástica |
| Focus-visible | Ring nítido, não removido; aparece para teclado e mecanismos equivalentes |
| Disabled | Sem ação, sem hover; estado visual e semântico `disabled`/`aria-disabled` correto |
| Loading | Preserva largura, bloqueia duplo envio e comunica progresso |
| Error | Texto claro, ícone quando necessário e cor funcional; foco vai para o erro apropriado |

Hover e focus não são o mesmo estado. Nunca retirar outline sem fornecer substituto mais visível.

## 6. Componentes fundamentais

### 6.1 Button

#### Anatomia

Label curta, ícone opcional e indicador de loading. Um botão não recebe subtítulo, badge ou duas ações.

#### Variantes

| Variante | Visual | Uso |
|---|---|---|
| Primary | Fundo Lilás suave `#D89BDD`, texto Black `#171717` | CTA comercial principal com contraste AA |
| Secondary | Fundo Off-white, borda e texto Preto suave | Ação secundária |
| Inverse | Fundo Off-white, texto Preto suave | CTA sobre fotografia escura ou Preto suave |
| Text | Sem caixa; texto Lilás escurecido `#7F2D91` com underline no hover | Ação terciária/editorial |
| Destructive | Borda ou fundo funcional error, uso restrito | Remoção destrutiva confirmada |

Rosa Blush identifica a marca. Champagne permanece como detalhe; Lilás suave colore a ação principal e as tags, com Lilás no hover e em detalhes.

#### Tamanhos

| Tamanho | Altura | Padding horizontal | Uso |
|---|---:|---:|---|
| Small | `36px` | `16px` | Desktop compacto; não é alvo touch isolado |
| Medium | `44px` | `20px` | Padrão |
| Large | `52px` | `24–32px` | Hero, PDP e cart drawer |

- raio padrão `4px`;
- label Montserrat `13px/600`, caixa alta e tracking `0.08em`;
- no mobile, CTA principal pode ocupar `100%` da largura;
- largura mínima evita botão curto demais, mas não força todos iguais.

#### Estados

- **Hover Primary:** Lilás `#B65CC5`, mantendo texto Black legível.
- **Active:** deslocamento vertical de `1px`, duração rápida.
- **Focus-visible:** `--focus-ring`; em fundo escuro, `--focus-ring-inverse`.
- **Disabled:** fundo disabled, texto disabled, cursor default; label permanece legível.
- **Loading:** spinner de `16–18px`, label pode permanecer como “ADICIONANDO...” e largura não muda.

### 6.2 IconButton

- tamanhos `36px`, `44px` e `48px`; em toque, hit area mínima `44px`;
- ícone visual `20–24px`;
- fundo transparente por padrão;
- hover Off White, active com leve deslocamento;
- focus igual aos botões;
- estado ativo de favorito usa coração preenchido Space Navy;
- badge da sacola não reduz a área do botão;
- disabled não responde e informa semântica;
- loading substitui ícone por spinner sem mudar tamanho.

### 6.3 Input

#### Estrutura

Label visível, campo, texto de ajuda e mensagem de erro. Placeholder é exemplo, não label.

- altura `48px` padrão e `52px` em formulários de alta prioridade;
- padding horizontal `16px`;
- fundo White, borda default `1px`, raio `4px`;
- texto Montserrat `16px` para evitar zoom automático em navegadores mobile;
- label `14px/500`, acima do campo, com `8px` de distância;
- ajuda `12–14px` com contraste acessível.

Estados:

- hover reforça borda sem sombra;
- focus usa borda Navy e focus ring discreto;
- filled mantém o mesmo fundo;
- error usa borda error e mensagem associada por `aria-describedby`;
- disabled usa fundo disabled e não confunde com readonly;
- readonly mantém legibilidade e sinal visual próprio;
- loading assíncrono usa indicador adjacente, sem bloquear digitação quando não necessário.

### 6.4 Select

- visual alinhado ao Input;
- chevron simples à direita, sem cobrir o valor;
- label sempre visível;
- opções seguem a ordem de negócio, não uma ordem aleatória do mock;
- custom select deve suportar teclado, typeahead, leitor de tela e fechamento por `Escape`;
- em mobile, o select nativo é preferível quando oferece melhor acessibilidade;
- placeholder “Selecione” não é uma opção válida após campo obrigatório;
- error, disabled, focus e loading seguem Input.

### 6.5 Checkbox

- caixa visual `20px`, raio máximo `4px`, hit area `44px`;
- label à direita, clicável;
- checked: fundo Navy e check White;
- indeterminate: traço White, usado em agrupamento de filtros;
- hover reforça borda;
- focus ring envolve controle, sem desaparecer ao clicar por teclado;
- disabled preserva estado marcado/desmarcado;
- erro de grupo aparece abaixo do conjunto, não em cada item.

### 6.6 Radio

- círculo visual `20px`, hit area `44px`;
- selected: anel Navy e centro Navy;
- navegar no grupo com setas conforme padrão ARIA;
- label descreve a escolha; cor nunca é representada apenas por bolinha;
- estados hover, focus, disabled e error seguem Checkbox;
- loading do grupo usa skeleton, não radios desabilitados fingindo conteúdo.

### 6.7 Badge

Badge informa atributo/status curto; não é clicável.

| Tipo | Visual |
|---|---|
| Novo | Navy com texto White |
| Promoção | Champagne com texto Navy |
| Indisponível | Off White com texto Black e borda |
| Musa/Editorial | White/Off White sobre imagem, se contraste permitir |

- altura `22–26px`, padding `6–8px`, caption Montserrat 600;
- raio `4px` ou pill apenas quando pequeno;
- no máximo dois badges simultâneos em product card;
- não animar continuamente;
- status não depende apenas da cor.

### 6.8 Chip

Chip representa filtro, escolha compacta ou valor removível.

- altura mínima `36px`; em mobile, hit area `44px`;
- default White com borda;
- selected Navy/White;
- removível inclui ícone fechar e label acessível;
- hover usa Off White;
- focus ring visível;
- disabled não pode ser removido;
- loading de filtros usa skeleton de chip;
- não substituir botões de tamanho por chips minúsculos.

### 6.9 Modal

- usado para tarefa focal, como guia de medidas, não para toda informação;
- largura comum `min(560px, viewport - gutters)`; variante large até `880px`;
- White, raio `8px`, shadow large;
- overlay Navy translúcido;
- título, fechar e ação com hierarquia clara;
- mobile pode ser full-screen quando o conteúdo for longo;
- foco entra no modal, fica contido e retorna ao acionador;
- `Escape` fecha quando não houver operação irreversível em andamento;
- background fica inerte e sem scroll;
- loading preserva cabeçalho/fechar e mostra skeleton ou progressivo;
- erro permanece no modal com recuperação, não fecha silenciosamente.

### 6.10 Drawer

Usado para cart, menu mobile e filtros.

- desktop: `400–480px`, conforme conteúdo;
- mobile: largura total ou quase total, respeitando safe areas;
- cart e filtros entram pela direita; navegação pode entrar pela esquerda;
- White, sem raio em tela cheia; shadow medium/large no limite;
- overlay, focus trap, `Escape`, fechar explícito e retorno de foco;
- header e footer podem ser sticky; conteúdo central rola;
- transição slide de `180–260ms`;
- loading e error ficam no contexto do drawer;
- somente um drawer permanece aberto.

### 6.11 Toast

- feedback breve que não bloqueia a ação;
- largura até `360px`, White, borda lateral de status e shadow medium;
- canto superior direito no desktop; abaixo do header e com gutter no mobile;
- duração típica `4–6s`, pausada em hover/foco;
- ação “DESFAZER” somente quando realmente suportada;
- sucesso usa `role=status`; erro urgente usa anúncio apropriado sem interromper excessivamente;
- máximo de três visíveis; novos itens entram de forma ordenada;
- toast não substitui erro persistente de formulário;
- loading não é toast.

### 6.12 Tooltip

- apenas informação complementar curta;
- Navy com texto White, até `240px`, raio `4px`;
- abre por hover e foco, fecha com `Escape`;
- não contém controles interativos;
- não guarda informação obrigatória para concluir compra;
- em touch, preferir label, disclosure ou popover acessível;
- disabled control que precisa de explicação recebe wrapper/descrição acessível.

### 6.13 Skeleton

- replica a geometria final para evitar salto;
- usa Off White e Border Light, sem champagne;
- product card preserva `4:5`, duas linhas e preço;
- animação shimmer sutil, até `1.2s`, somente quando movimento for permitido;
- `prefers-reduced-motion` remove shimmer e mantém superfície estática;
- não anunciar cada bloco ao leitor de tela; o container comunica “Carregando”.

### 6.14 Breadcrumb

- nav semântica com `aria-label="Breadcrumb"`;
- Montserrat `12–14px`, links muted e item atual primary;
- separador chevron discreto, oculto do leitor de tela;
- mobile pode mostrar apenas “voltar para categoria” visualmente, preservando trilha semântica quando adequado;
- nomes vêm da API/rota, sem IDs técnicos;
- não usar breadcrumb como título da página.

### 6.15 Pagination

- desktop: anterior, páginas próximas, atual e próxima;
- mobile: anterior, posição resumida e próxima;
- alvo mínimo `44px`;
- página atual Navy/White, com `aria-current="page"`;
- disabled para limites, focus visível;
- mudanças preservam filtros/ordenação e levam foco ao início dos resultados;
- loading desabilita repetição sem apagar a lista abruptamente;
- URLs paginadas devem ser navegáveis quando a estratégia de SEO exigir.

### 6.16 Tabs

- usadas somente entre conjuntos equivalentes de conteúdo;
- label Montserrat 500/600, sem pill/card por padrão;
- ativa: texto Navy e underline `2px`;
- hover reforça texto; focus ring visível;
- teclado segue padrão de tabs;
- em mobile, rolagem horizontal com indicação de conteúdo adicional;
- loading aparece no painel, não troca a tab por skeleton;
- não usar tabs para etapas obrigatórias de checkout.

### 6.17 Accordion

- usado em descrição, composição, cuidados, footer mobile e grupos de filtro;
- linha de `1px` entre itens, sem card individual;
- trigger com altura mínima `48px`, label à esquerda e chevron à direita;
- toda a linha é clicável;
- `aria-expanded`, `aria-controls` e heading adequado;
- focus visível; disabled apenas se houver justificativa clara;
- animação curta de altura/opacidade, removida em reduced motion;
- conteúdo mantém Body `16px` e boa entrelinha.

## 7. Header

### 7.1 Princípio

Header elegante, minimalista e orientado à descoberta. Logo e navegação têm presença; ações não se tornam uma barra de ferramentas de dashboard.

### 7.2 Announcement bar

Conteúdo principal:

```text
FRETE PARA TODO O BRASIL
```

- fundo Space Navy, texto White/Off White;
- Montserrat `11–12px/600`, caixa alta, tracking `0.1em`;
- altura `28px` mobile e `32px` desktop;
- pode ser link somente se houver página real de entrega;
- não usar carrossel automático de mensagens no MVP;
- não inserir emoji decorativo obrigatório.

### 7.3 Desktop

Estrutura sugerida:

```text
Announcement bar
Main row: [Busca]            [Logo central]    [Favoritos Conta Sacola]
Navigation: NOVIDADES CONJUNTOS MACACÕES TOPS SHORTS LEGGINGS
```

- main row em grid `1fr auto 1fr` para centralização ótica real da logo;
- ações alinhadas à direita e busca à esquerda equilibram a composição;
- logo principal Navy sobre White, largura aproximada `120–160px` conforme arquivo;
- main row `68–76px`; navegação `40–44px`;
- navegação centralizada, gap `24–36px`, sem dropdown desnecessário;
- categorias são fornecidas pela API, mas a ordem editorial inicial segue a lista acima;
- sacola exibe contador acessível; zero pode ser ocultado visualmente;
- favoritos, conta e sacola usam ícone com label para leitor de tela.

### 7.4 Sticky e scroll

- announcement bar pode sair do viewport; main header permanece sticky;
- no topo, header sem sombra;
- após scroll, altura pode reduzir discretamente e aplicar `--shadow-sticky`;
- logo nunca fica menor que sua versão legível;
- não esconder navegação enquanto a cliente tenta mover o ponteiro;
- transição de `180ms`, sem salto de layout;
- sticky não deve ocupar mais de aproximadamente 15% da altura útil em telas pequenas.

### 7.5 Mobile

```text
[Menu]             [Logo reduzida]        [Busca] [Sacola]
```

- altura `56–60px`, White, sticky;
- cada ação tem alvo `44px`;
- favoritos e conta ficam no menu drawer, além de links contextuais quando necessário;
- logo usa versão reduzida oficial, não uma compressão da principal;
- contador da sacola não cobre o ícone;
- menu drawer apresenta navegação principal, conta, favoritos, ajuda e Instagram;
- categorias têm targets amplos e divisões simples, sem cards.

### 7.6 Busca

- desktop: acionador pode expandir campo no header ou abrir painel amplo abaixo dele;
- mobile: abrir overlay/drawer dedicado com campo focado e botão fechar;
- label/placeholder: “O que você procura?”;
- resultados priorizam produto com miniatura, nome e preço; sugestões de categoria vêm depois;
- busca recente só aparece se houver política de persistência clara;
- estado vazio: “Não encontramos esse look. Tente outro nome ou categoria.”;
- `Escape` fecha e devolve foco;
- setas/Enter navegam sugestões no desktop;
- loading usa skeleton discreto;
- nenhum resultado fictício é exibido enquanto a API não responde.

## 8. Hero

### 8.1 Conteúdo de referência

```text
Seu treino começa no look.

Peças que unem conforto, estilo e confiança
para acompanhar você em todos os movimentos.

VER NOVIDADES
```

### 8.2 Desktop

- fotografia full bleed ou dentro de container wide com presença dominante;
- altura recomendada `clamp(560px, 68vh, 760px)`;
- texto ocupa no máximo `5` colunas e aproximadamente `560px`;
- posicionar à esquerda ou direita segundo a área negativa da fotografia, não alternar arbitrariamente;
- Display Cormorant, subtexto Montserrat e CTA Button Large;
- overlay é gradiente localizado somente quando necessário, de Navy translúcido para transparente;
- manter rosto, look e ponto focal livres;
- CTA Primary sobre área clara ou Inverse sobre área escura.

### 8.3 Mobile

- usar crop/asset dedicado `4:5` ou `3:4`;
- altura suficiente para imagem sem esconder conteúdo abaixo;
- texto pode ficar sobre uma área realmente segura na parte inferior;
- sem contraste garantido, colocar texto em bloco Off White imediatamente abaixo da foto;
- H1/Display reduzido, no máximo três linhas;
- CTA full width ou largura confortável, alvo `52px`;
- não cortar rosto nem detalhes principais da peça;
- não depender de hover ou vídeo para comunicar campanha.

### 8.4 Contraste e conteúdo

- texto White sobre fotografia só é aceito com contraste verificado em todos os crops;
- overlay nunca deixa o produto excessivamente escuro;
- não usar Champagne como texto pequeno sobre foto clara;
- `alt` descreve a imagem; o texto da campanha não é repetido no alt;
- se a imagem for puramente decorativa e o conteúdo estiver no HTML, usar alt vazio;
- hero não deve ser carrossel automático no MVP.

## 9. Category Card

Categorias prioritárias:

- Conjuntos;
- Macacões;
- Leggings;
- Tops;
- Shorts.

### 9.1 Visual

- grande fotografia vertical `3:4` ou `4:5`;
- sem borda, sombra ou fundo de card;
- nome em Cormorant Garamond `26–34px`, abaixo da imagem ou em overlay de alto contraste;
- link ocupa imagem e label, com nome acessível;
- hover desktop: zoom de imagem até `1.02` e underline/shift sutil no label;
- focus: ring visível fora da imagem;
- active: sem bounce;
- loading: skeleton na mesma proporção;
- categoria indisponível não deve ser exibida como link vazio.

### 9.2 Layout

- mobile home: trilho editorial com cards de aproximadamente `76–82vw`, scroll snap e parte do próximo visível;
- tablet: 2 ou 3 itens por linha conforme largura;
- desktop: cinco itens equilibrados ou composição editorial assimétrica aprovada;
- não misturar proporções aleatórias na mesma fileira;
- em grade de navegação completa, mobile pode usar duas colunas com labels abaixo.

## 10. Product Card

### 10.1 Princípio

O card é extremamente limpo. A fotografia responde pela maior parte da área. Informação aparece em ordem comercial, sem container ornamental.

### 10.2 Anatomia

```text
[Foto 4:5]
  [Badges]                         [Favorito]

Nome do produto
Preço atual  Preço anterior
Parcelamento
Cores / +N
```

### 10.3 Fotografia

- proporção fixa `4:5`, largura total;
- imagem principal mostra o produto com clareza;
- segunda imagem substitui por fade no hover de desktop;
- touch mantém a principal; segunda imagem pode ser acessada apenas em PDP, não por gesto oculto no card;
- imagens reservam dimensão e usam source responsivo;
- zoom hover máximo `1.02`, com `overflow: hidden` no wrapper;
- fallback sem imagem usa Off White, ícone discreto e nome acessível; nunca uma imagem genérica de modelo.

### 10.4 Informações

- nome: Montserrat `14px/500`, até duas linhas; sem caixa alta obrigatória;
- preço atual: `18px/600`, Black ou Navy;
- preço anterior: `14px`, Gray sobre White, riscado;
- preço promocional tem maior contraste, mas não usa vermelho;
- parcelamento: `12–14px`, muted; exibir somente condição real fornecida pela regra comercial;
- cores: até quatro swatches com label acessível; depois `+N`;
- o card não lista descrição, SKU, estoque numérico, composição ou todos os tamanhos;
- locale monetário `pt-BR`, por exemplo `R$ 129,90`.

### 10.5 Badges e favorito

- badges ficam no canto superior esquerdo com gutter `8–12px`;
- máximo dois: prioridade `Indisponível`, `Novo`, `Promoção`;
- favorito fica no canto superior direito em IconButton `44px`;
- sobre imagem complexa, botão recebe pequeno fundo White translúcido/alto contraste, sem virar card flutuante;
- coração ativo é Navy preenchido e anuncia mudança;
- feedback também ocorre por toast ou texto anunciado.

### 10.6 Estados

- **Novo:** badge Navy/White baseado em dado real de negócio.
- **Promoção:** preço atual + anterior e badge Champagne/Navy opcional.
- **Indisponível:** badge textual; foto pode reduzir contraste levemente, nunca ficar irreconhecível.
- **Sem estoque em uma cor:** card permanece disponível se outra variante puder ser comprada.
- **Loading:** skeleton de foto, nome e preço.
- **Error de imagem:** fallback mantém nome e preço.
- **Hover:** segunda foto e feedback de link; nenhuma informação essencial aparece somente no hover.
- **Focus:** link principal e favorito têm focos separados e claros.

Quick add não faz parte do padrão inicial. Escolher tamanho sem contexto em um card compacto aumenta erro; a ação principal leva à página do produto.

## 11. Product Grid e listagem

### 11.1 Colunas

| Faixa | Grade sem sidebar | Grade com filtro visível | Gap |
|---|---:|---:|---:|
| Mobile | 2 | Drawer, não sidebar | `12px` |
| Tablet | 3 | Drawer ou painel temporário | `20px` |
| Desktop | 4 | 3 | `24px` |
| Large Desktop | 4 | 4 | `32px` |

A escolha de quatro colunas em large desktop é intencional: preserva fotografia grande e aparência de boutique. Não aumentar para seis apenas para exibir mais SKUs.

Em larguras excepcionalmente estreitas, manter duas colunas com gutter mínimo de `12px`; se o conteúdo deixar de ser legível, adotar uma coluna por breakpoint de conteúdo documentado.

### 11.2 Cabeçalho da coleção

- breadcrumb;
- H1 da categoria;
- texto editorial curto opcional, até largura legível;
- contagem de resultados em Small;
- controle “FILTRAR” no mobile;
- ordenação em Select discreto;
- chips de filtros ativos abaixo;
- não envolver tudo em card.

### 11.3 Comportamento de imagens

- todos os cards da mesma grade usam `4:5`;
- linha não espera imagens com alturas diferentes;
- lazy loading fora da primeira viewport;
- primeiras imagens críticas têm prioridade adequada;
- transição de carregamento não causa flash Champagne ou Navy;
- paginação/infinite loading não desloca cards já vistos.

## 12. Filtros

Filtros previstos:

- Categoria;
- Tamanho;
- Cor;
- Preço;
- Disponibilidade.

### 12.1 Desktop

- sidebar discreta de `224–264px` quando o volume de filtros justificar;
- grupos em Accordion com divisórias, não cards;
- pode permanecer sticky abaixo do header;
- checkboxes para múltipla seleção;
- tamanho usa opções textuais claras;
- cor combina swatch e nome;
- preço usa campos mínimo/máximo; range visual nunca é o único meio;
- disponibilidade usa Checkbox, por exemplo “Somente disponíveis”;
- resultados podem atualizar com debounce, preservando foco e anunciando contagem;
- botão “LIMPAR FILTROS” aparece quando houver filtro ativo.

### 12.2 Mobile

- botão `FILTRAR` abre Drawer;
- header mostra título e fechar;
- conteúdo rola; footer sticky mostra `LIMPAR` e `VER N PRODUTOS`;
- alterações são locais até aplicar, evitando que drawer feche a cada opção;
- fechar sem aplicar preserva o estado anterior ou pede confirmação apenas se necessário;
- chips ativos aparecem na listagem e podem ser removidos;
- foco retorna ao botão Filtrar.

### 12.3 Dados e URL

- opções vêm da API e não de arrays mockados fixos;
- cor/tamanho são tratados como atributos exibíveis, preparando evolução do catálogo;
- contagens por opção só aparecem se fornecidas com semântica confiável;
- filtros ativos são refletidos na URL quando possível para compartilhamento e voltar/avançar;
- valores desconhecidos na URL são ignorados com segurança e não quebram a página;
- reset preserva categoria atual quando ela representa a rota, mas limpa refinamentos.

## 13. Product Detail Page

### 13.1 Desktop

Layout em 12 colunas:

- galeria: `7` colunas, podendo usar grid de duas imagens;
- informações: `5` colunas, largura de leitura controlada;
- painel de compra pode ficar sticky abaixo do header;
- galeria mantém fotos grandes, sem moldura ou sombra;
- breadcrumb acima do conjunto, dentro do content container.

### 13.2 Ordem das informações

1. Categoria/breadcrumb.
2. Nome do produto em H1.
3. Preço, promoção e parcelamento.
4. Cor selecionada e opções.
5. Tamanho e guia de medidas.
6. Quantidade.
7. `ADICIONAR À SACOLA`.
8. Favoritos.
9. Informação de entrega.
10. Descrição.
11. Composição.
12. Cuidados.

### 13.3 Galeria

- fotos `4:5`, ordenadas pela API, principal primeiro;
- desktop pode apresentar duas colunas e abrir visualização ampliada;
- thumbnails só se melhorarem orientação; não reduzir a imagem principal sem necessidade;
- zoom é controlado e nunca substitui imagem de detalhe;
- setas/controles são acessíveis por teclado;
- alteração de cor troca galeria quando existirem imagens específicas;
- vídeo futuro tem controles e não autoplay com som;
- alt descreve vista, produto e cor sem repetir todo nome mecanicamente.

### 13.4 Preço

- atual em Montserrat `20–24px/600`;
- anterior riscado e secundário;
- promoção não usa vermelho como chamariz;
- parcelamento logo abaixo, com regra real da API/comercial;
- não calcular condição fictícia no cliente;
- informar preço específico da variante quando houver.

### 13.5 Cor

- exibir label `COR: Preto`;
- swatch mínimo visual `28px`, com hit target `44px`;
- cor também aparece em texto, nunca só pela amostra;
- selecionada usa anel Navy com espaçamento;
- indisponível recebe indicação textual/visual e `aria-disabled`;
- mudar cor atualiza variante, preço, imagem e estoque de modo coerente;
- não assumir que toda cor possui todos os tamanhos.

### 13.6 Tamanho e guia de medidas

- label `TAMANHO` e link `GUIA DE MEDIDAS` na mesma região;
- opções têm no mínimo `44x44px`, borda e texto Montserrat;
- selecionado Navy/White;
- esgotado permanece legível, com traço visual e `disabled` sem permitir clique;
- combinações inexistentes não aparecem como disponíveis;
- erro ao adicionar sem tamanho: “Escolha seu tamanho para continuar.”;
- guia abre Modal desktop e Drawer/full-screen mobile;
- medidas usam tabela semântica, unidade explícita e instrução de como medir.

### 13.7 Quantidade

- stepper com diminuir, valor e aumentar;
- cada controle tem `44px` e label acessível;
- mínimo `1`; máximo respeita regra/estoque retornado pela API;
- botão aumentar desabilita no limite;
- quantidade nunca substitui seleção de variante;
- erro do servidor reconcilia o valor e explica a disponibilidade atual.

### 13.8 CTA principal

```text
ADICIONAR À SACOLA
```

- Button Primary Large, altura mínima `52px`, largura total do painel;
- Space Navy com texto White;
- aparece depois das escolhas, sem outros botões do mesmo peso;
- disabled até existir combinação válida e disponível, acompanhado de explicação;
- loading: “ADICIONANDO...” e prevenção de duplo envio;
- sucesso abre Cart Drawer ou confirma com feedback equivalente;
- falha mantém seleções e oferece tentativa novamente;
- favorito é ação secundária, em botão outline/text, não compete com o CTA.

### 13.9 Entrega e conteúdo

- informação de envio reforça “Enviamos para todo o Brasil.”;
- cálculo de prazo/CEP só aparece quando houver serviço real;
- descrição, composição e cuidados usam Accordions com primeiro item opcionalmente aberto;
- dados ausentes são omitidos com layout consistente; não exibir “Lorem ipsum”, “N/A” ou texto inventado;
- políticas de troca/entrega são links contextuais.

### 13.10 Mobile

- galeria primeiro, em carousel/snap acessível, com posição visível;
- nome, preço e seleções seguem logo abaixo;
- thumbs podem ser substituídas por dots/contador;
- CTA original permanece no fluxo;
- depois que ele sair do viewport, uma barra sticky inferior pode mostrar preço resumido e CTA;
- sticky respeita safe area e não cobre conteúdo/foco;
- descrição/composição/cuidados permanecem em Accordion;
- cart drawer ocupa tela, mas permite voltar ao produto sem perder seleção.

## 14. Cart Drawer

### 14.1 Objetivo

Adicionar produto sem retirar a cliente da página atual. O drawer confirma a ação, permite ajustes rápidos e oferece checkout ou continuidade.

### 14.2 Estrutura

```text
Header: SUA SACOLA (N) + fechar
Itens roláveis
Resumo/subtotal
CTA FINALIZAR COMPRA
Link CONTINUAR COMPRANDO
```

### 14.3 Item

- imagem `72x90px` mobile ou `88x110px` desktop, `4:5`;
- nome em até duas linhas;
- variação textual: `Preto / M`;
- preço da variante;
- stepper de quantidade;
- ação `REMOVER` textual ou ícone com label inequívoco;
- atualização mostra loading apenas no item;
- falha restaura quantidade confirmada e exibe mensagem junto ao item;
- produto indisponível permanece identificável e bloqueia checkout até resolução.

### 14.4 Footer

- sticky dentro do drawer;
- subtotal com destaque; frete não incluído deve ser informado;
- CTA Primary Large `FINALIZAR COMPRA`;
- `CONTINUAR COMPRANDO` como Text/Secondary;
- não inserir cross-sell antes de garantir clareza do carrinho;
- checkout futuro define pagamento e segurança fora deste documento.

### 14.5 Empty state

```text
Sua sacola está esperando o próximo look.
[VER NOVIDADES]
```

Usar fotografia pequena apenas se houver asset editorial próprio. Não usar ilustração genérica de carrinho.

### 14.6 Acessibilidade e comportamento

- abrir anuncia “Produto adicionado à sacola” e move foco de forma previsível;
- Cart Drawer segue todas as regras de Drawer;
- fechar devolve foco ao botão que o abriu;
- contador da sacola é atualizado em região live sem anunciar excessivamente;
- escape fecha;
- conteúdo da página fica inerte;
- subtotal é recalculado a partir de valores confirmados pela API.

## 15. Favoritos

### 15.1 Ícone e estados

- inativo: coração linear Navy;
- ativo: coração preenchido Navy;
- hover: fundo Off White e escala máxima `1.03`;
- active: microfeedback rápido, sem partículas/confete;
- focus ring claro;
- loading preserva o coração e bloqueia repetição;
- feedback anunciado: “Salvo nos seus favoritos.” ou “Removido dos favoritos.”;
- ícone nunca depende apenas de preenchimento: `aria-pressed` e label mudam.

### 15.2 Lista de favoritos

- H1 `Seus favoritos`;
- usa Product Grid e Product Card, sem um card adicional ao redor da página;
- mantém produto indisponível marcado para a cliente decidir remover;
- estado vazio:

```text
Seus favoritos começam aqui.
Salve os looks que você quer encontrar de novo.
[VER NOVIDADES]
```

Persistência pode usar conta ou armazenamento local no futuro. Componentes dependem de uma interface de favoritos, não de uma fonte mock específica.

## 16. MusasSpaceFit

### 16.1 Propósito

`MusasSpaceFit` apresenta mulheres e looks em uma experiência editorial/social. A seção cria comunidade, prova social e caminho para compra sem parecer uma grade tradicional de catálogo.

### 16.2 Conteúdo futuro

- foto principal;
- nome público da Musa, quando autorizado;
- título ou contexto curto do look;
- produtos/variantes usados;
- CTA `COMPRAR O LOOK`;
- link/atribuição do Instagram quando autorizado;
- estado de produto disponível, esgotado ou removido.

### 16.3 Layout desktop

- seção White ou Off White com grande respiro vertical;
- título Cormorant e introdução curta;
- grid editorial assimétrico: uma imagem destaque ocupando `6–7` colunas e conteúdos menores nas restantes;
- informação do look fica ao lado/abaixo, não em card pesado sobre a foto;
- hotspots de produto são opcionais e nunca o único meio de acesso;
- CTA Navy; filete Champagne pode assinar a seção;
- transição entre looks não é carrossel automático.

### 16.4 Layout mobile

- uma história por vez em trilho horizontal com scroll snap, ou fluxo vertical;
- imagem ocupa `80–88vw` no trilho para sugerir continuidade;
- nome/contexto e CTA ficam fora da área crítica da foto;
- produtos do look abrem lista/drawer acessível;
- gesto horizontal tem alternativa por controles;
- manter a próxima seção visível o suficiente para não criar “tela infinita” isolada.

### 16.5 Interação

- clicar/tocar imagem ou CTA abre landing editorial ou detalhe do look;
- `COMPRAR O LOOK` mostra os produtos associados, cada um com nome, preço e disponibilidade;
- itens esgotados são identificados; os demais continuam compráveis;
- associação usa IDs da API, nunca parsing do caption;
- não adicionar todos os itens à sacola sem confirmação de tamanho/cor;
- feedback de favorito e carrinho reutiliza padrões oficiais.

### 16.6 Contrato de apresentação conceitual

```text
MusaLookView
├── id
├── displayName?          # somente quando autorizado
├── image { src, alt, width, height, focalPoint? }
├── lookTitle?
├── productIds[]
├── instagramUrl?         # somente quando autorizado
└── attribution?
```

Consentimento e dados privados não são enviados ao componente. O backend/CMS entrega apenas conteúdo aprovado para publicação.

### 16.7 Estados

- sem looks: omitir seção em vez de exibir vazio administrativo na home;
- loading: skeleton editorial com a mesma composição;
- erro: manter restante da home e não mostrar toast global desnecessário;
- produto removido: omitir item ou marcar indisponível conforme dado editorial;
- imagem ausente: não substituir por banco genérico; ocultar aquele look e registrar observabilidade.

## 17. Banner editorial

Referência:

```text
Academia não é desfile de moda.
Pois aqui a gente vai como se fosse.
```

### 17.1 Visual

- fundo Space Navy;
- texto White/Off White em Cormorant Garamond;
- detalhe Champagne como filete, pequeno símbolo ou palavra pontual;
- padding vertical `64px` mobile, `96–120px` desktop;
- texto até `2–3` linhas e largura controlada;
- alinhamento central ou editorial à esquerda, segundo composição;
- CTA Inverse opcional, somente se houver destino real;
- sem textura tecnológica, glow ou gradiente neon.

### 17.2 Comportamento

- quebras editoriais podem ser definidas por viewport, mas não inserir `<br>` que produza linhas ruins em todos os tamanhos;
- mobile reduz fonte, não a ponto de perder impacto;
- se houver fotografia, usar split layout e preservar contraste;
- não repetir o mesmo banner em todas as páginas;
- o texto é HTML semântico, não parte rasterizada da arte.

## 18. Footer

### 18.1 Visual

- background Space Navy;
- texto principal White/Off White;
- Champagne somente em filetes/ícones/detalhes;
- grande respiro, sem aparência de sitemap administrativo;
- logo negativa oficial;
- links Montserrat `14px` com hover underline e focus claro.

### 18.2 Conteúdo

```text
SPACE FIT
“O melhor pré treino é sempre um look novo.”

SHOP
Novidades
Conjuntos
Macacões
Tops
Leggings

AJUDA
Trocas
Entregas
Tamanhos
Contato

SOCIAL
Instagram

Enviamos para todo o Brasil.
```

- adicionar Shorts ao Shop quando refletir a navegação ativa;
- links legais futuros ficam em barra inferior discreta;
- Instagram aponta para `@space_fit_`;
- contato só aparece quando houver canal oficial;
- não inventar telefone, e-mail ou endereço.

### 18.3 Responsividade

- desktop: grid de `4` colunas com marca mais larga;
- tablet: `2–3` colunas;
- mobile: marca/slogan primeiro; Shop e Ajuda em Accordion; Social e envio visíveis;
- accordions mantêm semântica de headings e links;
- safe area inferior respeitada;
- não reduzir links abaixo de hit target confortável.

## 19. Estados da interface

### 19.1 Loading

- manter estrutura da página sempre que possível;
- usar skeleton para conteúdo previsível;
- usar spinner em ações pontuais;
- após `400ms` sem conclusão, comunicar progresso para tecnologia assistiva;
- não bloquear toda a página por uma imagem secundária;
- preservar conteúdo já carregado em refetch.

Mensagem quando necessária:

> “Carregando seus looks...”

### 19.2 Empty

Empty state explica o contexto e oferece um próximo passo. Não usar ilustração SaaS genérica.

| Contexto | Mensagem | Ação |
|---|---|---|
| Busca/filtros | “Ainda não encontramos um look com esses filtros.” | `LIMPAR FILTROS` |
| Sacola | “Sua sacola está esperando o próximo look.” | `VER NOVIDADES` |
| Favoritos | “Seus favoritos começam aqui.” | `VER NOVIDADES` |
| Categoria sem produto | “Novos looks estão chegando por aqui.” | `VER OUTRAS CATEGORIAS` |

### 19.3 Error

- mostrar o erro próximo ao conteúdo que falhou;
- preservar dados e escolhas quando seguro;
- explicar ação possível;
- usar error berry apenas como função, acompanhado de ícone/texto;
- não exibir stack trace, status bruto ou código técnico como mensagem principal.

Exemplo:

> “Não conseguimos carregar seus looks agora. Tente novamente.”

CTA: `TENTAR NOVAMENTE`.

### 19.4 Success

- breve e específico;
- toast ou mensagem no contexto;
- não abrir modal apenas para confirmar ação simples;
- não usar confete.

Exemplos:

- “Pronto! Seu look foi para a sacola.”
- “Salvo nos seus favoritos.”
- “Quantidade atualizada.”

### 19.5 Unavailable

Produto não comprável no momento:

> “Esse look saiu de cena por enquanto.”

- manter informação e imagens quando a rota ainda for válida;
- desabilitar CTA com explicação;
- oferecer voltar à categoria;
- sugerir similares somente com relação real da API.

### 19.6 Out of stock

- card: badge `INDISPONÍVEL` somente quando nenhuma variante puder ser comprada;
- PDP: tamanho esgotado fica visível e disabled;
- texto: “Este tamanho está esgotado no momento.”;
- alerta de reposição só aparece quando a funcionalidade existir;
- não usar urgência falsa nem contador regressivo.

### 19.7 Partial failure

Se favoritos ou Musas falharem, catálogo continua utilizável. Se preço/estoque falhar, impedir compra até dado confiável ser obtido. Criticidade do dado define o bloqueio, não a conveniência visual.

## 20. Acessibilidade

Meta mínima: **WCAG 2.2 nível AA**.

### 20.1 Contraste

- texto normal `>=4.5:1`;
- texto grande `>=3:1`, preferindo `4.5:1`;
- controles, ícones e focus `>=3:1`;
- Navy/White e Navy/Off White são combinações principais;
- Champagne/White (`1.87:1`) não é permitido para texto;
- Gray/Off White (`4.29:1`) não é permitido para texto normal; usar `--text-muted`;
- overlay sobre foto é testado em todos os breakpoints/crops;
- estado não depende apenas de cor.

### 20.2 Teclado

- todas as ações acessíveis por teclado;
- ordem de foco acompanha leitura;
- `Enter`/`Space`, setas e `Escape` seguem padrões nativos/ARIA;
- skip link “Pular para o conteúdo” é o primeiro foco;
- drawers/modals contêm foco e o devolvem corretamente;
- não criar keyboard trap;
- segunda imagem de product card não contém ação exclusiva.

### 20.3 Focus-visible

- usar tokens de focus e nunca `outline: none` isolado;
- ring não é cortado por `overflow`;
- sobre Navy, usar ring inverse;
- link textual usa underline ou outro indicador além de cor;
- elementos sticky não cobrem o item focado.

### 20.4 Labels e formulários

- label visível e programaticamente associada;
- placeholder não substitui label;
- obrigatoriedade informada em texto/semântica;
- erro vinculado por `aria-describedby` e resumido quando o formulário for longo;
- não limpar formulário após falha;
- autocomplete apropriado em conta/checkout futuro;
- instruções aparecem antes da ação, não apenas depois do erro.

### 20.5 Alt text

- produto: nome, tipo de vista e cor quando relevante, por exemplo “Legging Aura preta, vista traseira”;
- não começar com “Imagem de”;
- não repetir preço, badge ou texto adjacente;
- decoração recebe `alt=""`;
- Musas têm descrição objetiva do look e contexto, respeitando identificação autorizada;
- logo tem alt `SPACE FIT` quando funciona como link para home;
- CMS/API deve permitir alt editorial; fallback usa dados reais do produto.

### 20.6 Alvos de toque

- mínimo `44x44px` para ações principais;
- espaço suficiente entre alvos para evitar toque errado;
- swatch visual pode ser menor, mas wrapper clicável atende mínimo;
- icon button sempre preserva hit area;
- sticky CTA respeita safe area.

### 20.7 Leitores de tela e semântica

- landmarks `header`, `nav`, `main`, `footer`;
- um H1 por página e ordem de heading sem saltos decorativos;
- listas de produtos usam lista semântica;
- preço atual/anterior têm leitura compreensível;
- atualização de sacola/favorito usa live region moderada;
- carrossel tem nome, posição e controles;
- ícones decorativos ficam ocultos;
- variantes anunciam selecionado/esgotado;
- tabelas de medida têm caption e headers.

### 20.8 Zoom e reflow

- conteúdo funciona a 200% de zoom;
- a 320 CSS px não há scroll horizontal, salvo componente que realmente exige e está identificado;
- texto pode aumentar sem truncar botão ou badge crítico;
- nome de produto pode quebrar linha;
- não fixar altura de bloco textual que cause corte.

### 20.9 Redução de movimento

```css
@media (prefers-reduced-motion: reduce) {
  /* Remover smooth scroll, shimmer e movimentos não essenciais. */
}
```

- drawers/modals podem aparecer com transição mínima ou imediata;
- zoom de imagem é removido;
- foco nunca é animado de modo a atrasar percepção;
- autoplay de vídeo/animação não é usado como padrão.

## 21. Animações

### 21.1 Princípios

Animações são sutis, elegantes, rápidas e orientam causalidade.

- usar principalmente `opacity` e `transform`;
- evitar animar propriedades que causem layout/repaint intenso;
- não atrasar resposta de compra;
- duração normal `180ms`; lenta `260ms` somente para grandes overlays;
- um elemento não deve flutuar, pulsar ou chamar atenção continuamente.

### 21.2 Padrões

| Interação | Movimento |
|---|---|
| Hover de link | Underline/opacidade em `120ms` |
| Segunda foto | Crossfade em `180ms` |
| Zoom de foto | Scale até `1.02` em `260ms` |
| Drawer | Slide + overlay fade em `220–260ms` |
| Modal | Fade + translate de até `8px`, `180ms` |
| Toast | Fade/slide de até `8px`, `180ms` |
| Accordion | Altura/opacidade curta, sem bounce |
| Favorito | Scale até `1.03`, `120ms` |

Evitar parallax forte, carrossel automático, 3D, confete, bounce e transições acima de `400ms` em tarefas de compra.

## 22. SEO e estrutura de e-commerce

### 22.1 Semântica e headings

- um H1 descritivo por página;
- home pode usar a campanha como H1 quando ela descreve a proposta;
- PDP usa nome do produto como H1;
- categoria usa nome da categoria como H1;
- títulos visuais não pulam níveis por escolha de tamanho; CSS define aparência;
- Product Card usa heading coerente com o contexto, sem criar múltiplos H1.

### 22.2 Breadcrumbs

- estrutura `Home > Categoria > Produto`;
- links reais e rastreáveis;
- `BreadcrumbList` structured data quando aplicável;
- breadcrumb acompanha hierarquia do catálogo sem expor UUID;
- múltiplos pais exigem uma rota canônica editorial definida.

### 22.3 Produtos

- nome único e descritivo;
- URL legível, por exemplo `/produtos/camiseta-oversized-space-fit`;
- SKU/ID não domina URL pública;
- descrição útil, composição, cuidados, disponibilidade e preço presentes no HTML renderizável;
- structured data `Product`/`Offer` usa dados reais e atualizados;
- promoção e estoque do schema não podem divergir da interface;
- reviews/rating não são incluídos sem funcionalidade e dados reais.

### 22.4 Categorias

- URLs como `/conjuntos`, `/macacoes`, `/leggings` conforme arquitetura de rotas;
- introdução editorial curta e relevante, sem keyword stuffing;
- title/description específicos;
- paginação e filtros têm estratégia de canonical/indexação definida;
- filtros não geram infinitas páginas indexáveis por padrão;
- conteúdo principal não depende apenas de interação client-side para ser descoberto.

### 22.5 Imagens

- nomes de arquivo descritivos quando a origem permitir;
- alt conforme contexto;
- `srcset`, `sizes`, lazy loading e formatos modernos (AVIF/WebP) com fallback;
- imagem LCP do hero/produto recebe prioridade e não lazy load indevido;
- dimensões reservadas;
- compressão preserva textura e cor do produto;
- sitemap de imagens pode ser considerado quando o volume justificar.

### 22.6 Metadados e compartilhamento

- title e meta description por rota;
- canonical;
- Open Graph com fotografia aprovada;
- preço/estoque não são gravados em imagem compartilhada de forma que fique desatualizada;
- links do Instagram levam diretamente à rota do look/produto;
- páginas indisponíveis preservam contexto ou retornam status correto conforme política técnica.

## 23. Integração futura com a API SPACE FIT

### 23.1 Contexto

O frontend consumirá a API do backend Spring Boot do monólito modular SPACE FIT. O módulo Catalog fornece:

- Category;
- Product/Item;
- ProductVariant;
- color e size no MVP;
- Stock/disponibilidade;
- ProductImage;
- Label para fluxos operacionais futuros.

O Design System é agnóstico ao cliente HTTP, state manager e framework. Componentes recebem props/view models estáveis; não importam diretamente respostas brutas da API em toda a árvore.

### 23.2 Mapeamento de domínio para interface

| Dado do Catalog | Consumidores de UI |
|---|---|
| Category | Header, menu drawer, Category Card, breadcrumb e filtro |
| Product | Product Card, grid, hero editorial relacionado e PDP |
| ProductVariant | Seleção de cor/tamanho, SKU operacional, preço específico |
| ProductImage | Foto principal, hover, galeria e imagens por variante |
| Stock availability | Estado de tamanho, CTA, card indisponível e carrinho |
| Label | Não aparece no storefront do MVP; uso operacional futuro |

### 23.3 View models

Adaptadores de frontend devem converter respostas da API em contratos de apresentação. Exemplo conceitual, não código de produção:

```text
ProductCardView
├── id
├── slug
├── name
├── currentPrice
├── originalPrice?
├── installmentText?
├── primaryImage
├── secondaryImage?
├── colorOptions[]
├── badges[]
├── available
└── favorite

ProductDetailView
├── product
├── images[]
├── variantOptions[]
├── selectedVariant?
├── availability
├── description?
├── composition?
└── care?
```

Esses view models não devem conter valores hardcoded específicos de mocks. Slug, parcelamento, badges comerciais e conteúdo editorial precisam vir da fonte responsável ou ser derivados por regra documentada.

### 23.4 Estados de dados

Todo consumo assíncrono diferencia:

```text
idle | loading | success | empty | error | stale/refetching
```

- `loading` inicial usa skeleton;
- `refetching` preserva conteúdo;
- `empty` é resposta válida sem itens;
- `error` oferece recuperação;
- resposta parcial não inventa campos ausentes;
- abortar requests obsoletos evita resultado de filtro fora de ordem.

### 23.5 Preço e moeda

- usar `Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })` ou equivalente;
- não fazer aritmética monetária em ponto flutuante para totais;
- backend é autoridade de preço e promoção;
- preço específico da variante prevalece conforme contrato do Catalog;
- parcelamento vem de regra comercial própria, não é inferido sem configuração;
- cart revalida preço antes da etapa de checkout.

### 23.6 Variantes e estoque

- selecionar cor e tamanho resolve uma variante real;
- combinações inexistentes ficam desabilitadas, não geram SKU no cliente;
- disponibilidade exibida é consulta, não reserva;
- adicionar à sacola pode falhar por concorrência de estoque e precisa reconciliar;
- não expor quantidade interna quando a estratégia comercial fornecer apenas `available`;
- produto inativo ou variante inativa não é comprável;
- strings `color`/`size` do MVP não devem virar enums fixos no frontend; preparar atributos configuráveis futuros.

### 23.7 Imagens

- respeitar ordem e indicador principal da API;
- se imagem principal faltar, usar a primeira válida;
- URLs são conteúdo externo; falha individual tem fallback;
- camada editorial/CMS pode complementar `alt`, focal point e crops;
- componente não depende de domínio ou hostname específico de storage;
- troca de cor pode trocar conjunto de imagens quando a API evoluir.

### 23.8 Erros

- mapear por `error`/código estável da API, não por texto em inglês;
- `404` de produto mostra Unavailable/Not Found conforme contexto;
- `409` de estoque informa mudança de disponibilidade e preserva escolhas válidas;
- `400` destaca campo/seleção correspondente;
- `500` mostra mensagem geral e tentativa novamente;
- trace ID pode ser registrado/mostrado em suporte discreto, nunca como título do erro.

## 24. Conteúdo, localização e consistência

- idioma padrão `pt-BR`;
- moeda `BRL`, formato `R$ 129,90`;
- “sacola”, não alternar com “carrinho” na interface principal; `Cart Drawer` é nome técnico;
- “favoritos”, não alternar com wishlist;
- “tamanho” e “cor” aparecem com labels explícitas;
- “indisponível” descreve produto; “esgotado” descreve tamanho/variante;
- “Space Fit” em texto corrido e “SPACE FIT” em assinatura/logo conforme contexto;
- slogan preserva a redação oficial aprovada;
- não inventar frete grátis, prazo, parcelamento, desconto ou política;
- conteúdo de produto ausente é omitido ou solicitado à fonte, nunca preenchido por IA sem aprovação.

## 25. Performance visual

Elegância depende de estabilidade e velocidade.

- otimizar hero/LCP por viewport;
- lazy load de imagens abaixo da dobra;
- limitar pesos de fonte e usar subset quando licenciamento permitir;
- evitar JavaScript para layout resolvido por CSS;
- reservar espaço de imagem, header, badge e texto;
- segunda imagem de hover não bloqueia a primeira;
- skeleton não aumenta tempo artificialmente;
- drawers e filtros carregam somente o necessário;
- medir Core Web Vitals em mobile real;
- não sacrificar resolução de produto a ponto de alterar percepção de tecido/cor.

## 26. Critérios de revisão de componente

Antes de considerar um componente pronto para implementação/uso:

- [ ] Usa tokens semânticos e não hex disperso?
- [ ] Tem anatomia e variante justificadas?
- [ ] Normal, hover, active, focus, disabled, loading e error foram considerados quando aplicáveis?
- [ ] Funciona sem hover?
- [ ] Alvo touch atende `44px`?
- [ ] Teclado e leitor de tela foram definidos?
- [ ] Contraste atende WCAG AA?
- [ ] Reduced motion foi considerado?
- [ ] Dados vazios, nulos e longos não quebram layout?
- [ ] Não depende de mock, posição de array ou string específica?
- [ ] Não adiciona card, sombra ou radius sem necessidade?
- [ ] Fotografia e produto continuam protagonistas?
- [ ] Microcopy segue o Brand Guide?

## 27. Revisão final de alinhamento

### 1. O Design System respeita o Brand Guide?

**Sim.** Paleta, tipografia, voz, fotografia, Musas e posicionamento são derivados diretamente do guia oficial.

### 2. O azul `#13243A` permanece como principal assinatura visual?

**Sim.** Space Navy é cor de logo, títulos, CTAs, header/footer e banners. Champagne permanece detalhe.

### 3. A interface transmite boutique de moda fitness?

**Sim.** Imagens amplas, tipografia editorial, respiro, cards limpos e composição Musas evitam linguagem de loja esportiva hardcore.

### 4. A fotografia continua sendo protagonista?

**Sim.** Hero, Category Card, Product Card, PDP e Musas reservam a maior presença para fotografia, com proporções e crops definidos.

### 5. O design evita aparência de SaaS/dashboard?

**Sim.** Cards, bordas, shadows, pills e containers têm uso restrito e funcional. Não há padrão de painel administrativo.

### 6. Mobile-first está documentado?

**Sim.** Breakpoints, gutters, grids, header, drawers, filtros, PDP, cart e componentes partem do mobile.

### 7. Estados e acessibilidade foram considerados?

**Sim.** Loading, skeleton, empty, error, success, unavailable, out of stock, teclado, focus, contraste, alt, touch, screen reader e reduced motion possuem regras explícitas.

### 8. Um desenvolvedor consegue implementar o frontend usando somente esta documentação?

**Sim, para o escopo visual e comportamental definido.** Tokens, grids, componentes, páginas, estados, contratos de apresentação e limites com a API estão especificados. Assets oficiais da logo/fotografia e contratos reais da API continuam sendo entradas externas obrigatórias; não devem ser inventados durante a implementação.
