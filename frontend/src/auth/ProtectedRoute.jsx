import { Navigate, useLocation } from "react-router-dom";
import { useAuth } from "./AuthContext";
import LoadingSpinner from "../components/LoadingSpinner";

export default function ProtectedRoute({ children, loginPath }) {
  const { user, loading, lastLoginPath } = useAuth();
  const location = useLocation();

  if (loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-[#eef2f7]">
        <LoadingSpinner label="Checking session..." />
      </div>
    );
  }

  if (!user) {
    const target = loginPath || lastLoginPath || "/login";
    return <Navigate to={target} state={{ from: location.pathname + location.search }} replace />;
  }

  return children;
}
