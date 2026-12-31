import Navbar from "./Navbar";

export default function Layout({ children }) {
  return (
    <div className="min-h-screen flex flex-col bg-[#eef2f7]">
      <Navbar />
      <main className="flex-1">{children}</main>
      <footer className="py-6 text-center text-xs text-slate-500">
        Findback — Campus Lost &amp; Found. Found items only; claim online and collect with your college ID card.
      </footer>
    </div>
  );
}
