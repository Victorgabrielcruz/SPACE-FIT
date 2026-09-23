# SPACE FIT — Prompts das telas da proprietária

Este complemento cobre a experiência administrativa da proprietária (role `OWNER`). Ele foi baseado nos módulos e permissões documentados no backend: Identity, Customer, Catalog, Order, Payment, Sales, Reporting e Notification.

## Organização recomendada

Crie um segundo projeto no Google Stitch chamado `SPACE FIT — Gestão`. Não misture estas telas com o projeto do e-commerce público. Use as mesmas referências visuais:

1. `docs/10-client/assets/design-system.png`;
2. `docs/10-client/assets/logo-sem-fundo.png`;
3. `docs/10-client/assets/logo-com-fundo.png`.

Compartilhe/exporte as telas em lotes de até 16 conforme [`.stitch/EXPORT-BATCHES.md`](../../../../.stitch/EXPORT-BATCHES.md). Use os prefixos `GT01` a `GT32` nos nomes das telas para que o MCP consiga conferi-las e retomar operações incompletas.

Gere uma família de telas por vez, nesta ordem:

1. estrutura, login e visão geral;
2. catálogo e estoque;
3. pedidos e retiradas;
4. venda de balcão;
5. pagamentos e relatórios;
6. clientes;
7. usuários, acessos e auditoria;
8. estados, responsividade e revisão.

## Prompt A — contexto mestre da área da proprietária

```text
Atue como Senior Product Designer especializado em sistemas operacionais de varejo e e-commerce de moda. Crie uma família consistente de telas responsivas para a área autenticada da proprietária da SPACE FIT.

CONTEXTO
A SPACE FIT é uma boutique brasileira de moda fitness feminina. Esta aplicação é usada pela proprietária para acompanhar o negócio e executar operações de catálogo, estoque, pedidos, vendas, pagamentos, clientes, usuários e auditoria. Ela é diferente do e-commerce público: aqui tabelas, filtros, métricas e navegação lateral são apropriados, mas devem permanecer claros, elegantes e compactos.

Use a imagem anexada do Brand/Design System como referência autoritativa. Preserve a logo oficial; nunca a redesenhe ou substitua por texto estilizado.

IDENTIDADE
- Space Navy #13243A: navegação, títulos, ações primárias e assinatura.
- White #FFFFFF e Off White #F7F5F0: superfícies predominantes.
- Champagne #D8B98A: detalhe e destaque discreto, nunca status ou ação crítica sozinho.
- Black #171717: texto principal; #646464: texto secundário; #E9E7E2: divisórias.
- Sucesso #2F6B4F; aviso #815700; erro #963747, sempre acompanhados de texto/ícone.
- Montserrat para toda a interface operacional, dados, tabelas, filtros e formulários.
- Cormorant Garamond somente em títulos de página e momentos de marca, nunca em números, tabelas ou controles.
- Sem neon, gradientes tecnológicos, glassmorphism, excesso de sombras, grandes raios ou cards decorativos.

ARQUITETURA DA INTERFACE
- Desktop prioritário em 1440px: sidebar fixa ou recolhível, topbar enxuta e área de conteúdo de alta legibilidade.
- Tablet 1024px: sidebar recolhível.
- Mobile 390px: menu em drawer, tabelas transformadas em listas estruturadas ou scroll identificado; ações principais acessíveis com uma mão.
- Navegação: Visão geral, Catálogo, Estoque, Pedidos, Venda no balcão, Pagamentos, Relatórios, Clientes, Usuários e Auditoria.
- O item ativo deve ser evidente sem depender apenas de cor.
- Cabeçalho com título, contexto, ação principal e conta da proprietária.
- Use tabelas para comparação de muitos registros; use cards apenas para métricas resumidas, alertas ou agrupamentos que realmente precisem de superfície.

PADRÕES
- Filtros persistentes e fáceis de limpar.
- Busca com label ou nome acessível.
- Paginação, ordenação e contagem de resultados.
- Status sempre com texto em português e cor funcional.
- Ações destrutivas ou irreversíveis exigem confirmação clara e motivo quando o domínio exigir.
- Feedback de sucesso no contexto; erros preservam filtros e dados digitados.
- Skeleton para carregamento inicial; refetch preserva conteúdo.
- Empty states explicam o motivo e oferecem um próximo passo.
- Permissões controlam tanto a visibilidade quanto a disponibilidade das ações.
- Dados sensíveis, segredos, senha, hash, token e código de retirada não aparecem indevidamente.

LIMITES DO MVP — NÃO INVENTAR
- Pagamento padrão local: provedor Fake. Checkout Transparente do Mercado Pago usa tentativa assíncrona via SQS quando habilitado; o OWNER vê apenas status operacional allowlisted, nunca credenciais ou token.
- Venda de balcão é registrada diretamente, sem carrinho ou checkout; não há caixa, fiscal, comprovante PDF ou desconto livre.
- Somente compras feitas no balcão podem ser editadas ou excluídas. Pedido online não oferece essas ações. Edição/exclusão exige confirmação, motivo e deixa trilha de auditoria; exclusão é lógica e recompõe o estoque.
- Não há transportadora nem rastreamento de entrega.
- Não há CSV/exportação de relatórios no MVP.
- Não há edição arbitrária do catálogo de permissions.
- Roles ativas: CUSTOMER e OWNER. EMPLOYEE e MANAGER são futuras e não devem aparecer como disponíveis.
- WhatsApp apenas prepara texto/link para o cliente. E-mails operacionais são enviados automaticamente à loja, via fluxo assíncrono, com recibo da compra confirmada e alerta de estoque baixo.
- Ajustes de estoque exigem razão e auditoria.
- O último OWNER ativo não pode ser desativado nem perder a role OWNER.

ACESSIBILIDADE
- WCAG 2.2 AA, foco visível, labels persistentes e alvo touch mínimo de 44px.
- Não comunicar estado somente por cor.
- Modais e drawers prendem e devolvem foco corretamente.
- Tabelas têm cabeçalhos claros; ações por linha têm nome acessível.

Crie somente a família solicitada em cada mensagem. Reutilize exatamente os mesmos componentes, tokens, sidebar, topbar e padrões entre as telas. A solução precisa parecer um produto operacional real da SPACE FIT, não um template administrativo genérico.
```

