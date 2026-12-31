import { useState } from "react";
import { Link } from "react-router-dom";
import { register as registerApi } from "../../api/authApi";
import { extractApiError } from "../../api/client";
import AlertMessage from "../../components/AlertMessage";

export default function RegisterForm() {
  const [form, setForm] = useState({
    fullName: "",
    email: "",
    password: "",
    regNo: "",
    phone: "",
  });
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState({ message: "", fieldErrors: {} });
  const [success, setSuccess] = useState("");

  function updateField(name, value) {
    setForm((prev) => ({ ...prev, [name]: value }));
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError({ message: "", fieldErrors: {} });
    setSuccess("");

    if (form.password.length < 8) {
      setError({ message: "Password must be at least 8 characters.", fieldErrors: {} });
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        password: form.password,
        regNo: form.regNo.trim() || null,
        phone: form.phone.trim() || null,
      };
      const res = await registerApi(payload);
      setSuccess(
        res.message ||
          "Registration successful. Open the verification link sent to your email (in dev, check the backend console log)."
      );
      setForm({ fullName: "", email: "", password: "", regNo: "", phone: "" });
    } catch (err) {
      setError(extractApiError(err, "Registration failed."));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <AlertMessage type="error" message={error.message} fieldErrors={error.fieldErrors} />
      <AlertMessage type="success" message={success} />

      <div>
        <label htmlFor="reg-name" className="block text-sm font-medium text-slate-700 mb-1">
          Full name *
        </label>
        <input
          id="reg-name"
          type="text"
          required
          maxLength={150}
          className="input-base"
          value={form.fullName}
          onChange={(e) => updateField("fullName", e.target.value)}
          disabled={submitting}
        />
      </div>

      <div>
        <label htmlFor="reg-email" className="block text-sm font-medium text-slate-700 mb-1">
          College email *
        </label>
        <input
          id="reg-email"
          type="email"
          required
          maxLength={255}
          autoComplete="email"
          className="input-base"
          value={form.email}
          onChange={(e) => updateField("email", e.target.value)}
          disabled={submitting}
        />
      </div>

      <div>
        <label htmlFor="reg-password" className="block text-sm font-medium text-slate-700 mb-1">
          Password (min 8 characters) *
        </label>
        <input
          id="reg-password"
          type="password"
          required
          minLength={8}
          maxLength={100}
          autoComplete="new-password"
          className="input-base"
          value={form.password}
          onChange={(e) => updateField("password", e.target.value)}
          disabled={submitting}
        />
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label htmlFor="reg-regno" className="block text-sm font-medium text-slate-700 mb-1">
            Registration no. (optional)
          </label>
          <input
            id="reg-regno"
            type="text"
            maxLength={50}
            className="input-base"
            value={form.regNo}
            onChange={(e) => updateField("regNo", e.target.value)}
            disabled={submitting}
            placeholder="e.g. 23CSE001"
          />
          <p className="text-xs text-slate-500 mt-1">Needed to get ID card found notices.</p>
        </div>

        <div>
          <label htmlFor="reg-phone" className="block text-sm font-medium text-slate-700 mb-1">
            Phone (optional)
          </label>
          <input
            id="reg-phone"
            type="tel"
            maxLength={30}
            className="input-base"
            value={form.phone}
            onChange={(e) => updateField("phone", e.target.value)}
            disabled={submitting}
          />
        </div>
      </div>

      <button type="submit" className="btn-primary w-full" disabled={submitting}>
        {submitting ? "Creating account..." : "Create account"}
      </button>

      <p className="text-sm text-center text-slate-600 pt-2">
        Already have an account?{" "}
        <Link to="/login" className="font-semibold text-teal-700 hover:underline">
          Log in
        </Link>
      </p>
    </form>
  );
}
