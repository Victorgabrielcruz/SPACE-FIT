/**
 * Módulo responsável pelo carrinho de compras autenticado.
 *
 * <p>Expõe uma API REST ao cliente e uma fronteira Java síncrona ao checkout,
 * mantendo domínio e persistência internos ao módulo.</p>
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Cart",
		allowedDependencies = {"catalog", "shared"})
package com.spacefit.cart;
