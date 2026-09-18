<!-- converted from OUSE-FLOW-Funcionalidades.docx -->

OUSE FLOW | Catálogo de funcionalidades
Inventário funcional do produto e do sistema administrativo
Revisão: 12 de setembro de 2026  •  Base: estado atual do repositório
# 1. Visão geral
A OUSE FLOW reúne uma loja pública, um painel administrativo e serviços de negócio. A loja pública implementada atualmente concentra-se na página inicial. O painel cobre principalmente catálogo, estoque, clientes, acessos, auditoria e conteúdo editorial. Algumas capacidades existem somente na API; outras aparecem em especificações ou em telas de indisponibilidade.

# 2. Loja pública
## 2.1 Página inicial — interface e API
- Exibição de hero editorial, categorias em destaque, lançamentos e Musas Fit conforme conteúdo publicado no painel.
- Seleção editorial de produtos marcados como destaque, com cards de preço e links para produtos; a home também apresenta manifesto, benefícios e galeria social.
- Navegação responsiva para desktop e celular, links por seção, estado de carregamento, recuperação de erro e recursos de acessibilidade como salto para conteúdo e respeito a movimento reduzido.
- Inscrição na newsletter com e-mail e consentimento. O cadastro é salvo, mas campanhas, confirmação por e-mail e descadastro ainda não existem.
## 2.2 Catálogo público — API sem tela dedicada
- Consulta de categorias em lista, árvore e detalhe.
- Busca paginada de produtos, filtros públicos, consulta de lançamentos e detalhe de produto; imagens de catálogo são servidas pelo backend.
- Links da home para catálogo, produto, favoritos, sacola e conta já aparecem na navegação, mas essas páginas ainda não foram implementadas no aplicativo público.
## 2.3 Favoritos na home — parcial
O botão de coração nos cards altera apenas o estado local da página. A seção “Favoritos” da home é uma curadoria de produtos destacados, e não uma lista pessoal persistida. O módulo de favoritos pessoais está especificado, mas não existe no backend atual.
# 3. Conta e jornada da cliente

# 4. Painel administrativo
## 4.1 Operação disponível — interface e API
- Acesso com login, sessão e restrição de rotas por permissão.
- Produtos: listar e pesquisar; criar, editar, duplicar, ativar/desativar, excluir e marcar como destaque. Gerir variantes, SKU, preço, status e imagens, incluindo upload, ordem e imagem principal.
- Categorias: listar em árvore, criar, editar, ordenar, mover, ativar/desativar, excluir e associar imagem.
- Estoque: consultar posição, resumo, variantes e itens com estoque baixo; registrar movimentações e ajustes; definir estoque mínimo e visualizar histórico.
- Etiquetas: gerar por variante, buscar por identificador, código ou código de barras, alterar status e obter dados de impressão.
- Clientes: consultar lista paginada e detalhe comercial, respeitando os campos disponibilizados pela API.
- Usuários, perfis e auditoria: listar usuários, consultar detalhe, alterar status e papéis permitidos; consultar papéis/permissões e pesquisar eventos de auditoria.
## 4.2 Conteúdo da loja — interface e API
- Configurar títulos, ativação e ordem das seções da home; escolher e ordenar categorias em destaque.
- Criar, editar, listar, publicar e arquivar banners Hero, com imagem, enquadramento, texto, botão e período de publicação.
- Criar, editar, listar, reordenar, publicar, arquivar, restaurar e excluir destaques Musa Fit, com mídias desktop/mobile e conteúdo editorial opcional.
- Enviar, consultar e remover mídias editoriais, com proteção contra exclusão de arquivo em uso.
- Visualizar prévia da home em uma data/hora escolhida antes da publicação. Alterações usam controle de versão para evitar sobrescrita concorrente.
## 4.3 Painel inicial — parcial / demonstrativo
O dashboard combina dados reais de catálogo e estoque com indicadores financeiros, pedidos e notificações fornecidos por repositórios de demonstração. Esses números não devem ser tratados como apuração operacional. Filtros e apresentação visual já estão preparados para integração futura.
## 4.4 Telas ainda indisponíveis
As rotas administrativas de pedidos, detalhe do pedido, venda no balcão, pagamentos, detalhe do pagamento e relatórios exibem estados de indisponibilidade. Seus contratos públicos e fluxos completos ainda dependem dos respectivos módulos.
# 5. Serviços e regras transversais
- Autenticação por sessão no servidor, proteção CSRF em operações de escrita, autorização por papéis e permissões e registro de ações administrativas críticas.
- Catálogo como fonte de preço, disponibilidade, variantes, imagens, estoque e etiquetas; movimentações de estoque são auditáveis.
- Composição da home no backend com regras de publicação, ordem, disponibilidade e referências válidas de produto/categoria.
- Cache HTTP da home com ETag e resposta 304, invalidação após alterações confirmadas e métricas operacionais.
- Cadastro da newsletter com normalização de e-mail e registro de consentimento, sem expor ao público a existência prévia do endereço.
- Mensageria interna para coordenação de cadastro e eventos de negócio, preservando a separação entre os módulos.
# 6. Funcionalidades especificadas para evolução

