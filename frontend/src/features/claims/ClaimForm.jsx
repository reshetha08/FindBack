import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { createClaim, getItemQuestions } from "../../api/claimsApi";
import { extractApiError } from "../../api/client";
import LoadingSpinner from "../../components/LoadingSpinner";
import AlertMessage from "../../components/AlertMessage";

export default function ClaimForm({ itemId, riskLevel }) {
  const navigate = useNavigate();
  const [questions, setQuestions] = useState([]);
  const [answers, setAnswers] = useState({});
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState({ message: "", fieldErrors: {} });

  useEffect(() => {
    setLoading(true);
    setError({ message: "", fieldErrors: {} });
    getItemQuestions(itemId)
      .then((qs) => {
        setQuestions(qs);
        const init = {};
        qs.forEach((q) => {
          init[q.questionId] = "";
        });
        setAnswers(init);
      })
      .catch((err) => setError(extractApiError(err, "Could not load verification questions.")))
      .finally(() => setLoading(false));
  }, [itemId]);

  async function handleSubmit(e) {
    e.preventDefault();
    setError({ message: "", fieldErrors: {} });

    const payload = questions.map((q) => ({
      questionId: q.questionId,
      answerText: (answers[q.questionId] || "").trim(),
    }));

    for (let i = 0; i < payload.length; i += 1) {
      if (!payload[i].answerText) {
        setError({ message: `Please answer question #${i + 1}.`, fieldErrors: {} });
        return;
      }
    }

    setSubmitting(true);
    try {
      await createClaim(itemId, payload);
      navigate("/my-claims", {
        state: {
          notice: "Claim submitted! Desk staff will review it and email you their decision.",
        },
      });
    } catch (err) {
      setError(extractApiError(err, "Could not submit claim."));
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) {
    return <LoadingSpinner label="Loading verification questions..." />;
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4">
      <AlertMessage type="error" message={error.message} fieldErrors={error.fieldErrors} />

      {questions.length === 0 || riskLevel === "LOW" ? (
        <div className="rounded-xl bg-teal-50 border border-teal-200 px-4 py-3 text-sm text-teal-900">
          This low-risk item has no online questions. Submit your claim now, and be ready to describe a detail (colour, mark, or contents) when you visit the desk.
        </div>
      ) : (
        <div className="space-y-4">
          <p className="text-sm text-slate-600">
            Answer all {questions.length} question{questions.length === 1 ? "" : "s"} honestly. You can submit only one claim per item (up to 3 claims per day).
          </p>
          {questions.map((q, idx) => (
            <div key={q.questionId}>
              <label
                htmlFor={`q-${q.questionId}`}
                className="block text-sm font-medium text-slate-800 mb-1"
              >
                {idx + 1}. {q.questionText} *
              </label>
              <input
                id={`q-${q.questionId}`}
                type="text"
                required
                maxLength={500}
                className="input-base"
                value={answers[q.questionId] || ""}
                onChange={(e) =>
                  setAnswers((prev) => ({ ...prev, [q.questionId]: e.target.value }))
                }
                disabled={submitting}
              />
            </div>
          ))}
        </div>
      )}

      <button type="submit" className="btn-primary w-full sm:w-auto" disabled={submitting}>
        {submitting ? "Submitting claim..." : "Submit claim"}
      </button>
    </form>
  );
}
