/**
 * LoadingHome.tsx
 *
 * Estado de carregamento exibido enquanto os dados da home ainda nao
 * chegaram da API (skeleton no hero + texto de status acessivel).
 */
export function LoadingHome() {
  return (
    <main className="sf-home-main" id="conteudo" aria-busy="true" tabIndex={-1}>
      <div className="sf-hero sf-skeleton" />
      <div className="sf-container sf-loading-copy">Preparando sua curadoria OUSE FLOW…</div>
    </main>
  );
}
