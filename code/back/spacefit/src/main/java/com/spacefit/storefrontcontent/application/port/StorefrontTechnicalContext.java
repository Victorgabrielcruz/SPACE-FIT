package com.spacefit.storefrontcontent.application.port;

import java.util.Map;
import java.util.UUID;

/** Fornece à aplicação dados técnicos seguros da requisição autenticada. */
public interface StorefrontTechnicalContext {

	/** Retorna o identificador do ator autenticado ou rejeita a operação sem identidade. */
	UUID requireActorId();

	/** Retorna o identificador de correlação da requisição atual. */
	UUID correlationId();

	/** Registra uma ação administrativa usando ator e correlação obtidos do contexto técnico. */
	void audit(String action, String resourceType, String resourceId, Map<String, String> metadata);
}
