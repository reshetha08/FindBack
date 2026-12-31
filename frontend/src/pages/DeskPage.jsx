import { useEffect, useState } from "react";
import {
  acceptDeskClaim,
  cancelDeskItem,
  declineDeskClaim,
  getDeskClaims,
  getDeskItems,
  lookupHandover,
  receiveDeskItem,
  returnDeskItem,
  transferDeskItem,
} from "../api/deskApi";
import { getCategories, getDesks, getPlaces } from "../api/referenceApi";
import { extractApiError } from "../api/client";
import { useAuth } from "../auth/AuthContext";
import PageBanner from "../components/PageBanner";
import LoadingSpinner from "../components/LoadingSpinner";
import EmptyState from "../components/EmptyState";
import AlertMessage from "../components/AlertMessage";
import ConfirmModal from "../components/ConfirmModal";
import DeskLabel from "../components/DeskLabel";
import DeskItemCard from "../features/desk/DeskItemCard";
import DeskCancelModal from "../features/desk/DeskCancelModal";
import DeskTransferModal from "../features/desk/DeskTransferModal";
import DeskClaimCard from "../features/desk/DeskClaimCard";
import DeskDeclineModal from "../features/desk/DeskDeclineModal";
import HandoverCard from "../features/desk/HandoverCard";
import ReportItemForm from "../features/items/ReportItemForm";

const TABS = [
  { id: "items", label: "Desk items" },
  { id: "claims", label: "Claims queue" },
  { id: "handover", label: "Handover" },
  { id: "visitor", label: "Post for visitor" },
];

