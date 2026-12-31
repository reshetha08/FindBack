import { useEffect, useState } from "react";
import AlertMessage from "../../components/AlertMessage";

export default function DeskTransferModal({ item, desks, busy, onConfirm, onCancel }) {
  const [targetDeskId, setTargetDeskId] = useState("");
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    setTargetDeskId("");
    setReason("");
    setError("");
  }, [item]);

  if (!item) return null;

  const otherDesks = desks.filter((d) => Number(d.id) !== Number(item.deskId));

  function handleSubmit(e) {
    e.preventDefault();
    if (!targetDeskId) {
      setError("Choose the destination desk.");
      return;
    }
    setError("");
    onConfirm(item.id, targetDeskId, reason.trim());
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
      role="dialog"
      aria-modal="true"
    >
      <div className="card max-w-md w-full p-6">
        <h3 className="text-lg font-bold text-slate-900">Transfer item {item.referenceCode}</h3>
        <p className="mt-1 text-sm text-slate-600">
          Move this item to another campus desk if it was logged at the wrong desk.
        </p>

        <form onSubmit={handleSubmit} className="mt-4 space-y-4">
          <AlertMessage type="error" message={error} />
          <div>
            <label htmlFor="transfer-desk" className="block text-sm font-medium text-slate-700 mb-1">
              Target desk *
            </label>
            <select
              id="transfer-desk"
              required
              className="input-base"
              value={targetDeskId}
              onChange={(e) => setTargetDeskId(e.target.value)}
              disabled={busy}
            >
              <option value="">Select target desk</option>
              {otherDesks.map((d) => (
                <option key={d.id} value={d.id}>
                  {d.name}
                  {d.locationNote ? ` — ${d.locationNote}` : ""}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label htmlFor="transfer-reason" className="block text-sm font-medium text-slate-700 mb-1">
              Reason (optional)
            </label>
            <input
              id="transfer-reason"
              type="text"
              maxLength={500}
              className="input-base"
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              disabled={busy}
              placeholder="e.g. Moved to main gate for after-hours pickup"
            />
          </div>
          <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-3">
            <button type="button" className="btn-ghost" onClick={onCancel} disabled={busy}>
              Cancel
            </button>
            <button type="submit" className="btn-secondary" disabled={busy}>
              {busy ? "Transferring..." : "Transfer item"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
