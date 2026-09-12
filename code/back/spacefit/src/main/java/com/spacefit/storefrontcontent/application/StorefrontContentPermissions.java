package com.spacefit.storefrontcontent.application;

/** Representa {@code StorefrontContentPermissions} na camada de aplicação do módulo de conteúdo da vitrine. */
public final class StorefrontContentPermissions {

	public static final String READ = "hasAuthority('STOREFRONT_CONTENT_READ')";
	public static final String MANAGE = "hasAuthority('STOREFRONT_CONTENT_MANAGE')";
	public static final String PUBLISH = "hasAuthority('STOREFRONT_CONTENT_PUBLISH')";
	public static final String MEDIA_MANAGE = "hasAuthority('STOREFRONT_MEDIA_MANAGE')";

	/** Cria o serviço e recebe explicitamente todas as dependências exigidas pelo caso de uso. */
	private StorefrontContentPermissions() {
	}
}
