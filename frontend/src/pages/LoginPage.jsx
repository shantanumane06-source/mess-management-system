import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { extractErrorMessage } from '../api/client';

export default function LoginPage() {
  const { login, register } = useAuth();
  const navigate = useNavigate();

  const [mode, setMode] = useState('LOGIN'); // 'LOGIN' | 'REGISTER'
  const [username, setUsername] = useState('owner');
  const [password, setPassword] = useState('owner123');

  const [regForm, setRegForm] = useState({
    fullName: '',
    username: '',
    email: '',
    password: '',
    confirmPassword: ''
  });

  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const switchMode = (nextMode) => {
    setError('');
    setMode(nextMode);
  };

  const handleLoginSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await login(username, password);
      navigate('/dashboard');
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid username or password'));
    } finally {
      setLoading(false);
    }
  };

  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (regForm.password !== regForm.confirmPassword) {
      setError('Passwords do not match.');
      return;
    }
    setLoading(true);
    try {
      await register({
        fullName: regForm.fullName,
        username: regForm.username,
        email: regForm.email,
        password: regForm.password
      });
      navigate('/dashboard');
    } catch (err) {
      setError(extractErrorMessage(err, 'Could not create account'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center p-3"
         style={{ background: 'linear-gradient(135deg, #0f172a 0%, #1e3a8a 100%)' }}>
      <div className="card card-modern shadow-lg p-4 p-md-5" style={{ maxWidth: '460px', width: '100%' }}>
        <div className="text-center mb-4">
          <div className="d-inline-flex align-items-center justify-content-center bg-primary bg-opacity-10 text-primary rounded-circle mb-3"
               style={{ width: 64, height: 64 }}>
            <i className="bi bi-cup-hot-fill fs-2"></i>
          </div>
          <h3 className="fw-bold mb-1">Smart Mess System</h3>
          <p className="text-muted small mb-0">
            {mode === 'LOGIN'
              ? 'Sign in to manage daily tiffins, bills & WhatsApp reminders'
              : 'Create a new account to access Smart Mess'}
          </p>
        </div>

        <ul className="nav nav-pills nav-fill bg-light p-1 rounded-3 mb-4">
          <li className="nav-item">
            <button
              type="button"
              className={`nav-link py-2 fw-semibold ${mode === 'LOGIN' ? 'active' : 'text-secondary'}`}
              onClick={() => switchMode('LOGIN')}
            >
              Sign In
            </button>
          </li>
          <li className="nav-item">
            <button
              type="button"
              className={`nav-link py-2 fw-semibold ${mode === 'REGISTER' ? 'active' : 'text-secondary'}`}
              onClick={() => switchMode('REGISTER')}
            >
              Create New Account
            </button>
          </li>
        </ul>

        {error && (
          <div className="alert alert-danger py-2 small">
            <i className="bi bi-exclamation-circle me-1"></i> {error}
          </div>
        )}

        {mode === 'LOGIN' ? (
          <>
            <form onSubmit={handleLoginSubmit}>
              <div className="mb-3">
                <label className="form-label fw-semibold small">Username</label>
                <div className="input-group">
                  <span className="input-group-text"><i className="bi bi-person"></i></span>
                  <input
                    type="text"
                    className="form-control"
                    value={username}
                    onChange={(e) => setUsername(e.target.value)}
                    required
                    autoFocus
                  />
                </div>
              </div>

              <div className="mb-4">
                <label className="form-label fw-semibold small">Password</label>
                <div className="input-group">
                  <span className="input-group-text"><i className="bi bi-lock"></i></span>
                  <input
                    type="password"
                    className="form-control"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    required
                  />
                </div>
              </div>

              <button type="submit" className="btn btn-primary w-100 py-2 fw-semibold" disabled={loading}>
                {loading ? 'Signing in...' : 'Sign In'}
              </button>
            </form>

            <div className="text-center mt-3 small">
              New here?{' '}
              <button type="button" className="btn btn-link btn-sm p-0 align-baseline fw-semibold" onClick={() => switchMode('REGISTER')}>
                Create new account
              </button>
            </div>

            <div className="mt-3 p-3 rounded-3 bg-light border small">
              <div className="fw-semibold text-secondary mb-1">Default Demo Accounts:</div>
              <div>Owner: <code>owner</code> / <code>owner123</code></div>
              <div>Staff: <code>staff</code> / <code>staff123</code></div>
            </div>
          </>
        ) : (
          <form onSubmit={handleRegisterSubmit}>
            <div className="mb-3">
              <label className="form-label fw-semibold small">Full Name *</label>
              <div className="input-group">
                <span className="input-group-text"><i className="bi bi-person-badge"></i></span>
                <input
                  type="text"
                  className="form-control"
                  placeholder="Enter your full name"
                  value={regForm.fullName}
                  onChange={(e) => setRegForm({ ...regForm, fullName: e.target.value })}
                  required
                  autoFocus
                />
              </div>
            </div>

            <div className="mb-3">
              <label className="form-label fw-semibold small">Username *</label>
              <div className="input-group">
                <span className="input-group-text"><i className="bi bi-person"></i></span>
                <input
                  type="text"
                  className="form-control"
                  placeholder="At least 3 characters"
                  minLength={3}
                  value={regForm.username}
                  onChange={(e) => setRegForm({ ...regForm, username: e.target.value })}
                  required
                />
              </div>
            </div>

            <div className="mb-3">
              <label className="form-label fw-semibold small">Email (Optional)</label>
              <div className="input-group">
                <span className="input-group-text"><i className="bi bi-envelope"></i></span>
                <input
                  type="email"
                  className="form-control"
                  placeholder="you@example.com"
                  value={regForm.email}
                  onChange={(e) => setRegForm({ ...regForm, email: e.target.value })}
                />
              </div>
            </div>

            <div className="row g-2 mb-4">
              <div className="col-sm-6">
                <label className="form-label fw-semibold small">Password *</label>
                <input
                  type="password"
                  className="form-control"
                  placeholder="Min 6 chars"
                  minLength={6}
                  value={regForm.password}
                  onChange={(e) => setRegForm({ ...regForm, password: e.target.value })}
                  required
                />
              </div>
              <div className="col-sm-6">
                <label className="form-label fw-semibold small">Confirm Password *</label>
                <input
                  type="password"
                  className="form-control"
                  placeholder="Re-enter password"
                  minLength={6}
                  value={regForm.confirmPassword}
                  onChange={(e) => setRegForm({ ...regForm, confirmPassword: e.target.value })}
                  required
                />
              </div>
            </div>

            <button type="submit" className="btn btn-primary w-100 py-2 fw-semibold" disabled={loading}>
              {loading ? 'Creating account...' : 'Create Account'}
            </button>

            <div className="text-center mt-3 small">
              Already have an account?{' '}
              <button type="button" className="btn btn-link btn-sm p-0 align-baseline fw-semibold" onClick={() => switchMode('LOGIN')}>
                Sign in
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
