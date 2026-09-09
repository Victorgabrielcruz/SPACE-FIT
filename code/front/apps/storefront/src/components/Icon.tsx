import type { ReactNode } from 'react';

export function Icon({ children }: { children: ReactNode }) {
  return (
    <span className="material-symbols-outlined" aria-hidden="true">
      {children}
    </span>
  );
}
