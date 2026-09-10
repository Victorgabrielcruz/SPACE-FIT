/**
 * Módulo Spring Modulith responsável pelo perfil comercial do cliente e seus
 * endereços, separado do módulo {@code identity} (que trata autenticação):
 * Identity autentica, Customer representa a pessoa cliente no negócio.
 *
 * <p>Expõe {@link com.spacefit.customer.CustomerRegistrationApi} e
 * {@link com.spacefit.customer.CustomerQueryApi} como boundaries públicos
 * para outros módulos, e depende apenas dos módulos {@code messaging} e
 * {@code shared}.</p>
 */
@org.springframework.modulith.ApplicationModule(displayName = "Customer", allowedDependencies = {"messaging", "shared"})
package com.spacefit.customer;
