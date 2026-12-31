export default function AlertMessage({ type = "error", message, fieldErrors }) {
  if (!message && (!fieldErrors || Object.keys(fieldErrors).length === 0)) {
    return null;
  }

  const styles = {
    error: "bg-red-50 border-red-200 text-red-900",
    success: "bg-emerald-50 border-emerald-200 text-emerald-900",
    info: "bg-sky-50 border-sky-200 text-sky-900",
    warning: "bg-amber-50 border-amber-200 text-amber-900",
  };

  const entries = fieldErrors ? Object.entries(fieldErrors) : [];

  return (
    <div
      role={type === "error" ? "alert" : "status"}
      className={`rounded-xl border px-4 py-3 text-sm ${styles[type] || styles.info}`}
    >
      {message && <p className="font-medium">{message}</p>}
      {entries.length > 0 && (
        <ul className="mt-1.5 list-disc list-inside space-y-0.5">
          {entries.map(([field, msg]) => (
            <li key={field}>
              <span className="font-semibold">{field}:</span> {msg}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
