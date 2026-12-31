import StatusBadge from "../../components/StatusBadge";
import DeskLabel from "../../components/DeskLabel";
import SafeImage from "../../components/SafeImage";
import { ITEM_NEXT_STEP, itemStatusLabel, riskLabel } from "../../components/statusHelp";

export default function MyItemCard({ item, desks, onCancel, onUploadPhoto, busy }) {
  const needsPublicPhoto =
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

        {(item.publicPhotoUrl || item.privatePhotoUrl) && (
          <div className="w-24 h-20 rounded-xl overflow-hidden shrink-0 border border-slate-200">
            <SafeImage
              src={item.publicPhotoUrl || item.privatePhotoUrl}
              alt={item.categoryName}
              className="w-24 h-20 object-cover"
            />
          </div>
        )}
      </div>

      <dl className="grid grid-cols-1 sm:grid-cols-2 gap-x-4 gap-y-2 text-sm text-slate-600">
        <div>
          <dt className="text-xs uppercase tracking-wide text-slate-400">Place</dt>
          <dd className="text-slate-800">{item.placeName}</dd>
        </div>
        <div>
          <dt className="text-xs uppercase tracking-wide text-slate-400">Found date</dt>
          <dd className="text-slate-800">{item.foundDate}</dd>
        </div>
        <div className="sm:col-span-2">
          <dt className="text-xs uppercase tracking-wide text-slate-400">Hand-in desk</dt>
          <dd>
            <DeskLabel name={item.deskName} deskId={item.deskId} desks={desks} />
          </dd>
        </div>
        {item.publicDescription && (
          <div className="sm:col-span-2">
            <dt className="text-xs uppercase tracking-wide text-slate-400">Public description</dt>
            <dd className="text-slate-800">{item.publicDescription}</dd>
          </div>
        )}
        {item.idCardRegNo && (
          <div>
            <dt className="text-xs uppercase tracking-wide text-slate-400">Owner reg. no.</dt>
            <dd className="text-slate-800 font-mono">{item.idCardRegNo}</dd>
          </div>
        )}
      </dl>

      <div className="rounded-xl bg-slate-50 border border-slate-200 px-3.5 py-2.5 text-xs text-slate-700">
        <span className="font-semibold">Next step:</span> {ITEM_NEXT_STEP[item.status] || ""}
      </div>

      {needsPublicPhoto && (
        <div className="rounded-xl bg-amber-50 border border-amber-200 px-3.5 py-2.5 text-xs text-amber-900">
          Public photo is missing. Upload it before desk staff can receive this item.
        </div>
      )}

      {item.status === "PENDING_DROP" && (
        <div className="flex flex-wrap gap-3 pt-1">
          <button
            type="button"
            className={needsPublicPhoto ? "btn-primary" : "btn-secondary"}
            onClick={() => onUploadPhoto(item)}
            disabled={busy}
          >
            {item.publicPhotoUrl || item.privatePhotoUrl ? "Add / replace photo" : "Upload photo"}
          </button>
          <button
            type="button"
            className="btn-danger-outline"
            onClick={() => onCancel(item)}
            disabled={busy}
          >
            Cancel report
          </button>
        </div>
      )}
    </article>
  );
}
