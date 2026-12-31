import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { homePathForRole, useAuth } from "../../auth/AuthContext";
import { extractApiError } from "../../api/client";
import AlertMessage from "../../components/AlertMessage";

export default function LoginForm({
  expectedRole = "USER",
  showRegister = true,
  otherLogins = [],
}) {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState({ message: "", fieldErrors: {} });

  async function handleSubmit(e) {
    e.preventDefault();
    setError({ message: "", fieldErrors: {} });
    setSubmitting(true);
    try {
      const user = await login(email.trim(), password, expectedRole);
      navigate(homePathForRole(user.role), { replace: true });
    } catch (err) {
      if (err?.isRoleMismatch) {
        setError({ message: "Use the correct login page for your account", fieldErrors: {} });
      } else {
        setError(extractApiError(err, "Login failed."));
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <AlertMessage type="error" message={error.message} fieldErrors={error.fieldErrors} />

      <div>
        <label htmlFor="login-email" className="block text-sm font-medium text-slate-700 mb-1">
          College email
        </label>
        <input
          id="login-email"
          type="email"
          required
          autoComplete="email"
          className="input-base"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          disabled={submitting}
          placeholder="you@college.edu"
        />
      </div>

      <div>
        <label htmlFor="login-password" className="block text-sm font-medium text-slate-700 mb-1">
          Password
        </label>
        <input
          id="login-password"
          type="password"
          required
          autoComplete="current-password"
          className="input-base"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          disabled={submitting}
        />
      </div>

      <button type="submit" className="btn-primary w-full" disabled={submitting}>
        {submitting ? "Logging in..." : "Log in"}
      </button>

      {showRegister && (
        <p className="text-sm text-center text-slate-600 pt-2">
          New to Findback?{" "}
          <Link to="/register" className="font-semibold text-teal-700 hover:underline">
            Create an account
          </Link>
        </p>
      )}

      {otherLogins.length > 0 && (
        <div className="pt-3 mt-3 border-t border-slate-200 flex flex-wrap justify-center gap-x-4 gap-y-1 text-xs text-slate-600">
          {otherLogins.map((link) => (
            <Link key={link.to} to={link.to} className="font-semibold text-[#0b1f3a] hover:underline">
              {link.label}
            </Link>
          ))}
        </div>
      )}
    </form>
  );
}
