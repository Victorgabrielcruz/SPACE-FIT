import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { IconButton } from '@space-fit/ui';
import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { notificationRepository } from './notification-repository';

const notificationKey = ['admin', 'notifications'] as const;

export function NotificationPopover() {
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);
  const queryClient = useQueryClient();
  const notifications = useQuery({
    queryKey: notificationKey,
    queryFn: ({ signal }) => notificationRepository.list(signal),
  });
  const markAsRead = useMutation({
    mutationFn: (id: string) => notificationRepository.markAsRead(id),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: notificationKey }),
  });

  useEffect(() => {
    if (!open) return;
    function close(event: MouseEvent) {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false);
    }
    function closeWithEscape(event: KeyboardEvent) {
      if (event.key !== 'Escape') return;
      setOpen(false);
      rootRef.current?.querySelector<HTMLButtonElement>('.sf-notification-trigger')?.focus();
    }
    document.addEventListener('mousedown', close);
    document.addEventListener('keydown', closeWithEscape);
    return () => {
      document.removeEventListener('mousedown', close);
      document.removeEventListener('keydown', closeWithEscape);
    };
  }, [open]);

  const unreadCount = notifications.data?.filter((notification) => !notification.read).length ?? 0;
  return (
    <div className="sf-notification-root" ref={rootRef}>
      <IconButton
        className={`sf-topbar-icon sf-notification-trigger ${open ? 'is-active' : ''}`}
        aria-label={unreadCount ? `Notificações, ${unreadCount} não lidas` : 'Notificações'}
        aria-expanded={open}
        aria-controls="admin-notifications"
        aria-haspopup="dialog"
        onClick={() => setOpen((value) => !value)}
      >
        <span className="material-symbols-outlined" aria-hidden="true">
          notifications
        </span>
        {unreadCount > 0 && <i className="sf-notification-dot" aria-hidden="true" />}
      </IconButton>
      {open && (
        <section
          id="admin-notifications"
          className="sf-notification-popover"
          role="dialog"
          aria-label="Notificações"
        >
          <header>
            <div>
              <strong>Notificações</strong>
              <small>{unreadCount} não lidas</small>
            </div>
            <span className="material-symbols-outlined" aria-hidden="true">
              notifications_active
            </span>
          </header>
          {notifications.isLoading ? (
            <p className="sf-notification-state" role="status">Carregando notificações...</p>
          ) : notifications.error ? (
            <button className="sf-notification-state" onClick={() => void notifications.refetch()}>
              Não foi possível carregar. Tentar novamente
            </button>
          ) : !notifications.data?.length ? (
            <p className="sf-notification-state">Nenhuma notificação no momento.</p>
          ) : (
            <div className="sf-notification-list">
              {notifications.data.map((notification) => (
                <Link
                  to={notification.href}
                  key={notification.id}
                  className={notification.read ? 'is-read' : 'is-unread'}
                  onClick={() => {
                    if (!notification.read) markAsRead.mutate(notification.id);
                    setOpen(false);
                  }}
                >
                  <span className={`sf-notification-icon is-${notification.tone}`}>
                    <span className="material-symbols-outlined" aria-hidden="true">
                      {notification.icon}
                    </span>
                  </span>
                  <span>
                    <strong>{notification.title}</strong>
                    <small>{notification.description}</small>
                  </span>
                  {!notification.read && <i aria-label="Não lida" />}
                </Link>
              ))}
            </div>
          )}
        </section>
      )}
    </div>
  );
}
