package com.spacefit.identity.domain.audit;

import com.spacefit.identity.domain.IdentityDomainException;

/**
 * Exceção lançada quando os metadados fornecidos para um {@link AuditLog} violam as regras de
 * validação de auditoria.
 *
 * <p>É lançada, por exemplo, quando: o número de entradas de metadados excede o limite máximo;
 * o tamanho total ou de um valor individual excede o limite permitido; uma chave de metadado não
 * está na lista de chaves permitidas para a {@link AuditAction} informada; ou uma chave de
 * metadado contém um fragmento associado a dado sensível (senha, token, cookie, sessão etc.).</p>
 */
public final class InvalidAuditMetadataException extends IdentityDomainException {

	/**
	 * Cria a exceção com a mensagem descrevendo qual regra de validação de metadados foi violada.
	 *
	 * @param message descrição legível do motivo da falha de validação dos metadados
	 */
	public InvalidAuditMetadataException(String message) {
		super(message);
	}
}
