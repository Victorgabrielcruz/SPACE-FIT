import { ApiClientError } from '@space-fit/api-client';
import type {
  CreateAddressRequest,
  CustomerRegistrationResponse,
  StorefrontMusaFitResponse,
} from '@space-fit/contracts';
import { type FormEvent, useEffect, useState } from 'react';

import logo from '../assets/images/ouse-flow-logo.png';
import { Icon } from '../components/Icon';
import {
  continuePendingAction,
  safeReturnTo,
  storefrontAuthApi,
  takePendingAction,
} from '../features/auth/customer-actions';
import {
  getMusaFallbackImage,
  getPublishedMusas,
  nextMusaIndex,
  randomMusaIndex,
} from '../features/auth/musa-rotation';
import { getStorefrontHome } from '../services/storefrontHomeService';

type AuthView = 'login' | 'register';
type RegisterStep = 'account' | 'address';

const BRAZILIAN_STATES = [
  'AC', 'AL', 'AP', 'AM', 'BA', 'CE', 'DF', 'ES', 'GO', 'MA', 'MT', 'MS', 'MG',
  'PA', 'PB', 'PR', 'PE', 'PI', 'RJ', 'RN', 'RS', 'RO', 'RR', 'SC', 'SP', 'SE', 'TO',
];

export function LoginPage() {
  const params = new URLSearchParams(window.location.search);
  const returnTo = safeReturnTo(params.get('returnTo'));
  const [view, setView] = useState<AuthView>(params.get('mode') === 'register' ? 'register' : 'login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [confirmation, setConfirmation] = useState('');
  const [registerStep, setRegisterStep] = useState<RegisterStep>('account');
  const [registrationComplete, setRegistrationComplete] = useState(false);
  const [addressLabel, setAddressLabel] = useState('Casa');
  const [postalCode, setPostalCode] = useState('');
  const [street, setStreet] = useState('');
  const [number, setNumber] = useState('');
  const [complement, setComplement] = useState('');
  const [neighborhood, setNeighborhood] = useState('');
  const [city, setCity] = useState('');
  const [state, setState] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [termsAccepted, setTermsAccepted] = useState(false);
  const [musas, setMusas] = useState<StorefrontMusaFitResponse[]>([]);
  const [musaIndex, setMusaIndex] = useState(0);
  const [musaPaused, setMusaPaused] = useState(false);
  const [busy, setBusy] = useState(false);
  const [checking, setChecking] = useState(true);
  const [error, setError] = useState('');
  const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  useEffect(() => {
    const controller = new AbortController();
    storefrontAuthApi.auth.session(controller.signal).then(async (session) => {
      if (controller.signal.aborted || !session.authenticated || !session.customerId) return;
      try {
        window.location.replace(await continuePendingAction(returnTo));
      } catch (cause) {
        if (!isPermissionDenied(cause)) throw cause;
        await storefrontAuthApi.auth.logout(controller.signal).catch(() => {});
        if (!controller.signal.aborted) {
          setError('Sua sessão estava desatualizada. Entre novamente para atualizar seu acesso.');
        }
      }
    }).catch((cause) => {
      if (!controller.signal.aborted && isPermissionDenied(cause)) {
        setError('Não foi possível atualizar seu acesso. Entre novamente.');
      }
    }).finally(() => {
      if (!controller.signal.aborted) setChecking(false);
    });
    return () => controller.abort();
  }, [returnTo]);

  useEffect(() => {
    const controller = new AbortController();
    void getStorefrontHome(controller.signal)
      .then((home) => {
        const publishedMusas = getPublishedMusas(home);
        if (!controller.signal.aborted) {
          setMusas(publishedMusas);
          setMusaIndex(randomMusaIndex(publishedMusas.length));
        }
      })
      .catch(() => {});
    return () => controller.abort();
  }, []);

  useEffect(() => {
    if (prefersReducedMotion || musaPaused || musas.length < 2) return;
    const interval = window.setInterval(() => {
      setMusaIndex((current) => nextMusaIndex(current, musas.length));
    }, 7000);
    return () => window.clearInterval(interval);
  }, [musaPaused, musas.length, prefersReducedMotion]);

  const musa = musas[musaIndex] ?? null;

  function selectView(next: AuthView) {
    setView(next);
    if (next === 'register' && !registrationComplete) setRegisterStep('account');
    setError('');
  }

  function continueRegistration(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (password !== confirmation) {
      setError('As senhas informadas não são iguais.');
      return;
    }
    setError('');
    setRegisterStep('address');
  }

  function addressRequest(): CreateAddressRequest {
    return {
      label: addressLabel.trim() || null,
      recipientName: fullName.trim(),
      postalCode: postalCode.trim(),
      street: street.trim(),
      number: number.trim(),
      complement: complement.trim() || null,
      neighborhood: neighborhood.trim(),
      city: city.trim(),
      state,
      country: 'BR',
      primary: true,
    };
  }

  async function finishAuthentication() {
    try {
      const destination = await continuePendingAction(returnTo);
      window.location.replace(destination);
    } catch (cause) {
      if (!isPermissionDenied(cause)) throw cause;
      // Authentication succeeded. Do not trap the customer on the login page
      // only because an older pending cart/favorite action could not be replayed.
      takePendingAction();
      window.location.replace(returnTo);
    }
  }

  async function submitLogin(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    try {
      const session = await storefrontAuthApi.auth.login({ email: email.trim(), password });
      if (!session.customerId) throw new Error('A conta autenticada não possui um perfil de cliente ativo.');
      await finishAuthentication();
    } catch (cause) {
      setError(authError(cause, 'Não foi possível entrar. Confira seus dados e tente novamente.'));
      setBusy(false);
    }
  }

  async function submitRegistration(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (busy) return;
    setBusy(true);
    setError('');
    let accountReady = registrationComplete;
    try {
      if (!accountReady) {
        let registration = await storefrontAuthApi.auth.register({
          email: email.trim(), password, fullName: fullName.trim(), phone: phone.trim() || null,
        });
        registration = await waitForRegistration(registration);
        if (registration.status === 'FAILED') throw new Error('Não foi possível concluir seu cadastro. Revise os dados e tente novamente.');
        if (registration.status !== 'ACTIVE') throw new Error('Seu cadastro ainda está sendo preparado. Aguarde alguns instantes e entre com seu e-mail e senha.');
        const session = await storefrontAuthApi.auth.login({ email: email.trim(), password });
        if (!session.customerId) throw new Error('O perfil de cliente ainda não está disponível. Tente entrar novamente em instantes.');
        accountReady = true;
        setRegistrationComplete(true);
      }
      await storefrontAuthApi.customer.createAddress(addressRequest());
      await finishAuthentication();
    } catch (cause) {
      setError(accountReady
        ? authError(cause, 'Sua conta foi criada, mas não foi possível salvar o endereço. Revise os campos e tente novamente.')
        : authError(cause, 'Não foi possível criar sua conta. Tente novamente.'));
      setBusy(false);
    }
  }

  if (checking) return <main className="sf-auth-loading" aria-label="Verificando sessão"><span /></main>;

  return <main className="sf-auth-page">
    <a className="sf-auth-back" href={returnTo} aria-label="Voltar"><Icon>arrow_back</Icon><span>Voltar à boutique</span></a>
    <div className={`sf-auth-shell${view === 'register' ? ' is-register' : ''}`}>
      <aside className="sf-auth-editorial">
        {musa?.desktopImageUrl && <picture key={musa.desktopImageUrl} className="sf-auth-editorial-media">
          {musa.mobileImageUrl && <source media="(max-width: 900px)" srcSet={musa.mobileImageUrl} />}
          <img
            src={musa.desktopImageUrl}
            alt={musa.decorativeImage ? '' : (musa.imageAlt ?? musa.name)}
            style={{ objectPosition: `${musa.focalPoint.x}% ${musa.focalPoint.y}%` }}
            onError={(event) => {
              const fallbackImage = getMusaFallbackImage(musa.name);
              if (event.currentTarget.src.endsWith(fallbackImage)) return;
              event.currentTarget.parentElement?.querySelector('source')?.remove();
              event.currentTarget.src = fallbackImage;
            }}
          />
        </picture>}
        <div className="sf-auth-editorial-shade" />
        <div key={`${musa?.name ?? 'fallback'}-${musaIndex}`} className="sf-auth-musa-copy" aria-live="off">
          <span>✦ {musa ? 'MUSA OUSE FLOW' : 'OUSE FLOW ATELIER'}</span>
          <div>
            <blockquote>“{musa?.quote ?? musa?.subtitle ?? 'A precisão da alfaiataria aliada à liberdade absoluta do movimento feminino.'}”</blockquote>
            <small>{musa?.name ?? 'São Paulo'}{musa?.subtitle && musa.quote && <><b>•</b>{musa.subtitle}</>}</small>
          </div>
        </div>
        {musas.length > 1 && <div className="sf-auth-musa-controls" aria-label="Musas OUSE FLOW">
          <div>{musas.map((feature, index) => <button
            key={`${feature.desktopImageUrl}-${index}`}
            type="button"
            className={index === musaIndex ? 'is-active' : ''}
            aria-label={`Mostrar ${feature.name}`}
            aria-pressed={index === musaIndex}
            onClick={() => setMusaIndex(index)}
          />)}</div>
          {!prefersReducedMotion && <button type="button" className="sf-auth-musa-pause" onClick={() => setMusaPaused((value) => !value)} aria-label={musaPaused ? 'Retomar troca de musas' : 'Pausar troca de musas'}>
            <Icon>{musaPaused ? 'play_arrow' : 'pause'}</Icon>
          </button>}
        </div>}
      </aside>
      <section className="sf-auth-panel" aria-labelledby="auth-title">
        <img className="sf-auth-logo" src={logo} alt="OUSE FLOW" />
        <div className="sf-auth-intro"><span>Maison de movimento ✦ Acesso privado</span><h1 id="auth-title">{view === 'login' ? 'Bem-vinda ao Atelier' : 'Crie seu registro privado'}</h1><p>{view === 'login' ? 'Acesse seus pedidos, peças salvas e medidas personalizadas em seu camarim digital.' : 'Junte-se ao círculo OUSE FLOW para guardar seus looks e acompanhar cada pedido.'}</p></div>
        <div className="sf-auth-tabs" role="tablist" aria-label="Autenticação"><button type="button" role="tab" aria-selected={view === 'login'} onClick={() => selectView('login')}>Entrar</button><button type="button" role="tab" aria-selected={view === 'register'} onClick={() => selectView('register')}>Criar conta</button></div>
        {error && <div className="sf-auth-error" role="alert"><Icon>error</Icon><span>{error}</span></div>}
        {view === 'login' ? <form className="sf-auth-form" onSubmit={submitLogin}>
          <AuthField label="E-mail cadastrado"><input type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="seu.nome@exemplo.com.br" required disabled={busy} /></AuthField>
          <PasswordField label="Sua senha" value={password} onChange={setPassword} visible={showPassword} onToggle={() => setShowPassword((value) => !value)} autoComplete="current-password" disabled={busy} />
          <p className="sf-auth-help">Esqueceu sua senha? <a href="mailto:atendimento@ouseflow.com.br">Fale com nosso atendimento</a></p>
          <button className="sf-auth-submit" type="submit" disabled={busy}>{busy ? 'Entrando...' : 'Entrar'}<Icon>{busy ? 'progress_activity' : 'arrow_forward'}</Icon></button>
          <p className="sf-auth-switch">Ainda não possui uma conta? <button type="button" onClick={() => selectView('register')}>Crie seu perfil</button></p>
        </form> : registerStep === 'account' ? <form className="sf-auth-form sf-auth-register-form" onSubmit={continueRegistration}>
          <div className="sf-auth-progress" aria-label="Etapa 1 de 2"><span className="is-active">01 Conta</span><span>02 Endereço</span></div>
          <AuthField label="Nome completo"><input type="text" autoComplete="name" minLength={2} maxLength={160} value={fullName} onChange={(event) => setFullName(event.target.value)} placeholder="Seu nome e sobrenome" required disabled={busy} /></AuthField>
          <div className="sf-auth-field-row"><AuthField label="E-mail pessoal"><input type="email" autoComplete="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="voce@exemplo.com.br" required disabled={busy} /></AuthField><AuthField label="Telefone (opcional)"><input type="tel" inputMode="tel" autoComplete="tel" minLength={8} maxLength={30} value={phone} onChange={(event) => setPhone(event.target.value)} placeholder="(11) 99999-9999" title="Use de 8 a 30 caracteres" disabled={busy} /></AuthField></div>
          <div className="sf-auth-field-row"><PasswordField label="Criar senha" value={password} onChange={setPassword} visible={showPassword} onToggle={() => setShowPassword((value) => !value)} autoComplete="new-password" disabled={busy} /><PasswordField label="Confirmar senha" value={confirmation} onChange={setConfirmation} visible={showPassword} onToggle={() => setShowPassword((value) => !value)} autoComplete="new-password" disabled={busy} /></div>
          <small className="sf-auth-password-rule">Use entre 12 e 64 caracteres.</small>
          <button className="sf-auth-submit" type="submit">Continuar para o endereço<Icon>arrow_forward</Icon></button>
          <p className="sf-auth-switch">Já é membro? <button type="button" onClick={() => selectView('login')}>Faça login</button></p>
        </form> : <form className="sf-auth-form sf-auth-register-form sf-auth-address-form" onSubmit={submitRegistration}>
          <div className="sf-auth-progress" aria-label="Etapa 2 de 2"><span>01 Conta</span><span className="is-active">02 Endereço</span></div>
          <div className="sf-auth-address-heading"><button type="button" onClick={() => setRegisterStep('account')} disabled={busy || registrationComplete} aria-label="Voltar aos dados da conta"><Icon>arrow_back</Icon></button><p><strong>Onde você quer receber?</strong><small>Este será seu endereço principal.</small></p></div>
          <div className="sf-auth-field-row sf-auth-address-start"><AuthField label="Identificação"><input value={addressLabel} onChange={(event) => setAddressLabel(event.target.value)} maxLength={60} placeholder="Casa" disabled={busy} /></AuthField><AuthField label="CEP"><input value={postalCode} onChange={(event) => setPostalCode(event.target.value)} inputMode="numeric" autoComplete="postal-code" pattern="[0-9]{5}[ -]?[0-9]{3}" placeholder="00000-000" title="Informe um CEP com 8 dígitos" required disabled={busy} /></AuthField></div>
          <div className="sf-auth-field-row sf-auth-address-street"><AuthField label="Rua ou avenida"><input value={street} onChange={(event) => setStreet(event.target.value)} autoComplete="address-line1" minLength={2} maxLength={160} required disabled={busy} /></AuthField><AuthField label="Número"><input value={number} onChange={(event) => setNumber(event.target.value)} autoComplete="address-line2" maxLength={30} required disabled={busy} /></AuthField></div>
          <div className="sf-auth-field-row"><AuthField label="Complemento (opcional)"><input value={complement} onChange={(event) => setComplement(event.target.value)} maxLength={120} placeholder="Apto, bloco..." disabled={busy} /></AuthField><AuthField label="Bairro"><input value={neighborhood} onChange={(event) => setNeighborhood(event.target.value)} minLength={2} maxLength={100} required disabled={busy} /></AuthField></div>
          <div className="sf-auth-field-row sf-auth-address-city"><AuthField label="Cidade"><input value={city} onChange={(event) => setCity(event.target.value)} autoComplete="address-level2" minLength={2} maxLength={100} required disabled={busy} /></AuthField><label className="sf-auth-field"><span>Estado</span><select value={state} onChange={(event) => setState(event.target.value)} autoComplete="address-level1" required disabled={busy}><option value="">UF</option>{BRAZILIAN_STATES.map((value) => <option value={value} key={value}>{value}</option>)}</select></label></div>
          <label className="sf-auth-consent"><input type="checkbox" checked={termsAccepted} onChange={(event) => setTermsAccepted(event.target.checked)} required disabled={busy} /><span>Li e concordo com os <a href="/termos">Termos de Uso</a> e a <a href="/privacidade">Política de Privacidade</a>.</span></label>
          <button className="sf-auth-submit" type="submit" disabled={busy || !termsAccepted}>{busy ? (registrationComplete ? 'Salvando endereço...' : 'Criando seu perfil...') : (registrationComplete ? 'Salvar endereço e continuar' : 'Criar conta e salvar endereço')}<Icon>{busy ? 'progress_activity' : 'check'}</Icon></button>
        </form>}
        <div className="sf-auth-security"><Icon>lock</Icon><span>Sessão protegida e dados criptografados</span></div>
      </section>
    </div>
  </main>;
}

function AuthField({ label, children }: { label: string; children: React.ReactNode }) {
  return <label className="sf-auth-field"><span>{label}</span>{children}</label>;
}

function PasswordField({ label, value, onChange, visible, onToggle, autoComplete, disabled }: { label: string; value: string; onChange: (value: string) => void; visible: boolean; onToggle: () => void; autoComplete: 'current-password' | 'new-password'; disabled: boolean }) {
  return <label className="sf-auth-field"><span>{label}</span><div className="sf-auth-password"><input type={visible ? 'text' : 'password'} autoComplete={autoComplete} minLength={12} maxLength={64} value={value} onChange={(event) => onChange(event.target.value)} placeholder="••••••••••••" required disabled={disabled} /><button type="button" onClick={onToggle} aria-label={visible ? 'Ocultar senha' : 'Mostrar senha'}><Icon>{visible ? 'visibility_off' : 'visibility'}</Icon></button></div></label>;
}

async function waitForRegistration(initial: CustomerRegistrationResponse) {
  let current = initial;
  for (let attempt = 0; attempt < 20 && current.status === 'PENDING'; attempt += 1) {
    await new Promise((resolve) => window.setTimeout(resolve, 500));
    current = await storefrontAuthApi.auth.registrationStatus(current.userId);
  }
  return current;
}

function authError(cause: unknown, fallback: string) {
  if (cause instanceof ApiClientError) {
    if (cause.status === 401) return 'E-mail ou senha incorretos.';
    if (cause.status === 403) return 'Sua sessão não possui a permissão necessária. Saia e entre novamente para atualizar o acesso.';
    if (cause.status === 409) return 'Este e-mail já possui uma conta. Entre com sua senha.';
    return cause.response?.message || fallback;
  }
  return cause instanceof Error ? cause.message : fallback;
}

function isPermissionDenied(cause: unknown) {
  return cause instanceof ApiClientError && cause.status === 403;
}
