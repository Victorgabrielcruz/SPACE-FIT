/**
 * Newsletter.tsx
 *
 * Formulario de inscricao na newsletter. Ainda nao integrado a uma API real:
 * apenas valida o preenchimento do e-mail e mostra uma mensagem de sucesso.
 */
import { useState } from 'react';

import { Icon } from '../../components/Icon';

export function Newsletter() {
  const [email, setEmail] = useState('');
  const [sent, setSent] = useState(false);

  return (
    <section className="sf-newsletter">
      <div className="sf-container sf-newsletter-inner">
        <div>
          <p className="sf-kicker">✦ Convite exclusivo</p>
          <h2>Faça parte do universo Space Fit</h2>
          <p>Receba em primeira mão novidades sobre coleções exclusivas e lançamentos limitados.</p>
        </div>
        {sent ? (
          <p className="sf-newsletter-success" role="status">
            E-mail validado. O cadastro da newsletter será habilitado em breve.
          </p>
        ) : (
          <form
            onSubmit={(event) => {
              event.preventDefault();
              if (email.trim()) setSent(true);
            }}
          >
            <label htmlFor="newsletter-email">Seu melhor e-mail</label>
            <div>
              <input
                id="newsletter-email"
                type="email"
                required
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="voce@exemplo.com"
              />
              <button type="submit">
                Cadastrar <Icon>mail</Icon>
              </button>
            </div>
            <small>Respeitamos sua privacidade. Cancele sua inscrição quando quiser.</small>
          </form>
        )}
      </div>
    </section>
  );
}
