package com.spacefit.identity.application.model;

import java.util.UUID;

/**
 * Comando de entrada para o caso de uso {@link com.spacefit.identity.application.BootstrapFirstOwner},
 * contendo os parâmetros necessários para criar o primeiro usuário "owner" do
 * sistema durante a inicialização da aplicação.
 *
 * @param enabled       indica se o processo de bootstrap está habilitado;
 *                      quando {@code false}, nenhuma ação é realizada
 * @param email         e-mail do owner a ser criado
 * @param password      senha do owner a ser criado, encapsulada em {@link PasswordInput}
 * @param correlationId identificador de correlação usado para rastrear o evento de auditoria gerado
 */
public record OwnerBootstrapCommand(boolean enabled, String email, PasswordInput password, UUID correlationId) {
}
