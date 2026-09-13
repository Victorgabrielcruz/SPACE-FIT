package com.spacefit.storefrontcontent.application.port;

import com.spacefit.storefrontcontent.application.model.StorefrontHomeView;

import java.util.Optional;
import java.util.UUID;

/** Define o contrato de cache da representação pública da página inicial. */
public interface StorefrontHomeCache {

	/** Obtém a projeção administrativa do recurso solicitado. */
	Optional<Entry> get();

	/** Executa a operação de aplicação {@code put} conforme o contrato desta classe. */
	Entry put(StorefrontHomeView home);

	/** Executa a operação de aplicação {@code invalidate} conforme o contrato desta classe. */
	void invalidate(UUID correlationId);

	/** Transporta, de forma imutável, os dados de {@code Entry} entre a API e a aplicação. */
	record Entry(String etag, StorefrontHomeView home) {
		/** Compara o cabeçalho condicional com o ETag desta entrada. */
		public boolean matches(String ifNoneMatch) {
			if (etag == null || ifNoneMatch == null || ifNoneMatch.isBlank()) return false;
			return java.util.Arrays.stream(ifNoneMatch.split(","))
					.map(String::strip).anyMatch(value -> "*".equals(value) || etag.equals(value));
		}
	}
}
