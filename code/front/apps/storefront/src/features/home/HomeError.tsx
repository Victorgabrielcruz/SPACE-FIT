/**
 * HomeError.tsx
 *
 * Estado de erro exibido quando a chamada a API da home falha (exceto
 * cancelamentos por unmount, tratados via RequestAbortedError em HomePage).
 */
export function HomeError() {
  return (
    <main className="sf-error">
      <p className="sf-kicker">SPACE FIT</p>
      <h1>Não conseguimos carregar a vitrine.</h1>
      <p>Tente atualizar a página em alguns instantes.</p>
      <button className="sf-button" onClick={() => window.location.reload()}>
        Tentar novamente
      </button>
    </main>
  );
}
