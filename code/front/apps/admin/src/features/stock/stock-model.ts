import type {
  AdminCategoryResponse,
  AdminMovementResponse,
  AdminProductResponse,
  AdminStockResponse,
  AdminVariantResponse,
  InventoryStatus,
  StockMovementType,
} from '@space-fit/contracts';

export type StockStatus = 'AVAILABLE' | 'LOW' | 'OUT' | 'INACTIVE' | 'UNKNOWN';
export type StockSort = 'NAME_ASC' | 'QUANTITY_ASC' | 'QUANTITY_DESC' | 'UPDATED_DESC';

export interface InventoryItem {
  id: string;
  product: AdminProductResponse;
  variant: AdminVariantResponse;
  stock: AdminStockResponse | null;
  imageUrl: string | null;
  lastMovementAt: string | null;
}

export interface InventoryFilters {
  query: string;
  categoryId: string;
  status: InventoryStatus;
  sort: StockSort;
}

type CategoryNode = Pick<AdminCategoryResponse, 'id' | 'parentId'>;

export function categoryHierarchyIds(
  categories: readonly CategoryNode[],
  categoryId: string,
): ReadonlySet<string> {
  const ids = new Set<string>([categoryId]);
  let foundDescendant = true;
  while (foundDescendant) {
    foundDescendant = false;
    for (const category of categories) {
      if (category.parentId && ids.has(category.parentId) && !ids.has(category.id)) {
        ids.add(category.id);
        foundDescendant = true;
      }
    }
  }
  return ids;
}

export const MANUAL_MOVEMENT_TYPES: readonly StockMovementType[] = [
  'ENTRY',
  'MANUAL_EXIT',
  'DAMAGE',
] as const;

export function stockStatus(item: InventoryItem): StockStatus {
  if (!item.product.active || !item.variant.active) return 'INACTIVE';
  if (!item.stock) return 'UNKNOWN';
  if (item.stock.availableQuantity === 0) return 'OUT';
  if (item.stock.lowStock) return 'LOW';
  return 'AVAILABLE';
}

export function statusLabel(status: StockStatus): string {
  return {
    AVAILABLE: 'Regular',
    LOW: 'Crítico',
    OUT: 'Esgotado',
    INACTIVE: 'Inativo',
    UNKNOWN: 'Sem saldo',
  }[status];
}

export function statusIcon(status: StockStatus): string {
  return {
    AVAILABLE: 'check_circle',
    LOW: 'warning',
    OUT: 'error',
    INACTIVE: 'pause_circle',
    UNKNOWN: 'help',
  }[status];
}

export function movementLabel(type: StockMovementType): string {
  return {
    ENTRY: 'Entrada',
    ONLINE_SALE: 'Venda online',
    ONLINE_SALE_REVERSAL: 'Reversão de venda online',
    EXCHANGE_FULFILLMENT: 'Envio de troca',
    COUNTER_SALE: 'Venda no balcão',
    RETURN: 'Devolução',
    MANUAL_EXIT: 'Saída manual',
    DAMAGE: 'Dano',
    ADJUSTMENT: 'Ajuste',
    RESERVATION: 'Reserva',
    RESERVATION_RELEASE: 'Liberação de reserva',
  }[type];
}

export function movementSign(type: StockMovementType): 1 | -1 | 0 {
  if (type === 'ENTRY' || type === 'RETURN' || type === 'ONLINE_SALE_REVERSAL' || type === 'RESERVATION_RELEASE') return 1;
  if (
    type === 'ONLINE_SALE' ||
    type === 'EXCHANGE_FULFILLMENT' ||
    type === 'COUNTER_SALE' ||
    type === 'MANUAL_EXIT' ||
    type === 'DAMAGE' ||
    type === 'RESERVATION'
  )
    return -1;
  return 0;
}

export function movementQuantityLabel(movement: AdminMovementResponse): string {
  const delta = movement.newQuantity - movement.previousQuantity;
  return `${delta > 0 ? '+' : ''}${delta} un`;
}

export function filterInventory(
  items: readonly InventoryItem[],
  filters: InventoryFilters,
  categories: readonly CategoryNode[] = [],
): InventoryItem[] {
  const query = filters.query.trim().toLocaleLowerCase('pt-BR');
  const categoryIds = filters.categoryId
    ? categoryHierarchyIds(categories, filters.categoryId)
    : null;
  return items
    .filter((item) => {
      if (categoryIds && !categoryIds.has(item.product.categoryId)) return false;
      if (filters.status !== 'ALL' && stockStatus(item) !== filters.status) return false;
      if (!query) return true;
      return [
        item.product.name,
        item.variant.sku,
        item.variant.barcode ?? '',
        item.variant.color,
        item.variant.size,
      ]
        .join(' ')
        .toLocaleLowerCase('pt-BR')
        .includes(query);
    })
    .sort((left, right) => {
      if (filters.sort === 'NAME_ASC') {
        return `${left.product.name} ${left.variant.color} ${left.variant.size}`.localeCompare(
          `${right.product.name} ${right.variant.color} ${right.variant.size}`,
          'pt-BR',
        );
      }
      if (filters.sort === 'UPDATED_DESC') {
        return (right.stock?.updatedAt ?? '').localeCompare(left.stock?.updatedAt ?? '');
      }
      const delta = (left.stock?.availableQuantity ?? -1) - (right.stock?.availableQuantity ?? -1);
      return filters.sort === 'QUANTITY_DESC' ? -delta : delta;
    });
}

