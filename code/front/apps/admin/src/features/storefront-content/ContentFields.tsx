import type {
  ContentLinkRequest,
  StorefrontMediaAdminResponse,
  PublicationRequest,
} from '@space-fit/contracts';
import { Button, Field } from '@space-fit/ui';
import { useState } from 'react';
import { isoFromLocal, localFromIso, type ContentItem } from './content-helpers';

export function ContentLinkFields({
  value,
  onChange,
  categories,
  products,
  kind = 'Hero',
}: {
  kind?: 'Hero' | 'Musa';
  value: ContentLinkRequest;
  onChange: (value: ContentLinkRequest) => void;
  categories: Array<{ id: string; name: string; active: boolean }>;
  products: Array<{ id: string; name: string; active: boolean }>;
}) {
  const update = (patch: Partial<ContentLinkRequest>) => onChange({ ...value, ...patch });
  return (
    <fieldset className="sf-storefront-fieldset">
      <legend>{kind === 'Musa' ? 'Link do look' : 'Botão do Hero'}</legend>
      <Field
        label="Ao clicar, levar para"
        help="Escolha uma peça, categoria ou página da loja para abrir pelo botão."
      >
        <select
          value={value.type}
          onChange={(event) =>
            update({
              type: event.target.value as ContentLinkRequest['type'],
              targetId: null,
              internalPath: null,
            })
          }
        >
          <option value="NONE">Sem botão</option>
          <option value="PRODUCT">Produto</option>
          <option value="CATEGORY">Categoria</option>
          <option value="INTERNAL_PATH">Outra página da loja</option>
        </select>
      </Field>
      {value.type === 'PRODUCT' && (
        <Field
          label="Produto de destino"
          help="Produto que será aberto quando a cliente clicar no botão."
        >
          <select
            required
            value={value.targetId ?? ''}
            onChange={(event) => update({ targetId: event.target.value || null })}
          >
            <option value="">Selecione um produto</option>
            {products
              .filter((item) => item.active)
              .map((item) => (
                <option key={item.id} value={item.id}>
                  {item.name}
                </option>
              ))}
          </select>
        </Field>
      )}
      {value.type === 'CATEGORY' && (
        <Field
          label="Categoria de destino"
          help="Categoria que será aberta quando a cliente clicar no botão."
        >
          <select
            required
            value={value.targetId ?? ''}
            onChange={(event) => update({ targetId: event.target.value || null })}
          >
            <option value="">Selecione uma categoria</option>
            {categories
              .filter((item) => item.active)
              .map((item) => (
                <option key={item.id} value={item.id}>
                  {item.name}
                </option>
              ))}
          </select>
        </Field>
      )}
      {value.type === 'INTERNAL_PATH' && (
        <Field
          label="Endereço da página"
          help="Use um caminho da loja começando com /. Exemplo: /catalogo."
        >
          <input
            required
            value={value.internalPath ?? ''}
            placeholder="/catalogo"
            onChange={(event) => update({ internalPath: event.target.value || null })}
          />
        </Field>
      )}
      {value.type !== 'NONE' && (
        <Field
          label="Texto do botão"
          help="Frase curta e direta exibida no botão. Exemplo: Ver novidades."
        >
          <input
            value={value.ctaLabel ?? ''}
            placeholder={kind === 'Musa' ? 'Ver look' : 'Ver novidades'}
            onChange={(event) => update({ ctaLabel: event.target.value || null })}
          />
        </Field>
      )}
    </fieldset>
  );
}

export function MediaSelect({
  label,
  help,
  recommendation,
  value,
  media,
  onChange,
  required = false,
  disabled = false,
}: {
  label: string;
  help: string;
  recommendation: string;
  value: string | null;
  media: StorefrontMediaAdminResponse[];
  onChange: (id: string | null) => void;
  required?: boolean;
  disabled?: boolean;
}) {
  return (
    <Field label={label} help={help}>
      <select
        required={required}
        disabled={disabled}
        value={value ?? ''}
        onChange={(event) => onChange(event.target.value || null)}
      >
        <option value="">{required ? 'Selecione uma imagem' : 'Usar imagem desktop'}</option>
        {media.map((item) => (
          <option key={item.id} value={item.id}>
            {item.originalFileName ?? item.id} · {item.width}×{item.height}
          </option>
        ))}
      </select>
      <small className="sf-storefront-image-guidance">{recommendation}</small>
    </Field>
  );
}

export function PublicationControls({
  item,
  kind,
  disabled,
  onPublish,
  onArchive,
	onUnarchive,
}: {
  item: ContentItem;
  kind: 'Hero' | 'Musa';
  disabled: boolean;
  onPublish: (request: PublicationRequest) => void;
  onArchive: () => void;
	onUnarchive?: () => void;
}) {
  const [from, setFrom] = useState(localFromIso(item.publishedFrom));
  const [until, setUntil] = useState(localFromIso(item.publishedUntil));
  return (
    <div className="sf-storefront-publication">
      {item.status === 'DRAFT' && (
        <>
          <details className="sf-publication-schedule">
            <summary>Agendar publicação (opcional)</summary>
            <div>
              <Field
                label="Publicar a partir de"
                help="Data e hora em que o conteúdo começa a aparecer na Home. Deixe vazio para publicar imediatamente."
              >
                <input
                  type="datetime-local"
                  disabled={disabled}
                  value={from}
                  onChange={(event) => setFrom(event.target.value)}
                />
              </Field>
              <Field
                label="Encerrar publicação em"
                help="Data e hora em que o conteúdo deixa de aparecer. Deixe vazio para permanecer publicado."
              >
                <input
                  type="datetime-local"
                  value={until}
                  disabled={disabled}
                  min={from || undefined}
                  onChange={(event) => setUntil(event.target.value)}
                />
              </Field>
            </div>
          </details>
          <Button
            variant="secondary"
            disabled={disabled}
            onClick={() =>
              onPublish({
                expectedVersion: item.version,
                publishedFrom: isoFromLocal(from),
                publishedUntil: isoFromLocal(until),
              })
            }
          >
            Publicar {kind}
          </Button>
        </>
      )}
      {item.status === 'PUBLISHED' && (
        <Button variant="danger" disabled={disabled} onClick={onArchive}>
          Arquivar
        </Button>
      )}
	  {item.status === 'ARCHIVED' && (
		<>
		  <p>Esta publicação foi arquivada.</p>
		  {onUnarchive && (
			<Button variant="secondary" disabled={disabled} onClick={onUnarchive}>
			  Desarquivar {kind}
			</Button>
		  )}
		</>
	  )}
    </div>
  );
}
