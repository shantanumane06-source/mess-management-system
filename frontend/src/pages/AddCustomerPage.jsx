import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api, { extractErrorMessage } from '../api/client';
import { FeedbackBanner } from '../components/ToastAlert';

export default function AddCustomerPage() {
  const navigate = useNavigate();
  const todayStr = new Date().toISOString().split('T')[0];

  const [form, setForm] = useState({
    fullName: '',
    gender: 'MALE',
    countryCode: '+91',
    mobileNumber: '',
    pricePerTiffin: '70.00',
    advanceBalance: '0.00',
    joiningDate: todayStr,
    status: 'ACTIVE',
    address: ''
  });
  const [feedback, setFeedback] = useState(null);
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFeedback(null);
    setSaving(true);
    try {
      const { data } = await api.post('/customers', {
        ...form,
        pricePerTiffin: Number(form.pricePerTiffin),
        advanceBalance: Number(form.advanceBalance || 0)
      });
      setFeedback({ type: 'success', message: `Customer ${data.fullName} registered with ID ${data.customerCode}!` });
      setTimeout(() => navigate('/customers'), 900);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div style={{ maxWidth: 820 }}>
      <div className="mb-3">
        <h4 className="fw-bold mb-1">Register New Customer</h4>
        <p className="text-muted small mb-0">Customer ID is automatically generated upon registration</p>
      </div>

      <FeedbackBanner feedback={feedback} onClose={() => setFeedback(null)} />

      <form className="card card-modern p-4" onSubmit={handleSubmit}>
        <div className="row g-3">
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Customer ID</label>
            <input className="form-control bg-light" value="Auto-generated (MESS-XXXX)" disabled />
          </div>
          <div className="col-md-5">
            <label className="form-label small fw-semibold">Customer Name *</label>
            <input
              className="form-control"
              placeholder="e.g. Aarav Patel"
              value={form.fullName}
              onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              required
            />
          </div>
          <div className="col-md-3">
            <label className="form-label small fw-semibold">Gender *</label>
            <select className="form-select" value={form.gender} onChange={(e) => setForm({ ...form, gender: e.target.value })}>
              <option value="MALE">Male</option>
              <option value="FEMALE">Female</option>
              <option value="OTHER">Other</option>
            </select>
          </div>

          <div className="col-md-3">
            <label className="form-label small fw-semibold">Country Code *</label>
            <input
              className="form-control"
              placeholder="+91"
              value={form.countryCode}
              onChange={(e) => setForm({ ...form, countryCode: e.target.value })}
              required
            />
          </div>
          <div className="col-md-5">
            <label className="form-label small fw-semibold">Mobile Number (WhatsApp) *</label>
            <input
              className="form-control"
              placeholder="10-digit mobile number"
              pattern="[0-9]{7,15}"
              title="Enter 7 to 15 digits without spaces"
              value={form.mobileNumber}
              onChange={(e) => setForm({ ...form, mobileNumber: e.target.value })}
              required
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Joining Date *</label>
            <input
              type="date"
              className="form-control"
              value={form.joiningDate}
              onChange={(e) => setForm({ ...form, joiningDate: e.target.value })}
              required
            />
          </div>

          <div className="col-md-4">
            <label className="form-label small fw-semibold">Price per Tiffin (₹) *</label>
            <input
              type="number"
              step="0.01"
              min="1"
              className="form-control"
              value={form.pricePerTiffin}
              onChange={(e) => setForm({ ...form, pricePerTiffin: e.target.value })}
              required
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Initial Advance Payment (₹)</label>
            <input
              type="number"
              step="0.01"
              min="0"
              className="form-control"
              value={form.advanceBalance}
              onChange={(e) => setForm({ ...form, advanceBalance: e.target.value })}
            />
          </div>
          <div className="col-md-4">
            <label className="form-label small fw-semibold">Customer Status *</label>
            <select className="form-select" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
              <option value="ACTIVE">Active</option>
              <option value="INACTIVE">Inactive</option>
            </select>
          </div>

          <div className="col-12">
            <label className="form-label small fw-semibold">Address (Optional)</label>
            <textarea
              className="form-control"
              rows="2"
              placeholder="Room / Hostel / Flat address"
              value={form.address}
              onChange={(e) => setForm({ ...form, address: e.target.value })}
            />
          </div>
        </div>

        <div className="d-flex justify-content-end gap-2 mt-4">
          <button type="button" className="btn btn-light" onClick={() => navigate('/customers')}>Cancel</button>
          <button type="submit" className="btn btn-primary px-4" disabled={saving}>
            {saving ? 'Registering...' : 'Register Customer'}
          </button>
        </div>
      </form>
    </div>
  );
}
