const JOBS = [
  { name: "pending-drop", title: "Pending drop expiry", desc: "Cancel PENDING_DROP items older than 3 days and email finders." },
  { name: "reminder", title: "Collection reminder", desc: "Email claimants with accepted items older than 7 days." },
  { name: "not-collected", title: "Not collected expiry", desc: "Decline claims older than 14 days and reopen items." },
  { name: "open-expiry", title: "Open item expiry", desc: "Expire OPEN items older than 30 days with no pending claims." },
  { name: "cleanup", title: "Private data cleanup", desc: "Purge private descriptions, photos, and answers 30 days after closing." },
];

export default function JobsPanel({ results, runningJob, onRunJob }) {
  return (
    <section className="card p-5 sm:p-6 space-y-4">
      <div>
        <h2 className="text-lg font-bold text-[#0b1f3a]">Scheduled jobs</h2>
        <p className="text-sm text-slate-600">
          Run any nightly maintenance job immediately.
        </p>
      </div>

      <div className="divide-y divide-slate-200 border border-slate-200 rounded-xl bg-white">
        {JOBS.map((job) => (
          <div key={job.name} className="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div>
              <p className="font-semibold text-slate-900">
                {job.title}{" "}
                <span className="text-xs font-mono text-slate-500">({job.name})</span>
              </p>
              <p className="text-xs text-slate-600 mt-0.5">{job.desc}</p>
            </div>
            <div className="flex items-center gap-3 shrink-0">
              {results[job.name] !== undefined && (
                <span className="text-xs font-semibold text-emerald-800 bg-emerald-50 border border-emerald-200 px-2.5 py-1 rounded-full">
                  processed: {results[job.name]}
                </span>
              )}
              <button
                type="button"
                className="btn-secondary text-sm"
                disabled={runningJob !== null}
                onClick={() => onRunJob(job.name)}
              >
                {runningJob === job.name ? "Running..." : "Run now"}
              </button>
            </div>
          </div>
        ))}
      </div>
    </section>
  );
}
