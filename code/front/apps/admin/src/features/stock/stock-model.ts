import type {
  AdminCategoryResponse,
  AdminMovementResponse,
  AdminProductResponse,
  AdminStockResponse,
  AdminVariantResponse,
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
}

export interface InventoryFilters {
  query: string;
  categoryId: string;
  status: StockStatus | 'ALL';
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
  'RETURN',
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
    COUNTER_SALE: 'Venda no balcão',
    RETURN: 'Devolução',
    DAMAGE: 'Dano',
    ADJUSTMENT: 'Ajuste',
    RESERVATION: 'Reserva',
    RESERVATION_RELEASE: 'Liberação de reserva',
  }[type];
}

export function movementSign(type: StockMovementType): 1 | -1 | 0 {
  if (type === 'ENTRY' || type === 'RETURN' || type === 'RESERVATION_RELEASE') return 1;
  if (type === 'ONLINE_SALE' || type === 'COUNTER_SALE' || type === 'DAMAGE' || type === 'RESERVATION') return -1;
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
  const checksum = digits.slice(0, 12).reduce((sum, digit, index) => sum + digit * (index % 2 ? 3 : 1), 0);
  if ((10 - (checksum % 10)) % 10 !== digits[12]) return null;
  const leftOdd = ['0001101', '0011001', '0010011', '0111101', '0100011', '0110001', '0101111', '0111011', '0110111', '0001011'];
  const leftEven = ['0100111', '0110011', '0011011', '0100001', '0011101', '0111001', '0000101', '0010001', '0001001', '0010111'];
  const right = ['1110010', '1100110', '1101100', '1000010', '1011100', '1001110', '1010000', '1000100', '1001000', '1110100'];
  const firstDigit = Number(value.charAt(0));
  const parity = ['OOOOOO', 'OOEOEE', 'OOEEOE', 'OOEEEO', 'OEOOEE', 'OEEOOE', 'OEEEOO', 'OEOEOE', 'OEOEEO', 'OEEOEO'][firstDigit];
  const left = digits.slice(1, 7).map((digit, index) => parity?.[index] === 'E' ? leftEven[digit] : leftOdd[digit]).join('');
  const rightSide = digits.slice(7).map((digit) => right[digit]).join('');
  return `101${left}01010${rightSide}101`;
}
