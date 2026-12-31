import PageBanner from "../components/PageBanner";
import RegisterForm from "../features/auth/RegisterForm";

export default function RegisterPage() {
  return (
    <div>
      <PageBanner
        title="Create your account"
        subtitle="Every account starts as a campus user. Verify your email before logging in."
      />
      <div className="max-w-lg mx-auto px-4 -mt-10 pb-12 relative">
        <div className="card p-6 sm:p-8">
          <RegisterForm />
        </div>
      </div>
    </div>
  );
}
