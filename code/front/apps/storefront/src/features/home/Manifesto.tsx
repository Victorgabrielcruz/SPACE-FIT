/**
 * Manifesto.tsx
 *
 * Bloco de frase de efeito ("Academia não é desfile de moda...") exibido
 * logo apos os lançamentos, reforcando o posicionamento de marca.
 */
export function Manifesto() {
  return (
    <aside className="sf-manifesto">
      <span aria-hidden="true">✦</span>
      <blockquote>
        “Academia não é desfile de moda.
        <br />
        Pois aqui a gente vai como se fosse.”
      </blockquote>
      <p>OUSE FLOW · MODA FITNESS FEMININA</p>
      <div className="sf-manifesto-details">
        <span>Conforto em cada detalhe</span>
        <span aria-hidden="true">✦</span>
        <span>Liberdade para se mover</span>
      </div>
    </aside>
  );
}
