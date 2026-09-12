import { useEffect, useRef, type ReactNode } from 'react';

/** Conteúdo permanece visível se animações ou IntersectionObserver não estiverem disponíveis. */
export function Reveal({ children }: { children: ReactNode }) {
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const element = ref.current;
    const motion = window.matchMedia('(prefers-reduced-motion: reduce)');
    if (!element || motion.matches || !('IntersectionObserver' in window)) return;

    const reveal = () => {
      element.dataset.reveal = 'visible';
      observer.disconnect();
    };
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) reveal();
      },
      { threshold: 0, rootMargin: '0px 0px -32px 0px' },
    );
    element.dataset.reveal = 'pending';
    observer.observe(element);
    motion.addEventListener('change', reveal);
    return () => {
      observer.disconnect();
      motion.removeEventListener('change', reveal);
      delete element.dataset.reveal;
    };
  }, []);

  return (
    <div className="sf-reveal" ref={ref}>
      {children}
    </div>
  );
}
