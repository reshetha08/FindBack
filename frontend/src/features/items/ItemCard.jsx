import { Link } from "react-router-dom";
import SafeImage from "../../components/SafeImage";
import StatusBadge from "../../components/StatusBadge";
import DeskLabel from "../../components/DeskLabel";
import { riskLabel } from "../../components/statusHelp";

export default function ItemCard({ item, desks }) {
  const isHigh = item.riskLevel === "HIGH";

  return (
    <Link
      to={`/items/${item.id}`}
      className="card overflow-hidden flex flex-col hover:shadow-lg transition-shadow focus-visible:outline-none focus-visible:ring-3 focus-visible:ring-teal-700/40"
    >
      {isHigh ? (
        <div className="h-44 bg-[#0b1f3a] text-white flex flex-col items-center justify-center px-4 text-center">
          <svg
            className="w-10 h-10 text-[#fbbf24] mb-2"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            aria-hidden="true"
          >
            <rect x="4" y="11" width="16" height="10" rx="2" />
            <path d="M8 11V7a4 4 0 0 1 8 0v4" />
          </svg>
          <span className="text-sm font-semibold">Photo hidden for safety</span>
          <span className="text-xs text-slate-300 mt-0.5">Verify ownership with private questions</span>
        </div>
      ) : (
        <SafeImage src={item.publicPhotoUrl} alt={item.categoryName} className="w-full h-44 object-cover" />
      )}

      <div className="p-4 flex-1 flex flex-col gap-2">
        <div className="flex items-start justify-between gap-2">
          <h3 className="text-base font-bold text-slate-900">{item.categoryName}</h3>
          <StatusBadge value={item.riskLevel} label={riskLabel(item.riskLevel)} />
        </div>

        <p className="text-sm text-slate-600 line-clamp-2 flex-1">
          {item.description || "No public description provided."}
        </p>

        <div className="pt-2 mt-1 border-t border-slate-100 text-xs text-slate-600 space-y-1">
          <p>
            <span className="font-semibold text-slate-700">Found:</span> {item.placeName} &middot; {item.foundDate}
          </p>
          <p>
            <span className="font-semibold text-slate-700">Desk:</span>{" "}
            <DeskLabel name={item.deskName} deskId={item.deskId} desks={desks} />
          </p>
        </div>
      </div>
    </Link>
  );
}
