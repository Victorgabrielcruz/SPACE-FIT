type LoginErrorAlertProps = {
  message: string | null;
};

export function LoginErrorAlert({ message }: LoginErrorAlertProps) {
  if (!message) return null;

  return (
    <div className="sf-login-alert" role="alert" id="login-error">
      <span className="material-symbols-outlined" aria-hidden="true">
        error
      </span>
      <div>
        <strong>Falha na autenticação</strong>
        <span>{message}</span>
      </div>
    </div>
  );
}
