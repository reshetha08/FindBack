import StatusBadge from "../../components/StatusBadge";
import DeskLabel from "../../components/DeskLabel";
import { CLAIM_NEXT_STEP, claimStatusLabel } from "../../components/statusHelp";

export default function MyClaimCard({ claim, desks, busy, onWithdraw }) {
  return (
    <article className="card p-5 space-y-3">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h3 className="text-lg font-bold text-slate-900">{claim.categoryName}</h3>
          <p className="text-sm text-slate-600">
            Found at {claim.placeName} on {claim.foundDate}
          </p>
        </div>
        <StatusBadge value={claim.status} label={claimStatusLabel(claim.status)} />
      </div>

      <p className="text-sm text-slate-600">
        <span className="font-semibold text-slate-700">Holding desk:</span>{" "}
        <DeskLabel name={claim.deskName} desks={desks} />
      </p>

      {claim.declineReason && (
        <div className="rounded-xl bg-red-50 border border-red-200 px-3.5 py-2.5 text-sm text-red-900">
          <span className="font-semibold">Decline reason:</span> {claim.declineReason}
        </div>
      )}

      <div className="rounded-xl bg-slate-50 border border-slate-200 px-3.5 py-2.5 text-xs text-slate-700">
        <span className="font-semibold">Next step:</span> {CLAIM_NEXT_STEP[claim.status] || ""}
      </div>

      {claim.status === "PENDING" && (
        <div className="pt-1">
          <button
            type="button"
            className="btn-danger-outline"
            onClick={() => onWithdraw(claim)}
            disabled={busy}
          >
            Withdraw claim
          </button>
        </div>
      )}
    </article>
  );
}
