import { useState } from "react";
import { changePassword } from "../api/authApi";
import { extractApiError } from "../api/client";
import PageBanner from "../components/PageBanner";
import AlertMessage from "../components/AlertMessage";

export default function ChangePasswordPage() {
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState({ message: "", fieldErrors: {} });
  const [success, setSuccess] = useState("");

  async function handleSubmit(e) {
    e.preventDefault();
    setError({ message: "", fieldErrors: {} });
    setSuccess("");

    if (newPassword.length < 8) {
      setError({ message: "New password must be at least 8 characters.", fieldErrors: {} });
      return;
    }
    if (newPassword !== confirmPassword) {
      setError({ message: "New password and confirmation do not match.", fieldErrors: {} });
      return;
    }

    setSubmitting(true);
    try {
      const res = await changePassword({ currentPassword, newPassword });
      setSuccess(res.message || "Password changed successfully.");
      setCurrentPassword("");
      setNewPassword("");
      setConfirmPassword("");
    } catch (err) {
      setError(extractApiError(err, "Could not change password."));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div>
      <PageBanner
        title="Change password"
        subtitle="Update your account password. Use at least 8 characters."
      />
      <div className="max-w-md mx-auto px-4 -mt-10 pb-12 relative">
        <div className="card p-6 sm:p-8">
          <form onSubmit={handleSubmit} className="space-y-4">
            <AlertMessage type="error" message={error.message} fieldErrors={error.fieldErrors} />
            <AlertMessage type="success" message={success} />

            <div>
              <label htmlFor="pw-current" className="block text-sm font-medium text-slate-700 mb-1">
                Current password *
              </label>
              <input
                id="pw-current"
                type="password"
                required
                autoComplete="current-password"
                className="input-base"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                disabled={submitting}
              />
            </div>

            <div>
              <label htmlFor="pw-new" className="block text-sm font-medium text-slate-700 mb-1">
                New password (min 8 characters) *
              </label>
              <input
                id="pw-new"
                type="password"
                required
                minLength={8}
                maxLength={100}
                autoComplete="new-password"
                className="input-base"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                disabled={submitting}
              />
            </div>

            <div>
              <label htmlFor="pw-confirm" className="block text-sm font-medium text-slate-700 mb-1">
                Confirm new password *
              </label>
              <input
                id="pw-confirm"
                type="password"
                required
                minLength={8}
                maxLength={100}
                autoComplete="new-password"
                className="input-base"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                disabled={submitting}
              />
            </div>

            <button type="submit" className="btn-primary w-full" disabled={submitting}>
              {submitting ? "Updating..." : "Update password"}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
