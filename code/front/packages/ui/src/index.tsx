import {
  useEffect,
  useId,
  useRef,
  type MouseEvent,
  type ButtonHTMLAttributes,
  type HTMLAttributes,
  type ReactNode,
} from 'react';

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'primary' | 'secondary' | 'ghost' | 'danger';
  busy?: boolean;
};
export function Button({
  variant = 'primary',
  busy = false,
  className = '',
  children,
  disabled,
  ...props
}: ButtonProps) {
  return (
    <button
      className={`sf-button sf-button--${variant} ${className}`}
      disabled={disabled || busy}
      aria-busy={busy}
      {...props}
    >
      {busy ? 'Processando…' : children}
    </button>
  );
}
export function IconButton({
  className = '',
  children,
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement>) {
  return (
    <button className={`sf-icon-button ${className}`} {...props}>
      {children}
    </button>
  );
}
export function StatusBadge({
  tone = 'neutral',
  children,
}: {
  tone?: 'success' | 'warning' | 'error' | 'neutral' | 'accent';
  children: ReactNode;
}) {
  return <span className={`sf-badge sf-badge--${tone}`}>{children}</span>;
}
export function MetricCard({
  label,
  value,
  detail,
  tone,
}: {
  label: string;
  value: string;
  detail?: string | undefined;
  tone?: 'success' | 'warning' | 'error' | undefined;
}) {
  return (
    <article className="sf-metric">
      <span>{label}</span>
      <strong>{value}</strong>
      {detail && <small className={tone ? `is-${tone}` : ''}>{detail}</small>}
    </article>
  );
}
export function PageHeader({
  eyebrow,
  title,
  description,
  actions,
}: {
  eyebrow?: string;
  title: string;
  description?: string;
  actions?: ReactNode;
}) {
  return (
    <header className="sf-page-header">
      <div>
        {eyebrow && <span className="sf-eyebrow">{eyebrow}</span>}
        <h1>{title}</h1>
        {description && <p>{description}</p>}
      </div>
      {actions && <div className="sf-page-actions">{actions}</div>}
    </header>
  );
}
export function Surface({ className = '', children, ...props }: HTMLAttributes<HTMLDivElement>) {
  return (
    <div className={`sf-surface ${className}`} {...props}>
      {children}
    </div>
  );
}
export function DataState({
  kind,
  title,
  description,
  action,
}: {
  kind: 'loading' | 'empty' | 'error' | 'denied' | 'unavailable';
  title: string;
  description: string;
  action?: ReactNode;
}) {
  return (
    <div className={`sf-state sf-state--${kind}`} role={kind === 'error' ? 'alert' : 'status'}>
      {kind === 'loading' && <div className="sf-skeleton" aria-hidden="true" />}
      <strong>{title}</strong>
      <p>{description}</p>
      {action}
    </div>
  );
}
export function Field({
  label,
  error,
  help,
  children,
}: {
  label: string;
  error?: string | undefined;
  help?: string | undefined;
  children: ReactNode;
}) {
  const helpId = useId();

  return (
    <label className="sf-field">
      <span className="sf-field-label">
        <span>{label}</span>
        {help && (
          <span className="sf-field-help" tabIndex={0} aria-describedby={helpId} aria-label={`Ajuda sobre ${label}`}>
            <span className="material-symbols-outlined" aria-hidden="true">help</span>
            <span id={helpId} className="sf-field-tooltip" role="tooltip">{help}</span>
          </span>
        )}
      </span>
      {children}
      {error && <small className="sf-field-error">{error}</small>}
    </label>
  );
}
export function Pagination({
  page,
  totalPages,
  onChange,
}: {
  page: number;
  totalPages: number;
  onChange: (page: number) => void;
}) {
  return (
    <nav className="sf-pagination" aria-label="Paginação">
      <Button variant="secondary" disabled={page <= 0} onClick={() => onChange(page - 1)}>
        Anterior
      </Button>
      <span>
        Página {page + 1} de {Math.max(totalPages, 1)}
      </span>
      <Button
        variant="secondary"
        disabled={page + 1 >= totalPages}
        onClick={() => onChange(page + 1)}
      >
        Próxima
      </Button>
    </nav>
  );
}

type OverlayProps = {
  open: boolean;
  title: string;
  children: ReactNode;
  actions?: ReactNode | undefined;
  surfaceClassName?: string;
  onClose: () => void;
};
function DialogSurface({
  open,
  title,
  children,
  actions,
  surfaceClassName = '',
  onClose,
  className,
}: { className: string } & OverlayProps) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const dialog = ref.current;
    if (!dialog) return;
    if (open && !dialog.open) dialog.showModal();
    if (!open && dialog.open) dialog.close();
  }, [open]);
  function closeFromBackdrop(event: MouseEvent<HTMLDialogElement>) {
    if (event.target !== event.currentTarget) return;
    const bounds = event.currentTarget.getBoundingClientRect();
    const outside =
      event.clientX < bounds.left ||
      event.clientX > bounds.right ||
      event.clientY < bounds.top ||
      event.clientY > bounds.bottom;
    if (outside) onClose();
  }
  return (
    <dialog
      ref={ref}
      className={`${className} ${surfaceClassName}`.trim()}
      aria-labelledby={`${className}-title`}
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
      onClose={onClose}
      onClick={closeFromBackdrop}
    >
      <header>
        <h2 id={`${className}-title`}>{title}</h2>
        <IconButton className="sf-overlay-close" aria-label="Fechar" onClick={onClose}>
          <span aria-hidden="true">×</span>
        </IconButton>
      </header>
      <div className="sf-overlay-body">{children}</div>
      {actions && <footer>{actions}</footer>}
    </dialog>
  );
}
export function Modal(props: OverlayProps) {
  return <DialogSurface className="sf-modal" {...props} />;
}
export function Drawer(props: OverlayProps) {
  return <DialogSurface className="sf-drawer" {...props} />;
}
export function Toast({
  tone = 'success',
  message,
  onClose,
}: {
  tone?: 'success' | 'error' | 'warning';
  message: string;
  onClose?: () => void;
}) {
  return (
    <div className={`sf-toast sf-toast--${tone}`} role={tone === 'error' ? 'alert' : 'status'}>
      <span>{message}</span>
      {onClose && (
        <IconButton aria-label="Fechar notificação" onClick={onClose}>
          ×
        </IconButton>
      )}
    </div>
  );
}
export function TableFrame({ children }: { children: ReactNode }) {
  return <div className="sf-table-wrap">{children}</div>;
}
