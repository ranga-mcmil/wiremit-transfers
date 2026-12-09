export type TransferStatus = "PENDING" | "PAID" | "FAILED" | "CANCELLED";

export interface Transfer {
  id: number;
  customerId: number;
  recipientId: number;
  amount: number;
  fee: number;
  total: number;
  status: TransferStatus;
  createdAt: string;
}

export interface CreateTransferInput {
  customerId: number;
  recipientId: number;
  amount: number;
}

interface ApiError {
  status: number;
  message: string;
  details?: string[];
}

export class ApiRequestError extends Error {
  readonly status: number;
  readonly details: string[];

  constructor(error: ApiError) {
    super(error.message);
    this.status = error.status;
    this.details = error.details ?? [];
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`/api${path}`, {
    ...init,
    headers: { "Content-Type": "application/json", ...init?.headers },
    cache: "no-store",
  });

  if (!response.ok) {
    const body: ApiError | null = await response.json().catch(() => null);
    throw new ApiRequestError(
      body ?? { status: response.status, message: response.statusText },
    );
  }
  return (await response.json()) as T;
}

export function createTransfer(input: CreateTransferInput): Promise<Transfer> {
  return request<Transfer>("/transfers", {
    method: "POST",
    body: JSON.stringify(input),
  });
}

export function listTransfers(customerId: number): Promise<Transfer[]> {
  return request<Transfer[]>(`/customers/${customerId}/transfers`);
}

export function cancelTransfer(id: number): Promise<Transfer> {
  return request<Transfer>(`/transfers/${id}/cancel`, { method: "PATCH" });
}