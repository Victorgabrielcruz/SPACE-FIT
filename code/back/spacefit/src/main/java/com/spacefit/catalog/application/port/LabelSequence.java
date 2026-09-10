package com.spacefit.catalog.application.port;

/**
 * Port de saída (outbound) que abstrai a geração de valores sequenciais utilizados na
 * composição do código legível de etiquetas (labels), implementado por um adapter na camada de
 * infraestrutura (ex.: sequence de banco de dados).
 */
public interface LabelSequence {

	/**
	 * Obtém o próximo valor da sequência utilizado para gerar um novo código de etiqueta.
	 *
	 * @return o próximo valor sequencial
	 */
	long nextValue();
}
