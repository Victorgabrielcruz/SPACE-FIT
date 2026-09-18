import type { Decimal, UUID } from '../common';

export interface PublicCategoryResponse {
  id: UUID;
  name: string;
  description: string | null;
  imageUrl: string | null;
  imageAlt: string | null;
  parentId: UUID | null;
  publicPath: string | null;
  productCount: number;
}

export interface PublicCatalogColorFacetResponse {
  value: string;
  productCount: number;
}

export interface PublicCatalogFacetsResponse {
  categories: PublicCategoryResponse[];
  colors: PublicCatalogColorFacetResponse[];
}

export interface PublicCategoryTreeResponse {
  id: UUID;
  name: string;
  children: PublicCategoryTreeResponse[];
}

export interface PublicImageResponse {
  id: UUID;
  url: string;
  position: number;
  primary: boolean;
}

export interface PublicVariantResponse {
  id: UUID;
  sku: string;
  color: string;
  size: string;
  barcode: string | null;
  price: Decimal;
  /** Quantidade que pode ser comprada agora, sem revelar reservas internas. */
  availableQuantity: number;
}

export interface PublicProductResponse {
  id: UUID;
  categoryId: UUID;
  name: string;
  description: string | null;
  brand: string | null;
  price: Decimal;
  promotionalPrice: Decimal | null;
  tags: string[];
  featured: boolean;
  variants: PublicVariantResponse[];
  images: PublicImageResponse[];
}

export interface PublicProductQuery {
  query?: string;
  categoryId?: UUID;
  featured?: boolean;
  page?: number;
  size?: number;
}
