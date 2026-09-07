import { ApiClientError } from '@space-fit/api-client';
import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { useState, type ReactNode } from 'react';
import { AuthProvider } from './AuthProvider';

export function AppProviders({ children }: { children: ReactNode }) {
  const [client] = useState(() => {
    const holder: { client?: QueryClient } = {};
    const handleError = (error: Error) => {
      if (error instanceof ApiClientError && error.status === 401) {
        holder.client?.setQueryData(['session'], null);
      }
    };
    const queryClient = new QueryClient({
      queryCache: new QueryCache({ onError: handleError }),
      mutationCache: new MutationCache({ onError: handleError }),
      defaultOptions: {
        queries: {
          retry: (attempt, error) => !(error instanceof ApiClientError) && attempt < 1,
          staleTime: 20_000,
        },
        mutations: { retry: false },
      },
    });
    holder.client = queryClient;
    return queryClient;
  });
  return (
    <QueryClientProvider client={client}>
      <AuthProvider>{children}</AuthProvider>
    </QueryClientProvider>
  );
}
