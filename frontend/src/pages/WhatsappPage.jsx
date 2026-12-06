import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage, formatINR } from '../api/client';
import { FeedbackBanner } from '../components/ToastAlert';

export default function WhatsappPage() {
  const now = new Date();
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [bills, setBills] = useState([]);
  const [notifications, setNotifications] = useState([]);
  const [previewMsg, setPreviewMsg] = useState(null);
  const [feedback, setFeedback] = useState(null);
  const [busy, setBusy] = useState(false);

  const monthNames = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];

  const loadData = async () => {
    try {
      const [billsRes, notifRes] = await Promise.all([
        api.get('/bills', { params: { year, month } }),
        api.get('/whatsapp/notifications', { params: { year, month } })
      ]);
      setBills(billsRes.data);
      setNotifications(notifRes.data);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  useEffect(() => {
    loadData();
  }, [year, month]);

  const handlePreview = async (billId) => {
    try {
      const { data } = await api.get(`/whatsapp/preview/${billId}`);
      setPreviewMsg(data.message);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  const handleSendSingle = async (billId) => {
    setBusy(true);
    try {
      const { data } = await api.post(`/whatsapp/send/${billId}`);
      setFeedback({
        type: data.status === 'FAILED' ? 'danger' : 'success',
        message: data.status === 'FAILED'
          ? `Failed: ${data.errorMessage}`
          : `WhatsApp reminder sent to ${data.customerName} (${data.status}).`
      });
      loadData();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  const handleSendAll = async () => {
    setBusy(true);
    try {
      const { data } = await api.post('/whatsapp/send-all', null, { params: { year, month } });
      setFeedback({
        type: 'success',
        message: `Processed ${data.length} WhatsApp payment reminder(s) for approved pending bills.`
      });
      loadData();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  const handleRetry = async (notifId) => {
    setBusy(true);
    try {
      const { data } = await api.post(`/whatsapp/retry/${notifId}`);
      setFeedback({
        type: data.status === 'FAILED' ? 'danger' : 'success',
        message: `Retry result: ${data.status}${data.errorMessage ? ' - ' + data.errorMessage : ''}`
      });
      loadData();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  const pendingEligibleBills = bills.filter((b) => Number(b.amountDue) > 0);

  return (
    <div>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h4 className="fw-bold mb-1">WhatsApp Payment Reminders</h4>
          <p className="text-muted small mb-0">Send personalized monthly bill reminders to approved bills with pending balances</p>
        </div>
        <div className="d-flex gap-2">
          <select className="form-select form-select-sm" value={month} onChange={(e) => setMonth(Number(e.target.value))}>
            {monthNames.map((m, idx) => <option key={m} value={idx + 1}>{m}</option>)}
          </select>
          <select className="form-select form-select-sm" value={year} onChange={(e) => setYear(Number(e.target.value))}>
            {[now.getFullYear() - 1, now.getFullYear(), now.getFullYear() + 1].map((y) => (
              <option key={y} value={y}>{y}</option>
            ))}
          </select>
          <button className="btn btn-success btn-sm text-nowrap" onClick={handleSendAll} disabled={busy}>
            <i className="bi bi-whatsapp me-1"></i> Send to All Pending
          </button>
        </div>
      </div>

      <FeedbackBanner feedback={feedback} onClose={() => setFeedback(null)} />

      <div className="card card-modern overflow-hidden mb-4">
        <div className="card-header bg-white fw-bold">
          Bills with Pending Balances ({monthNames[month - 1]} {year})
        </div>
        <div className="table-responsive">
          <table className="table table-hover mb-0">
            <thead className="table-light">
              <tr>
                <th>Bill No</th>
                <th>Customer</th>
                <th>WhatsApp No</th>
                <th>Bill Status</th>
                <th className="text-end">Amount Due</th>
                <th>Reminder Status</th>
                <th className="text-end">Actions</th>
              </tr>
            </thead>
            <tbody>
              {pendingEligibleBills.length === 0 ? (
                <tr><td colSpan="7" className="text-center py-4 text-muted">No pending bills found for this month.</td></tr>
              ) : pendingEligibleBills.map((b) => (
                <tr key={b.id}>
                  <td>{b.billNumber}</td>
                  <td className="fw-semibold">{b.customerName}</td>
                  <td>{b.fullMobile}</td>
                  <td>
                    <span className={`badge ${b.status === 'DRAFT' ? 'bg-secondary' : 'bg-primary'}`}>
                      {b.status}
                    </span>
                  </td>
                  <td className="text-end fw-bold text-danger">{formatINR(b.amountDue)}</td>
                  <td>
                    {b.whatsappStatus ? (
                      <span className={`badge ${b.whatsappStatus === 'FAILED' ? 'bg-danger' : 'bg-success'}`}>
                        {b.whatsappStatus}
                      </span>
                    ) : <span className="badge bg-light text-muted border">NOT SENT</span>}
                  </td>
                  <td className="text-end">
                    <div className="btn-group btn-group-sm">
                      <button className="btn btn-outline-secondary" onClick={() => handlePreview(b.id)}>
                        Preview
                      </button>
                      <button
                        className="btn btn-success"
                        disabled={busy || b.status === 'DRAFT' || b.whatsappStatus === 'SENT' || b.whatsappStatus === 'DELIVERED'}
                        onClick={() => handleSendSingle(b.id)}
                        title={b.status === 'DRAFT' ? 'Approve bill first in Monthly Billing' : 'Send WhatsApp Reminder'}
                      >
                        <i className="bi bi-send me-1"></i> Send
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="card card-modern overflow-hidden">
        <div className="card-header bg-white fw-bold">Delivery History & Retries</div>
        <div className="table-responsive">
          <table className="table table-sm table-hover mb-0">
            <thead className="table-light">
              <tr><th>Time</th><th>Customer</th><th>Mobile</th><th>Bill</th><th>Status</th><th>Provider ID / Error</th><th className="text-end">Retry</th></tr>
            </thead>
            <tbody>
              {notifications.length === 0 ? (
                <tr><td colSpan="7" className="text-center py-4 text-muted">No WhatsApp messages dispatched yet for this period.</td></tr>
              ) : notifications.map((n) => (
                <tr key={n.id}>
                  <td className="small">{new Date(n.createdAt).toLocaleString()}</td>
                  <td>{n.customerName}</td>
                  <td>{n.recipientNumber}</td>
                  <td>{n.billNumber}</td>
                  <td>
                    <span className={`badge ${n.status === 'FAILED' ? 'bg-danger' : 'bg-success'}`}>{n.status}</span>
                  </td>
                  <td className="small text-muted">{n.errorMessage || n.providerMessageId || '-'}</td>
                  <td className="text-end">
                    {n.status === 'FAILED' && (
                      <button className="btn btn-sm btn-outline-danger" onClick={() => handleRetry(n.id)} disabled={busy}>
                        Retry
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {previewMsg && (
        <div className="modal d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog modal-dialog-centered">
            <div className="modal-content border-0 shadow">
              <div className="modal-header bg-success text-white">
                <h5 className="modal-title fw-bold"><i className="bi bi-whatsapp me-2"></i>Message Preview</h5>
                <button type="button" className="btn-close btn-close-white" onClick={() => setPreviewMsg(null)}></button>
              </div>
              <div className="modal-body">
                <pre className="bg-light p-3 rounded-3 border mb-0" style={{ whiteSpace: 'pre-wrap', fontFamily: 'inherit' }}>
                  {previewMsg}
                </pre>
              </div>
              <div className="modal-footer">
                <button className="btn btn-secondary" onClick={() => setPreviewMsg(null)}>Close</button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
