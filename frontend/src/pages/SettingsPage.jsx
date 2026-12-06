import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import { FeedbackBanner } from '../components/ToastAlert';

export default function SettingsPage() {
  const [settings, setSettings] = useState({});
  const [users, setUsers] = useState([]);
  const [feedback, setFeedback] = useState(null);
  const [saving, setSaving] = useState(false);

  const [newUser, setNewUser] = useState({
    username: '',
    fullName: '',
    email: '',
    password: '',
    role: 'STAFF'
  });

  const [passwords, setPasswords] = useState({ currentPassword: '', newPassword: '' });

  const loadSettings = async () => {
    try {
      const [setRes, userRes] = await Promise.all([api.get('/settings'), api.get('/users')]);
      setSettings(setRes.data);
      setUsers(userRes.data);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  useEffect(() => {
    loadSettings();
  }, []);

  const handleSaveSettings = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const { data } = await api.put('/settings', settings);
      setSettings(data);
      setFeedback({ type: 'success', message: 'Settings saved successfully.' });
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setSaving(false);
    }
  };

  const handleCreateUser = async (e) => {
    e.preventDefault();
    try {
      await api.post('/users', newUser);
      setNewUser({ username: '', fullName: '', email: '', password: '', role: 'STAFF' });
      setFeedback({ type: 'success', message: 'Staff / Owner account created.' });
      loadSettings();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  const handleToggleUser = async (id) => {
    try {
      await api.patch(`/users/${id}/toggle-active`);
      loadSettings();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  const handleChangePassword = async (e) => {
    e.preventDefault();
    try {
      await api.post('/auth/change-password', passwords);
      setPasswords({ currentPassword: '', newPassword: '' });
      setFeedback({ type: 'success', message: 'Password updated successfully.' });
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  const updateField = (key, val) => setSettings((prev) => ({ ...prev, [key]: val }));

  return (
    <div>
      <h4 className="fw-bold mb-1">Mess & Integration Settings</h4>
      <p className="text-muted small mb-3">Configure mess profile, WhatsApp Business Cloud API credentials, and staff accounts</p>

      <FeedbackBanner feedback={feedback} onClose={() => setFeedback(null)} />

      <div className="row g-4">
        <div className="col-lg-7">
          <form className="card card-modern p-4" onSubmit={handleSaveSettings}>
            <h6 className="fw-bold mb-3">Mess Profile & WhatsApp Cloud API</h6>
            <div className="row g-3">
              <div className="col-md-6">
                <label className="form-label small fw-semibold">Mess Name</label>
                <input className="form-control" value={settings['mess.name'] || ''}
                  onChange={(e) => updateField('mess.name', e.target.value)} />
              </div>
              <div className="col-md-6">
                <label className="form-label small fw-semibold">Owner Phone</label>
                <input className="form-control" value={settings['mess.phone'] || ''}
                  onChange={(e) => updateField('mess.phone', e.target.value)} />
              </div>
              <div className="col-12">
                <label className="form-label small fw-semibold">Mess Address (Printed on PDF Bills)</label>
                <input className="form-control" value={settings['mess.address'] || ''}
                  onChange={(e) => updateField('mess.address', e.target.value)} />
              </div>

              <div className="col-12"><hr className="my-1" /></div>

              <div className="col-md-6">
                <label className="form-label small fw-semibold">WhatsApp Mode</label>
                <select className="form-select" value={settings['whatsapp.mode'] || 'SIMULATION'}
                  onChange={(e) => updateField('whatsapp.mode', e.target.value)}>
                  <option value="SIMULATION">SIMULATION (Local Testing)</option>
                  <option value="LIVE">LIVE (Meta Cloud API)</option>
                </select>
              </div>
              <div className="col-md-6">
                <label className="form-label small fw-semibold">Use Approved Template?</label>
                <select className="form-select" value={settings['whatsapp.use_template'] || 'false'}
                  onChange={(e) => updateField('whatsapp.use_template', e.target.value)}>
                  <option value="false">No (Send Direct Text Message)</option>
                  <option value="true">Yes (Use Approved Meta Template)</option>
                </select>
              </div>
              <div className="col-md-6">
                <label className="form-label small fw-semibold">WhatsApp Phone Number ID</label>
                <input className="form-control" placeholder="Meta Phone Number ID"
                  value={settings['whatsapp.phone_number_id'] || ''}
                  onChange={(e) => updateField('whatsapp.phone_number_id', e.target.value)} />
              </div>
              <div className="col-md-6">
                <label className="form-label small fw-semibold">Template Name</label>
                <input className="form-control" value={settings['whatsapp.template_name'] || ''}
                  onChange={(e) => updateField('whatsapp.template_name', e.target.value)} />
              </div>
              <div className="col-12">
                <label className="form-label small fw-semibold">WhatsApp Cloud API Bearer Token</label>
                <input type="password" className="form-control" placeholder="EAAG..."
                  value={settings['whatsapp.access_token'] || ''}
                  onChange={(e) => updateField('whatsapp.access_token', e.target.value)} />
              </div>
            </div>
            <div className="mt-4 text-end">
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Saving...' : 'Save Settings'}
              </button>
            </div>
          </form>
        </div>

        <div className="col-lg-5 d-flex flex-column gap-4">
          <form className="card card-modern p-4" onSubmit={handleChangePassword}>
            <h6 className="fw-bold mb-3">Change Your Password</h6>
            <div className="mb-2">
              <label className="form-label small fw-semibold">Current Password</label>
              <input type="password" className="form-control form-control-sm" value={passwords.currentPassword}
                onChange={(e) => setPasswords({ ...passwords, currentPassword: e.target.value })} required />
            </div>
            <div className="mb-3">
              <label className="form-label small fw-semibold">New Password</label>
              <input type="password" className="form-control form-control-sm" value={passwords.newPassword}
                onChange={(e) => setPasswords({ ...passwords, newPassword: e.target.value })} required />
            </div>
            <button type="submit" className="btn btn-outline-primary btn-sm">Update Password</button>
          </form>

          <div className="card card-modern p-4">
            <h6 className="fw-bold mb-3">Staff & Owner Accounts</h6>
            <form onSubmit={handleCreateUser} className="row g-2 mb-3">
              <div className="col-6">
                <input className="form-control form-control-sm" placeholder="Username"
                  value={newUser.username} onChange={(e) => setNewUser({ ...newUser, username: e.target.value })} required />
              </div>
              <div className="col-6">
                <input className="form-control form-control-sm" placeholder="Full Name"
                  value={newUser.fullName} onChange={(e) => setNewUser({ ...newUser, fullName: e.target.value })} required />
              </div>
              <div className="col-6">
                <input type="password" className="form-control form-control-sm" placeholder="Password"
                  value={newUser.password} onChange={(e) => setNewUser({ ...newUser, password: e.target.value })} required />
              </div>
              <div className="col-6">
                <select className="form-select form-select-sm" value={newUser.role}
                  onChange={(e) => setNewUser({ ...newUser, role: e.target.value })}>
                  <option value="STAFF">STAFF</option>
                  <option value="OWNER">OWNER</option>
                </select>
              </div>
              <div className="col-12">
                <button type="submit" className="btn btn-sm btn-success w-100">Add Account</button>
              </div>
            </form>

            <ul className="list-group list-group-flush small">
              {users.map((u) => (
                <li key={u.id} className="list-group-item d-flex justify-content-between align-items-center px-0">
                  <div>
                    <strong>{u.fullName}</strong> (<code>{u.username}</code>)
                    <span className="badge bg-secondary ms-2">{u.role}</span>
                  </div>
                  <button className={`btn btn-xs btn-sm ${u.active ? 'btn-outline-danger' : 'btn-outline-success'}`}
                    onClick={() => handleToggleUser(u.id)}>
                    {u.active ? 'Disable' : 'Enable'}
                  </button>
                </li>
              ))}
            </ul>
          </div>
        </div>
      </div>
    </div>
  );
}
