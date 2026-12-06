import React, { useEffect, useState } from 'react';
import api, { downloadBlob, extractErrorMessage, formatINR } from '../api/client';
import { FeedbackBanner } from '../components/ToastAlert';

export default function PaymentsPage() {
  const [payments, setPayments] = useState([]);
  const [outstandings, setOutstandings] = useState([]);
  const [summary, setSummary] = useState({ totalReceived: 0, totalPending: 0, totalAdvanceBalance: 0 });
  const [customers, setCustomers] = useState([]);
  const [customerBills, setCustomerBills] = useState([]);
  const [tab, setTab] = useState('HISTORY');
  const [feedback, setFeedback] = useState(null);
  const [showModal, setShowModal] = useState(false);
  const [saving, setSaving] = useState(false);

  const todayStr = new Date().toISOString().split('T')[0];
  const [form, setForm] = useState({
    customerId: '',
    paymentType: 'BILL_PAYMENT',
    monthlyBillId: '',
    amount: '',
    paymentMethod: 'UPI',
    referenceNumber: '',
    paymentDate: todayStr,
    notes: ''
  });

  const loadAll = async () => {
    try {
      const [payRes, sumRes, outRes, custRes] = await Promise.all([
        api.get('/payments'),
        api.get('/payments/summary'),
        api.get('/payments/outstandings'),
        api.get('/customers')
      ]);
      setPayments(payRes.data);
      setSummary(sumRes.data);
      setOutstandings(outRes.data);
      setCustomers(custRes.data);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleCustomerChange = async (custId) => {
    setForm((prev) => ({ ...prev, customerId: custId, monthlyBillId: '', amount: '' }));
    if (!custId) {
      setCustomerBills([]);
      return;
    }
    try {
      const { data } = await api.get(`/customers/${custId}/details`);
      const unpaid = (data.monthlyBills || []).filter((b) => Number(b.amountDue) > 0);
      setCustomerBills(unpaid);
    } catch (_) {
      setCustomerBills([]);
    }
  };

  const handleBillSelect = (billId) => {
    const bill = customerBills.find((b) => String(b.id) === String(billId));
    setForm((prev) => ({
      ...prev,
      monthlyBillId: billId,
      amount: bill ? String(bill.amountDue) : ''
    }));
  };

  const handleRecordPayment = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await api.post('/payments', {
        customerId: Number(form.customerId),
        monthlyBillId: form.paymentType === 'BILL_PAYMENT' && form.monthlyBillId ? Number(form.monthlyBillId) : null,
        amount: Number(form.amount),
        paymentType: form.paymentType,
        paymentMethod: form.paymentMethod,
        referenceNumber: form.referenceNumber,
        paymentDate: form.paymentDate,
        notes: form.notes
      });
      setShowModal(false);
      setForm({
        customerId: '',
        paymentType: 'BILL_PAYMENT',
        monthlyBillId: '',
        amount: '',
        paymentMethod: 'UPI',
        referenceNumber: '',
        paymentDate: todayStr,
        notes: ''
      });
      setFeedback({ type: 'success', message: 'Payment recorded successfully!' });
      loadAll();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h4 className="fw-bold mb-1">Payment Management</h4>
          <p className="text-muted small mb-0">Record Cash, UPI, or Bank Transfer payments & manage customer advance deposits</p>
        </div>
        <button className="btn btn-primary" onClick={() => setShowModal(true)}>
          <i className="bi bi-plus-circle me-1"></i> Record Payment / Advance
        </button>
      </div>

      <FeedbackBanner feedback={feedback} onClose={() => setFeedback(null)} />

      <div className="row g-3 mb-4">
        <div className="col-md-4">
          <div className="card stat-card p-3 border-start border-4 border-success">
            <div className="small text-muted">Total Payments Received</div>
            <div className="fs-3 fw-bold text-success">{formatINR(summary.totalReceived)}</div>
          </div>
        </div>
        <div className="col-md-4">
          <div className="card stat-card p-3 border-start border-4 border-danger">
            <div className="small text-muted">Total Pending Payments</div>
            <div className="fs-3 fw-bold text-danger">{formatINR(summary.totalPending)}</div>
          </div>
        </div>
        <div className="col-md-4">
          <div className="card stat-card p-3 border-start border-4 border-primary">
            <div className="small text-muted">Total Advance Balance Held</div>
            <div className="fs-3 fw-bold text-primary">{formatINR(summary.totalAdvanceBalance)}</div>
          </div>
        </div>
      </div>

      <div className="card card-modern overflow-hidden">
        <div className="card-header bg-white py-3">
          <ul className="nav nav-pills">
            <li className="nav-item">
              <button className={`nav-link fw-semibold ${tab === 'HISTORY' ? 'active' : ''}`} onClick={() => setTab('HISTORY')}>
                Transaction History ({payments.length})
              </button>
            </li>
            <li className="nav-item">
              <button className={`nav-link fw-semibold ${tab === 'OUTSTANDING' ? 'active' : ''}`} onClick={() => setTab('OUTSTANDING')}>
                Customer-wise Outstandings
              </button>
            </li>
          </ul>
        </div>

        {tab === 'HISTORY' ? (
          <div className="table-responsive">
            <table className="table table-hover mb-0">
              <thead className="table-light">
                <tr>
                  <th>Receipt No</th>
                  <th>Date</th>
                  <th>Customer</th>
                  <th>Type</th>
                  <th>Method</th>
                  <th>Bill Ref</th>
                  <th className="text-end">Amount</th>
                  <th className="text-end">Receipt</th>
                </tr>
              </thead>
              <tbody>
                {payments.length === 0 ? (
                  <tr><td colSpan="8" className="text-center py-4 text-muted">No payments recorded yet.</td></tr>
                ) : payments.map((p) => (
                  <tr key={p.id}>
                    <td><span className="badge bg-light text-dark border">{p.receiptNumber}</span></td>
                    <td>{p.paymentDate}</td>
                    <td>
                      <div className="fw-semibold">{p.customerName}</div>
                      <small className="text-muted">{p.customerCode}</small>
                    </td>
                    <td><span className="badge bg-info bg-opacity-10 text-dark">{p.paymentType.replace('_', ' ')}</span></td>
                    <td>{p.paymentMethod.replace('_', ' ')}</td>
                    <td>{p.billNumber || '-'}</td>
                    <td className="text-end fw-bold text-success">{formatINR(p.amount)}</td>
                    <td className="text-end">
                      <button
                        className="btn btn-sm btn-outline-dark"
                        onClick={() => downloadBlob(`/payments/${p.id}/receipt-pdf`, `${p.receiptNumber}.pdf`)}
                      >
                        <i className="bi bi-file-earmark-pdf me-1"></i> PDF
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="table table-hover mb-0">
              <thead className="table-light">
                <tr>
                  <th>Customer ID</th>
                  <th>Customer Name</th>
                  <th>Mobile</th>
                  <th className="text-end">Total Billed Due</th>
                  <th className="text-end">Advance Balance</th>
                  <th className="text-end">Net Payable</th>
                </tr>
              </thead>
              <tbody>
                {outstandings.map((o) => (
                  <tr key={o.customerId}>
                    <td><span className="badge bg-light text-dark border">{o.customerCode}</span></td>
                    <td className="fw-semibold">{o.customerName}</td>
                    <td>{o.fullMobile}</td>
                    <td className="text-end text-danger">{formatINR(o.totalBilledDue)}</td>
                    <td className="text-end text-success">{formatINR(o.advanceBalance)}</td>
                    <td className="text-end fw-bold">{formatINR(o.netPayable)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {showModal && (
        <div className="modal d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog modal-lg modal-dialog-centered">
            <form className="modal-content border-0 shadow" onSubmit={handleRecordPayment}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Record Customer Payment</h5>
                <button type="button" className="btn-close" onClick={() => setShowModal(false)}></button>
              </div>
              <div className="modal-body row g-3">
                <div className="col-md-6">
                  <label className="form-label small fw-semibold">Customer *</label>
                  <select className="form-select" value={form.customerId} onChange={(e) => handleCustomerChange(e.target.value)} required>
                    <option value="">-- Select Customer --</option>
                    {customers.map((c) => (
                      <option key={c.id} value={c.id}>{c.customerCode} - {c.fullName}</option>
                    ))}
                  </select>
                </div>
                <div className="col-md-6">
                  <label className="form-label small fw-semibold">Payment Type *</label>
                  <select
                    className="form-select"
                    value={form.paymentType}
                    onChange={(e) => setForm({ ...form, paymentType: e.target.value, monthlyBillId: '' })}
                  >
                    <option value="BILL_PAYMENT">Monthly Bill Payment</option>
                    <option value="ADVANCE_DEPOSIT">Advance Deposit</option>
                  </select>
                </div>

                {form.paymentType === 'BILL_PAYMENT' && (
                  <div className="col-12">
                    <label className="form-label small fw-semibold">Select Pending Bill *</label>
                    <select className="form-select" value={form.monthlyBillId} onChange={(e) => handleBillSelect(e.target.value)} required>
                      <option value="">-- Select Unpaid Bill --</option>
                      {customerBills.map((b) => (
                        <option key={b.id} value={b.id}>
                          {b.billNumber} ({b.billingPeriodLabel}) - Due: {formatINR(b.amountDue)}
                        </option>
                      ))}
                    </select>
                  </div>
                )}

                <div className="col-md-4">
                  <label className="form-label small fw-semibold">Amount (₹) *</label>
                  <input type="number" step="0.01" min="0.01" className="form-control"
                    value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} required />
                </div>
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">Payment Method *</label>
                  <select className="form-select" value={form.paymentMethod} onChange={(e) => setForm({ ...form, paymentMethod: e.target.value })}>
                    <option value="UPI">UPI</option>
                    <option value="CASH">Cash</option>
                    <option value="BANK_TRANSFER">Bank Transfer</option>
                  </select>
                </div>
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">Payment Date *</label>
                  <input type="date" className="form-control" value={form.paymentDate}
                    onChange={(e) => setForm({ ...form, paymentDate: e.target.value })} required />
                </div>
                <div className="col-md-6">
                  <label className="form-label small fw-semibold">Transaction / UPI Ref No.</label>
                  <input className="form-control" placeholder="Optional reference ID"
                    value={form.referenceNumber} onChange={(e) => setForm({ ...form, referenceNumber: e.target.value })} />
                </div>
                <div className="col-md-6">
                  <label className="form-label small fw-semibold">Notes</label>
                  <input className="form-control" placeholder="Optional remarks"
                    value={form.notes} onChange={(e) => setForm({ ...form, notes: e.target.value })} />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setShowModal(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Recording...' : 'Save Payment'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