## Prompt B — Login da proprietária e Visão geral

```text
Com base no contexto mestre da área da proprietária, crie o Login administrativo e a Visão geral em Desktop 1440px e Mobile 390px.

LOGIN
- Logo oficial, título “Acessar gestão”, e-mail, senha, mostrar/ocultar senha e CTA “ENTRAR”.
- Visual sóbrio, seguro e alinhado à marca; sem foto de banco genérica ocupando espaço funcional.
- Inclua estados de credencial inválida, conta inativa, carregamento e acesso negado.
- Não ofereça cadastro público de OWNER.
- Recuperação de senha deve aparecer apenas como funcionalidade futura/indisponível, pois não existe no MVP.

VISÃO GERAL
- Sidebar e topbar do sistema.
- Título “Visão geral” e seletor de período Hoje / Este mês.
- Métricas: Faturamento, Vendas, Ticket médio, Custo estimado e Lucro estimado.
- Diferencie os canais Online e Balcão.
- Bloco de produtos mais vendidos.
- Bloco de estoque baixo com contagem e CTA “VER ESTOQUE”.
- Mostrar “Atualizado em” com data/hora e timezone de forma discreta.
- Se a projeção estiver atrasada ou indisponível, comunicar que os dados podem estar desatualizados sem esconder o restante da tela.
- A ação de reconstruir resumos é avançada, exclusiva de OWNER, exige confirmação e não deve dominar a tela.

Use cards somente para as métricas principais. Rankings, estoque baixo e status devem usar listas/tabelas compactas. Não invente comparação percentual, meta, gráfico histórico ou exportação CSV se esses dados não forem fornecidos.
```

## Prompt C — Catálogo, produto, variantes e imagens

```text
Crie a família administrativa de Catálogo da SPACE FIT em Desktop 1440px e Mobile 390px.

LISTA DE PRODUTOS
- Busca e filtros por status, categoria e destaque.
- Tabela com foto pequena, nome, categoria, status, destaque, quantidade de variantes e ações.
- Ações “NOVO PRODUTO”, editar, ativar/desativar e gerenciar variantes.
- Paginação, loading, empty e error.

CRIAR/EDITAR PRODUTO
- Formulário organizado em seções: Informações, Categoria, Preço e custo, Conteúdo, Status e Destaque.
- Labels persistentes, ajuda contextual e validação próxima ao campo.
- Não inventar campos ou atributos além do necessário ao domínio.

VARIANTES
- Lista por produto com SKU, cor, tamanho, preço específico quando houver, custo, status e estoque disponível.
- Criar/editar variante; ativar/desativar; busca direta por SKU.
- Cor e tamanho são strings do MVP, não listas globais fixas.

IMAGENS
- Gerenciador por produto com miniaturas, ordem, texto alternativo, imagem principal, edição e remoção.
- Suporte visual para reordenar; confirmação ao remover; uma imagem principal evidente.

CATEGORIAS
- Lista hierárquica simples com nome, slug, pai, ordem e status.
- Criar/editar, ativar/desativar.
- Ao tentar desativar categoria com produtos ou categorias-filhas ativos, mostrar bloqueio explicativo e próximo passo; não oferecer cascata silenciosa.

Mobile deve transformar tabelas em linhas/cards operacionais compactos, mantendo busca, filtros e ação principal. Use drawers para filtros e formulários longos em páginas próprias, não em modais estreitos.
```

