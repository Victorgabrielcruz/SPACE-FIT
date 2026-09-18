import type { PublicProductResponse, PublicVariantResponse } from '@space-fit/contracts';

const SIZE_ORDER = ['PP', 'P', 'M', 'G', 'GG', 'XG', 'XGG', 'ÚNICO', 'UNICO'];

export function orderedImages(product: PublicProductResponse) {
  return [...product.images].sort(
    (left, right) => Number(right.primary) - Number(left.primary) || left.position - right.position,
  );
}

export function productColors(product: PublicProductResponse) {
  return unique(product.variants.map((variant) => variant.color));
}

export function productSizes(product: PublicProductResponse) {
  return unique(product.variants.map((variant) => variant.size)).sort((left, right) => {
    const leftIndex = SIZE_ORDER.indexOf(normalize(left));
    const rightIndex = SIZE_ORDER.indexOf(normalize(right));
    if (leftIndex === -1 && rightIndex === -1) return left.localeCompare(right, 'pt-BR');
    if (leftIndex === -1) return 1;
    if (rightIndex === -1) return -1;
    return leftIndex - rightIndex;
  });
}

export function initialVariant(product: PublicProductResponse) {
  return product.variants.find(isAvailable) ?? product.variants[0] ?? null;
}

export function findVariant(product: PublicProductResponse, color: string, size: string) {
  return product.variants.find(
    (variant) => normalize(variant.color) === normalize(color) && normalize(variant.size) === normalize(size),
  ) ?? null;
}

export function variantForColor(
  product: PublicProductResponse,
  color: string,
  preferredSize: string,
) {
  const variants = product.variants.filter((variant) => normalize(variant.color) === normalize(color));
  return variants.find((variant) => normalize(variant.size) === normalize(preferredSize) && isAvailable(variant))
    ?? variants.find(isAvailable)
    ?? variants.find((variant) => normalize(variant.size) === normalize(preferredSize))
    ?? variants[0]
    ?? null;
}

export function isAvailable(variant: PublicVariantResponse | null | undefined) {
  return (variant?.availableQuantity ?? 0) > 0;
}

export function productIsAvailable(product: PublicProductResponse) {
  return product.variants.some(isAvailable);
}

export function variantPrice(product: PublicProductResponse, variant: PublicVariantResponse | null) {
  return Number(variant?.price ?? product.promotionalPrice ?? product.price);
}

function unique(values: string[]) {
  return [...new Map(values.filter(Boolean).map((value) => [normalize(value), value.trim()])).values()];
}

function normalize(value: string) {
  return value.normalize('NFD').replace(/[\u0300-\u036f]/g, '').trim().toUpperCase();
}
