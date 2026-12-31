import { useState } from "react";
import StatusBadge from "../../components/StatusBadge";
import EmptyState from "../../components/EmptyState";

export default function UserAdminTable({
  users,
  desks,
  roleFilter,
  busy,
  onRoleFilterChange,
  onAssignDesk,
  onToggleStatus,
}) {
  const [drafts, setDrafts] = useState({});

  function getDraft(user) {
    return (
      drafts[user.id] || {
        role: user.role === "DESK_STAFF" ? "DESK_STAFF" : "USER",
        deskId: user.deskId ? String(user.deskId) : "",
      }
    );
  }

  function updateDraft(user, patch) {
    setDrafts((prev) => ({
      ...prev,
      [user.id]: { ...getDraft(user), ...patch },
    }));
  }

  return (
    <section className="card p-5 sm:p-6 space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="text-lg font-bold text-[#0b1f3a]">Users &amp; desk staff</h2>
        <select
          aria-label="Filter users by role"
          className="input-base max-w-xs"
          value={roleFilter}
          onChange={(e) => onRoleFilterChange(e.target.value)}
        >
          <option value="">All roles</option>
          <option value="USER">USER</option>
          <option value="DESK_STAFF">DESK_STAFF</option>
          <option value="COORDINATOR">COORDINATOR</option>
        </select>
      </div>

      {users.length === 0 ? (
        <EmptyState title="No users found" description="No accounts matched the selected role filter." />
      ) : (
        <div className="overflow-x-auto rounded-xl border border-slate-200">
          <table className="w-full text-sm text-left">
            <thead className="bg-[#0b1f3a] text-white">
              <tr>
                <th className="px-4 py-2.5 font-semibold">User</th>
                <th className="px-4 py-2.5 font-semibold">Role / Status</th>
                <th className="px-4 py-2.5 font-semibold">Desk assignment</th>
                <th className="px-4 py-2.5 font-semibold text-right">Account</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-200 bg-white">
              {users.map((u) => {
                const draft = getDraft(u);
                const isCoordinator = u.role === "COORDINATOR";
                return (
                  <tr key={u.id}>
                    <td className="px-4 py-3">
                      <p className="font-semibold text-slate-900">{u.fullName}</p>
                      <p className="text-xs text-slate-600">{u.email}</p>
                      {u.regNo && <p className="text-xs font-mono text-slate-500">{u.regNo}</p>}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex flex-col items-start gap-1">
                        <StatusBadge value={u.role} label={u.role} />
                        <StatusBadge value={u.status} label={u.status} />
                      </div>
                    </td>
                    <td className="px-4 py-3">
                      {isCoordinator ? (
                        <span className="text-xs text-slate-500">Coordinator (not assignable)</span>
                      ) : (
                        <div className="flex flex-wrap items-center gap-2">
                          <select
                            className="input-base text-xs max-w-[140px]"
                            value={draft.role}
                            onChange={(e) =>
                              updateDraft(u, {
                                role: e.target.value,
                                deskId: e.target.value === "USER" ? "" : draft.deskId,
                              })
                            }
                            disabled={busy}
                          >
                            <option value="USER">USER</option>
                            <option value="DESK_STAFF">DESK_STAFF</option>
                          </select>
                          {draft.role === "DESK_STAFF" && (
                            <select
                              className="input-base text-xs max-w-[220px]"
                              value={draft.deskId}
                              onChange={(e) => updateDraft(u, { deskId: e.target.value })}
                              disabled={busy}
                            >
                              <option value="">Select desk</option>
                              {desks.map((d) => (
                                <option key={d.id} value={d.id}>
                                  {d.name}
                                  {d.locationNote ? ` — ${d.locationNote}` : ""}
                                </option>
                              ))}
                            </select>
                          )}
                          <button
                            type="button"
                            className="btn-secondary text-xs"
                            disabled={busy || (draft.role === "DESK_STAFF" && !draft.deskId)}
                            onClick={() => onAssignDesk(u, draft.role, draft.deskId || null)}
                          >
                            Save
                          </button>
                        </div>
                      )}
                    </td>
                    <td className="px-4 py-3 text-right">
                      {!isCoordinator && (
                        <button
                          type="button"
                          className={u.status === "ACTIVE" ? "btn-danger-outline text-xs" : "btn-primary text-xs"}
                          disabled={busy}
                          onClick={() => onToggleStatus(u)}
                        >
                          {u.status === "ACTIVE" ? "Block" : "Unblock"}
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
