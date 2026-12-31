import { Link } from "react-router-dom";
import PageBanner from "../components/PageBanner";

export default function NotFoundPage() {
  return (
    <div>
      <PageBanner title="Page not found" subtitle="The page you requested does not exist." />
      <div className="max-w-md mx-auto px-4 -mt-10 pb-12 relative">
        <div className="card p-8 text-center">
          <Link to="/" className="btn-primary">
            Go to search
          </Link>
        </div>
      </div>
    </div>
  );
}
