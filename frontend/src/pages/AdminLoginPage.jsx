import PageBanner from "../components/PageBanner";
import LoginForm from "../features/auth/LoginForm";

export default function AdminLoginPage() {
  return (
    <div>
      <PageBanner
        title="Coordinator sign in"
        subtitle="Log in to manage desks, staff accounts, user status, and maintenance jobs."
      />
      <div className="max-w-md mx-auto px-4 -mt-10 pb-12 relative">
        <div className="card p-6 sm:p-8">
          <LoginForm
            expectedRole="COORDINATOR"
            showRegister={false}
            otherLogins={[
              { to: "/login", label: "Student login" },
              { to: "/staff/login", label: "Desk staff login" },
            ]}
          />
        </div>
      </div>
    </div>
  );
}
