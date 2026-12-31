import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { getCategories, getDesks, getPlaces } from "../api/referenceApi";
import { extractApiError } from "../api/client";
import PageBanner from "../components/PageBanner";
import LoadingSpinner from "../components/LoadingSpinner";
import AlertMessage from "../components/AlertMessage";
import ReportItemForm from "../features/items/ReportItemForm";

export default function ReportItemPage() {
  const navigate = useNavigate();
  const [categories, setCategories] = useState([]);
  const [places, setPlaces] = useState([]);
  const [desks, setDesks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    Promise.all([getCategories(), getPlaces(), getDesks()])
      .then(([cats, pls, dks]) => {
        setCategories(cats);
        setPlaces(pls);
        setDesks(dks);
      })
      .catch((err) => setError(extractApiError(err, "Failed to load form options.").message))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div>
      <PageBanner
        title="Report a found item"
        subtitle="Submit the details, pick the desk where you will drop it off, and carry it there within 3 days."
      />
      <div className="max-w-3xl mx-auto px-4 -mt-10 pb-12 relative">
        <div className="card p-6 sm:p-8">
          {loading && <LoadingSpinner label="Loading categories, places, and desks..." />}
          {!loading && error && <AlertMessage type="error" message={error} />}
          {!loading && !error && (
            <ReportItemForm
              categories={categories}
              places={places}
              desks={desks}
              onSuccess={(item) =>
                navigate("/my-items", {
                  state: {
                    notice: `Item ${item.referenceCode} reported! Now carry it to ${item.deskName} within 3 days.`,
                  },
                })
              }
            />
          )}
        </div>
      </div>
    </div>
  );
}
