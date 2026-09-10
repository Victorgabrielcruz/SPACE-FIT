package com.spacefit.catalog.application;

/**
 * Classe utilitária que centraliza os nomes das permissões (authorities) de autorização do
 * módulo {@code catalog} e as expressões reutilizáveis de método-segurança (Spring Security
 * {@code @PreAuthorize}) usadas pelos controllers admin e pelos serviços de aplicação desta
 * camada. Não implementa nenhum caso de uso; apenas evita duplicação e erros de digitação nas
 * strings de autorização.
 */
public final class CatalogPermissions {

	public static final String CATALOG_READ = "CATALOG_READ";
	public static final String CATEGORY_CREATE = "CATEGORY_CREATE";
	public static final String CATEGORY_UPDATE = "CATEGORY_UPDATE";
	public static final String CATEGORY_ACTIVATE = "CATEGORY_ACTIVATE";
	public static final String CATEGORY_DEACTIVATE = "CATEGORY_DEACTIVATE";
	public static final String CATEGORY_DELETE = "CATEGORY_DELETE";
	public static final String PRODUCT_CREATE = "PRODUCT_CREATE";
	public static final String PRODUCT_UPDATE = "PRODUCT_UPDATE";
	public static final String PRODUCT_ACTIVATE = "PRODUCT_ACTIVATE";
	public static final String PRODUCT_DEACTIVATE = "PRODUCT_DEACTIVATE";
	public static final String PRODUCT_DELETE = "PRODUCT_DELETE";
	public static final String VARIANT_MANAGE = "VARIANT_MANAGE";
	public static final String IMAGE_MANAGE = "IMAGE_MANAGE";
	public static final String LABEL_MANAGE = "LABEL_MANAGE";
	public static final String STOCK_READ = "STOCK_READ";
	public static final String STOCK_ENTRY = "STOCK_ENTRY";
	public static final String STOCK_EXIT = "STOCK_EXIT";
	public static final String STOCK_ADJUST = "STOCK_ADJUST";
	public static final String STOCK_MOVEMENT_READ = "STOCK_MOVEMENT_READ";

	public static final String HAS_CATALOG_READ = "hasAuthority('CATALOG_READ')";
	public static final String HAS_CATEGORY_CREATE = "hasAuthority('CATEGORY_CREATE')";
	public static final String HAS_CATEGORY_UPDATE = "hasAuthority('CATEGORY_UPDATE')";
	public static final String HAS_CATEGORY_DELETE = "hasAuthority('CATEGORY_DELETE')";
	public static final String HAS_PRODUCT_CREATE = "hasAuthority('PRODUCT_CREATE')";
	public static final String HAS_PRODUCT_UPDATE = "hasAuthority('PRODUCT_UPDATE')";
	public static final String HAS_PRODUCT_DELETE = "hasAuthority('PRODUCT_DELETE')";
	public static final String HAS_VARIANT_MANAGE = "hasAuthority('VARIANT_MANAGE')";
	public static final String HAS_IMAGE_MANAGE = "hasAuthority('IMAGE_MANAGE')";
	public static final String HAS_LABEL_MANAGE = "hasAuthority('LABEL_MANAGE')";
	public static final String HAS_STOCK_READ = "hasAuthority('STOCK_READ')";
	public static final String HAS_STOCK_ADJUST = "hasAuthority('STOCK_ADJUST')";
	public static final String HAS_STOCK_MOVEMENT_READ = "hasAuthority('STOCK_MOVEMENT_READ')";

	public static final String HAS_CATEGORY_STATUS_PERMISSION =
			"(#active && hasAuthority('CATEGORY_ACTIVATE')) || (!#active && hasAuthority('CATEGORY_DEACTIVATE'))";
	public static final String HAS_PRODUCT_STATUS_PERMISSION =
			"(#active && hasAuthority('PRODUCT_ACTIVATE')) || (!#active && hasAuthority('PRODUCT_DEACTIVATE'))";
	public static final String HAS_ADMIN_MOVEMENT_PERMISSION =
			"((#type == T(com.spacefit.catalog.domain.stock.StockMovementType).ENTRY || "
			+ "#type == T(com.spacefit.catalog.domain.stock.StockMovementType).RETURN) && "
			+ "hasAuthority('STOCK_ENTRY')) || (#type == "
			+ "T(com.spacefit.catalog.domain.stock.StockMovementType).DAMAGE && hasAuthority('STOCK_EXIT'))";

	/** Construtor privado: classe utilitária de constantes, não deve ser instanciada. */
	private CatalogPermissions() {
	}
}
