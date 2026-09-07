import { ApiClientError } from '@space-fit/api-client';
import type { AuthSessionResponse, PermissionCode } from '@space-fit/contracts';
import { hasPermission } from '@space-fit/auth';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { createContext, useContext, type ReactNode } from 'react';
import { api } from './api';

type AuthContextValue = {
  session: AuthSessionResponse | null;
  isLoading: boolean;
  error: Error | null;
  can: (permission: PermissionCode) => boolean;
  refresh: () => Promise<void>;
  logout: () => Promise<void>;
};
const AuthContext = createContext<AuthContextValue | null>(null);
export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const query = useQuery({
    queryKey: ['session'],
    queryFn: ({ signal }) => api.auth.session(signal),
    retry: false,
    staleTime: 60_000,
  });
  const session =
    query.error instanceof ApiClientError && query.error.status === 401
      ? null
      : (query.data ?? null);
  const error =
    query.error instanceof ApiClientError && query.error.status === 401 ? null : query.error;
  return (
    <AuthContext.Provider
      value={{
        session,
        isLoading: query.isLoading,
        error,
        can: (p) => hasPermission(session, p),
        refresh: async () => {
          await query.refetch();
        },
        logout: async () => {
          await api.auth.logout();
          queryClient.setQueryData(['session'], null);
          queryClient.clear();
        },
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
export function useAuth() {
  const value = useContext(AuthContext);
  if (!value) throw new Error('useAuth must be used inside AuthProvider');
  return value;
}
