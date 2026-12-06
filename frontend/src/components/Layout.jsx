import React, { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  const navItems = [
    { to: '/dashboard', icon: 'bi-speedometer2', label: 'Dashboard' },
    { to: '/customers', icon: 'bi-people', label: 'Customer Management' },
    { to: '/customers/new', icon: 'bi-person-plus', label: 'Add New Customer' },
    { to: '/attendance', icon: 'bi-calendar-check', label: 'Daily Attendance' },
    { to: '/billing', icon: 'bi-receipt', label: 'Monthly Billing' },
    { to: '/payments', icon: 'bi-cash-stack', label: 'Payments' },
    { to: '/whatsapp', icon: 'bi-whatsapp', label: 'WhatsApp Reminders' },
    { to: '/reports', icon: 'bi-file-earmark-bar-graph', label: 'Reports' },
    ...(user?.role === 'OWNER' ? [{ to: '/settings', icon: 'bi-gear', label: 'Settings' }] : [])
  ];

  return (
    <div className="app-shell">
      {sidebarOpen && (
        <div className="sidebar-backdrop d-lg-none" onClick={() => setSidebarOpen(false)} />
      )}

      <aside className={`sidebar p-3 ${sidebarOpen ? 'open' : ''}`}>
        <div className="d-flex align-items-center justify-content-between mb-4 px-2 pt-1">
          <div className="d-flex align-items-center gap-2">
            <div className="bg-primary rounded-3 p-2 text-white">
              <i className="bi bi-cup-hot-fill fs-5"></i>
            </div>
            <div>
              <div className="fw-bold text-white lh-sm">Smart Mess</div>
              <small className="text-secondary" style={{ fontSize: '0.72rem' }}>Digital Tiffin Register</small>
            </div>
          </div>
          <button
            className="btn btn-sm btn-outline-light d-lg-none"
            onClick={() => setSidebarOpen(false)}
          >
            <i className="bi bi-x-lg"></i>
          </button>
        </div>

        <nav className="nav flex-column flex-grow-1">
          {navItems.map((item) => (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.to === '/customers'}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
            >
              <i className={`bi ${item.icon}`}></i>
              <span>{item.label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="border-top border-secondary border-opacity-25 pt-3 mt-3">
          <div className="px-2 mb-2">
            <div className="small fw-semibold text-white">{user?.fullName}</div>
            <span className="badge bg-primary bg-opacity-25 text-info">{user?.role}</span>
          </div>
          <button
            onClick={handleLogout}
            className="btn btn-outline-danger w-100 d-flex align-items-center justify-content-center gap-2 btn-sm"
          >
            <i className="bi bi-box-arrow-right"></i>
            Logout
          </button>
        </div>
      </aside>

      <div className="main-content">
        <header className="bg-white border-bottom px-3 px-lg-4 py-2 d-flex align-items-center justify-content-between sticky-top">
          <div className="d-flex align-items-center gap-2">
            <button
              className="btn btn-outline-secondary btn-sm d-lg-none"
              onClick={() => setSidebarOpen(true)}
            >
              <i className="bi bi-list fs-5"></i>
            </button>
            <span className="fw-semibold text-secondary small d-none d-sm-inline">
              Smart Mess Management System
            </span>
          </div>
          <div className="d-flex align-items-center gap-3">
            <span className="small text-muted d-none d-md-inline">
              <i className="bi bi-calendar3 me-1"></i>
              {new Date().toLocaleDateString('en-IN', { weekday: 'short', day: '2-digit', month: 'short', year: 'numeric' })}
            </span>
            <NavLink to="/attendance" className="btn btn-sm btn-primary">
              <i className="bi bi-check2-square me-1"></i>
              Mark Today's Attendance
            </NavLink>
          </div>
        </header>

        <main className="p-3 p-lg-4 flex-grow-1">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
