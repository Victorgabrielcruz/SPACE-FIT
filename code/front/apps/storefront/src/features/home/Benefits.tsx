/**
 * Benefits.tsx
 *
 * Cartoes de beneficios da loja (compra segura, escolha do look, frete
 * nacional), exibidos como uma faixa fixa entre o Instagram e a newsletter.
 */
import { Icon } from '../../components/Icon';

const BENEFITS: Array<[icon: string, title: string, copy: string]> = [
  [
    'lock',
    'Compra fácil & segura',
    'Navegação clara e uma jornada de compra simples do início ao fim.',
  ],
  [
    'straighten',
    'Escolha do seu look',
    'Modelagens pensadas para o corpo feminino e suporte para escolher com confiança.',
  ],
  [
    'local_shipping',
    'Enviamos para todo o Brasil',
    'Acompanhe sua entrega com praticidade em todo o território nacional.',
  ],
];

export function Benefits() {
  return (
    <section className="sf-benefits sf-container" aria-label="Benefícios da loja">
      {BENEFITS.map(([icon, title, copy]) => (
        <article key={title}>
          <Icon>{icon}</Icon>
          <h3>{title}</h3>
          <p>{copy}</p>
        </article>
      ))}
    </section>
  );
}
