import type { AdminProductResponse } from '@space-fit/contracts';
import { money } from '../../view-models/format';
export function productRow(p: AdminProductResponse) {
  return {
    id: p.id,
    name: p.name,
    categoryId: p.categoryId,
    status: p.active ? 'Ativo' : 'Inativo',
    featured: p.featured,
    variants: p.variants.length,
    price: money.format(p.promotionalPrice ?? p.price),
    image: p.images.find((i) => i.primary)?.url ?? p.images[0]?.url,
  };
}