## Prompt D — Estoque, movimentações e etiquetas

```text
Crie a família administrativa de Estoque da SPACE FIT em Desktop 1440px e Mobile 390px.

VISÃO DE ESTOQUE
- Busca por produto, SKU, código ou barcode.
- Filtros por categoria, disponibilidade e estoque baixo.
- Tabela com Produto, SKU, Cor, Tamanho, Disponível, Reservado, Total, Estoque mínimo e Status.
- Destaque discreto e acessível para estoque baixo, sem depender apenas de vermelho.

DETALHE DA VARIANTE
- Resumo do produto/variante e números disponível, reservado, total e mínimo.
- Histórico de movimentações filtrável por período e tipo.
- Movimentações reconhecidas: entrada, saída, devolução, dano e ajuste.

REGISTRAR MOVIMENTAÇÃO
- Escolher tipo, quantidade e motivo/observação quando aplicável.
- Ajuste define quantidade-alvo e exige razão obrigatória.
- Mostrar resumo “antes e depois” antes da confirmação.
- A ação deve gerar auditoria; não apresentar exclusão de movimentação.

ESTOQUE MÍNIMO
- Edição clara com valor atual, novo valor e confirmação.

ETIQUETAS
- Consultar etiqueta por código/barcode, criar para variante, ativar/desativar e visualizar dados de impressão.
- Não desenhar uma central de impressão complexa; o MVP fornece dados de impressão, não controle de impressora.

Inclua loading, vazio, erro, conflito de concorrência e permissão insuficiente. Em conflito, atualize os números e peça que a proprietária revise antes de tentar novamente.
```

## Prompt E — Pedidos, entrega, retirada e notificações

```text
Crie a família administrativa de Pedidos da SPACE FIT em Desktop 1440px e Mobile 390px.

LISTA
- Busca por número do pedido e filtros por status, período e tipo de atendimento: ENTREGA ou RETIRADA.
- Tabela com pedido, data, cliente, atendimento, pagamento, total, status e próxima ação válida.
- Status possíveis: Pagamento pendente, Pago, Confirmado, Em preparação, Pronto para retirada, Saiu para entrega, Entregue e Cancelado.

DETALHE
- Cabeçalho com número, status e ações permitidas.
- Timeline operacional do pedido.
- Cliente e endereço como dados mínimos necessários.
- Itens com snapshot de nome, variante, quantidade, preço e total.
- Resumo financeiro: subtotal, desconto zero no MVP, taxa de entrega e total.
- Status de pagamento, ticket do pedido e notificações preparadas.

AÇÕES DE FULFILLMENT
- Confirmado → “INICIAR PREPARAÇÃO”.
- Retirada: Em preparação → “MARCAR PRONTO PARA RETIRADA” → validar código → Entregue.
- Entrega: Em preparação → “MARCAR COMO SAIU PARA ENTREGA” → “CONFIRMAR ENTREGA”.
- Não criar rastreamento ou seleção de transportadora.

VALIDAR RETIRADA
- Modal/foco dedicado para código, tentativas restantes e feedback claro.
- Nunca revelar o código armazenado na interface administrativa.
- Após cinco erros, mostrar bloqueio temporário de 15 minutos.
- Conclusão manual é exceção separada, exige motivo e confirmação reforçada.

CANCELAMENTO
- Permitir somente em Pagamento pendente.
- Se o pedido já estiver confirmado ou posterior, explicar que cancelamento/refund ainda não é suportado no MVP; não simular sucesso.

NOTIFICAÇÕES
- Mostrar status das mensagens WhatsApp preparadas e ação segura para abrir/copiar link quando disponível.
- Deixar claro que o WhatsApp não é enviado automaticamente.
- Mostrar separadamente o status do e-mail-recibo enviado à loja, sem expor endereço completo ou corpo sensível.
```