export default function DeskPage() {
  const { user } = useAuth();
  const [tab, setTab] = useState("items");
  const [desks, setDesks] = useState([]);
  const [categories, setCategories] = useState([]);
  const [places, setPlaces] = useState([]);

  const [itemStatus, setItemStatus] = useState("");
  const [items, setItems] = useState([]);
  const [itemsLoading, setItemsLoading] = useState(false);

  const [claimsPage, setClaimsPage] = useState(0);
  const [claimsData, setClaimsData] = useState({ content: [], page: 0, totalPages: 0, totalElements: 0 });
  const [claimsLoading, setClaimsLoading] = useState(false);

  const [regNo, setRegNo] = useState("");
  const [handoverList, setHandoverList] = useState([]);
  const [handoverSearched, setHandoverSearched] = useState(false);
  const [handoverLoading, setHandoverLoading] = useState(false);

  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);

  const [cancelTarget, setCancelTarget] = useState(null);
  const [transferTarget, setTransferTarget] = useState(null);
  const [acceptTarget, setAcceptTarget] = useState(null);
  const [declineTarget, setDeclineTarget] = useState(null);

  useEffect(() => {
    Promise.all([getCategories(), getPlaces(), getDesks()])
      .then(([cats, pls, dks]) => {
        setCategories(cats);
        setPlaces(pls);
        setDesks(dks);
      })
      .catch(() => {});
  }, []);

  async function loadItems(statusFilter = itemStatus) {
    setItemsLoading(true);
    setError("");
    try {
      const data = await getDeskItems(statusFilter || undefined);
      setItems(data);
    } catch (err) {
      setError(extractApiError(err, "Could not load desk items.").message);
    } finally {
      setItemsLoading(false);
    }
  }

  async function loadClaims(page = claimsPage) {
    setClaimsLoading(true);
    setError("");
    try {
      const data = await getDeskClaims("PENDING", page, 20);
      setClaimsData(data);
    } catch (err) {
      setError(extractApiError(err, "Could not load pending claims.").message);
    } finally {
      setClaimsLoading(false);
    }
  }

  useEffect(() => {
    if (tab === "items") loadItems(itemStatus);
    if (tab === "claims") loadClaims(claimsPage);
  }, [tab, itemStatus, claimsPage]);

  async function handleReceive(item) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      const updated = await receiveDeskItem(item.id);
      setNotice(`Item ${updated.referenceCode} received and is now OPEN.`);
      await loadItems(itemStatus);
    } catch (err) {
      setError(extractApiError(err, "Could not receive item.").message);
    } finally {
      setBusy(false);
    }
  }

  async function handleCancelItem(itemId, reason) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      const updated = await cancelDeskItem(itemId, reason);
      setNotice(`Item ${updated.referenceCode} cancelled.`);
      setCancelTarget(null);
      await loadItems(itemStatus);
    } catch (err) {
      setError(extractApiError(err, "Could not cancel item.").message);
    } finally {
      setBusy(false);
    }
  }

  async function handleTransferItem(itemId, targetDeskId, reason) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      const updated = await transferDeskItem(itemId, targetDeskId, reason);
      setNotice(`Item ${updated.referenceCode} transferred to ${updated.deskName}.`);
      setTransferTarget(null);
      await loadItems(itemStatus);
    } catch (err) {
      setError(extractApiError(err, "Could not transfer item.").message);
    } finally {
      setBusy(false);
    }
  }

  async function confirmAcceptClaim() {
    if (!acceptTarget) return;
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await acceptDeskClaim(acceptTarget.claimId);
      setNotice(`Claim #${acceptTarget.claimId} accepted. The claimant has been emailed.`);
      setAcceptTarget(null);
      await loadClaims(claimsPage);
    } catch (err) {
      setError(extractApiError(err, "Could not accept claim.").message);
    } finally {
      setBusy(false);
    }
  }

  async function handleDeclineClaim(claimId, reason) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await declineDeskClaim(claimId, reason);
      setNotice(`Claim #${claimId} declined. The item stays OPEN.`);
      setDeclineTarget(null);
      await loadClaims(claimsPage);
    } catch (err) {
      setError(extractApiError(err, "Could not decline claim.").message);
    } finally {
      setBusy(false);
    }
  }

  async function handleHandoverSearch(e) {
    e.preventDefault();
    if (!regNo.trim()) {
      setError("Enter the claimant's registration number.");
      return;
    }
    setHandoverLoading(true);
    setError("");
    setNotice("");
    try {
      const data = await lookupHandover(regNo.trim());
      setHandoverList(data);
      setHandoverSearched(true);
    } catch (err) {
      setError(extractApiError(err, "Could not search handover items.").message);
    } finally {
      setHandoverLoading(false);
    }
  }

  async function handleReturnItem(itemId, payload) {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      const updated = await returnDeskItem(itemId, payload);
      setNotice(`Item ${updated.referenceCode} marked RETURNED.`);
      setHandoverList((prev) => prev.filter((e) => e.item.id !== itemId));
    } catch (err) {
      setError(extractApiError(err, "Could not mark item returned.").message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div>
      <PageBanner
        title="Desk staff workspace"
        subtitle={
          user?.deskName
            ? `Managing items, claims, and handovers for ${user.deskName}.`
            : "Manage items, claims, and handovers for your assigned desk."
        }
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
          {user?.deskName && (
            <div className="ml-auto hidden md:flex items-center px-3 text-xs text-slate-600">
              <DeskLabel name={user.deskName} deskId={user.deskId} desks={desks} />
            </div>
          )}
        </div>

        <AlertMessage type="success" message={notice} />
        <AlertMessage type="error" message={error} />

        {tab === "items" && (
          <section className="card p-5 sm:p-6 space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <h2 className="text-lg font-bold text-[#0b1f3a]">Items at your desk</h2>
              <select
                aria-label="Filter by status"
                className="input-base max-w-xs"
                value={itemStatus}
                onChange={(e) => setItemStatus(e.target.value)}
              >
                <option value="">All statuses</option>
                <option value="PENDING_DROP">Pending drop-off</option>
                <option value="OPEN">Open</option>
                <option value="CLAIM_ACCEPTED">Claim accepted</option>
                <option value="RETURNED">Returned</option>
                <option value="CANCELLED">Cancelled</option>
                <option value="EXPIRED">Expired</option>
              </select>
            </div>

            {itemsLoading && <LoadingSpinner label="Loading desk items..." />}
            {!itemsLoading && items.length === 0 && (
              <EmptyState
                title="No items in this view"
                description="Items handed in to your desk will appear here."
              />
            )}
            {!itemsLoading && items.length > 0 && (
              <div className="space-y-4">
                {items.map((item) => (
                  <DeskItemCard
                    key={item.id}
                    item={item}
                    desks={desks}
                    busy={busy}
                    onReceive={handleReceive}
                    onCancel={setCancelTarget}
                    onTransfer={setTransferTarget}
                  />
                ))}
              </div>
            )}
          </section>
        )}

        {tab === "claims" && (
          <section className="card p-5 sm:p-6 space-y-5">
            <h2 className="text-lg font-bold text-[#0b1f3a]">
              Pending claims ({claimsData.totalElements})
            </h2>

            {claimsLoading && <LoadingSpinner label="Loading pending claims..." />}
            {!claimsLoading && claimsData.content.length === 0 && (
              <EmptyState
                title="No pending claims"
                description="All claims for your desk have been reviewed."
              />
            )}
            {!claimsLoading && claimsData.content.length > 0 && (
              <div className="space-y-4">
                {claimsData.content.map((claim) => (
                  <DeskClaimCard
                    key={claim.claimId}
                    claim={claim}
                    busy={busy}
                    onAccept={setAcceptTarget}
                    onDecline={setDeclineTarget}
                  />
                ))}

                {claimsData.totalPages > 1 && (
                  <div className="flex items-center justify-center gap-3 pt-2">
                    <button
                      type="button"
                      className="btn-ghost"
                      disabled={claimsPage <= 0}
                      onClick={() => setClaimsPage((p) => p - 1)}
                    >
                      Previous
                    </button>
                    <span className="text-sm font-medium text-slate-700">
                      Page {claimsData.page + 1} of {claimsData.totalPages}
                    </span>
                    <button
                      type="button"
                      className="btn-ghost"
                      disabled={claimsData.page + 1 >= claimsData.totalPages}
                      onClick={() => setClaimsPage((p) => p + 1)}
                    >
                      Next
                    </button>
                  </div>
                )}
              </div>
            )}
          </section>
        )}

        {tab === "handover" && (
          <section className="card p-5 sm:p-6 space-y-5">
            <div>
              <h2 className="text-lg font-bold text-[#0b1f3a]">Handover lookup</h2>
              <p className="text-sm text-slate-600">
                Enter the claimant&apos;s exact registration number to verify their college ID card and mark the item returned.
              </p>
            </div>

            <form onSubmit={handleHandoverSearch} className="flex flex-col sm:flex-row gap-3">
              <input
                type="text"
                className="input-base sm:max-w-sm"
                placeholder="Registration number (e.g. 23CSE002)"
                value={regNo}
                onChange={(e) => setRegNo(e.target.value)}
                disabled={handoverLoading}
              />
              <button type="submit" className="btn-primary" disabled={handoverLoading}>
                {handoverLoading ? "Searching..." : "Look up"}
              </button>
            </form>

            {handoverLoading && <LoadingSpinner label="Searching accepted claims..." />}
            {!handoverLoading && handoverSearched && handoverList.length === 0 && (
              <EmptyState
                title="No items waiting for handover"
                description="No accepted claim at your desk matched that registration number."
              />
            )}
            {!handoverLoading && handoverList.length > 0 && (
              <div className="space-y-4">
                {handoverList.map((entry) => (
                  <HandoverCard
                    key={entry.claimId}
                    entry={entry}
                    busy={busy}
                    onReturn={handleReturnItem}
                  />
                ))}
              </div>
            )}
          </section>
        )}

        {tab === "visitor" && (
          <section className="card p-5 sm:p-8 space-y-4">
            <div>
              <h2 className="text-lg font-bold text-[#0b1f3a]">Post on behalf of a visitor</h2>
              <p className="text-sm text-slate-600">
                Use this when a parent or guest without an account hands an item to your desk.
              </p>
            </div>
            <ReportItemForm
              categories={categories}
              places={places}
              desks={desks}
              visitorMode
              fixedDeskId={user?.deskId}
              onSuccess={(item) => {
                setTab("items");
                setItemStatus("PENDING_DROP");
                setNotice(`Visitor item ${item.referenceCode} created. Click Receive once ready.`);
                loadItems("PENDING_DROP");
              }}
            />
          </section>
        )}
      </div>

      <DeskCancelModal
        item={cancelTarget}
        busy={busy}
        onConfirm={handleCancelItem}
        onCancel={() => setCancelTarget(null)}
      />

      <DeskTransferModal
        item={transferTarget}
        desks={desks}
        busy={busy}
        onConfirm={handleTransferItem}
        onCancel={() => setTransferTarget(null)}
      />

      <ConfirmModal
        open={Boolean(acceptTarget)}
        title="Accept this claim?"
        message={
          acceptTarget
            ? `Accept claim #${acceptTarget.claimId} from ${acceptTarget.claimant.fullName} for ${acceptTarget.item.referenceCode}? All other pending claims on this item will be marked NOT_SELECTED and the claimant will be emailed.`
            : ""
        }
        confirmLabel="Yes, accept claim"
        confirmVariant="primary"
        busy={busy}
        onConfirm={confirmAcceptClaim}
        onCancel={() => setAcceptTarget(null)}
      />

      <DeskDeclineModal
        claim={declineTarget}
        busy={busy}
        onConfirm={handleDeclineClaim}
        onCancel={() => setDeclineTarget(null)}
      />
    </div>
  );
}
