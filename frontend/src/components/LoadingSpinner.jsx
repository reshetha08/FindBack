export default function LoadingSpinner({ label = "Loading..." }) {
  return (
    <div className="flex flex-col items-center justify-center py-10 gap-3 text-slate-600" role="status">
      <div className="h-8 w-8 rounded-full border-4 border-slate-200 border-t-teal-700 animate-spin" />
      <p className="text-sm font-medium">{label}</p>
    </div>
  );
}
