/**
 * FooterLinks.tsx
 *
 * Coluna de links do rodape (Shop, Ajuda, etc.), reutilizada pelo
 * componente Footer para cada grupo de links institucionais.
 */
type FooterLinksProps = {
  title: string;
  links: string[];
};

export function FooterLinks({ title, links }: FooterLinksProps) {
  return (
    <div>
      <h3>{title}</h3>
      <ul>
        {links.map((link) => (
          <li key={link}>
            <a href={`/catalogo?secao=${encodeURIComponent(link.toLowerCase())}`}>{link}</a>
          </li>
        ))}
      </ul>
    </div>
  );
}
