import { useAuth } from '../context/AuthContext';

export type PageKey =
  | 'dashboard'
  | 'accounts'
  | 'beneficiaries'
  | 'transfer'
  | 'transactions'
  | 'profile'
  | 'admin';

interface NavbarProps {
  activePage: PageKey;
  onNavigate: (page: PageKey) => void;
}

export function Navbar({ activePage, onNavigate }: NavbarProps) {
  const { user, logout } = useAuth();

  const navItems: { key: PageKey; label: string; adminOnly?: boolean }[] = [
    { key: 'dashboard', label: 'Dashboard' },
    { key: 'accounts', label: 'Accounts' },
    { key: 'beneficiaries', label: 'Beneficiaries' },
    { key: 'transfer', label: 'Transfer' },
    { key: 'transactions', label: 'Transactions' },
    { key: 'profile', label: 'Profile' },
    { key: 'admin', label: 'Admin & Risk', adminOnly: true },
  ];

  return (
    <header className="navbar">
      <div className="navbar-brand">
        <strong>BankCore</strong>
        <span className="role-pill">{user?.role}</span>
      </div>
      <nav className="navbar-links">
        {navItems
          .filter((item) => !item.adminOnly || user?.role === 'ADMIN')
          .map((item) => (
            <button
              key={item.key}
              className={`nav-btn ${activePage === item.key ? 'active' : ''}`}
              onClick={() => onNavigate(item.key)}
            >
              {item.label}
            </button>
          ))}
      </nav>
      <div className="navbar-user">
        <span className="muted small">{user?.email}</span>
        <button className="btn secondary small" onClick={logout}>
          Logout
        </button>
      </div>
    </header>
  );
}