export function nextPhysicalQuantity(
  current: number,
  type: StockMovementType | 'ADJUSTMENT',
  quantity: number,
): number {
  if (type === 'ADJUSTMENT') return quantity;
  return current + movementSign(type) * quantity;
}

export function ean13Bars(value: string): string | null {
  if (!/^\d{13}$/.test(value)) return null;
  const digits = [...value].map(Number);
  const checksum = digits
    .slice(0, 12)
    .reduce((sum, digit, index) => sum + digit * (index % 2 ? 3 : 1), 0);
  if ((10 - (checksum % 10)) % 10 !== digits[12]) return null;
  const leftOdd = [
    '0001101',
    '0011001',
    '0010011',
    '0111101',
    '0100011',
    '0110001',
    '0101111',
    '0111011',
    '0110111',
    '0001011',
  ];
  const leftEven = [
    '0100111',
    '0110011',
    '0011011',
    '0100001',
    '0011101',
    '0111001',
    '0000101',
    '0010001',
    '0001001',
    '0010111',
  ];
  const right = [
    '1110010',
    '1100110',
    '1101100',
    '1000010',
    '1011100',
    '1001110',
    '1010000',
    '1000100',
    '1001000',
    '1110100',
  ];
  const firstDigit = Number(value.charAt(0));
  const parity = [
    'OOOOOO',
    'OOEOEE',
    'OOEEOE',
    'OOEEEO',
    'OEOOEE',
    'OEEOOE',
    'OEEEOO',
    'OEOEOE',
    'OEOEEO',
    'OEEOEO',
  ][firstDigit];
  const left = digits
    .slice(1, 7)
    .map((digit, index) => (parity?.[index] === 'E' ? leftEven[digit] : leftOdd[digit]))
    .join('');
  const rightSide = digits
    .slice(7)
    .map((digit) => right[digit])
    .join('');
  return `101${left}01010${rightSide}101`;
}

const CODE128_PATTERNS = [
  '212222',
  '222122',
  '222221',
  '121223',
  '121322',
  '131222',
  '122213',
  '122312',
  '132212',
  '221213',
  '221312',
  '231212',
  '112232',
  '122132',
  '122231',
  '113222',
  '123122',
  '123221',
  '223211',
  '221132',
  '221231',
  '213212',
  '223112',
  '312131',
  '311222',
  '321122',
  '321221',
  '312212',
  '322112',
  '322211',
  '212123',
  '212321',
  '232121',
  '111323',
  '131123',
  '131321',
  '112313',
  '132113',
  '132311',
  '211313',
  '231113',
  '231311',
  '112133',
  '112331',
  '132131',
  '113123',
  '113321',
  '133121',
  '313121',
  '211331',
  '231131',
  '213113',
  '213311',
  '213131',
  '311123',
  '311321',
  '331121',
  '312113',
  '312311',
  '332111',
  '314111',
  '221411',
  '431111',
  '111224',
  '111422',
  '121124',
  '121421',
  '141122',
  '141221',
  '112214',
  '112412',
  '122114',
  '122411',
  '142112',
  '142211',
  '241211',
  '221114',
  '413111',
  '241112',
  '134111',
  '111242',
  '121142',
  '121241',
  '114212',
  '124112',
  '124211',
  '411212',
  '421112',
  '421211',
  '212141',
  '214121',
  '412121',
  '111143',
  '111341',
  '131141',
  '114113',
  '114311',
  '411113',
  '411311',
  '113141',
  '114131',
  '311141',
  '411131',
  '211412',
  '211214',
  '211232',
  '2331112',
] as const;

function widthsToBars(widths: string): string {
  return [...widths]
    .map((width, index) => (index % 2 === 0 ? '1' : '0').repeat(Number(width)))
    .join('');
}

export function code128Bars(value: string): string | null {
  if (!value || !/^[\x20-\x7e]+$/.test(value)) return null;
  const symbols = [...value].map((character) => character.charCodeAt(0) - 32);
  const checksum =
    (104 + symbols.reduce((sum, symbol, index) => sum + symbol * (index + 1), 0)) % 103;
  const encoded = [104, ...symbols, checksum, 106]
    .map((symbol) => widthsToBars(CODE128_PATTERNS[symbol]!))
    .join('');
  return `0000000000${encoded}0000000000`;
}

export function barcodeBars(value: string): string | null {
  return ean13Bars(value) ?? code128Bars(value);
}
