import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { verifyEmail } from "../api/authApi";
import { extractApiError } from "../api/client";
import PageBanner from "../components/PageBanner";
import LoadingSpinner from "../components/LoadingSpinner";
import AlertMessage from "../components/AlertMessage";

// Module-level guard prevents double-calling single-use tokens even under React StrictMode.
const attemptedTokens = new Set();

export default function VerifyEmailPage() {
  const [searchParams] = useSearchParams();
  const token = searchParams.get("token");
  const [status, setStatus] = useState("loading");
  const [message, setMessage] = useState("");

  useEffect(() => {
    if (!token) {
      setStatus("error");
      setMessage("Verification token is missing from the link.");
      return;
    }
    if (attemptedTokens.has(token)) {
      return;
    }
    attemptedTokens.add(token);

    verifyEmail(token)
      .then((res) => {
        setStatus("success");
        setMessage(res.message || "Email verified successfully. You can now log in.");
      })
      .catch((err) => {
        setStatus("error");
        setMessage(extractApiError(err, "Verification failed.").message);
      });
  }, [token]);

  return (
    <div>
      <PageBanner title="Email verification" subtitle="Confirming your campus account." />
      <div className="max-w-md mx-auto px-4 -mt-10 pb-12 relative">
        <div className="card p-6 sm:p-8 space-y-5">
          {status === "loading" && <LoadingSpinner label="Verifying your email..." />}
          {status === "success" && <AlertMessage type="success" message={message} />}
          {status === "error" && <AlertMessage type="error" message={message} />}

          {status !== "loading" && (
            <div className="flex justify-center">
              <Link to="/login" className="btn-primary">
                Go to log in
              </Link>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
