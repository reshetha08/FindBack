import StatusBadge from "../../components/StatusBadge";
import EmptyState from "../../components/EmptyState";

export default function DeskAdminTable({ desks, onCreate, onEdit }) {
  return (
    <section className="card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-lg font-bold text-[#0b1f3a]">Campus desks</h2>
          <p className="text-xs text-slate-500">
            Note: the backend currently returns active desks only via GET /desks.
          </p>
        </div>
        <button type="button" className="btn-primary" onClick={onCreate}>
          + Create desk
        </button>
      </div>

      {desks.length === 0 ? (
        <EmptyState title="No active desks" description="Create a campus desk to get started." />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-slate-200">
          <table className="w-full text-sm text-left">
            <thead className="bg-[#0b1f3a] text-white">
              <tr>
                <th className="px-4 py-2.5 font-semibold">Name</th>
                <th className="px-4 py-2.5 font-semibold">Location note</th>
                <th className="px-4 py-2.5 font-semibold">Status</th>
                <th className="px-4 py-2.5 font-semibold text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200 bg-white">
              {desks.map((d) => (
                <tr key={d.id}>
                  <td className="px-4 py-3 font-semibold text-slate-900">{d.name}</td>
                  <td className="px-4 py-3 text-slate-600">{d.locationNote || "—"}</td>
                  <td className="px-4 py-3">
                    <StatusBadge
                      value={d.active ? "ACTIVE" : "BLOCKED"}
                      label={d.active ? "Active" : "Inactive"}
                    />
                  </td>
                  <td className="px-4 py-3 text-right">
                    <button type="button" className="btn-ghost text-sm" onClick={() => onEdit(d)}>
                      Edit
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
