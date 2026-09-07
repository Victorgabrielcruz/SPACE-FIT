import { PageHeader, Surface } from '@space-fit/ui';
import { UnavailableState } from '../../components/AsyncState';
export function UnavailablePage({ module, description }: { module: string; description: string }) {
  return (
    <>
      <PageHeader eyebrow="Fronteira de feature isolada" title={module} description={description} />
      <Surface className="sf-unavailable-preview">
        <div>
          <span>Hoje</span>
          <strong>—</strong>
          <small>Sem dados contratuais</small>
        </div>
        <div>
          <span>Status</span>
          <strong>Indisponível</strong>
          <small>Sem endpoint especulativo</small>
        </div>
        <div>
          <span>Próxima etapa</span>
          <strong>Backend</strong>
          <small>Controller + DTO público</small>
        </div>
      </Surface>
      <UnavailableState module={module} />
    </>
  );
}
