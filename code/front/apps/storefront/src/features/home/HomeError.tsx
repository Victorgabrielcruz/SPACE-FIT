/**
 * HomeError.tsx
 *
 * Estado de erro exibido quando a chamada a API da home falha (exceto
 * cancelamentos por unmount, tratados via RequestAbortedError em HomePage).
 */
export function HomeError({ onRetry }: { onRetry: () => void }) {
  return (
    <main className="sf-error" id="conteudo" tabIndex={-1}>
      <p className="sf-kicker">OUSE FLOW</p>
      <h1>Não conseguimos carregar a vitrine.</h1>
      <p>Tente atualizar a página em alguns instantes.</p>
      <button className="sf-button" onClick={onRetry}>
        Tentar novamente
      </button>
    </main>
  );
}
