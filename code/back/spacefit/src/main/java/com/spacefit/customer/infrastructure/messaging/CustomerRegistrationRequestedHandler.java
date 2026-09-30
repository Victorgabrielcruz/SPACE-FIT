package com.spacefit.customer.infrastructure.messaging;

import com.spacefit.customer.CustomerRegistrationApi;
import com.spacefit.customer.CustomerRegistrationCommand;
import com.spacefit.customer.CustomerRegistrationResult;
import com.spacefit.customer.application.CustomerAlreadyExistsException;
import com.spacefit.customer.domain.DomainValidationException;
import com.spacefit.messaging.BusinessMessagePublisher;
import com.spacefit.messaging.CustomerRegisteredPayload;
import com.spacefit.messaging.CustomerRegistrationFailedPayload;
import com.spacefit.messaging.CustomerRegistrationRequestedPayload;
import com.spacefit.messaging.EventEnvelope;
import com.spacefit.messaging.MessageHandler;
import com.spacefit.messaging.RegistrationMessageTypes;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import java.util.UUID;

/**
 * Consumidor de compatibilidade que drena o envelope histórico
 * {@code identity.customer-registration-requested}, invocando o cadastro
 * idempotente através de {@link CustomerRegistrationApi} e publicando o
 * resultado ({@code customer.registered} em caso de sucesso, ou
 * {@code customer.registration-failed} em caso de validação permanentemente
 * inválida).
 *
 * <p>Somente mensagens criadas antes do cutover percorrem este caminho.
 * Novos requests e outcomes usam os listeners do Spring Modulith Registry.
 * O transporte legado local ou SNS/SQS e a tabela de mensagens processadas
 * permanecem para reconciliação de obrigações históricas.</p>
 */
@Component
class CustomerRegistrationRequestedHandler implements MessageHandler {

	private final CustomerRegistrationApi customers;
	private final BusinessMessagePublisher messages;
	private final ObjectMapper mapper;

	/**
	 * Constrói o handler com a API de registro de clientes, o publicador de
	 * mensagens de resultado e o mapeador de payloads.
	 *
	 * @param customers boundary público de registro de clientes
	 * @param messages publicador das mensagens de resultado do cadastro
	 * @param mapper mapeador JSON usado para desserializar o payload recebido
	 */
	CustomerRegistrationRequestedHandler(CustomerRegistrationApi customers,
			BusinessMessagePublisher messages, ObjectMapper mapper) {
		this.customers = customers;
		this.messages = messages;
		this.mapper = mapper;
	}

	/**
	 * Nome único deste consumidor, usado para rastrear mensagens já
	 * processadas (idempotência de infraestrutura).
	 *
	 * @return o nome do consumidor
	 */
	@Override
	public String consumerName() {
		return "customer-registration-request-v1";
	}

	/**
	 * Indica se este handler trata o tipo e versão de evento informados.
	 *
	 * @param eventType tipo do evento recebido
	 * @param version versão do schema do evento recebido
	 * @return {@code true} se este handler suporta o evento informado
	 */
	@Override
	public boolean supports(String eventType, int version) {
		return RegistrationMessageTypes.VERSION == version
				&& RegistrationMessageTypes.CUSTOMER_REGISTRATION_REQUESTED.equals(eventType);
	}

	/**
	 * Processa o evento de solicitação de cadastro, registrando o cliente de
	 * forma idempotente e publicando o resultado (sucesso ou falha
	 * permanente de validação).
	 *
	 * @param envelope envelope da mensagem recebida
	 * @throws IllegalArgumentException se o {@code aggregateId} do envelope
	 *     não corresponder ao {@code userId} do payload
	 */
	@Override
	public void handle(EventEnvelope envelope) {
		CustomerRegistrationRequestedPayload payload = mapper.treeToValue(
				envelope.payload(), CustomerRegistrationRequestedPayload.class);
		if (!envelope.aggregateId().equals(payload.userId())) {
			throw new IllegalArgumentException("Registration aggregate does not match user");
		}
		try {
			CustomerRegistrationResult result = customers.register(new CustomerRegistrationCommand(
					payload.userId(), payload.fullName(), payload.phone(), envelope.correlationId()));
			registered(envelope, result.customerId());
		} catch (CustomerAlreadyExistsException priorRegistration) {
			UUID customerId = customers.findCustomerIdByUserId(payload.userId())
					.orElseThrow(() -> priorRegistration);
			registered(envelope, customerId);
		} catch (DomainValidationException permanentFailure) {
			messages.publish(RegistrationMessageTypes.CUSTOMER_REGISTRATION_FAILED,
					RegistrationMessageTypes.VERSION, envelope.correlationId(), payload.userId(),
					new CustomerRegistrationFailedPayload(payload.userId(), "CUSTOMER_DATA_INVALID"));
		}
	}

	private void registered(EventEnvelope envelope, java.util.UUID customerId) {
		messages.publish(RegistrationMessageTypes.CUSTOMER_REGISTERED,
				RegistrationMessageTypes.VERSION, envelope.correlationId(), envelope.aggregateId(),
				new CustomerRegisteredPayload(envelope.aggregateId(), customerId));
	}
}
