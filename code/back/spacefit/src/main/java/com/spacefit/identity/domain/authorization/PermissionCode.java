package com.spacefit.identity.domain.authorization;

/**
 * Enumera todos os códigos de permissão granular suportados pelo sistema SPACE-FIT.
 *
 * <p>Cada constante representa uma capacidade específica que pode ser concedida a uma
 * {@link Role} (por exemplo, ler o catálogo, gerenciar estoque, ler pedidos de outros clientes).
 * Os nomes seguem o padrão {@code RECURSO_ACAO} e são organizados, de forma não exaustiva, por
 * domínio funcional: catálogo/produto, estoque, clientes/endereços, carrinho/pedidos, vendas,
 * pagamentos, relatórios, gestão de usuários, auditoria e conteúdo da vitrine (storefront).</p>
 */
public enum PermissionCode {
	/** Permite consultar (ler) itens do catálogo de produtos. */
	CATALOG_READ,
	/** Permite criar categorias de produtos. */
	CATEGORY_CREATE,
	/** Permite atualizar categorias de produtos existentes. */
	CATEGORY_UPDATE,
	/** Permite ativar categorias de produtos. */
	CATEGORY_ACTIVATE,
	/** Permite desativar categorias de produtos. */
	CATEGORY_DEACTIVATE,
	/** Permite excluir categorias de produtos. */
	CATEGORY_DELETE,
	/** Permite criar produtos no catálogo. */
	PRODUCT_CREATE,
	/** Permite atualizar produtos existentes. */
	PRODUCT_UPDATE,
	/** Permite ativar produtos no catálogo. */
	PRODUCT_ACTIVATE,
	/** Permite desativar produtos no catálogo. */
	PRODUCT_DEACTIVATE,
	/** Permite excluir produtos do catálogo. */
	PRODUCT_DELETE,
	/** Permite gerenciar variantes de produto (tamanho, cor etc.). */
	VARIANT_MANAGE,
	/** Permite gerenciar imagens associadas a produtos. */
	IMAGE_MANAGE,
	/** Permite gerenciar labels/etiquetas de produtos. */
	LABEL_MANAGE,
	/** Permite consultar (ler) níveis de estoque. */
	STOCK_READ,
	/** Permite registrar entradas de estoque. */
	STOCK_ENTRY,
	/** Permite registrar saídas de estoque. */
	STOCK_EXIT,
	/** Permite realizar ajustes manuais de estoque. */
	STOCK_ADJUST,
	/** Permite consultar o histórico de movimentações de estoque. */
	STOCK_MOVEMENT_READ,
	/** Permite ao cliente ler seus próprios dados cadastrais. */
	CUSTOMER_READ_OWN,
	/** Permite ao cliente atualizar seus próprios dados cadastrais. */
	CUSTOMER_UPDATE_OWN,
	/** Permite ao cliente gerenciar seus próprios endereços. */
	ADDRESS_MANAGE_OWN,
	/** Permite ler os dados cadastrais de todos os clientes. */
	CUSTOMER_READ_ALL,
	/** Permite ao cliente gerenciar seu próprio carrinho de compras. */
	CART_MANAGE_OWN,
	/** Permite ao cliente gerenciar sua própria lista de favoritos. */
	FAVORITE_MANAGE_OWN,
	/** Permite criar pedidos. */
	RETURN_READ_ADMIN,
	RETURN_REVIEW,
	RETURN_AUTHORIZE,
	RETURN_RECEIVE,
	RETURN_INSPECT,
	RETURN_RESOLVE,
	RETURN_REPORT_ARRIVAL,
	ORDER_CREATE,
	/** Permite ao cliente ler seus próprios pedidos. */
	ORDER_READ_OWN,
	/** Permite ler todos os pedidos do sistema. */
	ORDER_READ_ALL,
	/** Permite atualizar o status de um pedido. */
	ORDER_UPDATE_STATUS,
	/** Permite ao cliente cancelar seus próprios pedidos. */
	ORDER_CANCEL_OWN,
	/** Permite cancelar qualquer pedido. */
	ORDER_CANCEL,
	/** Permite validar a retirada (pickup) de um pedido. */
	ORDER_PICKUP_VALIDATE,
	/** Permite concluir manualmente um pedido, fora do fluxo padrão. */
	ORDER_MANUAL_COMPLETE,
	/** Permite registrar vendas presenciais (balcão). */
	SALE_CREATE,
	/** Permite consultar vendas registradas. */
	SALE_READ,
	/** Permite consultar pagamentos. */
	PAYMENT_READ,
	/** Permite processar estornos de pagamento. */
	PAYMENT_REFUND,
	/** Permite consultar relatórios do sistema. */
	REPORT_READ,
	/** Permite gerenciar usuários (criação, edição de roles, ativação/desativação). */
	USER_MANAGE,
	/** Permite consultar registros de auditoria. */
	AUDIT_READ,
	/** Permite consultar o conteúdo da vitrine (storefront). */
	STOREFRONT_CONTENT_READ,
	/** Permite gerenciar (editar) o conteúdo da vitrine. */
	STOREFRONT_CONTENT_MANAGE,
	/** Permite publicar/arquivar conteúdo da vitrine. */
	STOREFRONT_CONTENT_PUBLISH,
	/** Permite gerenciar mídias (imagens) da vitrine. */
	STOREFRONT_MEDIA_MANAGE
}