## Prompt F — Venda no balcão

```text
Crie o fluxo “Venda no balcão” da SPACE FIT em Desktop 1440px e Mobile 390px, otimizado para operação rápida.

NOVA VENDA
- Busca principal com foco por nome, SKU, etiqueta ou barcode.
- Resultados mostrando produto, variante, preço e disponibilidade.
- Inclusão rápida de itens e ajuste de quantidade.
- Resumo lateral no Desktop e resumo inferior/recolhível no Mobile.
- Linhas com item, cor, tamanho, quantidade, preço e total.
- Totais claros e CTA “REGISTRAR VENDA”. Não criar etapas, carrinho ou CTA de checkout.
- Cliente não é obrigatório.
- Provedor de pagamento Fake no MVP; não mostrar dinheiro, cartão ou Pix como métodos ativos.
- Não permitir desconto manual.

CONFIRMAÇÃO
- Revisão antes de concluir.
- Sucesso com identificador da venda e resumo simples.
- Sem emissão fiscal, impressão de recibo/PDF ou abertura de caixa.

ERROS
- Estoque insuficiente mostra qual variante mudou, preserva os demais itens e atualiza disponibilidade.
- Falha de pagamento não baixa estoque nem conclui parcialmente a venda.
- Duplo clique/reenvio não deve sugerir duplicação; mostre processamento e resultado idempotente.

HISTÓRICO
- Lista filtrável por período e status; detalhe com snapshots dos itens, totais, usuário responsável e horário.
- Oferecer editar e excluir somente para registros de venda no balcão.
- Editar abre a venda com os itens atuais, exige revisão, motivo e confirmação; a interface explica o ajuste de estoque.
- Excluir exige motivo e confirmação reforçada; informar que o estoque será recomposto e que a operação ficará na auditoria.
- Nunca mostrar essas ações em pedidos/compras online.
- Mostrar o status do e-mail-recibo da loja após o registro, sem tratar o e-mail como comprovante fiscal.
```

## Prompt G — Pagamentos e Relatórios

```text
Crie as telas administrativas de Pagamentos e Relatórios em Desktop 1440px e Mobile 390px.

PAGAMENTOS
- Lista com filtros por status, provider, referência e período.
- Colunas: pagamento, referência, provider, valor, status, criado em e atualizado em.
- Detalhe operacional seguro com histórico de status e referência ao pedido/venda.
- Nunca mostrar senha, token, dados de cartão ou segredo.
- Provider padrão local: FAKE. Mercado Pago aparece como Checkout Transparente quando habilitado, com estados de fila/processamento/provider e sem expor payload bruto; refund não aparece como funcionalidade disponível.

RELATÓRIOS
- Filtros de período e canal Online/Balcão.
- Resumo de faturamento, quantidade de vendas, ticket médio, custo e lucro estimado.
- Ranking de produtos com quantidade e receita.
- Estoque baixo atual.
- Status de atualização das projeções e “Atualizado em”.
- A ação avançada “RECONSTRUIR RESUMOS” exige confirmação, permissão e explica que pode levar tempo.
- Não inventar despesas, taxas, comparação com período anterior, metas, previsão, estoque histórico ou download CSV.

No Mobile, priorize números essenciais e listas; gráficos, se utilizados, devem ser simples e somente representar dados realmente especificados. Nunca invente séries temporais para preencher a tela.
```

## Prompt H — Clientes

```text
Crie as telas administrativas de Clientes da SPACE FIT em Desktop 1440px e Mobile 390px.

LISTA
- Busca por nome, e-mail ou telefone e paginação.
- Tabela/lista com nome, e-mail, telefone, status e data de cadastro quando disponível.
- Acesso ao detalhe; nenhuma ação de marketing em massa.

DETALHE OPERACIONAL MÍNIMO
- Nome, e-mail, telefone, status e endereços necessários ao atendimento.
- Não mostrar senha, hash, roles, permissions, session, token ou credentials.
- Não inventar CPF, data de nascimento, gasto total, segmentação, consentimento, CRM ou histórico 360º.
- Se pedidos forem relacionados futuramente pela interface, use link contextual para a lista de pedidos filtrada, sem duplicar dados inexistentes.

Inclua estados vazio, erro, loading e sem permissão. Trate dados pessoais com sobriedade e minimize exposição visual desnecessária.
```

## Prompt I — Usuários, acessos e auditoria

