import { useState } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import { loginPathForRole, useAuth } from "../auth/AuthContext";

function navClass({ isActive }) {
  return isActive
    ? "px-3 py-2 rounded-lg text-sm font-bold text-white bg-white/10"
    : "px-3 py-2 rounded-lg text-sm font-medium text-slate-300 hover:text-white hover:bg-white/5";
}

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [menuOpen, setMenuOpen] = useState(false);

  function handleLogout() {
    const loginPath = user?.role ? loginPathForRole(user.role) : logout();
    if (user?.role) {
      logout();
    }
    setMenuOpen(false);
    navigate(loginPath, { replace: true });
  }

  return (
    <header className="bg-[#0b1f3a] border-b border-white/10 sticky top-0 z-40">
      <div className="max-w-6xl mx-auto px-4 sm:px-6">
        <div className="flex items-center justify-between h-16">
          <Link to="/" className="text-xl font-extrabold tracking-tight text-white">
            Find<span className="text-[#fbbf24]">back</span>
          </Link>

          <button
            type="button"
            onClick={() => setMenuOpen((prev) => !prev)}
            className="md:hidden inline-flex items-center justify-center min-h-[44px] min-w-[44px] rounded-lg text-slate-200 hover:bg-white/10 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#fbbf24]"
            aria-label="Toggle navigation menu"
            aria-expanded={menuOpen}
          >
            <svg className="w-6 h-6" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              {menuOpen ? (
                <path d="M6 18L18 6M6 6l12 12" strokeLinecap="round" />
              ) : (
                <path d="M4 6h16M4 12h16M4 18h16" strokeLinecap="round" />
              )}
            </svg>
          </button>

          <nav className="hidden md:flex items-center gap-1">
            {user ? (
              <>
                <NavLink to="/" end className={navClass}>
                  Search
                </NavLink>
                <NavLink to="/report" className={navClass}>
                  Report found
                </NavLink>
                <NavLink to="/my-items" className={navClass}>
                  My items
                </NavLink>
                <NavLink to="/my-claims" className={navClass}>
                  My claims
                </NavLink>
                {user.role === "DESK_STAFF" && (
                  <NavLink to="/desk" className={navClass}>
                    Desk
                  </NavLink>
                )}
                {user.role === "COORDINATOR" && (
                  <NavLink to="/admin" className={navClass}>
                    Admin
                  </NavLink>
                )}
                <NavLink to="/change-password" className={navClass}>
                  Password
                </NavLink>
                <div className="ml-3 pl-3 border-l border-white/15 flex items-center gap-3">
                  <span className="text-xs text-slate-300 hidden lg:inline">
                    {user.fullName}
                    {user.role !== "USER" && (
                      <span className="ml-1.5 text-[#fbbf24] font-semibold">({user.role})</span>
                    )}
                  </span>
                  <button
                    type="button"
                    onClick={handleLogout}
                    className="px-3 py-1.5 min-h-[38px] rounded-lg text-sm font-medium text-slate-200 border border-white/20 hover:bg-white/10 cursor-pointer"
                  >
                    Log out
                  </button>
                </div>
              </>
            ) : (
              <>
                <NavLink to="/login" className={navClass}>
                  Log in
                </NavLink>
                <NavLink to="/register" className={navClass}>
                  Register
                </NavLink>
              </>
            )}
          </nav>
        </div>

        {menuOpen && (
          <nav className="md:hidden pb-4 flex flex-col gap-1 border-t border-white/10 pt-3">
            {user ? (
              <>
                <NavLink to="/" end className={navClass} onClick={() => setMenuOpen(false)}>
                  Search
                </NavLink>
                <NavLink to="/report" className={navClass} onClick={() => setMenuOpen(false)}>
                  Report found
                </NavLink>
                <NavLink to="/my-items" className={navClass} onClick={() => setMenuOpen(false)}>
                  My items
                </NavLink>
                <NavLink to="/my-claims" className={navClass} onClick={() => setMenuOpen(false)}>
                  My claims
                </NavLink>
                {user.role === "DESK_STAFF" && (
                  <NavLink to="/desk" className={navClass} onClick={() => setMenuOpen(false)}>
                    Desk
                  </NavLink>
                )}
                {user.role === "COORDINATOR" && (
                  <NavLink to="/admin" className={navClass} onClick={() => setMenuOpen(false)}>
                    Admin
                  </NavLink>
                )}
                <NavLink to="/change-password" className={navClass} onClick={() => setMenuOpen(false)}>
                  Change password
                </NavLink>
                <div className="pt-2 mt-2 border-t border-white/10 flex items-center justify-between px-3">
                  <span className="text-xs text-slate-300">
                    {user.fullName} ({user.role})
                  </span>
                  <button
                    type="button"
                    onClick={handleLogout}
                    className="px-3 py-1.5 min-h-[38px] rounded-lg text-sm font-medium text-slate-200 border border-white/20 hover:bg-white/10 cursor-pointer"
                  >
                    Log out
                  </button>
                </div>
              </>
            ) : (
              <>
                <NavLink to="/login" className={navClass} onClick={() => setMenuOpen(false)}>
                  Log in
                </NavLink>
                <NavLink to="/register" className={navClass} onClick={() => setMenuOpen(false)}>
                  Register
                </NavLink>
              </>
            )}
          </nav>
        )}
      </div>
    </header>
  );
}
