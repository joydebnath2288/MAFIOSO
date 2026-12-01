import { useEffect, useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import { useChat } from '../hooks/useChat';
import { BrandLogo } from './BrandLogo';
import { CloseIcon, LogOutIcon, MenuIcon } from './Icons';
import { ThemeSwitcher } from './ThemeSwitcher';

const REGULAR_NAV_ITEMS = [
  { to: '/', label: 'Home', end: true },
  { to: '/about', label: 'About', end: false },
  { to: '/services', label: 'Services', end: false },
  { to: '/study-in-uk', label: 'Study in UK', end: false },
  { to: '/universities', label: 'Universities', end: false },
  { to: '/scholarships', label: 'Scholarships', end: false },
  { to: '/contact', label: 'Contact', end: false },
];

function getDashboardRouteForUser(user) {
  if (!user) {
    return '/login';
  }
  if (user.role === 'STUDENT') {
    return '/student/dashboard';
  }
  return '/staff/dashboard';
}

export function Navbar() {
  const { user, isAuthenticated, loading, logout } = useAuth();
  const { totalUnreadCount } = useChat();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [signingOut, setSigningOut] = useState(false);

  const navItems = REGULAR_NAV_ITEMS;
  const dashboardRoute = getDashboardRouteForUser(isAuthenticated ? user : null);

  // Close drawer on Escape key
  useEffect(() => {
    function handleKeyDown(e) {
      if (e.key === 'Escape') {
        setMobileOpen(false);
      }
    }
    if (mobileOpen) {
      window.addEventListener('keydown', handleKeyDown);
    }
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [mobileOpen]);

  async function handleLogout() {
    if (signingOut) {
      return;
    }
    setSigningOut(true);
    try {
      await logout();
      setMobileOpen(false);
      navigate('/login', { replace: true });
    } finally {
      setSigningOut(false);
    }
  }

  return (
    <header className="site-header">
      <div className="container header-inner">
        <Link to="/" className="brand" aria-label="MAFIOSO Home" onClick={() => setMobileOpen(false)}>
          <BrandLogo size="navbar" alt="" />
        </Link>

        <nav className="header-nav" aria-label="Primary navigation">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              className={({ isActive }) => `nav-link${isActive ? ' nav-link-active' : ''}`}
            >
              <span>{item.label}</span>
              {item.isChat && totalUnreadCount > 0 && (
                <span className="badge-unread nav-unread-badge" aria-label={`${totalUnreadCount} unread messages`}>
                  {totalUnreadCount}
                </span>
              )}
            </NavLink>
          ))}
        </nav>

        <div className="header-actions">
          <ThemeSwitcher compact={Boolean(isAuthenticated && user)} />
          {loading ? (
            <span className="mono-label">Checking session</span>
          ) : isAuthenticated && user ? (
            <div className="header-auth-group">
              <NavLink
                to={dashboardRoute}
                className={({ isActive }) =>
                  `btn btn-nav-outline${isActive ? ' nav-link-active' : ''}`
                }
              >
                <span>Dashboard</span>
                {totalUnreadCount > 0 && (
                  <span
                    className="badge-unread nav-unread-badge"
                    aria-label={`${totalUnreadCount} unread messages`}
                  >
                    {totalUnreadCount}
                  </span>
                )}
              </NavLink>
              <div className="header-user-meta">
                <span className="header-user-name" title={user.fullName}>
                  {user.fullName}
                </span>
                <span className="mono-badge">{user.role}</span>
              </div>
              <button
                type="button"
                className="btn btn-nav-outline"
                onClick={handleLogout}
                disabled={signingOut}
              >
                <LogOutIcon />
                <span>{signingOut ? 'Signing out' : 'Sign out'}</span>
              </button>
            </div>
          ) : (
            <div className="header-auth-group">
              <Link to="/login" className="btn btn-nav-outline">
                Sign in
              </Link>
              <Link to="/register" className="btn btn-nav">
                Get Started
              </Link>
            </div>
          )}
        </div>

        <div className="header-mobile-controls">
          <ThemeSwitcher compact />
          <button
            type="button"
            className="mobile-menu-btn"
            aria-label={mobileOpen ? 'Close navigation menu' : 'Open navigation menu'}
            aria-expanded={mobileOpen}
            aria-controls="mobile-navigation-drawer"
            onClick={() => setMobileOpen((prev) => !prev)}
          >
            {mobileOpen ? <CloseIcon /> : <MenuIcon />}
          </button>
        </div>
      </div>

      {mobileOpen && (
        <div id="mobile-navigation-drawer" className="mobile-drawer" role="dialog" aria-modal="true">
          <div className="container mobile-drawer-inner">
            {navItems.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) => `nav-link${isActive ? ' nav-link-active' : ''}`}
                onClick={() => setMobileOpen(false)}
              >
                <span>{item.label}</span>
                {item.isChat && totalUnreadCount > 0 && (
                  <span className="badge-unread nav-unread-badge">{totalUnreadCount}</span>
                )}
              </NavLink>
            ))}

            {isAuthenticated && user ? (
              <div style={{ marginTop: '16px', display: 'flex', flexDirection: 'column', gap: '12px' }}>
                <div className="mobile-user-row">
                  <span className="header-user-name">{user.fullName}</span>
                  <span className="mono-badge">{user.role}</span>
                </div>
                <Link
                  to={dashboardRoute}
                  className="btn btn-primary"
                  onClick={() => setMobileOpen(false)}
                >
                  <span>Dashboard</span>
                  {totalUnreadCount > 0 && (
                    <span className="badge-unread nav-unread-badge">{totalUnreadCount}</span>
                  )}
                </Link>
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={handleLogout}
                  disabled={signingOut}
                >
                  <LogOutIcon />
                  <span>{signingOut ? 'Signing out' : 'Sign out'}</span>
                </button>
              </div>
            ) : (
              <div className="mobile-auth-actions" style={{ marginTop: '16px', display: 'flex', gap: '10px' }}>
                <Link
                  to="/login"
                  className="btn btn-secondary"
                  onClick={() => setMobileOpen(false)}
                >
                  Sign in
                </Link>
                <Link
                  to="/register"
                  className="btn btn-primary"
                  onClick={() => setMobileOpen(false)}
                >
                  Get Started
                </Link>
              </div>
            )}
          </div>
        </div>
      )}
    </header>
  );
}
