import type { FocalPoint } from '@space-fit/contracts';

type EditorialImageProps = {
  desktopImageUrl: string;
  mobileImageUrl?: string | null;
  imageAlt?: string | null;
  decorativeImage: boolean;
  focalPoint: FocalPoint;
};

export function EditorialImage({
  desktopImageUrl,
  mobileImageUrl,
  imageAlt,
  decorativeImage,
  focalPoint,
}: EditorialImageProps) {
  return (
    <picture className="sf-editorial-image">
      {mobileImageUrl && <source media="(max-width: 760px)" srcSet={mobileImageUrl} />}
      <img
        src={desktopImageUrl}
        alt={decorativeImage ? '' : (imageAlt ?? '')}
        style={{ objectPosition: `${focalPoint.x}% ${focalPoint.y}%` }}
        loading="lazy"
        decoding="async"
      />
    </picture>
  );
}
