import { useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../../auth/AuthContext";
import { extractApiError } from "../../api/client";
import AlertMessage from "../../components/AlertMessage";

export default function LoginForm() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState({ message: "", fieldErrors: {} });

  const from = location.state?.from || "/";

  async function handleSubmit(e) {
    e.preventDefault();
    setError({ message: "", fieldErrors: {} });
    setSubmitting(true);
    try {
      await login(email.trim(), password);
      navigate(from, { replace: true });
    } catch (err) {
      setError(extractApiError(err, "Login failed."));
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

      <p className="text-sm text-center text-slate-600 pt-2">
        New to Findback?{" "}
        <Link to="/register" className="font-semibold text-teal-700 hover:underline">
          Create an account
        </Link>
      </p>
    </form>
  );
}
