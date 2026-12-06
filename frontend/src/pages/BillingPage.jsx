import React, { useEffect, useState } from 'react';
import api, { downloadBlob, extractErrorMessage, formatINR } from '../api/client';
import { FeedbackBanner } from '../components/ToastAlert';

export default function BillingPage() {
  const now = new Date();
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [bills, setBills] = useState([]);
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState(null);
  const [busy, setBusy] = useState(false);

  const [advanceModal, setAdvanceModal] = useState(null);
  const [advanceAmount, setAdvanceAmount] = useState('');
  const [autoApplyAdvance, setAutoApplyAdvance] = useState(false);
  const [regenerateDrafts, setRegenerateDrafts] = useState(false);

  const monthNames = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];

  const loadBills = async () => {
    setLoading(true);
    try {
      const { data } = await api.get('/bills', { params: { year, month } });
      setBills(data);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadBills();
  }, [year, month]);

  const handleGenerate = async () => {
    setBusy(true);
    try {
      const { data } = await api.post('/bills/generate', {
        year,
        month,
        regenerateDrafts,
        autoApplyAdvance
      });
      setBills(data);
      setFeedback({ type: 'success', message: `Generated/loaded ${data.length} bills for ${monthNames[month - 1]} ${year}.` });
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  const handleApproveBill = async (billId) => {
    try {
      await api.post(`/bills/${billId}/approve`);
      setFeedback({ type: 'success', message: 'Bill approved! You can now send a WhatsApp reminder.' });
      loadBills();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  const handleApproveAll = async () => {
    setBusy(true);
    try {
      await api.post('/bills/approve-all', null, { params: { year, month } });
      setFeedback({ type: 'success', message: 'All draft bills approved.' });
      loadBills();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  const openAdvanceModal = (bill) => {
    const suggested = Math.min(Number(bill.amountDue), Number(bill.customerAdvanceBalance));
    setAdvanceAmount(suggested.toFixed(2));
    setAdvanceModal(bill);
  };

  const handleApplyAdvance = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.post(`/bills/${advanceModal.id}/apply-advance`, {
        amount: Number(advanceAmount)
      });
      setAdvanceModal(null);
      setFeedback({ type: 'success', message: 'Advance credit applied to bill.' });
      loadBills();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  const statusBadge = (status) => {
    const map = {
      DRAFT: 'bg-secondary',
      APPROVED: 'bg-primary',
      PARTIALLY_PAID: 'bg-warning text-dark',
      PAID: 'bg-success'
    };
    return <span className={`badge ${map[status] || 'bg-secondary'}`}>{status.replace('_', ' ')}</span>;
  };

  return (
    <div>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h4 className="fw-bold mb-1">Monthly Tiffin Calculation & Billing</h4>
          <p className="text-muted small mb-0">Generate bills once per month, apply advance credits, approve, and download PDF invoices</p>
        </div>
      </div>

      <FeedbackBanner feedback={feedback} onClose={() => setFeedback(null)} />

      <div className="card card-modern p-3 mb-3">
        <div className="row g-2 align-items-center">
          <div className="col-6 col-md-2">
            <select className="form-select" value={month} onChange={(e) => setMonth(Number(e.target.value))}>
              {monthNames.map((m, idx) => <option key={m} value={idx + 1}>{m}</option>)}
            </select>
          </div>
          <div className="col-6 col-md-2">
            <select className="form-select" value={year} onChange={(e) => setYear(Number(e.target.value))}>
              {[now.getFullYear() - 1, now.getFullYear(), now.getFullYear() + 1].map((y) => (
                <option key={y} value={y}>{y}</option>
              ))}
            </select>
          </div>
          <div className="col-md-4 d-flex flex-column gap-1">
            <div className="form-check form-switch small">
              <input className="form-check-input" type="checkbox" id="autoAdv"
                checked={autoApplyAdvance} onChange={(e) => setAutoApplyAdvance(e.target.checked)} />
              <label className="form-check-label" htmlFor="autoAdv">Auto-apply available advance credit</label>
            </div>
            <div className="form-check form-switch small">
              <input className="form-check-input" type="checkbox" id="regenDraft"
                checked={regenerateDrafts} onChange={(e) => setRegenerateDrafts(e.target.checked)} />
              <label className="form-check-label" htmlFor="regenDraft">Recalculate unapproved (DRAFT) bills</label>
            </div>
          </div>
          <div className="col-md-4 d-flex justify-content-md-end gap-2">
            <button className="btn btn-primary" onClick={handleGenerate} disabled={busy}>
              <i className="bi bi-calculator me-1"></i> Generate Monthly Bills
            </button>
            <button className="btn btn-outline-success" onClick={handleApproveAll} disabled={busy || bills.length === 0}>
              <i className="bi bi-check2-circle me-1"></i> Approve All
            </button>
          </div>
        </div>
      </div>

      <div className="card card-modern overflow-hidden">
        <div className="table-responsive">
          <table className="table table-hover mb-0">
            <thead className="table-light">
              <tr>
                <th>Bill No</th>
                <th>Customer</th>
                <th className="text-center">Lunch / Dinner / Total</th>
                <th className="text-end">Rate</th>
                <th className="text-end">Gross</th>
                <th className="text-end">Adv. Applied</th>
                <th className="text-end">Other Paid</th>
                <th className="text-end">Amount Due</th>
                <th>Status</th>
                <th className="text-end">Actions</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr><td colSpan="10" className="text-center py-4">Loading bills...</td></tr>
              ) : bills.length === 0 ? (
                <tr>
                  <td colSpan="10" className="text-center py-4 text-muted">
                    No bills generated for {monthNames[month - 1]} {year}. Click <strong>Generate Monthly Bills</strong> above.
                  </td>
                </tr>
              ) : bills.map((b) => (
                <tr key={b.id}>
                  <td><span className="badge bg-light text-dark border">{b.billNumber}</span></td>
                  <td>
                    <div className="fw-semibold">{b.customerName}</div>
                    <small className="text-muted">Adv Bal: {formatINR(b.customerAdvanceBalance)}</small>
                  </td>
                  <td className="text-center">
                    <span className="text-muted small">{b.totalLunchTiffins} + {b.totalDinnerTiffins} = </span>
                    <strong>{b.totalTiffins}</strong>
                  </td>
                  <td className="text-end">{formatINR(b.pricePerTiffinSnapshot)}</td>
                  <td className="text-end fw-semibold">{formatINR(b.grossAmount)}</td>
                  <td className="text-end text-success">{formatINR(b.advanceApplied)}</td>
                  <td className="text-end text-info">{formatINR(b.otherPayments)}</td>
                  <td className="text-end fw-bold text-danger">{formatINR(b.amountDue)}</td>
                  <td>{statusBadge(b.status)}</td>
                  <td className="text-end">
                    <div className="btn-group btn-group-sm">
                      {b.status === 'DRAFT' && (
                        <button className="btn btn-outline-primary" title="Approve Bill" onClick={() => handleApproveBill(b.id)}>
                          Approve
                        </button>
                      )}
                      {Number(b.amountDue) > 0 && Number(b.customerAdvanceBalance) > 0 && (
                        <button className="btn btn-outline-success" title="Apply Advance Credit" onClick={() => openAdvanceModal(b)}>
                          Apply Adv
                        </button>
                      )}
                      <button
                        className="btn btn-outline-dark"
                        title="Download PDF Invoice"
                        onClick={() => downloadBlob(`/bills/${b.id}/pdf`, `${b.billNumber}.pdf`)}
                      >
                        <i className="bi bi-file-earmark-pdf"></i>
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {advanceModal && (
        <div className="modal d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog modal-dialog-centered">
            <form className="modal-content border-0 shadow" onSubmit={handleApplyAdvance}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Apply Advance Credit</h5>
                <button type="button" className="btn-close" onClick={() => setAdvanceModal(null)}></button>
              </div>
              <div className="modal-body">
                <p className="small text-muted">
                  Customer: <strong>{advanceModal.customerName}</strong><br />
                  Available Advance Balance: <strong className="text-success">{formatINR(advanceModal.customerAdvanceBalance)}</strong><br />
                  Bill Remaining Due: <strong className="text-danger">{formatINR(advanceModal.amountDue)}</strong>
                </p>
                <label className="form-label small fw-semibold">Amount to Apply (₹)</label>
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  max={Math.min(Number(advanceModal.amountDue), Number(advanceModal.customerAdvanceBalance))}
                  className="form-control"
                  value={advanceAmount}
                  onChange={(e) => setAdvanceAmount(e.target.value)}
                  required
                />
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setAdvanceModal(null)}>Cancel</button>
                <button type="submit" className="btn btn-success" disabled={busy}>Apply Credit</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
