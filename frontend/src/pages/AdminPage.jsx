import { useEffect, useState } from "react";
import {
  assignDesk,
  createDesk,
  listUsers,
  runJob,
  updateDesk,
  updateUserStatus,
} from "../api/adminApi";
import { getDesks } from "../api/referenceApi";
import { extractApiError } from "../api/client";
import PageBanner from "../components/PageBanner";
import LoadingSpinner from "../components/LoadingSpinner";
import AlertMessage from "../components/AlertMessage";
import ConfirmModal from "../components/ConfirmModal";
import DeskAdminTable from "../features/admin/DeskAdminTable";
import DeskFormModal from "../features/admin/DeskFormModal";
import AddDeskStaffForm from "../features/admin/AddDeskStaffForm";
import UserAdminTable from "../features/admin/UserAdminTable";
import JobsPanel from "../features/admin/JobsPanel";

const TABS = [
  { id: "desks", label: "Desks" },
  { id: "users", label: "Users" },
  { id: "jobs", label: "Jobs" },
];

export default function AdminPage() {
  const [tab, setTab] = useState("desks");
  const [desks, setDesks] = useState([]);
  const [users, setUsers] = useState([]);
  const [roleFilter, setRoleFilter] = useState("");
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);

  const [deskModalOpen, setDeskModalOpen] = useState(false);
  const [editingDesk, setEditingDesk] = useState(null);
  const [blockTarget, setBlockTarget] = useState(null);

  const [jobResults, setJobResults] = useState({});
  const [runningJob, setRunningJob] = useState(null);

  async function loadDesks() {
    const data = await getDesks();
    setDesks(data);
  }

  async function loadUsers(role = roleFilter) {
    const data = await listUsers(role || undefined);
    setUsers(data);
  }

  useEffect(() => {
    setLoading(true);
    setError("");
    Promise.all([loadDesks(), loadUsers(roleFilter)])
      .catch((err) => setError(extractApiError(err, "Failed to load admin data.").message))
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    if (tab !== "users") return;
    setError("");
    loadUsers(roleFilter).catch((err) =>
      setError(extractApiError(err, "Failed to load users.").message)
    );
  }, [roleFilter, tab]);

  async function handleSaveDesk(payload, deskId) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      if (deskId) {
        await updateDesk(deskId, payload);
        setNotice("Desk updated.");
      } else {
        await createDesk(payload);
        setNotice("Desk created.");
      }
      setDeskModalOpen(false);
      setEditingDesk(null);
      await loadDesks();
    } catch (err) {
      setError(extractApiError(err, "Could not save desk.").message);
    } finally {
      setBusy(false);
    }
  }

  async function handleAssignDesk(user, role, deskId) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await assignDesk(user.id, role, deskId);
      setNotice(`Updated desk assignment for ${user.fullName}.`);
      await loadUsers(roleFilter);
    } catch (err) {
      setError(extractApiError(err, "Could not update desk assignment.").message);
    } finally {
      setBusy(false);
    }
  }

  async function handleToggleStatus(user) {
    if (user.status === "ACTIVE") {
      setBlockTarget(user);
      return;
    }
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await updateUserStatus(user.id, "ACTIVE");
      setNotice(`Unblocked ${user.fullName}.`);
      await loadUsers(roleFilter);
    } catch (err) {
      setError(extractApiError(err, "Could not unblock user.").message);
    } finally {
      setBusy(false);
    }
  }

  async function confirmBlock() {
    if (!blockTarget) return;
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await updateUserStatus(blockTarget.id, "BLOCKED");
      setNotice(`Blocked ${blockTarget.fullName}.`);
      setBlockTarget(null);
      await loadUsers(roleFilter);
    } catch (err) {
      setError(extractApiError(err, "Could not block user.").message);
    } finally {
      setBusy(false);
    }
  }

  async function handleRunJob(name) {
    setRunningJob(name);
    setError("");
    setNotice("");
    try {
      const res = await runJob(name);
      setJobResults((prev) => ({ ...prev, [name]: res.processed }));
      setNotice(`Job "${name}" finished (processed: ${res.processed}).`);
    } catch (err) {
      setError(extractApiError(err, `Job "${name}" failed.`).message);
    } finally {
      setRunningJob(null);
    }
  }

  return (
    <div>
      <PageBanner
        title="Coordinator admin"
        subtitle="Manage campus desks, assign desk staff, block abusive accounts, and run maintenance jobs."
      />

      <div className="max-w-6xl mx-auto px-4 sm:px-6 -mt-10 pb-12 relative space-y-5">
        <div className="card p-2 flex flex-wrap gap-2">
          {TABS.map((t) => (
            <button
              key={t.id}
              type="button"
              onClick={() => {
                setTab(t.id);
                setError("");
                setNotice("");
              }}
              className={tab === t.id ? "btn-secondary" : "btn-ghost"}
            >
              {t.label}
            </button>
          ))}
        </div>

        <AlertMessage type="success" message={notice} />
        <AlertMessage type="error" message={error} />

        {loading && (
          <div className="card">
            <LoadingSpinner label="Loading admin workspace..." />
          </div>
        )}

        {!loading && tab === "desks" && (
          <DeskAdminTable
            desks={desks}
            onCreate={() => {
              setEditingDesk(null);
              setDeskModalOpen(true);
            }}
            onEdit={(desk) => {
              setEditingDesk(desk);
              setDeskModalOpen(true);
            }}
          />
        )}

        {!loading && tab === "users" && (
          <div className="space-y-5">
            <AddDeskStaffForm
              desks={desks}
              onCreated={async (created) => {
                setError("");
                setNotice(`Created desk staff account for ${created.fullName} (${created.email}).`);
                await loadUsers(roleFilter);
              }}
            />
            <UserAdminTable
              users={users}
              desks={desks}
              roleFilter={roleFilter}
              busy={busy}
              onRoleFilterChange={setRoleFilter}
              onAssignDesk={handleAssignDesk}
              onToggleStatus={handleToggleStatus}
            />
          </div>
        )}

        {!loading && tab === "jobs" && (
          <JobsPanel results={jobResults} runningJob={runningJob} onRunJob={handleRunJob} />
        )}
      </div>

      <DeskFormModal
        open={deskModalOpen}
        desk={editingDesk}
        busy={busy}
        onSave={handleSaveDesk}
        onCancel={() => {
          setDeskModalOpen(false);
          setEditingDesk(null);
        }}
      />

      <ConfirmModal
        open={Boolean(blockTarget)}
        title="Block this user?"
        message={
          blockTarget
            ? `Block ${blockTarget.fullName} (${blockTarget.email})? They will immediately lose access to Findback.`
            : ""
        }
        confirmLabel="Yes, block user"
        confirmVariant="danger"
        busy={busy}
        onConfirm={confirmBlock}
        onCancel={() => setBlockTarget(null)}
      />
    </div>
  );
}
