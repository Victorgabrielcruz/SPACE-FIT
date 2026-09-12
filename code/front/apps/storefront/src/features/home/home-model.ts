import type { StorefrontHomeResponse } from '@space-fit/contracts';

export function getHomeContent(home: StorefrontHomeResponse) {
  const sections = [...home.sections].sort((a, b) => a.position - b.position);
  const categories = sections.flatMap((section) =>
    section.type === 'FEATURED_CATEGORIES' ? section.payload.categories : [],
  );
  const musas = sections.flatMap((section) =>
    section.type === 'MUSA_FIT' ? section.payload.features : [],
  );
  const products = sections.flatMap((section) =>
    section.type === 'NEW_ARRIVALS' ? section.payload.newArrivals.products : [],
  );

  return {
    sections,
    navigationCategories: categories.filter((category) => category.parentId === null).slice(0, 4),
    socialImages: [
      ...new Set([
        ...musas.map((musa) => musa.desktopImageUrl),
        ...products.flatMap((product) => product.images.map((image) => image.url)),
        ...categories.flatMap((category) => (category.imageUrl ? [category.imageUrl] : [])),
      ]),
    ]
      .filter(Boolean)
      .slice(0, 6),
  };
}
