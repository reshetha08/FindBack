import { Link } from "react-router-dom";
import { useAuth } from "./AuthContext";
import PageBanner from "../components/PageBanner";

export default function RoleRoute({ allowedRoles, children }) {
  const { user } = useAuth();

  if (!user || !allowedRoles.includes(user.role)) {
    return (
      <div>
        <PageBanner title="Access restricted" subtitle="You do not have permission to open this page." />
        <div className="max-w-3xl mx-auto px-4 -mt-8 pb-12">
          <div className="card p-8 text-center">
            <p className="text-slate-600 mb-6">
              This section requires one of these roles: {allowedRoles.join(", ")}.
            </p>
            <Link to="/" className="btn-primary">
              Back to search
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return children;
}
