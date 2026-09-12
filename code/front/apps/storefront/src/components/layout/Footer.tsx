/**
 * Footer.tsx
 *
 * Rodape da storefront: marca, colunas de links (Shop, Ajuda, Social) e a
 * barra final com copyright. As colunas de links usam `FooterLinks`.
 */
import { Icon } from '../Icon';
import { FooterLinks } from './FooterLinks';

export function Footer() {
  return (
    <footer className="sf-footer">
      <div className="sf-container sf-footer-grid">
        <div className="sf-footer-brand">
          <a className="sf-logo sf-logo--footer" href="/">
            <span>OUSE</span>
            <b>✦</b>
            <span>FLOW</span>
          </a>
          <p>O melhor pré treino é sempre um look novo.</p>
          <small>Moda activewear boutique para o movimento consciente feminino.</small>
        </div>
        <FooterLinks
          title="Shop"
          links={['Novo', 'Conjuntos', 'Macacões', 'Tops', 'Leggings', 'Shorts']}
        />
        <FooterLinks
          title="Ajuda"
          links={['Atendimento', 'Guia de medidas', 'Trocas e devoluções', 'Fale conosco']}
        />
        <div>
          <h3>Social</h3>
          <a href="https://www.instagram.com/ouseflow/" target="_blank" rel="noreferrer">
            @ouseflow
          </a>
          <p className="sf-shipping">
            <Icon>local_shipping</Icon> Enviamos para todo o Brasil
          </p>
        </div>
      </div>
      <div className="sf-container sf-footer-bottom">
        <span>© {new Date().getFullYear()} OUSE FLOW Boutique</span>
        <span>Design editorial · Alta alfaiataria esportiva</span>
      </div>
    </footer>
  );
}
