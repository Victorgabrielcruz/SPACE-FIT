import { ApiClientError } from '@space-fit/api-client';
import type {
  HeroAdminResponse,
  MusaFitAdminResponse,
  HomeConfigurationAdminResponse,
} from '@space-fit/contracts';

export type Notice = { tone: 'success' | 'error' | 'warning'; message: string };
export type ContentItem = HeroAdminResponse | MusaFitAdminResponse;

export const sectionNames: Record<
  HomeConfigurationAdminResponse['sections'][number]['type'],
  string
> = {
  HERO: 'Hero editorial',
  FEATURED_CATEGORIES: 'Categorias em destaque',
  NEW_ARRIVALS: 'Lançamentos da semana',
  MUSA_FIT: 'Musas OUSE FLOW',
};
export const statusNames: Record<ContentItem['status'], string> = {
  DRAFT: 'Rascunho',
  PUBLISHED: 'Publicado',
  ARCHIVED: 'Arquivado',
};
export const selectionWindowNames: Record<string, string> = {
  LAST_7_DAYS: 'os últimos 7 dias',
  LAST_30_DAYS: 'os últimos 30 dias',
  LAST_90_DAYS: 'os últimos 90 dias',
  LATEST: 'os itens mais recentes',
};

export function isoFromLocal(value: string) {
  return value ? new Date(value).toISOString() : null;
}
export function localFromIso(value: string | null) {
  if (!value) return '';
  const date = new Date(value);
  return new Date(date.getTime() - date.getTimezoneOffset() * 60_000).toISOString().slice(0, 16);
}
export function errorText(error: unknown, fallback: string) {
  if (!(error instanceof Error)) return fallback;
  const translations: Record<string, string> = {
    'Content was changed by another transaction':
      'Este conteúdo foi alterado em outra ação. Os dados foram atualizados; revise e tente novamente.',
    'Only valid JPEG or PNG media is accepted': 'Envie uma imagem válida nos formatos JPEG ou PNG.',
    'Media dimensions exceed the configured limit':
      'A imagem ultrapassa o limite de 4096 × 4096 pixels.',
    'Media file is required': 'Selecione uma imagem para continuar.',
    'A decorative Hero image cannot have alt text':
      'Uma imagem decorativa não deve possuir texto alternativo.',
    'A non-decorative Hero image requires alt text':
      'Informe o texto alternativo ou marque a imagem como decorativa.',
  };
  const translatedMessage = translations[error.message];
  if (translatedMessage) return translatedMessage;
  if (error instanceof ApiClientError) {
    const byCode: Record<string, string> = {
      VALIDATION_ERROR: 'Revise os campos informados e tente novamente.',
      INVALID_REQUEST: 'Não foi possível entender os dados enviados. Revise o formulário.',
      MEDIA_TOO_LARGE: 'A imagem ultrapassa o limite de 8 MB.',
      STOREFRONT_CONTENT_NOT_FOUND: 'O conteúdo solicitado não foi encontrado.',
      STOREFRONT_CONTENT_CONFLICT:
        'Este conteúdo foi alterado em outra ação. Os dados foram atualizados; revise e tente novamente.',
      MEDIA_STORAGE_UNAVAILABLE:
        'A biblioteca de imagens está temporariamente indisponível. Tente novamente em instantes.',
      ACCESS_DENIED: 'Você não possui permissão para realizar esta ação.',
      INTERNAL_ERROR: 'Ocorreu um erro inesperado. Tente novamente em instantes.',
    };
    const code = error.response?.error;
    if (code && byCode[code]) return byCode[code];
  }
  return error.message || fallback;
}
export function statusTone(status: ContentItem['status']) {
  return status === 'PUBLISHED' ? 'success' : status === 'ARCHIVED' ? 'neutral' : 'warning';
}
export function previewWarningText(code: string, message: string) {
  const messages: Record<string, string> = {
    OVERLAPPING_HERO:
      'Há mais de um Hero programado para este horário. Revise as datas de publicação.',
    INACTIVE_CATALOG_REFERENCE:
      'Um conteúdo aponta para um produto ou categoria inativa. Escolha um destino ativo.',
  };
  return messages[code] ?? message;
}
