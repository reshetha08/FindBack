import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { getMyClaims, withdrawClaim } from "../api/claimsApi";
import { getDesks } from "../api/referenceApi";
import { extractApiError } from "../api/client";
import PageBanner from "../components/PageBanner";
import LoadingSpinner from "../components/LoadingSpinner";
import EmptyState from "../components/EmptyState";
import AlertMessage from "../components/AlertMessage";
import ConfirmModal from "../components/ConfirmModal";
import MyClaimCard from "../features/claims/MyClaimCard";

export default function MyClaimsPage() {
  const location = useLocation();
  const [claims, setClaims] = useState([]);
  const [desks, setDesks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState(location.state?.notice || "");
  const [target, setTarget] = useState(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    setLoading(true);
    Promise.all([getMyClaims(), getDesks()])
      .then(([cls, dks]) => {
        setClaims(cls);
        setDesks(dks);
      })
      .catch((err) => setError(extractApiError(err, "Could not load your claims.").message))
      .finally(() => setLoading(false));
  }, []);

  async function confirmWithdraw() {
    if (!target) return;
    setBusy(true);
    setError("");
    setNotice("");
    try {
      const updated = await withdrawClaim(target.id);
      setClaims((prev) => prev.map((c) => (c.id === updated.id ? updated : c)));
      setNotice("Claim withdrawn.");
      setTarget(null);
    } catch (err) {
      setError(extractApiError(err, "Could not withdraw claim.").message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <PageBanner
        title="My claims"
        subtitle="Check review decisions and collect accepted items with your college ID card."
      />
      <div className="max-w-4xl mx-auto px-4 -mt-10 pb-12 relative space-y-4">
        <AlertMessage type="success" message={notice} />
        <AlertMessage type="error" message={error} />

        <div className="card p-4 sm:p-6">
          {loading && <LoadingSpinner label="Loading your claims..." />}
          {!loading && !error && claims.length === 0 && (
            <EmptyState
              title="No claims submitted yet"
              description="Search found items to submit a claim for something you lost."
              action={
                <Link to="/" className="btn-primary">
                  Search found items
                </Link>
              }
            />
          )}
          {!loading && claims.length > 0 && (
            <div className="space-y-4">
              {claims.map((claim) => (
                <MyClaimCard
                  key={claim.id}
                  claim={claim}
                  desks={desks}
                  busy={busy}
                  onWithdraw={setTarget}
                />
              ))}
            </div>
          )}
        </div>
      </div>

      <ConfirmModal
        open={Boolean(target)}
        title="Withdraw this claim?"
        message="You cannot submit a second claim for the same item after withdrawing."
        confirmLabel="Yes, withdraw"
        confirmVariant="danger"
        busy={busy}
        onConfirm={confirmWithdraw}
        onCancel={() => setTarget(null)}
      />
    </div>
  );
}