```text
Crie as telas administrativas de Usuários, Acessos e Auditoria da SPACE FIT em Desktop 1440px e Mobile 390px.

USUÁRIOS
- Lista pesquisável/filtrável por e-mail, status e role.
- Colunas: e-mail, ativo/inativo, roles, permissões resumidas, criado em e atualizado em.
- Detalhe seguro com status, roles e permissions efetivas.
- Ações: ativar/desativar e substituir roles permitidas.
- Roles ativas exibidas para atribuição: CUSTOMER e OWNER. EMPLOYEE e MANAGER não aparecem como selecionáveis no MVP.

PROTEÇÃO DO ÚLTIMO OWNER
- Ao tentar desativar o último OWNER ativo ou remover sua role, bloquear a ação.
- Mostrar mensagem clara: “É necessário manter pelo menos uma proprietária ativa.”
- Não oferecer confirmação que permita ultrapassar essa regra.

ROLES E PERMISSIONS
- Tela somente de consulta da matriz de roles e permissions.
- Não criar ação para cadastrar, editar ou excluir permissions.

AUDITORIA
- Lista filtrável por ação, tipo de recurso, recurso, ator, período e correlation ID.
- Colunas: data/hora, ator, ação, recurso, identificador e correlation ID.
- Detalhe com metadata legível e técnica na medida necessária.
- Auditoria é imutável: não mostrar editar, excluir ou limpar logs.

Ações sensíveis usam confirmação, explicitam o impacto e geram feedback com correlation ID discreto para suporte. Nunca mostrar credenciais ou dados secretos.
```

## Prompt J — Componentes administrativos e estados

```text
Crie uma prancha de componentes da área da proprietária, derivada das telas aprovadas.

Inclua:
- App Shell, Sidebar, Topbar, Page Header e Breadcrumb;
- Metric Card, Status Badge, Alert Banner e Empty State;
- Data Table, Table Toolbar, Search, Filter Bar, Sort, Pagination e Row Actions;
- Button, IconButton, Input, Textarea, Select, Combobox, Checkbox, Radio, Switch quando justificado e Date Range;
- Tabs, Accordion, Drawer, Modal, Confirmation Dialog, Toast, Skeleton e Inline Error;
- Product/Variant Row, Stock Level, Movement Form, Order Timeline, Order Item, Payment Status, User Role Selector e Audit Entry.

Mostre Default, Hover, Active, Focus, Selected, Disabled, Loading, Empty, Error e Permission Denied quando aplicável. Use Montserrat na interface e Cormorant Garamond somente nos títulos editoriais. Garanta WCAG 2.2 AA e alvo touch mínimo de 44px.
```

## Prompt K — revisão final da área da proprietária

```text
Audite e corrija toda a família de telas da gestão SPACE FIT.

Verifique:
1. consistência de sidebar, topbar, navegação e componentes;
2. Desktop 1440px, Tablet 1024px e Mobile 390px realmente adaptados;
3. ações disponíveis somente quando permitidas pelo estado e pela permission;
4. nenhum recurso futuro apresentado como ativo;
5. status, valores BRL, datas e textos em pt-BR;
6. tabelas legíveis, filtros claros, paginação e empty/loading/error;
7. confirmações em estoque, usuários, pedidos e rebuild;
8. proteção do último OWNER;
9. nenhum segredo, código de retirada ou dado pessoal excessivo exposto;
10. acessibilidade WCAG 2.2 AA;
11. identidade visual SPACE FIT presente sem prejudicar eficiência operacional;
12. ausência de estética genérica de template SaaS.

Preserve o que estiver correto e faça apenas os ajustes necessários para fidelidade, segurança, clareza e consistência.
```

## Telas que devem existir ao final

- Login da proprietária;
- Acesso negado e sessão expirada;
- Visão geral;
- Produtos: lista, criação, edição e detalhe;
- Categorias;
- Variantes;
- Imagens de produto;
- Estoque e estoque baixo;
- Movimentações e ajustes;
- Etiquetas;
- Pedidos: lista e detalhe;
- Fluxo de entrega;
- Fluxo de retirada e validação de código;
- Notificações preparadas;
- Nova venda no balcão;
- Histórico e detalhe de venda;
- Pagamentos: lista e detalhe;
- Relatórios;
- Clientes: lista e detalhe;
- Usuários: lista e detalhe;
- Roles e permissions em modo consulta;
- Auditoria: lista e detalhe;
- Biblioteca de componentes e estados administrativos.
