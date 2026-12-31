export default function PageBanner({ title, subtitle, tall = false, children }) {
  return (
    <section
      className={`relative overflow-hidden bg-[#0b1f3a] text-white ${
        tall ? "pt-10 pb-20 sm:pt-14 sm:pb-24" : "pt-8 pb-16 sm:pt-10 sm:pb-20"
      }`}
    >
      {/* Decorative art kept strictly inside the visible upper-right band, above the card overlap */}
      <div
        aria-hidden="true"
        className={`pointer-events-none select-none absolute inset-x-0 top-2 flex justify-end max-w-6xl mx-auto px-4 sm:px-6 ${
          tall ? "bottom-16 sm:bottom-18" : "bottom-12 sm:bottom-14"
        }`}
      >
        <svg
          className="h-full w-auto max-w-[42%] sm:max-w-[48%] opacity-35 sm:opacity-90"
          viewBox="0 0 460 200"
          preserveAspectRatio="xMaxYMid meet"
          fill="none"
        >
          {/* Large amber magnifying glass (all coords comfortably inside 0..460 x 0..200) */}
          <g>
            <circle cx="366" cy="84" r="46" stroke="#fbbf24" strokeWidth="6" />
            <circle cx="366" cy="84" r="33" stroke="#fbbf24" strokeWidth="1.5" strokeOpacity="0.45" />
            <line
              x1="400"
              y1="118"
              x2="438"
              y2="156"
              stroke="#fbbf24"
              strokeWidth="10"
              strokeLinecap="round"
            />
          </g>

          {/* Keys */}
          <g transform="translate(65, 28) rotate(14)" className="hidden sm:block">
            <circle cx="15" cy="15" r="10" stroke="#5b83b8" strokeWidth="2.2" />
            <line x1="25" y1="15" x2="58" y2="15" stroke="#5b83b8" strokeWidth="2.2" strokeLinecap="round" />
            <line x1="45" y1="15" x2="45" y2="24" stroke="#5b83b8" strokeWidth="2.2" strokeLinecap="round" />
            <line x1="53" y1="15" x2="53" y2="22" stroke="#5b83b8" strokeWidth="2.2" strokeLinecap="round" />
          </g>

          {/* Phone */}
          <g transform="translate(172, 22) rotate(-10)">
            <rect x="0" y="0" width="36" height="62" rx="6" stroke="#5b83b8" strokeWidth="2.2" />
            <line x1="12" y1="7" x2="24" y2="7" stroke="#5b83b8" strokeWidth="2" strokeLinecap="round" />
            <circle cx="18" cy="53" r="2.3" stroke="#5b83b8" strokeWidth="1.8" />
          </g>

          {/* Earphones */}
          <g transform="translate(248, 22) rotate(10)" className="hidden sm:block">
            <path d="M8 30V18a16 16 0 0 1 32 0v12" stroke="#5b83b8" strokeWidth="2.2" strokeLinecap="round" />
            <rect x="2" y="26" width="10" height="17" rx="4" stroke="#5b83b8" strokeWidth="2.2" />
            <rect x="36" y="26" width="10" height="17" rx="4" stroke="#5b83b8" strokeWidth="2.2" />
          </g>

          {/* ID card */}
          <g transform="translate(26, 114) rotate(-10)" className="hidden sm:block">
            <rect x="0" y="0" width="54" height="34" rx="4" stroke="#5b83b8" strokeWidth="2.2" />
            <circle cx="14" cy="17" r="5.5" stroke="#5b83b8" strokeWidth="1.8" />
            <line x1="25" y1="12" x2="46" y2="12" stroke="#5b83b8" strokeWidth="1.8" strokeLinecap="round" />
            <line x1="25" y1="21" x2="41" y2="21" stroke="#5b83b8" strokeWidth="1.8" strokeLinecap="round" />
          </g>

          {/* Wallet */}
          <g transform="translate(116, 116) rotate(8)" className="hidden sm:block">
            <rect x="0" y="6" width="56" height="38" rx="5" stroke="#5b83b8" strokeWidth="2.2" />
            <path d="M38 19h18v12H38a6 6 0 0 1 0-12Z" stroke="#5b83b8" strokeWidth="2" />
            <circle cx="43" cy="25" r="1.8" fill="#5b83b8" />
          </g>

          {/* Bag */}
          <g transform="translate(222, 108) rotate(-8)" className="hidden sm:block">
            <rect x="0" y="12" width="48" height="36" rx="5" stroke="#5b83b8" strokeWidth="2.2" />
            <path d="M14 12V8a10 10 0 0 1 20 0v4" stroke="#5b83b8" strokeWidth="2.2" />
            <line x1="0" y1="25" x2="48" y2="25" stroke="#5b83b8" strokeWidth="1.8" />
          </g>
        </svg>
      </div>

      <div className="relative max-w-6xl mx-auto px-4 sm:px-6">
        <div className="max-w-xl">
          <h1 className="text-2xl sm:text-4xl font-bold tracking-tight text-white">{title}</h1>
          {subtitle && <p className="mt-2.5 text-sm sm:text-base text-slate-200">{subtitle}</p>}
          {children && <div className="mt-5">{children}</div>}
        </div>
      </div>
    </section>
  );
}
