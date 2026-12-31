import StatusBadge from "../../components/StatusBadge";
import { claimStatusLabel, riskLabel } from "../../components/statusHelp";

export default function DeskClaimCard({ claim, busy, onAccept, onDecline }) {
  const isLow = claim.item.riskLevel === "LOW";

  return (
    <article className="card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-xs font-mono font-semibold text-slate-500">
            Claim #{claim.claimId} &middot; {claim.item.referenceCode}
          </p>
          <h3 className="text-lg font-bold text-slate-900">{claim.item.categoryName}</h3>
          <p className="text-sm text-slate-600">
            Found at {claim.item.placeName} on {claim.item.foundDate}
          </p>
        </div>
        <div className="flex flex-wrap gap-2">
          <StatusBadge value={claim.status} label={claimStatusLabel(claim.status)} />
          <StatusBadge value={claim.item.riskLevel} label={riskLabel(claim.item.riskLevel)} />
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm bg-slate-50 border border-slate-200 rounded-xl p-3.5">
        <div>
          <p className="text-xs uppercase tracking-wide text-slate-400">Claimant</p>
          <p className="font-semibold text-slate-900">{claim.claimant.fullName}</p>
          <p className="text-xs text-slate-600">
            {claim.claimant.email}
            {claim.claimant.regNo ? ` · ${claim.claimant.regNo}` : ""}
          </p>
        </div>
        <div>
          <p className="text-xs uppercase tracking-wide text-slate-400">Private description</p>
          <p className="text-slate-800">{claim.item.privateDescription || "None provided"}</p>
        </div>
      </div>

      {claim.comparison && claim.comparison.length > 0 ? (
        <div className="overflow-x-auto rounded-xl border border-slate-200">
          <table className="w-full text-sm text-left">
            <thead className="bg-[#0b1f3a] text-white">
              <tr>
                <th className="px-4 py-2.5 font-semibold">Question</th>
                <th className="px-4 py-2.5 font-semibold">Finder&apos;s answer</th>
                <th className="px-4 py-2.5 font-semibold">Claimant&apos;s answer</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200 bg-white">
              {claim.comparison.map((row, idx) => (
                <tr key={idx}>
                  <td className="px-4 py-2.5 font-medium text-slate-900">{row.questionText}</td>
                  <td className="px-4 py-2.5 text-slate-700">{row.finderAnswer || "—"}</td>
                  <td className="px-4 py-2.5 text-slate-700">{row.claimantAnswer || "—"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="rounded-xl bg-amber-50 border border-amber-200 px-4 py-3 text-sm text-amber-900">
          {isLow
            ? "LOW risk item has no online questions. Ask the claimant to describe a detail (colour, mark, or contents) at the desk before handing over."
            : "No verification questions attached to this claim."}
        </div>
      )}

      {claim.status === "PENDING" && (
        <div className="flex flex-wrap gap-3 pt-1">
          <button
            type="button"
            className="btn-primary"
            onClick={() => onAccept(claim)}
            disabled={busy}
          >
            Accept claim
          </button>
          <button
            type="button"
            className="btn-danger-outline"
            onClick={() => onDecline(claim)}
            disabled={busy}
          >
            Decline claim
          </button>
        </div>
      )}
    </article>
  );
}
