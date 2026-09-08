import { barcodeBars } from './stock-model';

export function Barcode({ value }: { value: string }) {
  const bars = barcodeBars(value);
  if (!bars) return <span className="sf-barcode-unavailable">Código de barras: {value}</span>;
  return (
    <figure className="sf-barcode" aria-label={`Código de barras ${value}`}>
      <svg
        viewBox={`0 0 ${bars.length} 46`}
        role="img"
        aria-hidden="true"
        preserveAspectRatio="none"
      >
        {bars
          .split('')
          .map((bit, index) =>
            bit === '1' ? <rect key={index} x={index} y="0" width="1" height="38" /> : null,
          )}
      </svg>
      <figcaption>{value}</figcaption>
    </figure>
  );
}
