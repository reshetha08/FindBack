import { useState } from "react";
import { createDeskStaff } from "../../api/adminApi";
import { extractApiError } from "../../api/client";
import AlertMessage from "../../components/AlertMessage";

export default function AddDeskStaffForm({ desks, onCreated }) {
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [temporaryPassword, setTemporaryPassword] = useState("");
  const [deskId, setDeskId] = useState("");
  const [phone, setPhone] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState({ message: "", fieldErrors: {} });

  async function handleSubmit(e) {
    e.preventDefault();
    setError({ message: "", fieldErrors: {} });

    if (temporaryPassword.length < 8) {
      setError({ message: "Temporary password must be at least 8 characters.", fieldErrors: {} });
      return;
    }
    if (!deskId) {
      setError({ message: "Select a desk for the staff member.", fieldErrors: {} });
      return;
    }

    setSubmitting(true);
    try {
      const created = await createDeskStaff({
        fullName: fullName.trim(),
        email: email.trim(),
        temporaryPassword,
        deskId: Number(deskId),
        phone: phone.trim() || null,
      });
      setFullName("");
      setEmail("");
      setTemporaryPassword("");
      setDeskId("");
      setPhone("");
      if (onCreated) {
        onCreated(created);
      }
    } catch (err) {
      setError(extractApiError(err, "Could not create desk staff account."));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="card p-5 sm:p-6 space-y-4">
      <div>
        <h2 className="text-lg font-bold text-[#0b1f3a]">Add desk staff</h2>
        <p className="text-xs text-slate-500">
          Creates an active, email-verified desk staff account immediately. Share the temporary password securely so they can change it after signing in.
        </p>
      </div>

      <AlertMessage type="error" message={error.message} fieldErrors={error.fieldErrors} />

      <form onSubmit={handleSubmit} className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 items-end">
        <div>
          <label htmlFor="staff-name" className="block text-xs font-semibold text-slate-600 mb-1">
            Full name *
          </label>
          <input
            id="staff-name"
            type="text"
            required
            maxLength={150}
            className="input-base"
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
            disabled={submitting}
          />
        </div>

        <div>
          <label htmlFor="staff-email" className="block text-xs font-semibold text-slate-600 mb-1">
            Email *
          </label>
          <input
            id="staff-email"
            type="email"
            required
            maxLength={255}
            className="input-base"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            disabled={submitting}
            placeholder="staff@college.edu"
          />
        </div>

        <div>
          <label htmlFor="staff-password" className="block text-xs font-semibold text-slate-600 mb-1">
            Temporary password (8+ chars) *
          </label>
          <input
            id="staff-password"
            type="password"
            required
            minLength={8}
            maxLength={100}
            autoComplete="new-password"
            className="input-base"
            value={temporaryPassword}
            onChange={(e) => setTemporaryPassword(e.target.value)}
            disabled={submitting}
          />
        </div>

        <div>
          <label htmlFor="staff-desk" className="block text-xs font-semibold text-slate-600 mb-1">
            Desk *
          </label>
          <select
            id="staff-desk"
            required
            className="input-base"
            value={deskId}
            onChange={(e) => setDeskId(e.target.value)}
            disabled={submitting}
          >
            <option value="">Select desk</option>
            {desks.map((d) => (
              <option key={d.id} value={d.id}>
                {d.name}
                {d.locationNote ? ` — ${d.locationNote}` : ""}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="staff-phone" className="block text-xs font-semibold text-slate-600 mb-1">
            Phone (optional)
          </label>
          <input
            id="staff-phone"
            type="tel"
            maxLength={30}
            className="input-base"
            value={phone}
            onChange={(e) => setPhone(e.target.value)}
            disabled={submitting}
          />
        </div>

        <div className="sm:col-span-1 lg:col-span-3 flex justify-end">
          <button type="submit" className="btn-primary w-full sm:w-auto" disabled={submitting}>
            {submitting ? "Creating..." : "Create desk staff"}
          </button>
        </div>
      </form>
    </section>
  );
}
