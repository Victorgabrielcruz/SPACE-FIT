const SKU_STOP_WORDS = new Set(['A', 'AS', 'COM', 'DA', 'DAS', 'DE', 'DO', 'DOS', 'E', 'PARA']);

function words(value: string) {
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toUpperCase()
    .replace(/[^A-Z0-9]+/g, ' ')
    .trim()
    .split(/\s+/)
    .filter(Boolean);
}

function compact(value: string, maxWords: number) {
  return words(value).slice(0, maxWords).map((word) => word.slice(0, 3)).join('');
}

export function generateSku({
  productName,
  color,
  size,
  existingSkus = [],
}: {
  productName: string;
  color: string;
  size: string;
  existingSkus?: readonly string[];
}) {
  if (!productName.trim() || !color.trim() || !size.trim()) return '';

  const product = words(productName)
    .filter((word) => !SKU_STOP_WORDS.has(word))
    .slice(0, 2)
    .map((word) => word.slice(0, 3))
    .join('') || 'PROD';
  const base = ['SF', product, compact(color, 2), compact(size, 2)].join('-');
  const occupied = new Set(existingSkus.map((sku) => sku.trim().toUpperCase()));
  if (!occupied.has(base)) return base;

  let suffix = 2;
  while (occupied.has(`${base}-${suffix}`)) suffix += 1;
  return `${base}-${suffix}`;
}
