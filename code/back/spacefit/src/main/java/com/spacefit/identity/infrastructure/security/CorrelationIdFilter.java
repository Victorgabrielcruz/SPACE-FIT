package com.spacefit.identity.infrastructure.security;

import com.spacefit.identity.api.common.CorrelationIdResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Filtro de servlet responsável por garantir que toda requisição HTTP possua um identificador de
 * correlação (correlation id) associado, propagando-o também na resposta.
 *
 * <p>Executado com a maior precedência possível ({@link Ordered#HIGHEST_PRECEDENCE}) na cadeia de
 * filtros, antes de qualquer outro filtro de segurança, para que o correlation id esteja
 * disponível durante todo o processamento da requisição (incluindo autenticação, autorização e
 * auditoria). Delega a resolução/geração do identificador a {@link HttpCorrelationContext} e o
 * expõe ao cliente através do cabeçalho HTTP definido em
 * {@link CorrelationIdResolver#HEADER_NAME}, permitindo rastreabilidade ponta a ponta de uma
 * requisição através de logs e registros de auditoria.</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
final class CorrelationIdFilter extends OncePerRequestFilter {

	private final HttpCorrelationContext correlations;

	/**
	 * Cria o filtro de correlação de requisições.
	 *
	 * @param correlations componente responsável por resolver/gerar o identificador de
	 *        correlação associado à requisição
	 */
	CorrelationIdFilter(HttpCorrelationContext correlations) {
		this.correlations = correlations;
	}

	/**
	 * Resolve (ou gera, se ausente ou inválido) o identificador de correlação da requisição
	 * atual, propaga-o no cabeçalho de resposta e continua a execução da cadeia de filtros.
	 *
	 * @param request requisição HTTP em processamento
	 * @param response resposta HTTP em construção
	 * @param filterChain cadeia de filtros restante a ser executada
	 * @throws ServletException se ocorrer um erro de servlet ao continuar a cadeia de filtros
	 * @throws IOException se ocorrer um erro de E/S ao continuar a cadeia de filtros
	 */
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		UUID correlationId = correlations.correlationId(request);
		response.setHeader(CorrelationIdResolver.HEADER_NAME, correlationId.toString());
		filterChain.doFilter(request, response);
	}
}
