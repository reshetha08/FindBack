import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { getPublicItem } from "../api/itemsApi";
import { getDesks } from "../api/referenceApi";
import { extractApiError } from "../api/client";
import PageBanner from "../components/PageBanner";
import LoadingSpinner from "../components/LoadingSpinner";
import AlertMessage from "../components/AlertMessage";
import SafeImage from "../components/SafeImage";
import StatusBadge from "../components/StatusBadge";
import DeskLabel from "../components/DeskLabel";
import { riskLabel } from "../components/statusHelp";
import ClaimForm from "../features/claims/ClaimForm";

export default function ItemDetailPage() {
  const { id } = useParams();
  const [item, setItem] = useState(null);
  const [desks, setDesks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [showClaim, setShowClaim] = useState(false);

  useEffect(() => {
    setLoading(true);
    setError("");
    Promise.all([getPublicItem(id), getDesks()])
      .then(([it, dks]) => {
        setItem(it);
        setDesks(dks);
      })
      .catch((err) => setError(extractApiError(err, "Item not found.").message))
      .finally(() => setLoading(false));
  }, [id]);

  return (
    <div>
      <PageBanner
        title={item ? item.categoryName : "Item details"}
        subtitle={
          item
            ? `Found at ${item.placeName} on ${item.foundDate}.`
            : "Review item details and submit a claim if it belongs to you."
        }
      />

      <div className="max-w-4xl mx-auto px-4 -mt-10 pb-12 relative space-y-5">
        <Link to="/" className="inline-flex items-center text-sm font-semibold text-white/90 hover:text-white mb-1 sr-only">
          Back to search
        </Link>

        {loading && (
          <div className="card">
            <LoadingSpinner label="Loading item details..." />
          </div>
        )}

        {!loading && error && (
          <div className="card p-6 space-y-4">
            <AlertMessage type="error" message={error} />
            <Link to="/" className="btn-ghost">
              Back to search
            </Link>
          </div>
        )}

        {!loading && item && (
          <>
            <div className="card overflow-hidden grid grid-cols-1 md:grid-cols-2">
              {item.riskLevel === "HIGH" ? (
                <div className="min-h-[260px] bg-[#0b1f3a] text-white flex flex-col items-center justify-center p-6 text-center">
                  <svg
                    className="w-14 h-14 text-[#fbbf24] mb-3"
                    viewBox="0 0 24 24"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2"
                    aria-hidden="true"
                  >
                    <rect x="4" y="11" width="16" height="10" rx="2" />
                    <path d="M8 11V7a4 4 0 0 1 8 0v4" />
                  </svg>
                  <p className="font-bold text-lg">Photo hidden for safety</p>
                  <p className="text-sm text-slate-300 mt-1">
                    Answer the private verification questions below to claim this item.
                  </p>
                </div>
              ) : (
                <SafeImage
                  src={item.publicPhotoUrl}
                  alt={item.categoryName}
                  className="w-full h-full min-h-[260px] object-cover"
                />
              )}

              <div className="p-6 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h2 className="text-xl font-bold text-slate-900">{item.categoryName}</h2>
                  <StatusBadge value={item.riskLevel} label={riskLabel(item.riskLevel)} />
                </div>

                <p className="text-sm text-slate-700">
                  {item.description || "No public description provided."}
                </p>

                <dl className="space-y-2 text-sm border-t border-slate-100 pt-3">
                  <div>
                    <dt className="text-xs uppercase tracking-wide text-slate-400">Place found</dt>
                    <dd className="font-medium text-slate-800">{item.placeName}</dd>
                  </div>
                  <div>
                    <dt className="text-xs uppercase tracking-wide text-slate-400">Found date</dt>
                    <dd className="font-medium text-slate-800">{item.foundDate}</dd>
                  </div>
                  <div>
                    <dt className="text-xs uppercase tracking-wide text-slate-400">Holding desk</dt>
                    <dd>
                      <DeskLabel name={item.deskName} deskId={item.deskId} desks={desks} />
                    </dd>
                  </div>
                </dl>

                <div className="flex flex-wrap gap-3 pt-2">
                  {!showClaim && (
                    <button type="button" className="btn-primary" onClick={() => setShowClaim(true)}>
                      Claim this item
                    </button>
                  )}
                  <Link to="/" className="btn-ghost">
                    Back to search
                  </Link>
                </div>
              </div>
            </div>

            {showClaim && (
              <div className="card p-6 sm:p-8 space-y-4">
                <h3 className="text-lg font-bold text-[#0b1f3a]">Submit your claim</h3>
                <ClaimForm itemId={item.id} riskLevel={item.riskLevel} />
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
