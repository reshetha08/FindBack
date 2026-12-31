import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { cancelMyItem, getMyItems } from "../api/itemsApi";
import { getDesks } from "../api/referenceApi";
import { extractApiError } from "../api/client";
import PageBanner from "../components/PageBanner";
import LoadingSpinner from "../components/LoadingSpinner";
import EmptyState from "../components/EmptyState";
import AlertMessage from "../components/AlertMessage";
import ConfirmModal from "../components/ConfirmModal";
import MyItemCard from "../features/items/MyItemCard";
import UploadPhotoModal from "../features/items/UploadPhotoModal";

export default function MyItemsPage() {
  const location = useLocation();
  const [items, setItems] = useState([]);
  const [desks, setDesks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState(location.state?.notice || "");
  const [cancelTarget, setCancelTarget] = useState(null);
  const [uploadTarget, setUploadTarget] = useState(null);
  const [busy, setBusy] = useState(false);

  async function load() {
    setLoading(true);
    setError("");
    try {
      const [myItems, allDesks] = await Promise.all([getMyItems(), getDesks()]);
      setItems(myItems);
      setDesks(allDesks);
    } catch (err) {
      setError(extractApiError(err, "Could not load your items.").message);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function confirmCancel() {
    if (!cancelTarget) return;
    setBusy(true);
    setError("");
    setNotice("");
    try {
      const updated = await cancelMyItem(cancelTarget.id);
      setItems((prev) => prev.map((it) => (it.id === updated.id ? updated : it)));
      setNotice(`Report ${updated.referenceCode} cancelled.`);
      setCancelTarget(null);
    } catch (err) {
      setError(extractApiError(err, "Could not cancel item.").message);
    } finally {
      setBusy(false);
    }
  }

  function handleUploaded(updated) {
    setItems((prev) => prev.map((it) => (it.id === updated.id ? updated : it)));
    setNotice(`Photo saved for ${updated.referenceCode}.`);
    setUploadTarget(null);
  }

  return (
    <div>
      <PageBanner
        title="My reported items"
        subtitle="Track drop-offs, add missing photos while pending, or cancel a report before handing it in."
      />
      <div className="max-w-4xl mx-auto px-4 -mt-10 pb-12 relative space-y-4">
        <AlertMessage type="success" message={notice} />
        <AlertMessage type="error" message={error} />

        <div className="card p-4 sm:p-6">
          {loading && <LoadingSpinner label="Loading your items..." />}
          {!loading && !error && items.length === 0 && (
            <EmptyState
              title="No reported items yet"
              description="Found something on campus? Report it here and drop it off at a campus desk."
              action={
                <Link to="/report" className="btn-primary">
                  Report found item
                </Link>
              }
            />
          )}
          {!loading && items.length > 0 && (
            <div className="space-y-4">
              {items.map((item) => (
                <MyItemCard
                  key={item.id}
                  item={item}
                  desks={desks}
                  busy={busy}
                  onCancel={setCancelTarget}
                  onUploadPhoto={setUploadTarget}
                />
              ))}
            </div>
          )}
        </div>
      </div>

      <ConfirmModal
        open={Boolean(cancelTarget)}
        title="Cancel found item report?"
        message={
          cancelTarget
            ? `Cancel report ${cancelTarget.referenceCode} (${cancelTarget.categoryName})? This cannot be undone.`
            : ""
        }
        confirmLabel="Yes, cancel report"
        confirmVariant="danger"
        busy={busy}
        onConfirm={confirmCancel}
        onCancel={() => setCancelTarget(null)}
      />

      <UploadPhotoModal
        item={uploadTarget}
        onClose={() => setUploadTarget(null)}
        onUploaded={handleUploaded}
      />
    </div>
  );
}