# 7. Referências para manutenção
Este inventário foi conferido principalmente com as rotas e controladores atuais, além da documentação funcional e técnica do projeto:
- code/front/apps/storefront/src/app/App.tsx e docs/frontend/storefront-home.md
- code/front/apps/admin/src/app/router/AppRouter.tsx e code/front/apps/admin/IMPLEMENTATION.md
- code/back/spacefit/src/main/java/com/spacefit/*/api/*Controller.java
- docs/back/{catalog,cart,customer,identity,storefront-content}/TECHNICAL.md
- docs/back/{favorites,order,payment,sales,reporting,notification}/TECHNICAL.md
| Situação | Significado |
| --- | --- |
| Interface e API | Fluxo disponível na aplicação visual e sustentado por serviço real. |
| API sem tela | Operação implementada no backend, mas ainda sem jornada visual correspondente. |
| Parcial / demonstrativo | Parte visual existe, porém depende de estado local ou de dados de demonstração. |
| Planejado | Documentado ou representado por tela indisponível, sem implementação funcional completa. |
| Funcionalidade | Situação | Descrição |
| --- | --- | --- |
| Cadastro e sessão | API sem tela | Cadastro, consulta do andamento do registro, login, logout e leitura da sessão autenticada. |
| Perfil | API sem tela | Consulta e atualização dos dados da própria cliente. |
| Endereços | API sem tela | Listar, consultar, criar, editar, definir endereço principal e remover endereços próprios. |
| Carrinho | API sem tela | Consultar carrinho autenticado, incluir variante, alterar quantidade, remover item e limpar. Subtotal consulta preços atuais; inclusão não reserva estoque. |
| Favoritos pessoais | Planejado | Lista persistida por cliente, inclusão e remoção idempotentes descritas na especificação; ainda sem módulo implementado. |
| Checkout e pedidos | Planejado | Jornada de fechamento, histórico e acompanhamento de pedidos dependem dos módulos Order e Payment. |
| Área | Escopo descrito; ainda não entregue como fluxo completo |
| --- | --- |
| Favoritos | Lista pessoal persistente e sincronizada com o estado atual do catálogo. |
| Pedidos e checkout | Criação e acompanhamento de pedidos, seleção de itens e confirmação de compra. |
| Pagamento | Tentativas de pagamento, confirmação assíncrona e integração planejada com Mercado Pago. |
| Venda no balcão | Registro de venda presencial e seus movimentos de estoque/pagamento. |
| Relatórios | Faturamento, custo, lucro estimado, ticket médio e rankings a partir de fatos de venda. |
| Notificações | Consulta e gestão de avisos operacionais; o dashboard atual usa dados demonstrativos. |
| Newsletter | Confirmação, descadastro e envio de campanhas. |