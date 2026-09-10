/**
 * LoadingHome.tsx
 *
 * Estado de carregamento exibido enquanto os dados da home ainda nao
 * chegaram da API (skeleton no hero + texto de status acessivel).
 */
export function LoadingHome() {
  return (
    <main aria-busy="true">
      <div className="sf-hero sf-skeleton" />
      <div className="sf-container sf-loading-copy">Preparando sua curadoria SPACE FIT…</div>
    </main>
  );
}
