/**
 * A PREVIEW of the fee for the form. The server calculates the real fee.
 * Mirrors the backend rule: 3% rounded half-up to the cent, minimum USD 2.00.
 */
export function previewFee(amountUsd: number): { fee: number; total: number } {
  const amountCents = Math.round(amountUsd * 100);
  const feeCents = Math.max(Math.floor((amountCents * 3 + 50) / 100), 200);

  return {
    fee: feeCents / 100,
    total: (amountCents + feeCents) / 100,
  };
}