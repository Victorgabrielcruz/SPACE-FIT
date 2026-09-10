package com.spacefit.cart.application.port;

import java.util.UUID;

/** Porta que desacopla a geração de identificadores das regras de aplicação. */
@FunctionalInterface
public interface CartIdGenerator {

	/** @return novo identificador globalmente único */
	UUID generate();
}
