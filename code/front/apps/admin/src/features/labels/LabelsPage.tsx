import { ApiClientError } from '@space-fit/api-client';
import { Button, Field, PageHeader, StatusBadge, Surface } from '@space-fit/ui';
import { useMutation } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { api } from '../../app/providers/api';
import { useAuth } from '../../app/providers/AuthProvider';
import { QueryError } from '../../components/AsyncState';
import { formatInstant } from '../../view-models/format';

export function LabelsPage() {
  const { can } = useAuth();
  const [term, setTerm] = useState('');
  const [mode, setMode] = useState<'code' | 'barcode'>('code');
  const [variantId, setVariantId] = useState('');
  const lookup = useMutation({
    mutationFn: () =>
      mode === 'code' ? api.admin.getLabelByCode(term) : api.admin.getLabelByBarcode(term),
  });
  const generate = useMutation({ mutationFn: () => api.admin.generateLabel(variantId) });
  const status = useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) =>
      api.admin.updateLabelStatus(id, { active }),
  });
  const printData = useMutation({ mutationFn: (id: string) => api.admin.getLabelPrintData(id) });
  const currentLabel = status.data ?? lookup.data ?? generate.data;
  function submit(e: FormEvent) {
    e.preventDefault();
    lookup.mutate();
  }
  return (
    <>
      <PageHeader
        eyebrow="Identificação de estoque"
        title="Etiquetas e dados de impressão"
        description="Consulta por código ou barcode, sem simular controle de impressora."
      />
      <div className="sf-grid-two">
        <form onSubmit={submit}>
          <Surface className="sf-form" style={{ gridTemplateColumns: '1fr' }}>
            <Field label="Tipo de consulta">
              <select value={mode} onChange={(e) => setMode(e.target.value as 'code' | 'barcode')}>
                <option value="code">Código</option>
                <option value="barcode">Barcode</option>
              </select>
            </Field>
            <Field label={mode === 'code' ? 'Código da etiqueta' : 'Barcode'}>
              <input value={term} onChange={(e) => setTerm(e.target.value)} required />
            </Field>
            <Button type="submit" busy={lookup.isPending}>
              Consultar etiqueta
            </Button>
            {can('LABEL_MANAGE') && (
              <>
                <hr />
                <h2>Gerar etiqueta</h2>
                <Field label="ID da variante">
                  <input value={variantId} onChange={(e) => setVariantId(e.target.value)} />
                </Field>
                <Button
                  type="button"
                  variant="secondary"
                  busy={generate.isPending}
                  disabled={!variantId}
                  onClick={() => generate.mutate()}
                >
                  Gerar com dados reais
                </Button>
                {generate.isError && <QueryError error={generate.error} />}
              </>
            )}
          </Surface>
        </form>
        <div>
          {lookup.error ? (
            <QueryError error={lookup.error} />
          ) : currentLabel ? (
            <Surface className="sf-detail-list">
              <>
                <div>
                  <dt>Código</dt>
                  <dd>{currentLabel.code}</dd>
                </div>
                <div>
                  <dt>Barcode</dt>
                  <dd>{currentLabel.barcode}</dd>
                </div>
                <div>
                  <dt>Status</dt>
                  <dd>
                    <StatusBadge tone={currentLabel.active ? 'success' : 'neutral'}>
                      {currentLabel.active ? 'Ativa' : 'Inativa'}
                    </StatusBadge>
                  </dd>
                </div>
                <div>
                  <dt>Criada em</dt>
                  <dd>{formatInstant(currentLabel.createdAt)}</dd>
                </div>
                <div>
                  <dt>Variante</dt>
                  <dd className="sf-code">{currentLabel.productVariantId}</dd>
                </div>
                <div className="sf-row-actions">
                  <dt>Ações reais</dt>
                  <dd>
                    <Button
                      variant="secondary"
                      onClick={() => printData.mutate(currentLabel.id)}
                      busy={printData.isPending}
                    >
                      Dados de impressão
                    </Button>{' '}
                    {can('LABEL_MANAGE') && (
                      <Button
                        variant="ghost"
                        onClick={() =>
                          status.mutate({ id: currentLabel.id, active: !currentLabel.active })
                        }
                        busy={status.isPending}
                      >
                        {currentLabel.active ? 'Desativar' : 'Ativar'}
                      </Button>
                    )}
                  </dd>
                </div>
              </>
            </Surface>
          ) : (
            <Surface style={{ padding: 22 }}>
              <h2>Consulta rápida</h2>
              <p>Informe um código real para visualizar a etiqueta.</p>
            </Surface>
          )}
        </div>
      </div>
      {printData.data && (
        <Surface className="sf-detail-list" style={{ marginTop: 20 }}>
          <h2>Dados de impressão</h2>
          <div>
            <dt>Produto</dt>
            <dd>{printData.data.productName}</dd>
          </div>
          <div>
            <dt>SKU</dt>
            <dd>{printData.data.sku}</dd>
          </div>
          <div>
            <dt>Variação</dt>
            <dd>
              {printData.data.color} · {printData.data.size}
            </dd>
          </div>
          <div>
            <dt>Código / barcode</dt>
            <dd>
              {printData.data.code} · {printData.data.barcode}
            </dd>
          </div>
        </Surface>
      )}
      {(status.error || printData.error) && (
        <QueryError error={(status.error ?? printData.error)!} />
      )}
      {lookup.error instanceof ApiClientError && lookup.error.correlationId && (
        <small>Correlação: {lookup.error.correlationId}</small>
      )}
    </>
  );
}
