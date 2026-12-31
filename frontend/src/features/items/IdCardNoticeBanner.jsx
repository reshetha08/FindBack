import DeskLabel from "../../components/DeskLabel";

export default function IdCardNoticeBanner({ notices, desks }) {
  if (!notices || notices.length === 0) return null;

  return (
    <div
      role="status"
      className="rounded-2xl border-2 border-amber-400 bg-amber-50 p-4 sm:p-5 shadow-sm"
    >
      <h2 className="text-base font-bold text-amber-950">Your ID card was found</h2>
      <p className="text-sm text-amber-900 mt-1">
        Visit the desk below with proof of identity to collect it. ID cards are not claimed online.
      </p>
      <ul className="mt-3 space-y-1.5 text-sm text-amber-950">
        {notices.map((n, idx) => (
          <li key={`${n.deskName}-${n.foundDate}-${idx}`} className="flex flex-wrap gap-x-2">
            <span className="font-semibold">Desk:</span>
            <DeskLabel name={n.deskName} desks={desks} />
            <span className="text-amber-800">&middot; Found on {n.foundDate}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}
