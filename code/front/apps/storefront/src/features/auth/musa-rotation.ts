import type { StorefrontHomeResponse, StorefrontMusaFitResponse } from '@space-fit/contracts';

import cleideImage from '../../assets/images/musa-cleide.jpg';
import isaImage from '../../assets/images/musa-isa.jpg';
import lauraImage from '../../assets/images/musa-laura.jpg';
import mariaImage from '../../assets/images/musa-maria.jpg';
import sofiaImage from '../../assets/images/musa-sofia.jpg';

const FALLBACK_IMAGES: Record<string, string> = {
  cleide: cleideImage,
  isa: isaImage,
  laura: lauraImage,
  maria: mariaImage,
  sofia: sofiaImage,
};

export function getPublishedMusas(home: StorefrontHomeResponse): StorefrontMusaFitResponse[] {
  return home.sections.flatMap((section) =>
    section.type === 'MUSA_FIT' ? section.payload.features : [],
  );
}

export function randomMusaIndex(length: number, random = Math.random): number {
  return length > 0 ? Math.floor(random() * length) : 0;
}

export function nextMusaIndex(current: number, length: number): number {
  return length > 0 ? (current + 1) % length : 0;
}

export function getMusaFallbackImage(name: string): string {
  const normalizedName = name.trim().toLocaleLowerCase('pt-BR');
  const match = Object.entries(FALLBACK_IMAGES).find(([firstName]) =>
    normalizedName.startsWith(firstName),
  );
  return match?.[1] ?? cleideImage;
}
