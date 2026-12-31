import { useState } from "react";
import AlertMessage from "../../components/AlertMessage";

export default function DeskCancelModal({ item, busy, onConfirm, onCancel }) {
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");

  if (!item) return null;

  function handleSubmit(e) {
    e.preventDefault();
    if (reason.trim().length > 500) {
      setError("Reason must be 500 characters or fewer.");
      return;
    }
    setError("");
    onConfirm(item.id, reason.trim());
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
      role="dialog"
      aria-modal="true"
    >
      <div className="card max-w-md w-full p-6">
        <h3 className="text-lg font-bold text-slate-900">Cancel item {item.referenceCode}?</h3>
        <p className="mt-1 text-sm text-slate-600">
          Any pending claims on this item will be marked NOT_SELECTED.
        </p>

        <form onSubmit={handleSubmit} className="mt-4 space-y-4">
          <AlertMessage type="error" message={error} />
          <div>
            <label htmlFor="cancel-reason" className="block text-sm font-medium text-slate-700 mb-1">
              Reason (optional)
            </label>
            <textarea
              id="cancel-reason"
              rows={3}
              maxLength={500}
              className="input-base py-2"
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              disabled={busy}
              placeholder="e.g. Duplicate report or damaged beyond return"
            />
          </div>
          <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-3">
            <button type="button" className="btn-ghost" onClick={onCancel} disabled={busy}>
              Back
            </button>
            <button type="submit" className="btn-danger-outline" disabled={busy}>
              {busy ? "Cancelling..." : "Cancel item"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
