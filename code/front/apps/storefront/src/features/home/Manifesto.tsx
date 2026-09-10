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
      <p>SPACE FIT · MODA FITNESS FEMININA</p>
    </aside>
  );
}
