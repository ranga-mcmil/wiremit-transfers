"use client";

import { FormEvent, useEffect, useState } from "react";
import {
  ApiRequestError,
  Transfer,
  cancelTransfer,
  createTransfer,
  listTransfers,
} from "@/lib/api";
import { previewFee } from "@/lib/fee";
import styles from "./page.module.css";

function toMessages(error: unknown): string[] {
  if (error instanceof ApiRequestError) {
    return [error.message, ...error.details];
  }
  return ["Could not reach the API. Is it running?"];
}

export default function TransfersPage() {
  const [customerId, setCustomerId] = useState("1");
  const [recipientId, setRecipientId] = useState("1");
  const [amount, setAmount] = useState("");
  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [errors, setErrors] = useState<string[]>([]);
  const [submitting, setSubmitting] = useState(false);

  const [refreshKey, setRefreshKey] = useState(0);

  function reload() {
    setRefreshKey((key) => key + 1);
  }

  useEffect(() => {
    let ignore = false; // stops a stale response overwriting a newer one

    listTransfers(Number(customerId))
      .then((data) => {
        if (ignore) return;
        setTransfers(data);
        setErrors([]);
      })
      .catch((error) => {
        if (ignore) return;
        setTransfers([]);
        setErrors(toMessages(error));
      });

    return () => {
      ignore = true;
    };
  }, [customerId, refreshKey]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setErrors([]);
    try {
      await createTransfer({
        customerId: Number(customerId),
        recipientId: Number(recipientId),
        amount: Number(amount),
      });
      setAmount("");
      await reload();
    } catch (error) {
      setErrors(toMessages(error));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleCancel(id: number) {
    try {
      await cancelTransfer(id);
      await reload();
    } catch (error) {
      setErrors(toMessages(error));
    }
  }

  const parsedAmount = Number(amount);
  const preview =
    amount !== "" && parsedAmount >= 10 && parsedAmount <= 1000
      ? previewFee(parsedAmount)
      : null;

  return (
    <main className={styles.page}>
      <h1>Wiremit Transfers</h1>

      <section className={styles.card}>
        <h2>Send money</h2>
        <form onSubmit={handleSubmit} className={styles.form}>
          <label>
            Customer ID
            <input
              type="number"
              value={customerId}
              onChange={(e) => setCustomerId(e.target.value)}
              required
            />
          </label>
          <label>
            Recipient ID
            <input
              type="number"
              value={recipientId}
              onChange={(e) => setRecipientId(e.target.value)}
              required
            />
          </label>
          <label>
            Amount (USD)
            <input
              type="number"
              step="0.01"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              required
            />
          </label>

          {preview && (
            <p className={styles.preview}>
              Fee ${preview.fee.toFixed(2)} · You pay ${preview.total.toFixed(2)}
            </p>
          )}

          <button type="submit" disabled={submitting}>
            {submitting ? "Sending…" : "Send"}
          </button>
        </form>

        {errors.length > 0 && (
          <ul className={styles.errors} role="alert">
            {errors.map((message) => (
              <li key={message}>{message}</li>
            ))}
          </ul>
        )}
      </section>

      <section className={styles.card}>
        <h2>Transfers for customer {customerId}</h2>
        {transfers.length === 0 ? (
          <p>No transfers to show.</p>
        ) : (
          <table className={styles.table}>
            <thead>
              <tr>
                <th>ID</th>
                <th>Recipient</th>
                <th>Amount</th>
                <th>Fee</th>
                <th>Total</th>
                <th>Status</th>
                <th>Created</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {transfers.map((t) => (
                <tr key={t.id}>
                  <td>{t.id}</td>
                  <td>{t.recipientId}</td>
                  <td>${t.amount.toFixed(2)}</td>
                  <td>${t.fee.toFixed(2)}</td>
                  <td>${t.total.toFixed(2)}</td>
                  <td>
                    <span className={`${styles.badge} ${styles[t.status]}`}>
                      {t.status}
                    </span>
                  </td>
                  <td>{new Date(t.createdAt).toLocaleString()}</td>
                  <td>
                    {t.status === "PENDING" && (
                      <button onClick={() => handleCancel(t.id)}>Cancel</button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </main>
  );
}