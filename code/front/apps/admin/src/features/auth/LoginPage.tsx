import { ApiClientError } from '@space-fit/api-client';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';

import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { LoginBrand } from './components/LoginBrand';
import { LoginErrorAlert } from './components/LoginErrorAlert';
import { LoginFooter } from './components/LoginFooter';
import { LoginForm } from './components/LoginForm';
import { LoginSecurityNotice } from './components/LoginSecurityNotice';

function loginErrorMessage(error: unknown): string {
  if (!(error instanceof ApiClientError)) return 'Não foi possível conectar ao servidor.';
  if (error.status === 401 || error.response?.error === 'INVALID_CREDENTIALS') {
    return 'Credencial inválida: E-mail ou senha incorretos.';
  }
  return error.response?.message ?? error.message ?? 'Não foi possível autenticar.';
}

export function LoginPage() {
  const auth = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const queryClient = useQueryClient();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');

  const login = useMutation({
    mutationFn: () => api.auth.login({ email: email.trim(), password }),
    onSuccess: (session) => {
      queryClient.setQueryData(['session'], session);
      const from = (location.state as { from?: string } | null)?.from;
      navigate(from || '/', { replace: true });
    },
  });

  if (auth.session?.authenticated) return <Navigate to="/" replace />;

  function resetFeedback() {
    if (login.isError) login.reset();
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    login.mutate();
  }

  const errorMessage = login.isError ? loginErrorMessage(login.error) : null;

  return (
    <main className="sf-login">
      <div className="sf-login-layout">
        <section className="sf-login-card" aria-labelledby="login-title">
          <LoginBrand />
          <LoginErrorAlert message={errorMessage} />
          <LoginForm
            email={email}
            password={password}
            isSubmitting={login.isPending}
            hasError={Boolean(errorMessage)}
            onEmailChange={(value) => {
              resetFeedback();
              setEmail(value);
            }}
            onPasswordChange={(value) => {
              resetFeedback();
              setPassword(value);
            }}
            onSubmit={submit}
          />
          <LoginSecurityNotice />
        </section>
        <LoginFooter />
      </div>
    </main>
  );
}
