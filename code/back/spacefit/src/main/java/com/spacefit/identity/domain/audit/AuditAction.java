package com.spacefit.identity.domain.audit;

import java.util.Set;

/**
 * Enumera todas as ações de negócio auditáveis do sistema SPACE-FIT e define, para cada uma,
 * o conjunto de chaves de metadados permitidas no respectivo {@link AuditLog}.
 *
 * <p>Cada constante representa um tipo de evento sensível (alteração de estoque, preço,
 * status de usuário, publicação de conteúdo da vitrine etc.) que deve ser registrado para fins
 * de rastreabilidade e conformidade. A lista de {@code allowedMetadataKeys} funciona como uma
 * allowlist: qualquer chave de metadado fora dessa lista é rejeitada por
 * {@link AuditLog#record(java.util.UUID, java.util.UUID, AuditAction, String, String,
 * java.time.Instant, java.util.UUID, java.util.Map)}, evitando o registro acidental de dados
 * sensíveis ou irrelevantes.</p>
 */
public enum AuditAction {
    RETURN_ADMIN_OPERATION(Set.of("orderId", "action", "evidenceId", "previousStatus", "newStatus", "returnId", "returnItemId", "previousItemStatus", "newItemStatus", "result")),
    CANCELLATION_REQUESTED(Set.of("orderId")),
	ORDER_DELIVERY_ACCEPTED(Set.of("policyId", "version", "acceptedAt")),
	ORDER_SHIPPED(Set.of("previousStatus", "newStatus", "occurredAt")),
	ORDER_DELIVERED(Set.of("previousStatus", "newStatus", "occurredAt")),
	/** Ajuste manual de quantidade em estoque de uma variante de produto. */
	STOCK_ADJUSTED(Set.of("reason", "previousQuantity", "newQuantity", "productVariantId")),
	/** Alteração do preço de um produto. */
	PRODUCT_PRICE_CHANGED(Set.of("previousPrice", "newPrice", "productId")),
	/** Desativação de um produto no catálogo. */
	PRODUCT_DEACTIVATED(Set.of("reason", "productId")),
	/** Exclusão definitiva de um produto. */
	PRODUCT_DELETED(Set.of("productName")),
	/** Exclusão de uma variante de produto. */
	PRODUCT_VARIANT_DELETED(Set.of("productId")),
	/** Cancelamento de um pedido. */
	ORDER_CANCELLED(Set.of("reasonCode", "note", "previousStatus", "newStatus", "cancellationId", "occurredAt")),
	/** Conclusão da retirada (pickup) de um pedido pelo cliente. */
	ORDER_PICKUP_COMPLETED(Set.of("orderNumber", "manualCompletion")),
	/** Conclusão manual de um pedido por um operador, sem o fluxo padrão de retirada. */
	ORDER_MANUALLY_COMPLETED(Set.of("reason", "orderNumber")),
	/** Alteração das roles atribuídas a um usuário. */
	USER_ROLE_CHANGED(Set.of("previousRoles", "newRoles", "targetUserId")),
	/** Alteração das permissões associadas a uma role. */
	USER_PERMISSION_CHANGED(Set.of("roleCode", "previousPermissions", "newPermissions")),
	/** Alteração do status (ativo/inativo) de um usuário. */
	USER_STATUS_CHANGED(Set.of("previousStatus", "newStatus", "targetUserId")),
	/** Criação do usuário proprietário (owner) inicial durante o bootstrap do sistema. */
	OWNER_BOOTSTRAPPED(Set.of("ownerUserId")),
	/** Conclusão de uma venda presencial (balcão/contador). */
	COUNTER_SALE_COMPLETED(Set.of("saleNumber")),
	/** Reconstrução em lote de resumos/relatórios agregados. */
	REPORT_SUMMARIES_REBUILT(Set.of("from", "to", "projection")),
	/** Atualização do conteúdo da página inicial da vitrine (storefront). */
	STOREFRONT_HOME_UPDATED(Set.of("sectionCount")),
	/** Atualização das categorias em destaque exibidas na vitrine. */
	STOREFRONT_FEATURED_CATEGORIES_UPDATED(Set.of("categoryCount")),
	/** Publicação de um banner/hero da vitrine. */
	STOREFRONT_HERO_PUBLISHED(Set.of("status")),
	/** Arquivamento de um banner/hero da vitrine. */
	STOREFRONT_HERO_ARCHIVED(Set.of("status")),
	/** Publicação de conteúdo da seção "Musa Fit" da vitrine. */
	STOREFRONT_MUSA_FIT_PUBLISHED(Set.of("status")),
	/** Arquivamento de conteúdo da seção "Musa Fit" da vitrine. */
	STOREFRONT_MUSA_FIT_ARCHIVED(Set.of("status")),
	/** Desarquivamento de conteúdo da seção "Musa Fit" para novo rascunho. */
	STOREFRONT_MUSA_FIT_UNARCHIVED(Set.of("status")),
	/** Exclusão definitiva de conteúdo da seção "Musa Fit". */
	STOREFRONT_MUSA_FIT_DELETED(Set.of("status")),
	/** Reordenação dos itens da seção "Musa Fit" da vitrine. */
	STOREFRONT_MUSA_FIT_REORDERED(Set.of("itemCount")),
	/** Upload de uma nova mídia (imagem) para a vitrine. */
	STOREFRONT_MEDIA_UPLOADED(Set.of("contentType", "sizeBytes", "width", "height")),
	/** Remoção de uma mídia da vitrine; não possui metadados adicionais permitidos. */
	STOREFRONT_MEDIA_REMOVED(Set.of());

	private final Set<String> allowedMetadataKeys;

	AuditAction(Set<String> allowedMetadataKeys) {
		this.allowedMetadataKeys = Set.copyOf(allowedMetadataKeys);
	}

	/**
	 * Retorna o conjunto imutável de chaves de metadados aceitas para esta ação de auditoria.
	 *
	 * @return conjunto de nomes de chaves permitidas no mapa de metadados de um {@link AuditLog}
	 *         associado a esta ação
	 */
	public Set<String> allowedMetadataKeys() {
		return allowedMetadataKeys;
	}
}
