package com.spacefit.customer.application.model;

/**
 * Dados de entrada brutos (não normalizados) de um endereço brasileiro,
 * usados tanto na criação quanto na atualização de {@code Address}. A
 * normalização e validação de cada campo ocorrem no domínio (via
 * {@code Address.create}/{@code Address.update}, {@code PostalCode} e
 * {@code BrazilianState}).
 *
 * @param label rótulo opcional do endereço (por exemplo, "Casa")
 * @param recipientName nome do destinatário
 * @param postalCode CEP em formato bruto, com ou sem separador
 * @param street logradouro
 * @param number número do imóvel (aceita "S/N")
 * @param complement complemento opcional
 * @param neighborhood bairro
 * @param city cidade
 * @param state sigla da UF brasileira
 * @param country país informado, deve ser {@code BR} no MVP
 */
public record AddressInput(String label, String recipientName, String postalCode, String street,
		String number, String complement, String neighborhood, String city, String state, String country) {
}
