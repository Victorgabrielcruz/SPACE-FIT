import { ApiClientError } from '@space-fit/api-client';
import { Button, Field } from '@space-fit/ui';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { Navigate, useLocation, useNavigate } from 'react-router-dom';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';

export function LoginPage() {
  const auth = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const qc = useQueryClient();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const mutation = useMutation({
    mutationFn: () => api.auth.login({ email, password }),
    onSuccess: (session) => {
      qc.setQueryData(['session'], session);
      void auth.refresh();
      const from = (location.state as { from?: string } | null)?.from;
      navigate(from || '/', { replace: true });
    },
  });
  if (auth.session?.authenticated) return <Navigate to="/" replace />;
  function submit(e: FormEvent) {
    e.preventDefault();
    mutation.mutate();
  }
  const message =
    mutation.error instanceof ApiClientError
      ? (mutation.error.response?.message ?? mutation.error.message ?? 'A API recusou o login.')
      : 'Não foi possível conectar ao servidor.';
  return (
    <main className="sf-login">
      <section className="sf-login-brand">
        <div>
          <span className="sf-eyebrow">SPACE FIT · ÁREA SEGURA</span>
          <h1>Gestão com elegância e precisão.</h1>
          <p>Catálogo, estoque, clientes e acessos em um único ambiente operacional.</p>
        </div>
      </section>
      <section className="sf-login-panel">
        <form className="sf-login-form" onSubmit={submit}>
          <div>
            <span className="sf-eyebrow">ADMINISTRAÇÃO</span>
            <h2>Acessar gestão</h2>
            <p>Use as credenciais da sua conta administrativa.</p>
          </div>
          {mutation.isError && (
            <div className="sf-alert" role="alert">
              {message}
            </div>
          )}
          <Field label="E-mail">
            <input
              type="email"
              autoComplete="username"
              value={email}
              onChange={(e) => {
                mutation.reset();
                setEmail(e.target.value);
              }}
              required
            />
          </Field>
          <Field label="Senha" help="A recuperação de senha ainda não está disponível.">
            <input
              type="password"
              autoComplete="current-password"
              minLength={12}
              value={password}
              onChange={(e) => {
                mutation.reset();
                setPassword(e.target.value);
              }}
              required
            />
          </Field>
          <Button type="submit" busy={mutation.isPending}>
            Entrar
          </Button>
        </form>
      </section>
    </main>
  );
}
