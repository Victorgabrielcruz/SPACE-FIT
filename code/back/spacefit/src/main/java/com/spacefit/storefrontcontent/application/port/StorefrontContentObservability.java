package com.spacefit.storefrontcontent.application.port;

import java.time.Duration;

/** Define os sinais de observabilidade produzidos pelos casos de uso do módulo. */
public interface StorefrontContentObservability {

	StorefrontContentObservability NO_OP = new StorefrontContentObservability() {};

	/** Registra a duração de uma composição pública ou de preview. */
	default void composition(Duration duration, boolean preview) {}
	/** Registra a ocorrência de uma referência externa inválida ou inativa. */
	default void invalidCatalogReference() {}
}
