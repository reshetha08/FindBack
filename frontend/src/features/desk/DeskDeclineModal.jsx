import { useEffect, useState } from "react";
import AlertMessage from "../../components/AlertMessage";

export default function DeskDeclineModal({ claim, busy, onConfirm, onCancel }) {
  const [reason, setReason] = useState("");
  const [error, setError] = useState("");

  useEffect(() => {
    setReason("");
    setError("");
  }, [claim]);

  if (!claim) return null;

  function handleSubmit(e) {
    e.preventDefault();
    const trimmed = reason.trim();
    if (trimmed.length < 3 || trimmed.length > 200) {
      setError("Decline reason must be between 3 and 200 characters.");
      return;
    }
    setError("");
    onConfirm(claim.claimId, trimmed);
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
      role="dialog"
      aria-modal="true"
    >
      <div className="card max-w-md w-full p-6">
        <h3 className="text-lg font-bold text-slate-900">Decline claim #{claim.claimId}</h3>
        <p className="mt-1 text-sm text-slate-600">
          The claimant ({claim.claimant.fullName}) will be emailed this reason. The item stays OPEN.
        </p>

        <form onSubmit={handleSubmit} className="mt-4 space-y-4">
          <AlertMessage type="error" message={error} />
          <div>
            <label htmlFor="decline-reason" className="block text-sm font-medium text-slate-700 mb-1">
              Reason (3–200 characters) *
            </label>
            <textarea
              id="decline-reason"
              rows={3}
              required
              minLength={3}
              maxLength={200}
              className="input-base py-2"
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              disabled={busy}
              placeholder="e.g. Wallpaper and case colour do not match"
            />
            <p className="text-xs text-slate-500 mt-1">{reason.trim().length}/200</p>
          </div>
          <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-3">
            <button type="button" className="btn-ghost" onClick={onCancel} disabled={busy}>
              Back
            </button>
            <button type="submit" className="btn-danger-outline" disabled={busy}>
              {busy ? "Declining..." : "Decline claim"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
