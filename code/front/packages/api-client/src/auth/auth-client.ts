import type {
  AuthSessionResponse,
  CsrfResponse,
  CustomerRegistrationResponse,
  LoginRequest,
  RegisterCustomerRequest,
  UUID,
} from '@space-fit/contracts';

import type { CsrfTokenManager } from '../core/csrf';
import type { HttpClient } from '../core/http-client';

export class AuthClient {
  private currentSession: AuthSessionResponse | null = null;

  constructor(
    private readonly http: HttpClient,
    private readonly csrf: CsrfTokenManager,
  ) {}

  getCsrf(signal?: AbortSignal): Promise<CsrfResponse> {
    return this.csrf.getToken(signal);
  }

  register(
    request: RegisterCustomerRequest,
    signal?: AbortSignal,
  ): Promise<CustomerRegistrationResponse> {
    return this.http.request('/auth/register', { method: 'POST', body: request, signal });
  }

  registrationStatus(userId: UUID, signal?: AbortSignal): Promise<CustomerRegistrationResponse> {
    return this.http.request(`/auth/registrations/${encodeURIComponent(userId)}`, { signal });
  }

  async login(request: LoginRequest, signal?: AbortSignal): Promise<AuthSessionResponse> {
    const session = await this.http.request<AuthSessionResponse, LoginRequest>('/auth/login', {
      method: 'POST',
      body: request,
      signal,
    });
    this.currentSession = session;
    this.csrf.clear();
    return session;
  }

  async logout(signal?: AbortSignal): Promise<void> {
    await this.http.request<void>('/auth/logout', { method: 'POST', signal });
    this.currentSession = null;
    this.csrf.clear();
  }

  async session(signal?: AbortSignal): Promise<AuthSessionResponse> {
    const session = await this.http.request<AuthSessionResponse>('/auth/session', { signal });
    this.currentSession = session;
    return session;
  }

  peekSession(): AuthSessionResponse | null {
    return this.currentSession;
  }
}
