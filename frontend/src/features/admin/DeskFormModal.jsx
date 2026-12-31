import { useEffect, useState } from "react";
import AlertMessage from "../../components/AlertMessage";

export default function DeskFormModal({ open, desk, busy, onSave, onCancel }) {
  const [name, setName] = useState("");
  const [locationNote, setLocationNote] = useState("");
  const [active, setActive] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    if (desk) {
      setName(desk.name || "");
      setLocationNote(desk.locationNote || "");
      setActive(Boolean(desk.active));
    } else {
      setName("");
      setLocationNote("");
      setActive(true);
    }
    setError("");
  }, [desk, open]);

  if (!open) return null;

  function handleSubmit(e) {
    e.preventDefault();
    if (!name.trim()) {
      setError("Desk name is required.");
      return;
    }
    setError("");
    const payload = {
      name: name.trim(),
      locationNote: locationNote.trim() || (desk ? "" : null),
    };
    if (desk) {
      payload.active = active;
    }
    onSave(payload, desk?.id || null);
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
      role="dialog"
      aria-modal="true"
    >
      <div className="card max-w-md w-full p-6">
        <h3 className="text-lg font-bold text-slate-900">
          {desk ? "Edit desk" : "Create desk"}
        </h3>

        <form onSubmit={handleSubmit} className="mt-4 space-y-4">
          <AlertMessage type="error" message={error} />

          <div>
            <label htmlFor="desk-name" className="block text-sm font-medium text-slate-700 mb-1">
              Desk name *
            </label>
            <input
              id="desk-name"
              type="text"
              required
              maxLength={120}
              className="input-base"
              value={name}
              onChange={(e) => setName(e.target.value)}
              disabled={busy}
              placeholder="e.g. Library desk"
            />
          </div>

          <div>
            <label htmlFor="desk-location" className="block text-sm font-medium text-slate-700 mb-1">
              Location note
            </label>
            <input
              id="desk-location"
              type="text"
              maxLength={255}
              className="input-base"
              value={locationNote}
              onChange={(e) => setLocationNote(e.target.value)}
              disabled={busy}
              placeholder="e.g. Main library entrance counter"
            />
          </div>

          {desk && (
            <label className="inline-flex items-center gap-2 text-sm text-slate-700 cursor-pointer">
              <input
                type="checkbox"
                checked={active}
                onChange={(e) => setActive(e.target.checked)}
                disabled={busy}
                className="h-4 w-4 rounded border-slate-300 text-teal-700 focus:ring-teal-700"
              />
              Active
            </label>
          )}

          <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-3 pt-2">
            <button type="button" className="btn-ghost" onClick={onCancel} disabled={busy}>
              Cancel
            </button>
            <button type="submit" className="btn-primary" disabled={busy}>
              {busy ? "Saving..." : desk ? "Save changes" : "Create desk"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
