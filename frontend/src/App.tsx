import { useState } from 'react';
import { Navbar, PageKey } from './components/Navbar';
import { AuthProvider, useAuth } from './context/AuthContext';
import { AccountsPage } from './pages/AccountsPage';
import { AdminPage } from './pages/AdminPage';
import { AuthPage } from './pages/AuthPage';
import { BeneficiariesPage } from './pages/BeneficiariesPage';
import { DashboardPage } from './pages/DashboardPage';
import { ProfilePage } from './pages/ProfilePage';
import { TransactionsPage } from './pages/TransactionsPage';
import { TransferPage } from './pages/TransferPage';

function BankCoreShell() {
  const { user } = useAuth();
  const [activePage, setActivePage] = useState<PageKey>('dashboard');

  if (!user) {
    return <AuthPage />;
  }

  return (
    <div className="app-shell">
      <Navbar activePage={activePage} onNavigate={setActivePage} />
      <main className="main-content">
        {activePage === 'dashboard' && <DashboardPage />}
        {activePage === 'accounts' && <AccountsPage />}
        {activePage === 'beneficiaries' && <BeneficiariesPage />}
        {activePage === 'transfer' && <TransferPage />}
        {activePage === 'transactions' && <TransactionsPage />}
        {activePage === 'profile' && <ProfilePage />}
        {activePage === 'admin' && user.role === 'ADMIN' && <AdminPage />}
      </main>
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <BankCoreShell />
    </AuthProvider>
  );
}
