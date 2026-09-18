/** Narrow browser surface used by the Card Payment Brick. Card fields stay inside MercadoPago.js. */
export interface CardBrickController {
  unmount(): void;
}

export interface CardBrickSettings {
  initialization: { amount: number };
  customization: {
    paymentMethods: { types: { excluded: string[] } };
  };
  callbacks: {
    onReady(): void;
    onSubmit(formData: unknown, additionalData?: unknown): Promise<void>;
    onError(error: unknown): void;
  };
}

export interface MercadoPagoBrowserSdk {
  bricks(): {
    create(kind: 'cardPayment', containerId: string,
      settings: CardBrickSettings): Promise<CardBrickController>;
  };
}

declare global {
  interface Window {
    MercadoPago?: new (publicKey: string, options: { locale: 'pt-BR' }) => MercadoPagoBrowserSdk;
  }
}

const SDK_URL = 'https://sdk.mercadopago.com/js/v2';
let loading: Promise<void> | null = null;

/** Loads only after an actual Mercado Pago card choice; no private credential is involved. */
export function loadMercadoPagoSdk(): Promise<void> {
  if (window.MercadoPago) return Promise.resolve();
  if (loading) return loading;
  loading = new Promise<void>((resolve, reject) => {
    const script = document.createElement('script');
    script.src = SDK_URL;
    script.async = true;
    script.onload = () => {
      if (window.MercadoPago) resolve();
      else reject(new Error('MercadoPago.js was not initialized'));
    };
    script.onerror = () => reject(new Error('MercadoPago.js could not be loaded'));
    document.head.appendChild(script);
  }).catch((error: unknown) => {
    loading = null;
    throw error;
  });
  return loading;
}
