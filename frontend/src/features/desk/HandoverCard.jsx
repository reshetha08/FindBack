import { useState } from "react";
import SafeImage from "../../components/SafeImage";
import AlertMessage from "../../components/AlertMessage";

export default function HandoverCard({ entry, busy, onReturn }) {
  const [idVerified, setIdVerified] = useState(true);
  const [exceptionReason, setExceptionReason] = useState("");
  const [error, setError] = useState("");

  function handleSubmit(e) {
    e.preventDefault();
    const trimmed = exceptionReason.trim();
    if (!idVerified && (trimmed.length < 5 || trimmed.length > 300)) {
      setError("Exception reason (5 to 300 characters) is required when ID is not verified.");
      return;
    }
    setError("");
    onReturn(entry.item.id, {
      idVerified,
      exceptionReason: trimmed || null,
    });
  }

  return (
    <article className="card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div className="space-y-1">
          <p className="text-xs font-mono font-semibold text-slate-500">
            {entry.item.referenceCode} &middot; Claim #{entry.claimId}
          </p>
          <h3 className="text-lg font-bold text-slate-900">{entry.item.categoryName}</h3>
          <p className="text-sm text-slate-600">
            Found at {entry.item.placeName} on {entry.item.foundDate}
          </p>
          <p className="text-sm text-slate-800 pt-1">
            <span className="font-semibold">Claimant:</span> {entry.claimant.fullName} (
            <span className="font-mono">{entry.claimant.regNo}</span>)
          </p>
          {entry.item.privateDescription && (
            <p className="text-sm text-slate-700">
              <span className="font-semibold">Private description:</span> {entry.item.privateDescription}
            </p>
          )}
        </div>

        {entry.item.privatePhotoUrl && (
          <div className="w-28 h-24 rounded-xl overflow-hidden border border-amber-300 shrink-0">
            <SafeImage
              src={entry.item.privatePhotoUrl}
              alt="Private reference"
              className="w-28 h-24 object-cover"
            />
          </div>
        )}
      </div>

      <form onSubmit={handleSubmit} className="border-t border-slate-200 pt-4 space-y-3">
        <AlertMessage type="error" message={error} />

        <label className="inline-flex items-center gap-2.5 text-sm font-medium text-slate-800 cursor-pointer">
          <input
            type="checkbox"
            checked={idVerified}
            onChange={(e) => setIdVerified(e.target.checked)}
            disabled={busy}
            className="h-4 w-4 rounded border-slate-300 text-teal-700 focus:ring-teal-700"
          />
          College ID card photo and name verified
        </label>

        {!idVerified && (
          <div>
            <label
              htmlFor={`exception-${entry.item.id}`}
              className="block text-sm font-medium text-slate-700 mb-1"
            >
              Exception reason (5–300 characters) *
            </label>
            <textarea
              id={`exception-${entry.item.id}`}
              rows={2}
              required
              minLength={5}
              maxLength={300}
              className="input-base py-2"
              value={exceptionReason}
              onChange={(e) => setExceptionReason(e.target.value)}
              disabled={busy}
              placeholder="Explain how identity was verified without a college ID card"
            />
          </div>
        )}

        <div>
          <button type="submit" className="btn-primary" disabled={busy}>
            {busy ? "Marking returned..." : "Mark item RETURNED"}
          </button>
        </div>
      </form>
    </article>
  );
}
