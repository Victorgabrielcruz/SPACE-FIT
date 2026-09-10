package com.spacefit.catalog.infrastructure.config;

import com.spacefit.catalog.application.CatalogQueryService;
import com.spacefit.catalog.application.CategoryApplicationService;
import com.spacefit.catalog.application.InventoryApplicationService;
import com.spacefit.catalog.application.InventoryQueryService;
import com.spacefit.catalog.application.LabelApplicationService;
import com.spacefit.catalog.application.ProductApplicationService;
import com.spacefit.catalog.application.StockReservationApplicationService;
import com.spacefit.catalog.application.port.CatalogIdGenerator;
import com.spacefit.catalog.application.port.CatalogSecurityContext;
import com.spacefit.catalog.application.port.CatalogEventIdGenerator;
import com.spacefit.catalog.application.port.CatalogEventPublisher;
import com.spacefit.catalog.application.port.CategoryRepository;
import com.spacefit.catalog.application.port.LabelRepository;
import com.spacefit.catalog.application.port.InventoryQueryRepository;
import com.spacefit.catalog.application.port.LabelSequence;
import com.spacefit.catalog.application.port.ProductRepository;
import com.spacefit.catalog.application.port.StockMovementRepository;
import com.spacefit.catalog.application.port.StockRepository;
import com.spacefit.catalog.application.port.StockReservationRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.util.UUID;

/**
 * Configuração Spring geral da infraestrutura do módulo {@code catalog}, responsável por
 * registrar os geradores de identificadores, o relógio compartilhado e os serviços de
 * aplicação, conectando-os às implementações de porta (repositórios, publicador de eventos
 * e contexto de segurança) fornecidas pela infraestrutura.
 */
@Configuration(proxyBeanMethods = false)
public class CatalogInfrastructureConfiguration {

	/**
	 * Cria o gerador de identificadores usado pelas entidades do catálogo.
	 *
	 * @return gerador de identificadores baseado em {@link UUID#randomUUID()}
	 */
	@Bean
	CatalogIdGenerator catalogIdGenerator() {
		return UUID::randomUUID;
	}

	/**
	 * Cria o gerador de identificadores usado pelos eventos de domínio do catálogo.
	 *
	 * @return gerador de identificadores de evento baseado em {@link UUID#randomUUID()}
	 */
	@Bean
	CatalogEventIdGenerator catalogEventIdGenerator() {
		return UUID::randomUUID;
	}

	/**
	 * Cria o relógio compartilhado do módulo, usado para carimbar timestamps de eventos
	 * e movimentações, caso nenhum outro bean {@link Clock} já esteja registrado.
	 *
	 * @return relógio UTC do sistema
	 */
	@Bean
	@ConditionalOnMissingBean(Clock.class)
	Clock catalogClock() {
		return Clock.systemUTC();
	}

	/**
	 * Cria o serviço de aplicação responsável pelos casos de uso de categorias.
	 *
	 * @param categories repositório de categorias
	 * @param products repositório de produtos, usado para validações relacionadas a categorias
	 * @param ids gerador de identificadores
	 * @param events publicador de eventos de domínio do catálogo
	 * @param security contexto de segurança/atores do catálogo
	 * @param clock relógio compartilhado do módulo
	 * @return serviço de aplicação de categorias
	 */
	@Bean
	CategoryApplicationService categoryApplicationService(CategoryRepository categories,
			ProductRepository products, CatalogIdGenerator ids, CatalogEventPublisher events,
			CatalogSecurityContext security, Clock clock) {
		return new CategoryApplicationService(categories, products, ids, events, security, clock);
	}

	/**
	 * Cria o serviço de aplicação responsável pelos casos de uso de produtos.
	 *
	 * @param products repositório de produtos
	 * @param categories repositório de categorias, usado para validações relacionadas a produtos
	 * @param stocks repositório de estoque
	 * @param ids gerador de identificadores
	 * @param events publicador de eventos de domínio do catálogo
	 * @param security contexto de segurança/atores do catálogo
	 * @param clock relógio compartilhado do módulo
	 * @return serviço de aplicação de produtos
	 */
	@Bean
	ProductApplicationService productApplicationService(ProductRepository products,
			CategoryRepository categories, StockRepository stocks, CatalogIdGenerator ids,
			CatalogEventPublisher events, CatalogSecurityContext security, Clock clock) {
		return new ProductApplicationService(products, categories, stocks, ids, events, security, clock);
	}

	/**
	 * Cria o serviço de consulta de inventário, usado para leituras de estoque sem
	 * alterar estado.
	 *
	 * @param inventory repositório de consulta de inventário
	 * @return serviço de consulta de inventário
	 */
	@Bean
	InventoryQueryService inventoryQueryService(InventoryQueryRepository inventory) {
		return new InventoryQueryService(inventory);
	}

	/**
	 * Cria o serviço de aplicação responsável pelos casos de uso de movimentação de
	 * inventário (entradas, saídas e ajustes de estoque).
	 *
	 * @param stocks repositório de estoque
	 * @param movements repositório de movimentações de estoque
	 * @param ids gerador de identificadores
	 * @param events publicador de eventos de domínio do catálogo
	 * @param security contexto de segurança/atores do catálogo
	 * @param clock relógio compartilhado do módulo
	 * @return serviço de aplicação de inventário
	 */
	@Bean
	InventoryApplicationService inventoryApplicationService(StockRepository stocks,
			StockMovementRepository movements, CatalogIdGenerator ids,
			CatalogEventPublisher events, CatalogSecurityContext security, Clock clock) {
		return new InventoryApplicationService(stocks, movements, ids, events, security, clock);
	}

	/**
	 * Cria o serviço de aplicação responsável pelos casos de uso de reserva e
	 * liberação de estoque.
	 *
	 * @param reservations repositório de reservas de estoque
	 * @param stocks repositório de estoque
	 * @param movements repositório de movimentações de estoque
	 * @param ids gerador de identificadores
	 * @param events publicador de eventos de domínio do catálogo
	 * @param clock relógio compartilhado do módulo
	 * @return serviço de aplicação de reserva de estoque
	 */
	@Bean
	StockReservationApplicationService stockReservationApplicationService(
			StockReservationRepository reservations, StockRepository stocks,
			StockMovementRepository movements, CatalogIdGenerator ids,
			CatalogEventPublisher events, Clock clock) {
		return new StockReservationApplicationService(reservations, stocks, movements, ids, events, clock);
	}

	/**
	 * Cria o serviço de aplicação responsável pela geração e gestão de etiquetas (labels)
	 * de produtos.
	 *
	 * @param labels repositório de etiquetas
	 * @param products repositório de produtos
	 * @param sequence gerador de sequência usado na numeração das etiquetas
	 * @param ids gerador de identificadores
	 * @param clock relógio compartilhado do módulo
	 * @return serviço de aplicação de etiquetas
	 */
	@Bean
	LabelApplicationService labelApplicationService(LabelRepository labels, ProductRepository products,
			LabelSequence sequence, CatalogIdGenerator ids, Clock clock) {
		return new LabelApplicationService(labels, products, sequence, ids, clock);
	}

	/**
	 * Cria o serviço de consulta do catálogo, usado para leituras combinadas de
	 * produtos, estoque e etiquetas.
	 *
	 * @param products repositório de produtos
	 * @param stocks repositório de estoque
	 * @param labels repositório de etiquetas
	 * @return serviço de consulta do catálogo
	 */
	@Bean
	CatalogQueryService catalogQueryService(ProductRepository products, StockRepository stocks,
			LabelRepository labels) {
		return new CatalogQueryService(products, stocks, labels);
	}
}
