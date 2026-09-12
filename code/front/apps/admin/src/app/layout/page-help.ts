export interface PageHelpContent {
  title: string;
  description: string;
}

const PAGE_HELP: Array<{ matches: (pathname: string) => boolean; content: PageHelpContent }> = [
  { matches: (path) => path === '/', content: { title: 'Visão Geral', description: 'Consolida vendas, pedidos recentes, estoque crítico e atalhos para as principais operações da boutique.' } },
  { matches: (path) => path === '/products/new', content: { title: 'Novo produto', description: 'Cadastra informações comerciais, preços, variantes e imagens de um novo produto do catálogo.' } },
  { matches: (path) => /^\/products\/[^/]+\/edit$/.test(path), content: { title: 'Editar produto', description: 'Atualiza dados comerciais, variantes, preços, disponibilidade e imagens do produto selecionado.' } },
  { matches: (path) => path === '/products', content: { title: 'Catálogo de Produtos', description: 'Permite pesquisar, filtrar, cadastrar e administrar os produtos e suas variantes.' } },
  { matches: (path) => path === '/categories', content: { title: 'Categorias do Catálogo', description: 'Organiza a hierarquia de categorias usada na navegação e na classificação dos produtos.' } },
  { matches: (path) => path === '/labels', content: { title: 'Etiquetas e impressão', description: 'Seleciona variantes, consulta dados oficiais e prepara etiquetas de código de barras para impressão.' } },
  { matches: (path) => path.startsWith('/stock/'), content: { title: 'Detalhe do estoque', description: 'Exibe o saldo e o histórico da variante selecionada e permite registrar movimentações autorizadas.' } },
  { matches: (path) => path === '/stock', content: { title: 'Estoque e Reposição', description: 'Acompanha saldos por variante, identifica itens críticos e abre o fluxo de movimentação e reposição.' } },
  { matches: (path) => /^\/customers\/[^/]+$/.test(path), content: { title: 'Detalhe do cliente', description: 'Apresenta os dados e o histórico disponível do cliente selecionado.' } },
  { matches: (path) => path === '/customers', content: { title: 'Clientes', description: 'Pesquisa clientes cadastrados e oferece acesso aos seus detalhes.' } },
  { matches: (path) => path === '/roles', content: { title: 'Papéis e permissões', description: 'Consulta os papéis administrativos e as permissões associadas a cada perfil.' } },
  { matches: (path) => /^\/users\/[^/]+$/.test(path), content: { title: 'Acesso do usuário', description: 'Gerencia o status, os papéis e as permissões efetivas do usuário selecionado.' } },
  { matches: (path) => path === '/users', content: { title: 'Usuários e acessos', description: 'Pesquisa usuários administrativos e abre o gerenciamento de seus acessos.' } },
  { matches: (path) => path === '/audit', content: { title: 'Auditoria', description: 'Consulta eventos administrativos para rastrear operações, responsáveis e datas.' } },
  { matches: (path) => path.startsWith('/orders/'), content: { title: 'Detalhe do pedido', description: 'Acompanha itens, situação e etapas operacionais do pedido selecionado.' } },
  { matches: (path) => path === '/orders', content: { title: 'Pedidos', description: 'Centraliza a consulta e o acompanhamento dos pedidos da loja e do balcão.' } },
  { matches: (path) => path === '/sales/new', content: { title: 'Venda no Balcão', description: 'Inicia uma venda presencial com busca de produtos e conferência do resumo da operação.' } },
  { matches: (path) => path.startsWith('/payments/'), content: { title: 'Detalhe do pagamento', description: 'Apresenta a situação, as referências e o histórico disponível do pagamento.' } },
  { matches: (path) => path === '/payments', content: { title: 'Pagamentos', description: 'Centraliza o acompanhamento e a conciliação dos pagamentos disponíveis.' } },
  { matches: (path) => path === '/reports', content: { title: 'Relatórios', description: 'Reúne métricas e análises operacionais para apoiar decisões da boutique.' } },
];

export function pageHelpFor(pathname: string): PageHelpContent {
  return PAGE_HELP.find((entry) => entry.matches(pathname))?.content ?? {
    title: 'Administração OUSE FLOW',
    description: 'Área operacional para acompanhar e administrar as atividades da boutique.',
  };
}
