/**
 * Categories.tsx
 *
 * Secao "Explore por categoria" da home: grid horizontal com as categorias
 * em destaque retornadas pela API (`FEATURED_CATEGORIES`).
 */
import type { StorefrontFeaturedCategoryResponse } from '@space-fit/contracts';

import { SectionHeading } from '../../components/common/SectionHeading';
import { Icon } from '../../components/Icon';
import { categoryTagline } from '../../utils/format';

type CategoriesProps = {
  title: string | null;
  categories: StorefrontFeaturedCategoryResponse[];
};

export function Categories({ title, categories }: CategoriesProps) {
  if (!categories.length) return null;
  return (
    <section className="sf-section sf-categories" id="categorias">
      <div className="sf-container">
        <div className="sf-category-heading-row">
          <SectionHeading
            kicker="Catálogo exclusivo"
            title={title ?? 'Explore por categoria'}
            description="Cortes arquitetônicos estruturados para esculpir a silhueta em cinco universos de design."
          />
        </div>
        <div className="sf-category-grid">
          {categories.slice(0, 5).map((category, index) => (
            <a className="sf-category" href={category.publicPath} key={category.id}>
              <div className="sf-category-media">
                {category.imageUrl ? (
                  <img
                    src={category.imageUrl}
                    alt={category.imageAlt ?? category.name}
                    loading="lazy"
                  />
                ) : (
                  <div className="sf-image-fallback">
                    <Icon>category</Icon>
                  </div>
                )}
                <span>{String(index + 1).padStart(2, '0')}</span>
              </div>
              <div className="sf-category-copy">
                <strong>{category.name}</strong>
                <Icon>arrow_forward</Icon>
                <small>{categoryTagline(category.name)}</small>
              </div>
            </a>
          ))}
        </div>
      </div>
    </section>
  );
}
