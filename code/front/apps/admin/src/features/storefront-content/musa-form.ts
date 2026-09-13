import type {
  ContentLinkRequest,
  MusaFitAdminResponse,
  MusaFitDraftRequest,
} from '@space-fit/contracts';

export function createMusaForm(item: MusaFitAdminResponse | null, position = 0) {
  return {
    internalName: item?.internalName ?? '',
    name: item?.name ?? '',
    subtitle: item?.subtitle ?? '',
    quote: item?.quote ?? '',
    desktopMediaId: item?.desktopMediaId ?? '',
    mobileMediaId: item?.mobileMediaId ?? '',
    imageAlt: item?.imageAlt ?? '',
    decorativeImage: item?.decorativeImage ?? false,
    focalPoint: item?.focalPoint ?? { x: 50, y: 50 },
    link: (item?.link ?? {
      type: 'NONE',
      targetId: null,
      internalPath: null,
      ctaLabel: null,
    }) as ContentLinkRequest,
    position: item?.position ?? position,
  };
}
export type MusaForm = ReturnType<typeof createMusaForm>;

export function toMusaDraft(form: MusaForm): MusaFitDraftRequest {
  const name = form.name.trim();
  const link: ContentLinkRequest =
    form.link.type === 'NONE'
      ? { type: 'NONE', targetId: null, internalPath: null, ctaLabel: null }
      : {
          type: form.link.type,
          targetId: form.link.type === 'INTERNAL_PATH' ? null : (form.link.targetId ?? null),
          internalPath:
            form.link.type === 'INTERNAL_PATH' ? form.link.internalPath?.trim() || null : null,
          ctaLabel: form.link.ctaLabel?.trim() || 'Ver look',
        };
  return {
    ...form,
    name,
    internalName: form.internalName.trim() || name,
    subtitle: form.subtitle.trim() || null,
    quote: form.quote.trim() || null,
    mobileMediaId: form.mobileMediaId || null,
    imageAlt: form.decorativeImage ? null : form.imageAlt.trim() || name,
    link,
  };
}
