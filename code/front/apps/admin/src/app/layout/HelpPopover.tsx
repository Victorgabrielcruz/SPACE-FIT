import { IconButton } from '@space-fit/ui';
import { useEffect, useId, useRef, useState } from 'react';
import type { PageHelpContent } from './page-help';

export function HelpPopover({ content }: { content: PageHelpContent }) {
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);
  const panelId = useId();

  useEffect(() => {
    if (!open) return;
    function closeOutside(event: MouseEvent) {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false);
    }
    function closeWithEscape(event: KeyboardEvent) {
      if (event.key !== 'Escape') return;
      setOpen(false);
      rootRef.current?.querySelector<HTMLButtonElement>('.sf-help-trigger')?.focus();
    }
    document.addEventListener('mousedown', closeOutside);
    document.addEventListener('keydown', closeWithEscape);
    return () => {
      document.removeEventListener('mousedown', closeOutside);
      document.removeEventListener('keydown', closeWithEscape);
    };
  }, [open]);

  return (
    <div className="sf-help-root" ref={rootRef}>
      <IconButton
        className={`sf-topbar-icon sf-help sf-help-trigger ${open ? 'is-active' : ''}`}
        aria-label={`Ajuda sobre ${content.title}`}
        aria-expanded={open}
        aria-controls={panelId}
        aria-haspopup="dialog"
        onClick={() => setOpen((value) => !value)}
      >
        <span className="material-symbols-outlined" aria-hidden="true">help</span>
      </IconButton>
      {open && (
        <section id={panelId} className="sf-help-popover" role="dialog" aria-label={`Sobre ${content.title}`}>
          <header>
            <span className="sf-help-popover-icon material-symbols-outlined" aria-hidden="true">help</span>
            <div><small>Sobre esta página</small><strong>{content.title}</strong></div>
            <IconButton aria-label="Fechar ajuda" onClick={() => setOpen(false)}>×</IconButton>
          </header>
          <p>{content.description}</p>
        </section>
      )}
    </div>
  );
}
