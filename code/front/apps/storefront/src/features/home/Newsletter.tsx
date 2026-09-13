import { useEffect, useRef, useState, type FormEvent } from 'react';

import { Icon } from '../../components/Icon';
import { RequestAbortedError, subscribeNewsletter } from '../../services/storefrontHomeService';

export function Newsletter() {
  const [email, setEmail] = useState('');
  const [consent, setConsent] = useState(false);
  const [status, setStatus] = useState<'idle' | 'pending' | 'success' | 'error'>('idle');
  const request = useRef<AbortController | null>(null);

  useEffect(() => () => request.current?.abort(), []);

  async function submit(event: FormEvent) {
    event.preventDefault();
    if (!consent || !email.trim() || request.current) return;
    const controller = new AbortController();
    request.current = controller;
    setStatus('pending');
    try {
      await subscribeNewsletter({ email: email.trim(), consent }, controller.signal);
      if (!controller.signal.aborted) setStatus('success');
    } catch (cause) {
      if (!controller.signal.aborted && !(cause instanceof RequestAbortedError)) setStatus('error');
    } finally {
      if (request.current === controller) request.current = null;
    }
  }

  return (
    <section className="sf-newsletter" aria-labelledby="newsletter-title">
      <div className="sf-container sf-newsletter-inner">
        <div>
          <p className="sf-kicker">✦ Convite exclusivo</p>
          <h2 id="newsletter-title">Faça parte do universo OUSE FLOW</h2>
          <p>
            Coleções, novos looks e inspirações para o seu movimento. Deixe seu e-mail para receber
            nossas novidades.
          </p>
        </div>
        {status === 'success' ? (
          <div className="sf-newsletter-success" role="status">
            <Icon>check_circle</Icon>
            <div>
              <strong>Você faz parte do nosso universo.</strong>
              <p>Seu cadastro foi recebido. Obrigada por se juntar à OUSE FLOW!</p>
            </div>
          </div>
        ) : (
          <form onSubmit={(event) => void submit(event)} aria-busy={status === 'pending'}>
            <label htmlFor="newsletter-email">Seu melhor e-mail</label>
            <div className="sf-newsletter-input-row">
              <input
                id="newsletter-email"
                name="email"
                type="email"
                autoComplete="email"
                inputMode="email"
                maxLength={254}
                required
                value={email}
                disabled={status === 'pending'}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="voce@exemplo.com"
                aria-describedby="newsletter-consent newsletter-feedback"
              />
              <button type="submit" disabled={status === 'pending'}>
                {status === 'pending' ? 'Cadastrando…' : 'Quero fazer parte'}
                <Icon>{status === 'pending' ? 'hourglass_top' : 'arrow_forward'}</Icon>
              </button>
            </div>
            <label className="sf-newsletter-consent" id="newsletter-consent">
              <input
                type="checkbox"
                required
                checked={consent}
                disabled={status === 'pending'}
                onChange={(event) => setConsent(event.target.checked)}
              />
              <span>Quero receber novidades e coleções da OUSE FLOW por e-mail.</span>
            </label>
            <p className="sf-newsletter-feedback" id="newsletter-feedback" role="status">
              {status === 'error'
                ? 'Não foi possível concluir o cadastro. Tente novamente em instantes.'
                : ''}
            </p>
          </form>
        )}
      </div>
    </section>
  );
}
