import StatusBadge from "../../components/StatusBadge";
import DeskLabel from "../../components/DeskLabel";
import SafeImage from "../../components/SafeImage";
import { ITEM_NEXT_STEP, itemStatusLabel, riskLabel } from "../../components/statusHelp";

export default function DeskItemCard({ item, desks, busy, onReceive, onCancel, onTransfer }) {
  const canAct = item.status === "PENDING_DROP" || item.status === "OPEN";
  const missingPublicPhoto =
    item.status === "PENDING_DROP" &&
    (item.riskLevel === "LOW" || item.riskLevel === "MEDIUM") &&
    !item.publicPhotoUrl;

  return (
    <article className="card p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <p className="text-xs font-mono font-semibold text-slate-500">{item.referenceCode}</p>
          <h3 className="text-lg font-bold text-slate-900">{item.categoryName}</h3>
          <div className="mt-1 flex flex-wrap gap-2">
            <StatusBadge value={item.status} label={itemStatusLabel(item.status)} />
            <StatusBadge
              value={item.riskLevel}
              label={item.idCard ? "ID card" : riskLabel(item.riskLevel)}
            />
          </div>
        </div>

        <div className="flex gap-2">
          {item.publicPhotoUrl && (
            <div className="w-20 h-20 rounded-xl overflow-hidden border border-slate-200">
              <SafeImage src={item.publicPhotoUrl} alt="Public" className="w-20 h-20 object-cover" />
            </div>
          )}
          {item.privatePhotoUrl && (
            <div className="w-20 h-20 rounded-xl overflow-hidden border border-amber-300">
              <SafeImage src={item.privatePhotoUrl} alt="Private" className="w-20 h-20 object-cover" />
            </div>
          )}
        </div>
      </div>

      <dl className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-x-4 gap-y-2 text-sm">
        <div>
          <dt className="text-xs uppercase tracking-wide text-slate-400">Place</dt>
          <dd className="text-slate-800">{item.placeName}</dd>
        </div>
        <div>
          <dt className="text-xs uppercase tracking-wide text-slate-400">Found date</dt>
          <dd className="text-slate-800">{item.foundDate}</dd>
        </div>
        <div>
          <dt className="text-xs uppercase tracking-wide text-slate-400">Holding desk</dt>
          <dd>
            <DeskLabel name={item.deskName} deskId={item.deskId} desks={desks} />
          </dd>
        </div>
        <div>
          <dt className="text-xs uppercase tracking-wide text-slate-400">Finder</dt>
          <dd className="text-slate-800">
            {item.finderName} ({item.finderEmail})
          </dd>
        </div>
        {item.finderNote && (
          <div className="sm:col-span-2">
            <dt className="text-xs uppercase tracking-wide text-slate-400">Visitor note</dt>
            <dd className="text-slate-800">{item.finderNote}</dd>
          </div>
        )}
        {item.idCardRegNo && (
          <div>
            <dt className="text-xs uppercase tracking-wide text-slate-400">ID card reg. no.</dt>
            <dd className="font-mono font-semibold text-slate-900">{item.idCardRegNo}</dd>
          </div>
        )}
        {item.publicDescription && (
          <div className="sm:col-span-3">
            <dt className="text-xs uppercase tracking-wide text-slate-400">Public description</dt>
            <dd className="text-slate-800">{item.publicDescription}</dd>
          </div>
        )}
        {item.privateDescription && (
          <div className="sm:col-span-3">
            <dt className="text-xs uppercase tracking-wide text-slate-400">Private description</dt>
            <dd className="text-slate-800">{item.privateDescription}</dd>
          </div>
        )}
      </dl>

      {item.answers && item.answers.length > 0 && (
        <div className="border-t border-slate-100 pt-3">
          <p className="text-xs font-bold uppercase tracking-wide text-slate-500 mb-2">
            Finder&apos;s verification answers
          </p>
          <ul className="space-y-1 text-sm">
            {item.answers.map((ans) => (
              <li key={ans.id} className="text-slate-700">
                <span className="font-medium text-slate-900">{ans.questionText}:</span>{" "}
                {ans.answerText}
                {ans.hardToGuess && (
                  <span className="ml-1.5 text-xs font-semibold text-amber-800">(hard)</span>
                )}
              </li>
            ))}
          </ul>
        </div>
      )}

      <div className="rounded-xl bg-slate-50 border border-slate-200 px-3.5 py-2.5 text-xs text-slate-700">
        <span className="font-semibold">Next step:</span> {ITEM_NEXT_STEP[item.status] || ""}
      </div>

      {missingPublicPhoto && (
        <div className="rounded-xl bg-amber-50 border border-amber-200 px-3.5 py-2.5 text-xs text-amber-900">
          Public photo is missing. Cannot receive until the finder uploads it.
        </div>
      )}

      {canAct && (
        <div className="flex flex-wrap gap-3 pt-1">
          {item.status === "PENDING_DROP" && (
            <button
              type="button"
              className="btn-primary"
              onClick={() => onReceive(item)}
              disabled={busy || missingPublicPhoto}
            >
              Receive item
            </button>
          )}
          <button
            type="button"
            className="btn-secondary"
            onClick={() => onTransfer(item)}
            disabled={busy}
          >
            Transfer desk
          </button>
          <button
            type="button"
            className="btn-danger-outline"
            onClick={() => onCancel(item)}
            disabled={busy}
          >
            Cancel item
          </button>
        </div>
      )}
    </article>
  );
}
