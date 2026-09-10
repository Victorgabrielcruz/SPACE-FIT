package com.spacefit.identity.infrastructure.messaging;

import com.spacefit.identity.application.port.UserRepository;
import com.spacefit.identity.domain.user.User;
import com.spacefit.messaging.CustomerRegisteredPayload;
import com.spacefit.messaging.CustomerRegistrationFailedPayload;
import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessageHandler;
import com.spacefit.messaging.RegistrationMessageTypes;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;

/**
 * Adaptador de mensageria que consome os resultados assíncronos do cadastro de clientes,
 * concluindo o ciclo de vida do {@link User} correspondente no módulo Identity.
 *
 * <p>Esta classe implementa {@link MessageHandler} do módulo técnico {@code messaging} e atua
 * como um adaptador de entrada (driven adapter) na arquitetura hexagonal: o módulo Identity
 * publica uma solicitação de registro de cliente e, futuramente, recebe de volta (via mensageria
 * assíncrona, desacoplada do módulo {@code Customer}) o resultado dessa operação — sucesso
 * ({@link CustomerRegisteredPayload}) ou falha ({@link CustomerRegistrationFailedPayload}). Ao
 * tratar essas mensagens, atualiza o {@link User} através da porta {@link UserRepository},
 * marcando o registro como concluído ou revertendo o status pendente, mantendo a consistência
 * eventual entre os módulos sem acoplamento direto de código Java entre eles.</p>
 */
@Component
class CustomerRegistrationOutcomeHandler implements MessageHandler {

	private final UserRepository users;
	private final ObjectMapper mapper;
	private final Clock clock;

	/**
	 * Cria o handler de resultado de cadastro de cliente.
	 *
	 * @param users porta de persistência de usuários usada para localizar e atualizar o
	 *        {@link User} associado ao evento recebido
	 * @param mapper serializador/desserializador JSON usado para converter o payload bruto do
	 *        envelope em objetos tipados
	 * @param clock relógio usado para carimbar o instante de conclusão/falha do registro
	 */
	CustomerRegistrationOutcomeHandler(UserRepository users, ObjectMapper mapper, Clock clock) {
		this.users = users;
		this.mapper = mapper;
		this.clock = clock;
	}

	/**
	 * Retorna o nome lógico deste consumidor de mensagens, usado pela infraestrutura de
	 * mensageria para identificar de forma estável este handler (por exemplo, para controle de
	 * idempotência e rastreabilidade).
	 *
	 * @return o identificador do consumidor no formato versionado
	 */
	@Override
	public String consumerName() {
		return "identity-customer-registration-outcome-v1";
	}

	/**
	 * Indica se este handler é capaz de processar um evento com o tipo e a versão informados.
	 *
	 * @param eventType tipo do evento recebido
	 * @param version versão do contrato de mensagem do evento recebido
	 * @return {@code true} se o evento for um resultado (sucesso ou falha) de cadastro de cliente
	 *         na versão suportada por este handler
	 */
	@Override
	public boolean supports(String eventType, int version) {
		return version == RegistrationMessageTypes.VERSION
				&& (RegistrationMessageTypes.CUSTOMER_REGISTERED.equals(eventType)
				|| RegistrationMessageTypes.CUSTOMER_REGISTRATION_FAILED.equals(eventType));
	}

	/**
	 * Processa o envelope de evento recebido, atualizando o {@link User} correspondente conforme
	 * o resultado do cadastro de cliente.
	 *
	 * <p>Em caso de sucesso, marca o registro do usuário como concluído associando o
	 * {@code customerId} recebido. Em caso de falha, reverte o status de registro pendente do
	 * usuário. Em ambos os casos, valida que o identificador de agregado do envelope corresponde
	 * ao {@code userId} do payload, prevenindo o processamento de eventos malformados ou
	 * adulterados.</p>
	 *
	 * @param envelope envelope do evento de mensageria contendo o tipo, o identificador do
	 *        agregado e o payload bruto
	 * @throws IllegalArgumentException se o identificador de agregado do envelope não
	 *         corresponder ao {@code userId} do payload
	 * @throws IllegalStateException se não existir um usuário correspondente ao {@code userId}
	 *         do payload
	 */
	@Override
	public void handle(EventEnvelope envelope) {
		if (RegistrationMessageTypes.CUSTOMER_REGISTERED.equals(envelope.eventType())) {
			CustomerRegisteredPayload payload = mapper.treeToValue(envelope.payload(), CustomerRegisteredPayload.class);
			requireMatchingAggregate(envelope, payload.userId());
			User user = users.findById(payload.userId())
					.orElseThrow(() -> new IllegalStateException("Registration user does not exist"));
			user.completeCustomerRegistration(payload.customerId(), clock.instant());
			users.save(user);
			return;
		}
		CustomerRegistrationFailedPayload payload = mapper.treeToValue(
				envelope.payload(), CustomerRegistrationFailedPayload.class);
		requireMatchingAggregate(envelope, payload.userId());
		User user = users.findById(payload.userId())
				.orElseThrow(() -> new IllegalStateException("Registration user does not exist"));
		user.failCustomerRegistration(clock.instant());
		users.save(user);
	}

	/**
	 * Valida que o identificador de agregado do envelope de evento corresponde ao identificador
	 * de usuário informado no payload, prevenindo aplicação de eventos com dados inconsistentes.
	 *
	 * @param envelope envelope do evento de mensageria recebido
	 * @param userId identificador do usuário extraído do payload do evento
	 * @throws IllegalArgumentException se o identificador de agregado do envelope não
	 *         corresponder a {@code userId}
	 */
	private static void requireMatchingAggregate(EventEnvelope envelope, java.util.UUID userId) {
		if (!envelope.aggregateId().equals(userId)) {
			throw new IllegalArgumentException("Registration aggregate does not match user");
		}
	}
}
