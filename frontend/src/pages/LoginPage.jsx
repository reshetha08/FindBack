import PageBanner from "../components/PageBanner";
import LoginForm from "../features/auth/LoginForm";

export default function LoginPage() {
  return (
    <div>
      <PageBanner
        title="Welcome back"
        subtitle="Log in to search found items, submit claims, or report something you found."
      />
      <div className="max-w-md mx-auto px-4 -mt-10 pb-12 relative">
        <div className="card p-6 sm:p-8">
          <LoginForm />
        </div>
      </div>
    </div>
  );
}
