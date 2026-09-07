import { useState, type FormEventHandler } from 'react';

type LoginFormProps = {
  email: string;
  password: string;
  isSubmitting: boolean;
  hasError: boolean;
  onEmailChange: (value: string) => void;
  onPasswordChange: (value: string) => void;
  onSubmit: FormEventHandler<HTMLFormElement>;
};

export function LoginForm({
  email,
  password,
  isSubmitting,
  hasError,
  onEmailChange,
  onPasswordChange,
  onSubmit,
}: LoginFormProps) {
  const [showPassword, setShowPassword] = useState(false);

  return (
    <form
      className="sf-login-form"
      onSubmit={onSubmit}
      aria-describedby={hasError ? 'login-error' : undefined}
    >
      <label className="sf-login-field">
        <span>
          <span className="sf-login-label-desktop">E-mail corporativo</span>
          <span className="sf-login-label-mobile">E-mail institucional</span>
        </span>
        <span className="sf-login-input">
          <span className="material-symbols-outlined sf-login-leading-icon" aria-hidden="true">
            mail
          </span>
          <input
            type="email"
            inputMode="email"
            autoComplete="username"
            placeholder="gestao@spacefit.com.br"
            value={email}
            onChange={(event) => onEmailChange(event.target.value)}
            disabled={isSubmitting}
            required
          />
        </span>
      </label>

      <label className="sf-login-field">
        <span>Senha de acesso</span>
        <span className="sf-login-input">
          <span className="material-symbols-outlined sf-login-leading-icon" aria-hidden="true">
            lock
          </span>
          <input
            type={showPassword ? 'text' : 'password'}
            autoComplete="current-password"
            minLength={12}
            maxLength={64}
            placeholder="••••••••••••"
            value={password}
            onChange={(event) => onPasswordChange(event.target.value)}
            disabled={isSubmitting}
            required
          />
          <button
            className="sf-login-password-toggle material-symbols-outlined"
            type="button"
            aria-label={showPassword ? 'Ocultar senha' : 'Mostrar senha'}
            aria-pressed={showPassword}
            onClick={() => setShowPassword((visible) => !visible)}
            disabled={isSubmitting}
          >
            {showPassword ? 'visibility_off' : 'visibility'}
          </button>
        </span>
      </label>

      <p className="sf-login-recovery">
        Esqueceu sua senha? <span>(Indisponível no MVP - Contate suporte interno)</span>
      </p>

      <button
        className="sf-login-submit"
        type="submit"
        disabled={isSubmitting}
        aria-busy={isSubmitting}
      >
        {isSubmitting ? (
          <>
            <span>Autenticando...</span>
            <span className="sf-login-spinner" aria-hidden="true" />
          </>
        ) : (
          <>
            <span>Entrar</span>
            <span className="material-symbols-outlined sf-login-submit-icon" aria-hidden="true">
              lock_open
            </span>
          </>
        )}
      </button>
    </form>
  );
}
