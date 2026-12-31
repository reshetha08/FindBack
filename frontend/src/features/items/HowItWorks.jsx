export default function HowItWorks() {
  const steps = [
    { num: "1", title: "Finder reports & drops off", text: "Report a found item and carry it to a campus desk within 3 days." },
    { num: "2", title: "Desk receives it", text: "Staff verify the item and mark it OPEN so owners can search." },
    { num: "3", title: "Owner searches & claims", text: "Submit a claim online by answering private verification questions." },
    { num: "4", title: "Collect with college ID", text: "Once accepted, visit the holding desk with your college ID card." },
  ];

  return (
    <section className="card p-5 sm:p-6">
      <h2 className="text-base font-bold text-[#0b1f3a] mb-4">How it works</h2>
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        {steps.map((s) => (
          <div key={s.num} className="flex gap-3">
            <div className="h-8 w-8 rounded-full bg-[#0b1f3a] text-[#fbbf24] text-sm font-bold flex items-center justify-center shrink-0">
              {s.num}
            </div>
            <div>
              <h3 className="text-sm font-semibold text-slate-900">{s.title}</h3>
              <p className="text-xs text-slate-600 mt-0.5">{s.text}</p>
            </div>
          </div>
        ))}
      </div>
      <p className="mt-4 pt-3 border-t border-slate-100 text-xs font-medium text-slate-600">
        Hand in within 3 days. Collect an accepted item within 14 days.
      </p>
    </section>
  );
}
