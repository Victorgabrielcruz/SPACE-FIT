/**
 * Módulo Identity do SPACE-FIT: autenticação, autorização, gestão de usuários e auditoria.
 *
 * <p>Este é um Application Module do Spring Modulith responsável por:</p>
 * <ul>
 *   <li>Autenticação de usuários (login, hashing e verificação de senha);</li>
 *   <li>Autorização baseada em papéis (roles) e permissões (permissions) — RBAC;</li>
 *   <li>Ciclo de vida do usuário: cadastro de clientes, ativação/desativação, bloqueio por
 *       tentativas de login inválidas e proteção do último {@code OWNER} ativo;</li>
 *   <li>Registro de auditoria (audit log) de ações sensíveis realizadas por usuários do sistema;</li>
 *   <li>Exposição de uma API de consulta somente leitura ({@link com.spacefit.identity.IdentityQueryApi})
 *       para que outros módulos possam verificar o status de um usuário sem acessar o domínio interno.</li>
 * </ul>
 *
 * <p>Este módulo só pode depender dos módulos {@code messaging} e {@code shared}, conforme
 * declarado na anotação {@link org.springframework.modulith.ApplicationModule}. As classes de
 * domínio (pacote {@code domain}) não devem ser acessadas diretamente por outros módulos; a
 * comunicação externa deve ocorrer exclusivamente através da API pública e de eventos.</p>
 */
@org.springframework.modulith.ApplicationModule(
		displayName = "Identity",
		allowedDependencies = {"messaging", "shared"})
package com.spacefit.identity;
