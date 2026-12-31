import { useEffect, useState } from "react";
import { createItem, uploadItemPhoto } from "../../api/itemsApi";
import { extractApiError } from "../../api/client";
import PhotoUploadField, { validatePhotoFile } from "./PhotoUploadField";
import AlertMessage from "../../components/AlertMessage";
import StatusBadge from "../../components/StatusBadge";
import { riskLabel } from "../../components/statusHelp";

function getTodayLocal() {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, "0");
  const d = String(now.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

export default function ReportItemForm({
  categories,
  places,
  desks,
  visitorMode = false,
  fixedDeskId = null,
  onSuccess,
}) {
  const today = getTodayLocal();
  const [categoryId, setCategoryId] = useState("");
  const [placeId, setPlaceId] = useState("");
  const [deskId, setDeskId] = useState(fixedDeskId ? String(fixedDeskId) : "");
  const [foundDate, setFoundDate] = useState(today);
  const [publicDescription, setPublicDescription] = useState("");
  const [privateDescription, setPrivateDescription] = useState("");
  const [idCardRegNo, setIdCardRegNo] = useState("");
  const [finderNote, setFinderNote] = useState("");
  const [answers, setAnswers] = useState([]);
  const [publicFile, setPublicFile] = useState(null);
  const [privateFile, setPrivateFile] = useState(null);
  const [publicFileError, setPublicFileError] = useState("");
  const [privateFileError, setPrivateFileError] = useState("");

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState({ message: "", fieldErrors: {} });
  const [createdItem, setCreatedItem] = useState(null);
  const [publicUploaded, setPublicUploaded] = useState(false);
  const [privateUploaded, setPrivateUploaded] = useState(false);
  const [uploadError, setUploadError] = useState("");

  useEffect(() => {
    if (fixedDeskId) {
      setDeskId(String(fixedDeskId));
    }
  }, [fixedDeskId]);

  const selectedCategory = categories.find((c) => String(c.id) === String(categoryId)) || null;
  const isIdCard = Boolean(selectedCategory?.idCard);
  const isHigh = selectedCategory?.riskLevel === "HIGH";
  const isMedium = selectedCategory?.riskLevel === "MEDIUM";
  const isLow = selectedCategory?.riskLevel === "LOW";
  const requiresPublicPhoto = Boolean(selectedCategory?.requiresPublicPhoto);
  const minQuestions = selectedCategory?.minQuestions || 0;

  function handleCategoryChange(newId) {
    setCategoryId(newId);
    const cat = categories.find((c) => String(c.id) === String(newId));
    if (!cat || cat.idCard || cat.minQuestions === 0) {
      setAnswers([]);
    } else {
      const templates = cat.questionTemplates || [];
      const initial = [];
      for (let i = 0; i < cat.minQuestions; i += 1) {
        if (templates[i]) {
          initial.push({
            mode: "template",
            templateId: String(templates[i].id),
            customQuestionText: "",
            hardToGuess: templates[i].hardToGuess,
            answerText: "",
          });
        } else {
          initial.push({
            mode: "custom",
            templateId: "",
            customQuestionText: "",
            hardToGuess: false,
            answerText: "",
          });
        }
      }
      setAnswers(initial);
    }
    if (cat && !cat.requiresPublicPhoto) {
      setPublicFile(null);
      setPublicFileError("");
    }
    if (cat?.riskLevel === "HIGH") {
      setPublicDescription("");
    }
  }

  function updateAnswer(index, patch) {
    setAnswers((prev) =>
      prev.map((row, i) => {
        if (i !== index) return row;
        const next = { ...row, ...patch };
        if (patch.templateId !== undefined && selectedCategory) {
          const tpl = (selectedCategory.questionTemplates || []).find(
            (t) => String(t.id) === String(patch.templateId)
          );
          if (tpl) {
            next.hardToGuess = tpl.hardToGuess;
          }
        }
        return next;
      })
    );
  }

  function addAnswerRow() {
    setAnswers((prev) => [
      ...prev,
      { mode: "custom", templateId: "", customQuestionText: "", hardToGuess: false, answerText: "" },
    ]);
  }

  function removeAnswerRow(index) {
    setAnswers((prev) => prev.filter((_, i) => i !== index));
  }

  async function runPhotoUploads(item) {
    setUploadError("");
    let pubDone = publicUploaded;
    let privDone = privateUploaded;

    try {
      if (requiresPublicPhoto && publicFile && !pubDone) {
        await uploadItemPhoto(item.id, "PUBLIC", publicFile);
        pubDone = true;
        setPublicUploaded(true);
      }
      if (privateFile && !privDone) {
        await uploadItemPhoto(item.id, "PRIVATE", privateFile);
        privDone = true;
        setPrivateUploaded(true);
      }
      if (onSuccess) {
        onSuccess(item);
      }
    } catch (err) {
      const apiErr = extractApiError(err, "Photo upload failed.");
      setUploadError(
        `Item ${item.referenceCode} was created, but photo upload failed: ${apiErr.message} Retry below without creating a duplicate.`
      );
    }
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError({ message: "", fieldErrors: {} });

    if (!selectedCategory) {
      setError({ message: "Select a category.", fieldErrors: {} });
      return;
    }
    if (foundDate > today) {
      setError({ message: "Found date cannot be in the future.", fieldErrors: {} });
      return;
    }

    const pErr = publicFile ? validatePhotoFile(publicFile) : "";
    const prErr = privateFile ? validatePhotoFile(privateFile) : "";
    setPublicFileError(pErr || "");
    setPrivateFileError(prErr || "");
    if (pErr || prErr) return;

    if (requiresPublicPhoto && !publicFile) {
      setPublicFileError("A public photo is required for this category.");
      return;
    }

    if (isIdCard && !idCardRegNo.trim()) {
      setError({ message: "Owner registration number is required for ID cards.", fieldErrors: {} });
      return;
    }

    let formattedAnswers = [];
    if (!isIdCard && minQuestions > 0) {
      if (answers.length < minQuestions) {
        setError({
          message: `${selectedCategory.name} requires at least ${minQuestions} verification questions.`,
          fieldErrors: {},
        });
        return;
      }

      let hardCount = 0;
      for (let i = 0; i < answers.length; i += 1) {
        const row = answers[i];
        if (!row.answerText.trim()) {
          setError({ message: `Answer #${i + 1} cannot be blank.`, fieldErrors: {} });
          return;
        }
        if (row.mode === "template") {
          if (!row.templateId) {
            setError({ message: `Choose a question template for question #${i + 1}.`, fieldErrors: {} });
            return;
          }
          const tpl = (selectedCategory.questionTemplates || []).find(
            (t) => String(t.id) === String(row.templateId)
          );
          if (tpl?.hardToGuess) hardCount += 1;
          formattedAnswers.push({
            templateId: Number(row.templateId),
            customQuestionText: null,
            hardToGuess: Boolean(tpl?.hardToGuess),
            answerText: row.answerText.trim(),
          });
        } else {
          if (!row.customQuestionText.trim()) {
            setError({ message: `Enter custom question text for question #${i + 1}.`, fieldErrors: {} });
            return;
          }
          if (row.hardToGuess) hardCount += 1;
          formattedAnswers.push({
            templateId: null,
            customQuestionText: row.customQuestionText.trim(),
            hardToGuess: Boolean(row.hardToGuess),
            answerText: row.answerText.trim(),
          });
        }
      }

      if (isHigh && hardCount < 1) {
        setError({
          message: "HIGH risk items require at least 1 hard-to-guess verification question.",
          fieldErrors: {},
        });
        return;
      }
    }

    const payload = {
      categoryId: Number(categoryId),
      placeId: Number(placeId),
      deskId: Number(fixedDeskId || deskId),
      foundDate,
      publicDescription: isHigh ? null : publicDescription.trim() || null,
      privateDescription: privateDescription.trim() || null,
      finderNote: visitorMode ? finderNote.trim() || null : null,
      idCardRegNo: isIdCard ? idCardRegNo.trim() : null,
      answers: formattedAnswers,
    };

    setSubmitting(true);
    try {
      const item = await createItem(payload);
      setCreatedItem(item);
      await runPhotoUploads(item);
    } catch (err) {
      setError(extractApiError(err, "Could not create item."));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleRetryUpload(e) {
    e.preventDefault();
    if (!createdItem) return;
    const pErr = publicFile ? validatePhotoFile(publicFile) : "";
    const prErr = privateFile ? validatePhotoFile(privateFile) : "";
    setPublicFileError(pErr || "");
    setPrivateFileError(prErr || "");
    if (pErr || prErr) return;

    setSubmitting(true);
    await runPhotoUploads(createdItem);
    setSubmitting(false);
  }

  if (createdItem && uploadError) {
    return (
      <form onSubmit={handleRetryUpload} className="space-y-4">
        <AlertMessage type="warning" message={uploadError} />
        {requiresPublicPhoto && !publicUploaded && (
          <PhotoUploadField
            id="retry-public"
            label="Public photo"
            required
            hint={isMedium ? "Hide the identifying part (marks, serial numbers)." : undefined}
            file={publicFile}
            error={publicFileError}
            disabled={submitting}
            onChange={(f) => {
              setPublicFile(f);
              setPublicFileError(validatePhotoFile(f) || "");
            }}
          />
        )}
        {privateFile && !privateUploaded && (
          <PhotoUploadField
            id="retry-private"
            label="Private photo (staff only)"
            file={privateFile}
            error={privateFileError}
            disabled={submitting}
            onChange={(f) => {
              setPrivateFile(f);
              setPrivateFileError(validatePhotoFile(f) || "");
            }}
          />
        )}
        <div className="flex flex-wrap gap-3">
          <button type="submit" className="btn-primary" disabled={submitting}>
            {submitting ? "Retrying upload..." : "Retry photo upload"}
          </button>
          <button
            type="button"
            className="btn-ghost"
            onClick={() => onSuccess && onSuccess(createdItem)}
            disabled={submitting}
          >
            Finish later in My items
          </button>
        </div>
      </form>
    );
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-5">
      <AlertMessage type="error" message={error.message} fieldErrors={error.fieldErrors} />

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
        <div>
          <label htmlFor="item-category" className="block text-sm font-medium text-slate-700 mb-1">
            Category *
          </label>
          <select
            id="item-category"
            required
            className="input-base"
            value={categoryId}
            onChange={(e) => handleCategoryChange(e.target.value)}
            disabled={submitting}
          >
            <option value="">Select category</option>
            {categories.map((cat) => (
              <option key={cat.id} value={cat.id}>
                {cat.name} ({cat.idCard ? "ID card" : riskLabel(cat.riskLevel)})
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="item-date" className="block text-sm font-medium text-slate-700 mb-1">
            Found date *
          </label>
          <input
            id="item-date"
            type="date"
            required
            max={today}
            className="input-base"
            value={foundDate}
            onChange={(e) => setFoundDate(e.target.value)}
            disabled={submitting}
          />
        </div>

        <div>
          <label htmlFor="item-place" className="block text-sm font-medium text-slate-700 mb-1">
            Place found *
          </label>
          <select
            id="item-place"
            required
            className="input-base"
            value={placeId}
            onChange={(e) => setPlaceId(e.target.value)}
            disabled={submitting}
          >
            <option value="">Select place</option>
            {places.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name}
              </option>
            ))}
          </select>
        </div>

        <div>
          <label htmlFor="item-desk" className="block text-sm font-medium text-slate-700 mb-1">
            Hand-in desk *
          </label>
          <select
            id="item-desk"
            required
            className="input-base"
            value={fixedDeskId ? String(fixedDeskId) : deskId}
            onChange={(e) => setDeskId(e.target.value)}
            disabled={submitting || Boolean(fixedDeskId)}
          >
            <option value="">Select desk</option>
            {desks.map((d) => (
              <option key={d.id} value={d.id}>
                {d.name}
                {d.locationNote ? ` — ${d.locationNote}` : ""}
              </option>
            ))}
          </select>
          {fixedDeskId && (
            <p className="text-xs text-slate-500 mt-1">Fixed to your assigned desk.</p>
          )}
        </div>
      </div>

      {selectedCategory && (
        <div className="rounded-xl bg-slate-50 border border-slate-200 p-4 text-sm space-y-1">
          <div className="flex items-center gap-2">
            <StatusBadge
              value={selectedCategory.riskLevel}
              label={isIdCard ? "ID card (HIGH risk)" : riskLabel(selectedCategory.riskLevel)}
            />
          </div>
          {isIdCard && (
            <p className="text-slate-700">
              ID cards never appear in public search. Enter the owner&apos;s registration number so the desk can notify them directly once received.
            </p>
          )}
          {isLow && (
            <p className="text-slate-700">
              No verification questions needed. Upload a clear public photo and describe colour, brand, and exact spot (e.g. &quot;1st floor, MBA hall&quot;).
            </p>
          )}
          {isMedium && (
            <p className="text-slate-700">
              Upload a public photo with identifying parts hidden, and add at least {minQuestions} verification questions.
            </p>
          )}
          {isHigh && !isIdCard && (
            <p className="text-slate-700">
              No public photo or public description is shown for safety. Add at least {minQuestions} questions, including at least 1 marked hard-to-guess.
            </p>
          )}
        </div>
      )}

      {visitorMode && (
        <div>
          <label htmlFor="item-finder-note" className="block text-sm font-medium text-slate-700 mb-1">
            Visitor / finder note (staff only)
          </label>
          <input
            id="item-finder-note"
            type="text"
            maxLength={500}
            className="input-base"
            value={finderNote}
            onChange={(e) => setFinderNote(e.target.value)}
            disabled={submitting}
            placeholder="e.g. Dropped off by a parent visiting Block A"
          />
        </div>
      )}

      {isIdCard && (
        <div>
          <label htmlFor="item-id-regno" className="block text-sm font-medium text-slate-700 mb-1">
            Owner registration number *
          </label>
          <input
            id="item-id-regno"
            type="text"
            required
            maxLength={50}
            className="input-base"
            value={idCardRegNo}
            onChange={(e) => setIdCardRegNo(e.target.value)}
            disabled={submitting}
            placeholder="e.g. 23CSE001"
          />
        </div>
      )}

      {selectedCategory && !isHigh && (
        <div>
          <label htmlFor="item-public-desc" className="block text-sm font-medium text-slate-700 mb-1">
            Public description
          </label>
          <textarea
            id="item-public-desc"
            rows={2}
            maxLength={500}
            className="input-base py-2"
            value={publicDescription}
            onChange={(e) => setPublicDescription(e.target.value)}
            disabled={submitting}
            placeholder={
              isLow
                ? 'Colour, brand, and exact spot (e.g. "Blue Milton bottle, 1st floor, MBA hall")'
                : "Generic description without revealing private details"
            }
          />
        </div>
      )}

      <div>
        <label htmlFor="item-private-desc" className="block text-sm font-medium text-slate-700 mb-1">
          Private description (staff only)
        </label>
        <textarea
          id="item-private-desc"
          rows={2}
          maxLength={1000}
          className="input-base py-2"
          value={privateDescription}
          onChange={(e) => setPrivateDescription(e.target.value)}
          disabled={submitting}
          placeholder="Colour, brand, dents, stickers, or identifying marks seen only by desk staff"
        />
      </div>

      {selectedCategory && (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          {requiresPublicPhoto && (
            <PhotoUploadField
              id="item-public-photo"
              label="Public photo"
              required
              hint={
                isMedium
                  ? "Hide the identifying part (serial number, stickers, marks)."
                  : "Clearly show the item to help the owner recognize it."
              }
              file={publicFile}
              error={publicFileError}
              disabled={submitting}
              onChange={(f) => {
                setPublicFile(f);
                setPublicFileError(validatePhotoFile(f) || "");
              }}
            />
          )}

          <PhotoUploadField
            id="item-private-photo"
            label="Private photo (staff only)"
            hint="Optional photo visible only to desk staff and accepted handover."
            file={privateFile}
            error={privateFileError}
            disabled={submitting}
            onChange={(f) => {
              setPrivateFile(f);
              setPrivateFileError(validatePhotoFile(f) || "");
            }}
          />
        </div>
      )}

      {!isIdCard && minQuestions > 0 && (
        <div className="space-y-3 border-t border-slate-200 pt-4">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h3 className="text-sm font-bold text-slate-900">
                Verification questions (at least {minQuestions}
                {isHigh ? ", 1+ hard-to-guess" : ""})
              </h3>
              <p className="text-xs text-slate-500">
                Claimants see only the questions—never your answers.
              </p>
            </div>
            <button type="button" className="btn-ghost text-sm" onClick={addAnswerRow} disabled={submitting}>
              + Add question
            </button>
          </div>

          {answers.map((row, index) => (
            <div key={index} className="rounded-xl border border-slate-200 bg-slate-50/70 p-4 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-bold uppercase tracking-wide text-slate-500">
                  Question #{index + 1}
                </span>
                <div className="flex items-center gap-3">
                  <select
                    className="text-xs border border-slate-300 rounded-lg px-2 py-1 bg-white"
                    value={row.mode}
                    onChange={(e) =>
                      updateAnswer(index, {
                        mode: e.target.value,
                        templateId: "",
                        customQuestionText: "",
                        hardToGuess: false,
                      })
                    }
                    disabled={submitting}
                  >
                    {(selectedCategory?.questionTemplates || []).length > 0 && (
                      <option value="template">From template</option>
                    )}
                    <option value="custom">Custom question</option>
                  </select>
                  {answers.length > minQuestions && (
                    <button
                      type="button"
                      className="text-xs font-semibold text-red-700 hover:underline cursor-pointer"
                      onClick={() => removeAnswerRow(index)}
                      disabled={submitting}
                    >
                      Remove
                    </button>
                  )}
                </div>
              </div>

              {row.mode === "template" ? (
                <select
                  className="input-base"
                  value={row.templateId}
                  onChange={(e) => updateAnswer(index, { templateId: e.target.value })}
                  disabled={submitting}
                >
                  <option value="">Choose a question</option>
                  {(selectedCategory?.questionTemplates || []).map((tpl) => (
                    <option key={tpl.id} value={tpl.id}>
                      {tpl.questionText}
                      {tpl.hardToGuess ? " (hard-to-guess)" : ""}
                    </option>
                  ))}
                </select>
              ) : (
                <div className="space-y-2">
                  <input
                    type="text"
                    maxLength={300}
                    className="input-base"
                    placeholder="Write a specific question only the owner can answer"
                    value={row.customQuestionText}
                    onChange={(e) => updateAnswer(index, { customQuestionText: e.target.value })}
                    disabled={submitting}
                  />
                  <label className="inline-flex items-center gap-2 text-xs text-slate-700">
                    <input
                      type="checkbox"
                      checked={row.hardToGuess}
                      onChange={(e) => updateAnswer(index, { hardToGuess: e.target.checked })}
                      disabled={submitting}
                      className="h-4 w-4 rounded border-slate-300 text-teal-700 focus:ring-teal-700"
                    />
                    Mark as hard-to-guess
                  </label>
                </div>
              )}

              <input
                type="text"
                maxLength={500}
                className="input-base"
                placeholder="Your answer (kept private for desk staff)"
                value={row.answerText}
                onChange={(e) => updateAnswer(index, { answerText: e.target.value })}
                disabled={submitting}
              />
            </div>
          ))}
        </div>
      )}

      <div className="pt-2">
        <button type="submit" className="btn-primary w-full sm:w-auto" disabled={submitting}>
          {submitting ? "Submitting..." : visitorMode ? "Post item for visitor" : "Submit found item"}
        </button>
      </div>
    </form>
  );
}
