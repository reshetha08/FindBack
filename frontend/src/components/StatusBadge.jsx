const STATUS_STYLES = {
  PENDING_DROP: "bg-amber-100 text-amber-900 border-amber-200",
  OPEN: "bg-teal-100 text-teal-900 border-teal-200",
  CLAIM_ACCEPTED: "bg-sky-100 text-sky-900 border-sky-200",
  RETURNED: "bg-emerald-100 text-emerald-900 border-emerald-200",
  CANCELLED: "bg-slate-200 text-slate-700 border-slate-300",
  EXPIRED: "bg-slate-200 text-slate-700 border-slate-300",
  PENDING: "bg-amber-100 text-amber-900 border-amber-200",
  ACCEPTED: "bg-emerald-100 text-emerald-900 border-emerald-200",
  DECLINED: "bg-red-100 text-red-900 border-red-200",
  NOT_SELECTED: "bg-slate-200 text-slate-700 border-slate-300",
  WITHDRAWN: "bg-slate-200 text-slate-700 border-slate-300",
  LOW: "bg-emerald-50 text-emerald-800 border-emerald-200",
  MEDIUM: "bg-amber-50 text-amber-800 border-amber-200",
  HIGH: "bg-rose-50 text-rose-800 border-rose-200",
  ACTIVE: "bg-emerald-100 text-emerald-900 border-emerald-200",
  BLOCKED: "bg-red-100 text-red-900 border-red-200",
};

export default function StatusBadge({ value, label }) {
  const style = STATUS_STYLES[value] || "bg-slate-100 text-slate-700 border-slate-200";
  return (
    <span className={`inline-flex items-center px-2.5 py-1 rounded-full text-xs font-semibold border ${style}`}>
      {label || value}
    </span>
  );
}
