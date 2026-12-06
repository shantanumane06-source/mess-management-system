import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api, { formatINR, extractErrorMessage } from '../api/client';
import { ConfirmModal, FeedbackBanner } from '../components/ToastAlert';

export default function CustomersPage() {
  const [customers, setCustomers] = useState([]);
  const [query, setQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState(null);

  const [editModal, setEditModal] = useState(null);
  const [detailModal, setDetailModal] = useState(null);
  const [confirmDelete, setConfirmDelete] = useState(null);
  const [busy, setBusy] = useState(false);

  const loadCustomers = async () => {
    setLoading(true);
    try {
      const params = {};
      if (query.trim()) params.query = query.trim();
      if (statusFilter) params.status = statusFilter;
      const { data } = await api.get('/customers', { params });
      setCustomers(data);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadCustomers();
  }, [statusFilter]);

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    loadCustomers();
  };

  const openDetails = async (id) => {
    try {
      const { data } = await api.get(`/customers/${id}/details`);
      setDetailModal(data);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  const handleSaveEdit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.put(`/customers/${editModal.id}`, {
        fullName: editModal.fullName,
        gender: editModal.gender,
        countryCode: editModal.countryCode,
        mobileNumber: editModal.mobileNumber,
        pricePerTiffin: Number(editModal.pricePerTiffin),
        advanceBalance: Number(editModal.advanceBalance),
        joiningDate: editModal.joiningDate,
        status: editModal.status,
        address: editModal.address
      });
      setEditModal(null);
      setFeedback({ type: 'success', message: 'Customer details updated successfully.' });
      loadCustomers();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  const handleToggleStatus = async (c) => {
    try {
      const action = c.status === 'ACTIVE' ? 'deactivate' : 'activate';
      await api.patch(`/customers/${c.id}/${action}`);
      setFeedback({ type: 'success', message: `${c.fullName} marked as ${action === 'deactivate' ? 'INACTIVE' : 'ACTIVE'}.` });
      loadCustomers();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  const handleDelete = async () => {
    setBusy(true);
    try {
      await api.delete(`/customers/${confirmDelete.id}`);
      setConfirmDelete(null);
      setFeedback({ type: 'success', message: 'Customer deleted successfully.' });
      loadCustomers();
    } catch (err) {
      setConfirmDelete(null);
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h4 className="fw-bold mb-1">Customer Management</h4>
          <p className="text-muted small mb-0">Search, edit, view history, and manage customer advance balances</p>
        </div>
        <Link to="/customers/new" className="btn btn-primary">
          <i className="bi bi-person-plus-fill me-1"></i> Add New Customer
        </Link>
      </div>

      <FeedbackBanner feedback={feedback} onClose={() => setFeedback(null)} />

      <div className="card card-modern p-3 mb-3">
        <form onSubmit={handleSearchSubmit} className="row g-2 align-items-center">
          <div className="col-12 col-md-6">
            <div className="input-group">
              <span className="input-group-text bg-white"><i className="bi bi-search"></i></span>
              <input
                type="text"
                className="form-control"
                placeholder="Search by Customer ID, Name, or Mobile Number..."
                value={query}
                onChange={(e) => setQuery(e.target.value)}
              />
              <button className="btn btn-primary" type="submit">Search</button>
            </div>
          </div>
          <div className="col-6 col-md-3">
            <select className="form-select" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
              <option value="">All Statuses</option>
              <option value="ACTIVE">Active Only</option>
              <option value="INACTIVE">Inactive Only</option>
            </select>
          </div>
          <div className="col-6 col-md-3 text-md-end small text-muted">
            Showing <strong>{customers.length}</strong> customer(s)
          </div>
        </form>
      </div>

      <div className="card card-modern overflow-hidden">
        <div className="table-responsive">
          <table className="table table-hover mb-0">
            <thead className="table-light">
              <tr>
                <th>Customer ID</th>
                <th>Name</th>
                <th>Mobile</th>
                <th>Price/Tiffin</th>
                <th>Advance Balance</th>
                <th>Pending Due</th>
                <th>Joining Date</th>
                <th>Status</th>
                <th className="text-end">Actions</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr><td colSpan="9" className="text-center py-4">Loading customers...</td></tr>
              ) : customers.length === 0 ? (
                <tr><td colSpan="9" className="text-center py-4 text-muted">No customers found.</td></tr>
              ) : customers.map((c) => (
                <tr key={c.id}>
                  <td><span className="badge bg-light text-dark border">{c.customerCode}</span></td>
                  <td>
                    <div className="fw-semibold">{c.fullName}</div>
                    <small className="text-muted">{c.gender}</small>
                  </td>
                  <td>{c.fullMobile}</td>
                  <td>{formatINR(c.pricePerTiffin)}</td>
                  <td className="text-success fw-semibold">{formatINR(c.advanceBalance)}</td>
                  <td className={Number(c.pendingDue) > 0 ? 'text-danger fw-semibold' : 'text-muted'}>
                    {formatINR(c.pendingDue)}
                  </td>
                  <td>{c.joiningDate}</td>
                  <td>
                    <span className={`badge ${c.status === 'ACTIVE' ? 'bg-success' : 'bg-secondary'}`}>
                      {c.status}
                    </span>
                  </td>
                  <td className="text-end">
                    <div className="btn-group btn-group-sm">
                      <button className="btn btn-outline-primary" title="View History" onClick={() => openDetails(c.id)}>
                        <i className="bi bi-eye"></i>
                      </button>
                      <button className="btn btn-outline-secondary" title="Edit" onClick={() => setEditModal({ ...c })}>
                        <i className="bi bi-pencil"></i>
                      </button>
                      <button
                        className={`btn btn-outline-${c.status === 'ACTIVE' ? 'warning' : 'success'}`}
                        title={c.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                        onClick={() => handleToggleStatus(c)}
                      >
                        <i className={`bi ${c.status === 'ACTIVE' ? 'bi-pause-circle' : 'bi-play-circle'}`}></i>
                      </button>
                      <button className="btn btn-outline-danger" title="Delete" onClick={() => setConfirmDelete(c)}>
                        <i className="bi bi-trash"></i>
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Edit Modal */}
      {editModal && (
        <div className="modal d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog modal-lg modal-dialog-centered">
            <form className="modal-content border-0 shadow" onSubmit={handleSaveEdit}>
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Edit Customer ({editModal.customerCode})</h5>
                <button type="button" className="btn-close" onClick={() => setEditModal(null)}></button>
              </div>
              <div className="modal-body row g-3">
                <div className="col-md-6">
                  <label className="form-label small fw-semibold">Full Name</label>
                  <input className="form-control" value={editModal.fullName}
                    onChange={(e) => setEditModal({ ...editModal, fullName: e.target.value })} required />
                </div>
                <div className="col-md-3">
                  <label className="form-label small fw-semibold">Gender</label>
                  <select className="form-select" value={editModal.gender}
                    onChange={(e) => setEditModal({ ...editModal, gender: e.target.value })}>
                    <option value="MALE">Male</option>
                    <option value="FEMALE">Female</option>
                    <option value="OTHER">Other</option>
                  </select>
                </div>
                <div className="col-md-3">
                  <label className="form-label small fw-semibold">Status</label>
                  <select className="form-select" value={editModal.status}
                    onChange={(e) => setEditModal({ ...editModal, status: e.target.value })}>
                    <option value="ACTIVE">Active</option>
                    <option value="INACTIVE">Inactive</option>
                  </select>
                </div>
                <div className="col-md-3">
                  <label className="form-label small fw-semibold">Country Code</label>
                  <input className="form-control" value={editModal.countryCode}
                    onChange={(e) => setEditModal({ ...editModal, countryCode: e.target.value })} required />
                </div>
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">Mobile Number</label>
                  <input className="form-control" value={editModal.mobileNumber}
                    onChange={(e) => setEditModal({ ...editModal, mobileNumber: e.target.value })} required />
                </div>
                <div className="col-md-5">
                  <label className="form-label small fw-semibold">Price Per Tiffin (₹)</label>
                  <input type="number" step="0.01" className="form-control" value={editModal.pricePerTiffin}
                    onChange={(e) => setEditModal({ ...editModal, pricePerTiffin: e.target.value })} required />
                </div>
                <div className="col-md-4">
                  <label className="form-label small fw-semibold">Joining Date</label>
                  <input type="date" className="form-control" value={editModal.joiningDate}
                    onChange={(e) => setEditModal({ ...editModal, joiningDate: e.target.value })} required />
                </div>
                <div className="col-md-8">
                  <label className="form-label small fw-semibold">Address</label>
                  <input className="form-control" value={editModal.address || ''}
                    onChange={(e) => setEditModal({ ...editModal, address: e.target.value })} />
                </div>
              </div>
              <div className="modal-footer">
                <button type="button" className="btn btn-light" onClick={() => setEditModal(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  {busy ? 'Saving...' : 'Save Changes'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Detail History Modal */}
      {detailModal && (
        <div className="modal d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog modal-xl modal-dialog-scrollable">
            <div className="modal-content border-0 shadow">
              <div className="modal-header">
                <div>
                  <h5 className="modal-title fw-bold">
                    {detailModal.customer.fullName} ({detailModal.customer.customerCode})
                  </h5>
                  <small className="text-muted">
                    {detailModal.customer.fullMobile} | Price/Tiffin: {formatINR(detailModal.customer.pricePerTiffin)} |
                    Advance Balance: <strong className="text-success">{formatINR(detailModal.customer.advanceBalance)}</strong>
                  </small>
                </div>
                <button type="button" className="btn-close" onClick={() => setDetailModal(null)}></button>
              </div>
              <div className="modal-body">
                <div className="row g-3 mb-3">
                  <div className="col-md-4">
                    <div className="p-3 rounded-3 bg-light">
                      <div className="small text-muted">This Month Lunch / Dinner</div>
                      <div className="fs-5 fw-bold">{detailModal.currentMonthLunchCount} / {detailModal.currentMonthDinnerCount}</div>
                    </div>
                  </div>
                  <div className="col-md-4">
                    <div className="p-3 rounded-3 bg-light">
                      <div className="small text-muted">Remaining Advance Balance</div>
                      <div className="fs-5 fw-bold text-success">{formatINR(detailModal.customer.advanceBalance)}</div>
                    </div>
                  </div>
                  <div className="col-md-4">
                    <div className="p-3 rounded-3 bg-light">
                      <div className="small text-muted">Pending Billed Due</div>
                      <div className="fs-5 fw-bold text-danger">{formatINR(detailModal.customer.pendingDue)}</div>
                    </div>
                  </div>
                </div>

                <h6 className="fw-bold mt-3">Payment History</h6>
                <div className="table-responsive mb-4" style={{ maxHeight: 200 }}>
                  <table className="table table-sm table-bordered">
                    <thead className="table-light">
                      <tr><th>Receipt</th><th>Date</th><th>Type</th><th>Method</th><th>Amount</th><th>Notes</th></tr>
                    </thead>
                    <tbody>
                      {detailModal.paymentHistory.length === 0 ? (
                        <tr><td colSpan="6" className="text-center text-muted">No payments recorded</td></tr>
                      ) : detailModal.paymentHistory.map((p) => (
                        <tr key={p.id}>
                          <td>{p.receiptNumber}</td>
                          <td>{p.paymentDate}</td>
                          <td>{p.paymentType}</td>
                          <td>{p.paymentMethod}</td>
                          <td className="fw-semibold">{formatINR(p.amount)}</td>
                          <td>{p.notes}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                <h6 className="fw-bold">Recent Attendance History</h6>
                <div className="table-responsive" style={{ maxHeight: 220 }}>
                  <table className="table table-sm table-bordered">
                    <thead className="table-light">
                      <tr><th>Date</th><th>Session</th><th>Status</th><th>Marked By</th><th>Remarks</th></tr>
                    </thead>
                    <tbody>
                      {detailModal.attendanceHistory.length === 0 ? (
                        <tr><td colSpan="5" className="text-center text-muted">No attendance recorded</td></tr>
                      ) : detailModal.attendanceHistory.slice(0, 60).map((a) => (
                        <tr key={a.id}>
                          <td>{a.attendanceDate}</td>
                          <td>{a.mealSession}</td>
                          <td>
                            <span className={`badge ${a.status === 'PRESENT' ? 'bg-success' : 'bg-danger'}`}>{a.status}</span>
                          </td>
                          <td>{a.markedBy}</td>
                          <td>{a.remarks || '-'}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </div>
              <div className="modal-footer">
                <button className="btn btn-secondary" onClick={() => setDetailModal(null)}>Close</button>
              </div>
            </div>
          </div>
        </div>
      )}

      <ConfirmModal
        show={!!confirmDelete}
        title="Delete Customer"
        message={`Are you sure you want to delete ${confirmDelete?.fullName} (${confirmDelete?.customerCode})? Customers with bills or payment history cannot be permanently deleted and should be deactivated instead.`}
        confirmLabel="Delete"
        onConfirm={handleDelete}
        onCancel={() => setConfirmDelete(null)}
        busy={busy}
      />
    </div>
  );
}
