import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { getIdCardNotices, searchItems } from "../api/itemsApi";
import { getCategories, getDesks, getPlaces } from "../api/referenceApi";
import { extractApiError } from "../api/client";
import PageBanner from "../components/PageBanner";
import LoadingSpinner from "../components/LoadingSpinner";
import EmptyState from "../components/EmptyState";
import AlertMessage from "../components/AlertMessage";
import HowItWorks from "../features/items/HowItWorks";
import IdCardNoticeBanner from "../features/items/IdCardNoticeBanner";
import ItemSearchFilters from "../features/items/ItemSearchFilters";
import ItemCard from "../features/items/ItemCard";

function readFilters(searchParams) {
  return {
    q: searchParams.get("q") || "",
    categoryId: searchParams.get("categoryId") || "",
    placeId: searchParams.get("placeId") || "",
    deskId: searchParams.get("deskId") || "",
    from: searchParams.get("from") || "",
    to: searchParams.get("to") || "",
    page: Math.max(0, Number(searchParams.get("page") || 0)),
    size: String(Math.min(50, Math.max(1, Number(searchParams.get("size") || 12)))),
  };
}

export default function SearchPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [categories, setCategories] = useState([]);
  const [places, setPlaces] = useState([]);
  const [desks, setDesks] = useState([]);
  const [notices, setNotices] = useState([]);
  const [result, setResult] = useState({ content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const filters = readFilters(searchParams);

  useEffect(() => {
    Promise.all([getCategories(), getPlaces(), getDesks(), getIdCardNotices()])
      .then(([cats, pls, dks, nts]) => {
        setCategories(cats);
        setPlaces(pls);
        setDesks(dks);
        setNotices(nts);
      })
      .catch(() => {
        // Search error handler displays primary failures.
      });
  }, []);

  useEffect(() => {
    const current = readFilters(searchParams);
    setLoading(true);
    setError("");
    searchItems(current)
      .then((data) => setResult(data))
      .catch((err) => setError(extractApiError(err, "Search failed.").message))
      .finally(() => setLoading(false));
  }, [searchParams]);

  function applyFilters(next) {
    const params = {};
    ["q", "categoryId", "placeId", "deskId", "from", "to"].forEach((key) => {
      if (next[key]) params[key] = next[key];
    });
    if (next.size && next.size !== "12") {
      params.size = String(Math.min(50, Number(next.size)));
    }
    params.page = "0";
    setSearchParams(params);
  }

  function resetFilters() {
    setSearchParams({});
  }

  function goToPage(newPage) {
    const params = {};
    searchParams.forEach((value, key) => {
      params[key] = value;
    });
    params.page = String(newPage);
    setSearchParams(params);
  }

  return (
    <div>
      <PageBanner
        tall
        title="Lost something on campus?"
        subtitle="Search items handed in to campus desks. Claim online with private questions and collect with your college ID card."
      />

      <div className="max-w-6xl mx-auto px-4 sm:px-6 -mt-14 pb-12 relative space-y-6">
        <IdCardNoticeBanner notices={notices} desks={desks} />

        <ItemSearchFilters
          filters={filters}
          categories={categories}
          places={places}
          desks={desks}
          onApply={applyFilters}
          onReset={resetFilters}
        />

        <HowItWorks />

        <AlertMessage type="error" message={error} />

        <section>
          <div className="flex items-center justify-between mb-3 px-1">
            <h2 className="text-lg font-bold text-[#0b1f3a]">
              Found items {!loading && !error ? `(${result.totalElements})` : ""}
            </h2>
          </div>

          {loading && (
            <div className="card">
              <LoadingSpinner label="Searching found items..." />
            </div>
          )}

          {!loading && !error && result.content.length === 0 && (
            <div className="card">
              <EmptyState
                title="No matching items found"
                description="Try clearing a filter, checking another desk, or searching again later after staff receive new drop-offs."
              />
            </div>
          )}

          {!loading && result.content.length > 0 && (
            <>
              <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
                {result.content.map((item) => (
                  <ItemCard key={item.id} item={item} desks={desks} />
                ))}
              </div>

              {result.totalPages > 1 && (
                <div className="mt-6 flex items-center justify-center gap-3">
                  <button
                    type="button"
                    className="btn-ghost"
                    disabled={result.page <= 0}
                    onClick={() => goToPage(result.page - 1)}
                  >
                    Previous
                  </button>
                  <span className="text-sm font-medium text-slate-700">
                    Page {result.page + 1} of {result.totalPages}
                  </span>
                  <button
                    type="button"
                    className="btn-ghost"
                    disabled={result.page + 1 >= result.totalPages}
                    onClick={() => goToPage(result.page + 1)}
                  >
                    Next
                  </button>
                </div>
              )}
            </>
          )}
        </section>
      </div>
    </div>
  );
}
