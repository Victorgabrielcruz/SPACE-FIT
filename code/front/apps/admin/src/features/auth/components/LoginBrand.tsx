import { SPACE_FIT_LOGO_URL } from '../../../assets/brand';

export function LoginBrand() {
  return (
    <>
      <header className="sf-login-brand">
        <img src={SPACE_FIT_LOGO_URL} alt="SPACE FIT - Moda Fitness Feminina" />
        <span className="sf-login-badge">
          <i aria-hidden="true" />
          <span className="sf-login-badge-desktop">Backoffice Operacional</span>
          <span className="sf-login-badge-mobile">Moda Fitness Feminina • Gestão</span>
        </span>
      </header>

      <div className="sf-login-heading">
        <h1 id="login-title">Acessar gestão</h1>
        <p>
          <span className="sf-login-copy-desktop">
            Área exclusiva para proprietária (OWNER) da boutique.
          </span>
          <span className="sf-login-copy-mobile">Área autenticada da Proprietária (OWNER)</span>
        </p>
      </div>
    </>
  );
}
