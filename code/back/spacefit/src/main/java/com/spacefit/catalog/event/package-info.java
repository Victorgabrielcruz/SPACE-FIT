/**
 * Contratos públicos, imutáveis e versionados dos eventos de domínio publicados pelo
 * módulo {@code catalog}.
 *
 * <p>Os eventos aqui definidos (ex: {@code ProductCreated}, {@code ProductActivated},
 * {@code ProductDeactivated}, {@code StockChanged}, {@code StockReserved},
 * {@code StockReleased}, {@code CategoriesChanged}, {@code CategoryDeleted}) são publicados
 * somente após mudanças de estado confirmadas em transação, carregando apenas os dados
 * necessários para consumo assíncrono por outros módulos (ex: notification, reporting)
 * através do barramento de eventos do Spring Modulith (events/outbox).
 */
@org.springframework.modulith.NamedInterface("events")
package com.spacefit.catalog.event;
