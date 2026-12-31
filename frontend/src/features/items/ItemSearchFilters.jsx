import { useEffect, useState } from "react";

export default function ItemSearchFilters({ filters, categories, places, desks, onApply, onReset }) {
  const [draft, setDraft] = useState(filters);

  useEffect(() => {
    setDraft(filters);
  }, [filters]);

  function update(name, value) {
    setDraft((prev) => ({ ...prev, [name]: value }));
  }

  function handleSubmit(e) {
    e.preventDefault();
    onApply(draft);
  }

  const searchableCategories = categories.filter((c) => !c.idCard);

  return (
    <form onSubmit={handleSubmit} className="card p-5 sm:p-6 space-y-4">
      <div className="grid grid-cols-1 md:grid-cols-12 gap-3">
        <div className="md:col-span-5">
          <label htmlFor="search-q" className="block text-xs font-semibold text-slate-600 mb-1">
            Keyword
          </label>
          <input
            id="search-q"
            type="text"
            maxLength={100}
            className="input-base"
            placeholder="e.g. blue bottle, earphones, calculator"
            value={draft.q}
            onChange={(e) => update("q", e.target.value)}
          />
        </div>

        <div className="md:col-span-3">
          <label htmlFor="search-category" className="block text-xs font-semibold text-slate-600 mb-1">
            Category
          </label>
          <select
            id="search-category"
            className="input-base"
            value={draft.categoryId}
            onChange={(e) => update("categoryId", e.target.value)}
          >
            <option value="">All categories</option>
            {searchableCategories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </div>

        <div className="md:col-span-4">
          <label htmlFor="search-desk" className="block text-xs font-semibold text-slate-600 mb-1">
            Holding desk
          </label>
          <select
            id="search-desk"
            className="input-base"
            value={draft.deskId}
            onChange={(e) => update("deskId", e.target.value)}
          >
            <option value="">All desks</option>
            {desks.map((d) => (
              <option key={d.id} value={d.id}>
                {d.name}
                {d.locationNote ? ` — ${d.locationNote}` : ""}
              </option>
            ))}
          </select>
        </div>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-12 gap-3 items-end">
        <div className="lg:col-span-3">
          <label htmlFor="search-place" className="block text-xs font-semibold text-slate-600 mb-1">
            Place found (optional)
          </label>
          <select
            id="search-place"
            className="input-base"
            value={draft.placeId}
            onChange={(e) => update("placeId", e.target.value)}
          >
            <option value="">Any place</option>
            {places.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name}
              </option>
            ))}
          </select>
        </div>

        <div className="lg:col-span-2">
          <label htmlFor="search-from" className="block text-xs font-semibold text-slate-600 mb-1">
            From date
          </label>
          <input
            id="search-from"
            type="date"
            className="input-base"
            value={draft.from}
            onChange={(e) => update("from", e.target.value)}
          />
        </div>

        <div className="lg:col-span-2">
          <label htmlFor="search-to" className="block text-xs font-semibold text-slate-600 mb-1">
            To date
          </label>
          <input
            id="search-to"
            type="date"
            className="input-base"
            value={draft.to}
            onChange={(e) => update("to", e.target.value)}
          />
        </div>

        <div className="lg:col-span-2">
          <label htmlFor="search-size" className="block text-xs font-semibold text-slate-600 mb-1">
            Per page
          </label>
          <select
            id="search-size"
            className="input-base"
            value={draft.size}
            onChange={(e) => update("size", e.target.value)}
          >
            <option value="12">12</option>
            <option value="20">20</option>
            <option value="50">50</option>
          </select>
        </div>

        <div className="lg:col-span-3 flex gap-2">
          <button type="submit" className="btn-primary flex-1">
            Search
          </button>
          <button type="button" className="btn-ghost" onClick={onReset}>
            Clear
          </button>
        </div>
      </div>
    </form>
  );
}
