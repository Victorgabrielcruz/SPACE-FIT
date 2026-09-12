import type { InstantString, UUID } from '../common';
import type { PublicProductResponse } from '../catalog';

export type PublicationStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
export type ContentLinkType = 'NONE' | 'PRODUCT' | 'CATEGORY' | 'INTERNAL_PATH';
export type HomeSectionType = 'HERO' | 'FEATURED_CATEGORIES' | 'NEW_ARRIVALS' | 'MUSA_FIT';
export type NewArrivalsSelectionWindow = 'LAST_7_DAYS' | 'LATEST';

export interface FocalPoint {
  x: number;
  y: number;
}

export interface ContentLink {
  type: ContentLinkType;
  targetId: UUID | null;
  internalPath: string | null;
  ctaLabel: string | null;
}

export interface ContentLinkRequest {
  type: ContentLinkType;
  targetId?: UUID | null;
  internalPath?: string | null;
  ctaLabel?: string | null;
}

export interface ResolvedStorefrontLink {
  label: string;
  href: string;
}

export interface StorefrontHeroResponse {
  eyebrow: string | null;
  title: string;
  description: string | null;
  desktopImageUrl: string;
  mobileImageUrl: string | null;
  imageAlt: string | null;
  decorativeImage: boolean;
  focalPoint: FocalPoint;
  cta: ResolvedStorefrontLink | null;
}

export interface StorefrontMusaFitResponse {
  name: string;
  subtitle: string | null;
  quote: string | null;
  desktopImageUrl: string;
  mobileImageUrl: string | null;
  imageAlt: string | null;
  decorativeImage: boolean;
  focalPoint: FocalPoint;
  cta: ResolvedStorefrontLink | null;
}

export interface StorefrontFeaturedCategoryResponse {
  id: UUID;
  name: string;
  publicPath: string;
  imageUrl: string | null;
  imageAlt: string | null;
  parentId: UUID | null;
  position: number;
}

export interface StorefrontNewArrivalsResponse {
  title: string;
  selectionWindow: NewArrivalsSelectionWindow;
  filters: StorefrontNewArrivalsFilterResponse[];
  products: PublicProductResponse[];
}

export interface StorefrontNewArrivalsFilterResponse {
  categoryId: UUID;
  label: string;
  publicPath: string;
}

export type StorefrontSectionResponse =
  | {
      type: 'HERO';
      title: string | null;
      position: number;
      payload: { hero: StorefrontHeroResponse | null };
    }
  | {
      type: 'FEATURED_CATEGORIES';
      title: string | null;
      position: number;
      payload: { categories: StorefrontFeaturedCategoryResponse[] };
    }
  | {
      type: 'NEW_ARRIVALS';
      title: string | null;
      position: number;
      payload: { newArrivals: StorefrontNewArrivalsResponse };
    }
  | {
      type: 'MUSA_FIT';
      title: string | null;
      position: number;
      payload: { features: StorefrontMusaFitResponse[] };
    };

export interface StorefrontPreviewWarning {
  code: string;
  message: string;
  resourceId: UUID | null;
}

export interface StorefrontHomeResponse {
  generatedAt: InstantString;
  preview: boolean;
  sections: StorefrontSectionResponse[];
  warnings: StorefrontPreviewWarning[];
}

export interface HomeConfigurationAdminResponse {
  id: UUID;
  version: number;
  createdAt: InstantString;
  updatedAt: InstantString;
  updatedBy: UUID;
  sections: Array<{
    id: UUID;
    type: HomeSectionType;
    title: string | null;
    enabled: boolean;
    position: number;
  }>;
  featuredCategories: Array<{ slotId: UUID; categoryId: UUID; position: number }>;
}

export interface UpdateHomeSectionsRequest {
  expectedVersion: number;
  sections: Array<{ sectionId: UUID; title: string | null; enabled: boolean }>;
  orderedSectionIds: UUID[];
}

export interface SetFeaturedCategoriesRequest {
  expectedHomeVersion: number;
  categoryIds: UUID[];
}

export interface HeroDraftRequest {
  internalName: string;
  eyebrow: string | null;
  title: string;
  description: string | null;
  desktopMediaId: UUID;
  mobileMediaId: UUID | null;
  imageAlt: string | null;
  decorativeImage: boolean;
  focalPoint: FocalPoint;
  link: ContentLinkRequest;
  priority: number;
}

export type CreateHeroRequest = HeroDraftRequest;
export type UpdateHeroRequest = HeroDraftRequest & { expectedVersion: number };

export interface PublicationRequest {
  expectedVersion: number;
  publishedFrom: InstantString | null;
  publishedUntil: InstantString | null;
}

export interface ExpectedVersionRequest {
  expectedVersion: number;
}

export interface HeroAdminResponse extends HeroDraftRequest {
  id: UUID;
  link: ContentLink;
  status: PublicationStatus;
  publishedFrom: InstantString | null;
  publishedUntil: InstantString | null;
  version: number;
  createdAt: InstantString;
  updatedAt: InstantString;
  createdBy: UUID;
  updatedBy: UUID;
}

export interface MusaFitDraftRequest {
  internalName: string;
  name: string;
  subtitle: string | null;
  quote: string | null;
  desktopMediaId: UUID;
  mobileMediaId: UUID | null;
  imageAlt: string | null;
  decorativeImage: boolean;
  focalPoint: FocalPoint;
  link: ContentLinkRequest;
  position: number;
}

export type CreateMusaFitRequest = MusaFitDraftRequest;
export type UpdateMusaFitRequest = MusaFitDraftRequest & { expectedVersion: number };
export interface ReorderMusaFitRequest {
  orderedIds: UUID[];
}

export interface MusaFitAdminResponse extends MusaFitDraftRequest {
  id: UUID;
  link: ContentLink;
  status: PublicationStatus;
  publishedFrom: InstantString | null;
  publishedUntil: InstantString | null;
  version: number;
  createdAt: InstantString;
  updatedAt: InstantString;
  createdBy: UUID;
  updatedBy: UUID;
}

export interface StorefrontMediaAdminResponse {
  id: UUID;
  originalFileName: string | null;
  contentType: 'image/jpeg' | 'image/png';
  sizeBytes: number;
  width: number;
  height: number;
  sha256: string | null;
  createdAt: InstantString;
  createdBy: UUID;
}
