import { ApiClientError, NetworkError, RequestTimeoutError } from '@space-fit/api-client';
import { Button, DataState } from '@space-fit/ui';

export function QueryError({ error, retry }: { error: Error; retry?: () => void }) {
  if (error instanceof ApiClientError && error.status === 403)
    return (
      <DataState
        kind="denied"
        title="Acesso negado"
        description="Você não possui permissão para consultar estes dados."
      />
    );
  const offline = error instanceof NetworkError || error instanceof RequestTimeoutError;
  const description = offline
    ? 'Não foi possível alcançar o servidor. Verifique sua conexão e tente novamente.'
    : error instanceof ApiClientError
      ? (error.response?.message ?? 'A API recusou a solicitação.')
      : 'Não foi possível concluir a consulta.';
  return (
    <DataState
      kind="error"
      title="Não conseguimos carregar esta área"
      description={description}
      action={
        retry ? (
          <Button variant="secondary" onClick={retry}>
            Tentar novamente
          </Button>
        ) : undefined
      }
    />
  );
}
export function LoadingState({ label = 'Carregando dados' }: { label?: string }) {
  return (
    <DataState
      kind="loading"
      title={label}
      description="Isso deve levar apenas alguns instantes."
    />
  );
}
export function EmptyState({
  title = 'Nenhum registro encontrado',
  description = 'Ajuste os filtros ou cadastre um novo item.',
}: {
  title?: string;
  description?: string;
}) {
  return <DataState kind="empty" title={title} description={description} />;
}
export function UnavailableState({ module }: { module: string }) {
  return (
    <DataState
      kind="unavailable"
      title={`${module} aguardando backend`}
      description="A composição visual segue o Stitch, mas este módulo ainda não possui Controller e DTO público. Nenhuma operação fictícia será enviada."
    />
  );
}
