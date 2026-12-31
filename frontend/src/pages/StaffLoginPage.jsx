import PageBanner from "../components/PageBanner";
import LoginForm from "../features/auth/LoginForm";

export default function StaffLoginPage() {
  return (
    <div>
      <PageBanner
        title="Desk staff sign in"
        subtitle="Log in to receive items, review claims, and complete handovers at your desk."
      />
      <div className="max-w-md mx-auto px-4 -mt-10 pb-12 relative">
        <div className="card p-6 sm:p-8">
          <LoginForm
            expectedRole="DESK_STAFF"
            showRegister={false}
            otherLogins={[
              { to: "/login", label: "Student login" },
              { to: "/admin/login", label: "Coordinator login" },
            ]}
          />
        </div>
      </div>
    </div>
  );
}
