package com.spacefit.storefrontcontent.application;

public final class StorefrontContentPermissions {

	public static final String READ = "hasAuthority('STOREFRONT_CONTENT_READ')";
	public static final String MANAGE = "hasAuthority('STOREFRONT_CONTENT_MANAGE')";
	public static final String PUBLISH = "hasAuthority('STOREFRONT_CONTENT_PUBLISH')";
	public static final String MEDIA_MANAGE = "hasAuthority('STOREFRONT_MEDIA_MANAGE')";

	private StorefrontContentPermissions() {
	}
}
