import { useState } from "react";
import { uploadItemPhoto } from "../../api/itemsApi";
import { extractApiError } from "../../api/client";
import PhotoUploadField, { validatePhotoFile } from "./PhotoUploadField";
import AlertMessage from "../../components/AlertMessage";

export default function UploadPhotoModal({ item, onClose, onUploaded }) {
  const [publicFile, setPublicFile] = useState(null);
  const [privateFile, setPrivateFile] = useState(null);
  const [publicErr, setPublicErr] = useState("");
  const [privateErr, setPrivateErr] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState({ message: "", fieldErrors: {} });

  if (!item) return null;

  const allowPublic = item.riskLevel === "LOW" || item.riskLevel === "MEDIUM";

  async function handleSubmit(e) {
    e.preventDefault();
    setError({ message: "", fieldErrors: {} });

    const pErr = publicFile ? validatePhotoFile(publicFile) : "";
    const prErr = privateFile ? validatePhotoFile(privateFile) : "";
    setPublicErr(pErr || "");
    setPrivateErr(prErr || "");
    if (pErr || prErr) return;

    if (!publicFile && !privateFile) {
      setError({ message: "Choose at least one photo to upload.", fieldErrors: {} });
      return;
    }

    setSubmitting(true);
    try {
      let updated = item;
      if (publicFile) {
        updated = await uploadItemPhoto(item.id, "PUBLIC", publicFile);
      }
      if (privateFile) {
        updated = await uploadItemPhoto(item.id, "PRIVATE", privateFile);
      }
      onUploaded(updated);
    } catch (err) {
      setError(extractApiError(err, "Photo upload failed."));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"
      role="dialog"
      aria-modal="true"
    >
      <div className="card max-w-lg w-full p-6">
        <h3 className="text-lg font-bold text-slate-900">Upload photos ({item.referenceCode})</h3>
        <p className="mt-1 text-sm text-slate-600">
          JPEG, PNG, or WebP, max 5 MB each.
        </p>

        <form onSubmit={handleSubmit} className="mt-4 space-y-4">
          <AlertMessage type="error" message={error.message} fieldErrors={error.fieldErrors} />

          {allowPublic && (
            <PhotoUploadField
              id="modal-public-photo"
              label="Public photo"
              required={!item.publicPhotoUrl}
              hint={
                item.riskLevel === "MEDIUM"
                  ? "Hide the identifying part (serial number, stickers, marks)."
                  : "Clearly show the item so the owner can recognize it."
              }
              file={publicFile}
              error={publicErr}
              disabled={submitting}
              onChange={(f) => {
                setPublicFile(f);
                setPublicErr(validatePhotoFile(f) || "");
              }}
            />
          )}

          <PhotoUploadField
            id="modal-private-photo"
            label="Private photo (staff only)"
            hint="Optional photo showing identifying details for desk staff verification."
            file={privateFile}
            error={privateErr}
            disabled={submitting}
            onChange={(f) => {
              setPrivateFile(f);
              setPrivateErr(validatePhotoFile(f) || "");
            }}
          />

          <div className="flex flex-col-reverse sm:flex-row sm:justify-end gap-3 pt-2">
            <button type="button" className="btn-ghost" onClick={onClose} disabled={submitting}>
              Cancel
            </button>
            <button type="submit" className="btn-primary" disabled={submitting}>
              {submitting ? "Uploading..." : "Upload"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
