export function LoginSecurityNotice() {
  return (
    <div className="sf-login-security">
      <span className="material-symbols-outlined" aria-hidden="true">
        verified_user
      </span>
      <p>
        <span className="sf-login-copy-desktop">
          Acesso restrito e auditado. Não é permitido cadastro público de novos usuários OWNER no
          MVP.
        </span>
        <span className="sf-login-copy-mobile">
          Cadastros de OWNER são manuais e protegidos. Sistema sob auditoria contínua de operações e
          acessos.
        </span>
      </p>
    </div>
  );
}
