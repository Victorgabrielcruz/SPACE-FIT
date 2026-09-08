function decimal(value: string) {
  if (!value.trim()) return null;
  const parsed = Number(value.replace(',', '.'));
  return Number.isFinite(parsed) ? parsed : null;
}

export function calculateSalePrice(costValue: string, markupValue: string) {
  const cost = decimal(costValue);
  const markup = decimal(markupValue);
  if (cost === null || markup === null || cost < 0 || markup < 0) return '';
  return (Math.round(cost * (1 + markup / 100) * 100) / 100).toFixed(2);
}

export function calculateMarkupPercentage(costValue: string, priceValue: string) {
  const cost = decimal(costValue);
  const price = decimal(priceValue);
  if (cost === null || price === null || cost <= 0 || price < cost) return '';
  return (Math.round(((price / cost) - 1) * 10_000) / 100).toFixed(2);
}

export function calculateProfit(costValue: string, priceValue: string) {
  const cost = decimal(costValue);
  const price = decimal(priceValue);
  if (cost === null || price === null || cost < 0 || price < 0) return null;
  return Math.round((price - cost) * 100) / 100;
}
