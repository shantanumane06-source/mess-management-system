import React, { useEffect, useState } from 'react';
import api, { extractErrorMessage } from '../api/client';
import { FeedbackBanner } from '../components/ToastAlert';

export default function AttendancePage() {
  const todayStr = new Date().toISOString().split('T')[0];
  const [date, setDate] = useState(todayStr);
  const [session, setSession] = useState('LUNCH');
  const [sheet, setSheet] = useState(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState(null);
  const [savingId, setSavingId] = useState(null);

  const [auditModal, setAuditModal] = useState(false);
  const [auditLogs, setAuditLogs] = useState([]);

  const loadSheet = async () => {
    setLoading(true);
    try {
      const { data } = await api.get('/attendance/daily', { params: { date } });
      setSheet(data);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadSheet();
  }, [date]);

  const handleMark = async (row, newStatus) => {
    setSavingId(row.customerId);
    try {
      await api.post('/attendance/mark', {
        customerId: row.customerId,
        attendanceDate: date,
        mealSession: session,
        status: newStatus,
        remarks: ''
      });
      await loadSheet();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setSavingId(null);
    }
  };

  const filteredRows = (sheet?.rows || []).filter((row) => {
    const q = searchQuery.trim().toLowerCase();
    if (!q) return true;
    return (
      (row.customerCode || '').toLowerCase().includes(q) ||
      (row.customerName || '').toLowerCase().includes(q) ||
      (row.fullMobile || '').toLowerCase().includes(q)
    );
  });

  const handleMarkAll = async (status) => {
    if (!filteredRows.length) return;
    try {
      await api.post('/attendance/mark-batch', {
        attendanceDate: date,
        mealSession: session,
        entries: filteredRows.map((r) => ({
          customerId: r.customerId,
          status,
          remarks: `Bulk marked ${status}`
        }))
      });
      setFeedback({
        type: 'success',
        message: `Marked ${filteredRows.length} ${searchQuery.trim() ? 'matching' : 'active'} customer(s) ${status} for ${session} on ${date}.`
      });
      loadSheet();
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  const openAuditLogs = async () => {
    try {
      const { data } = await api.get('/attendance/audit-logs');
      setAuditLogs(data);
      setAuditModal(true);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    }
  };

  return (
    <div>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h4 className="fw-bold mb-1">Daily Lunch & Dinner Attendance</h4>
          <p className="text-muted small mb-0">1 Present Lunch = 1 Tiffin, 1 Present Dinner = 1 Tiffin (Active customers only)</p>
        </div>
        <button className="btn btn-outline-secondary btn-sm" onClick={openAuditLogs}>
          <i className="bi bi-clock-history me-1"></i> Audit History
        </button>
      </div>

      <FeedbackBanner feedback={feedback} onClose={() => setFeedback(null)} />

      <div className="row g-3 mb-3">
        <div className="col-md-4">
          <div className="card card-modern p-3 h-100">
            <label className="form-label small fw-semibold mb-1">Attendance Date</label>
            <input type="date" className="form-control" value={date} onChange={(e) => setDate(e.target.value)} />
          </div>
        </div>
        <div className="col-6 col-md-4">
          <div className="card card-modern p-3 h-100 border-start border-4 border-warning">
            <div className="small text-muted">Lunch Tiffins Served ({date})</div>
            <div className="fs-3 fw-bold text-warning-emphasis">{sheet?.lunchPresentCount ?? 0}</div>
          </div>
        </div>
        <div className="col-6 col-md-4">
          <div className="card card-modern p-3 h-100 border-start border-4 border-primary">
            <div className="small text-muted">Dinner Tiffins Served ({date})</div>
            <div className="fs-3 fw-bold text-primary">{sheet?.dinnerPresentCount ?? 0}</div>
          </div>
        </div>
      </div>

      <div className="card card-modern overflow-hidden">
        <div className="card-header bg-white py-3 d-flex flex-wrap justify-content-between align-items-center gap-2">
          <ul className="nav nav-pills">
            <li className="nav-item">
              <button
                className={`nav-link fw-semibold ${session === 'LUNCH' ? 'active' : ''}`}
                onClick={() => setSession('LUNCH')}
              >
                <i className="bi bi-sun-fill me-1"></i> Lunch Section
              </button>
            </li>
            <li className="nav-item">
              <button
                className={`nav-link fw-semibold ${session === 'DINNER' ? 'active' : ''}`}
                onClick={() => setSession('DINNER')}
              >
                <i className="bi bi-moon-stars-fill me-1"></i> Dinner Section
              </button>
            </li>
          </ul>

          <div className="d-flex flex-wrap align-items-center gap-2">
            <div className="input-group input-group-sm" style={{ minWidth: 250, maxWidth: 320 }}>
              <span className="input-group-text bg-white"><i className="bi bi-search"></i></span>
              <input
                type="text"
                className="form-control"
                placeholder="Search ID, name or mobile..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
              />
              {searchQuery && (
                <button
                  type="button"
                  className="btn btn-outline-secondary"
                  title="Clear search"
                  onClick={() => setSearchQuery('')}
                >
                  <i className="bi bi-x-lg"></i>
                </button>
              )}
            </div>
            <button className="btn btn-sm btn-outline-success" onClick={() => handleMarkAll('PRESENT')} disabled={!filteredRows.length}>
              <i className="bi bi-check-all me-1"></i> Mark All Present
            </button>
            <button className="btn btn-sm btn-outline-danger" onClick={() => handleMarkAll('ABSENT')} disabled={!filteredRows.length}>
              Mark All Absent
            </button>
          </div>
        </div>

        {sheet?.rows?.length > 0 && (
          <div className="px-3 py-2 bg-light border-bottom small text-muted d-flex justify-content-between align-items-center">
            <span>
              Showing <strong>{filteredRows.length}</strong> of <strong>{sheet.rows.length}</strong> active customer(s)
              {searchQuery.trim() ? ` matching "${searchQuery.trim()}"` : ''}
            </span>
          </div>
        )}

        <div className="table-responsive">
          <table className="table table-hover mb-0">
            <thead className="table-light">
              <tr>
                <th>Customer ID</th>
                <th>Customer Name</th>
                <th>Mobile</th>
                <th>Month Tiffins (L / D / Total)</th>
                <th>{session} Status</th>
                <th className="text-end">Mark {session}</th>
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr><td colSpan="6" className="text-center py-4">Loading attendance sheet...</td></tr>
              ) : !sheet?.rows?.length ? (
                <tr><td colSpan="6" className="text-center py-4 text-muted">No active customers available for this date.</td></tr>
              ) : filteredRows.length === 0 ? (
                <tr>
                  <td colSpan="6" className="text-center py-4 text-muted">
                    No customers match "<strong>{searchQuery}</strong>".{' '}
                    <button type="button" className="btn btn-link btn-sm p-0 align-baseline" onClick={() => setSearchQuery('')}>
                      Clear search
                    </button>
                  </td>
                </tr>
              ) : filteredRows.map((row) => {
                const status = session === 'LUNCH' ? row.lunchStatus : row.dinnerStatus;
                const isSaving = savingId === row.customerId;
                return (
                  <tr key={row.customerId}>
                    <td><span className="badge bg-light text-dark border">{row.customerCode}</span></td>
                    <td className="fw-semibold">{row.customerName}</td>
                    <td className="text-muted small">{row.fullMobile}</td>
                    <td>
                      <span className="badge bg-warning bg-opacity-10 text-dark me-1">L: {row.monthlyLunchTiffins}</span>
                      <span className="badge bg-primary bg-opacity-10 text-primary me-1">D: {row.monthlyDinnerTiffins}</span>
                      <span className="badge bg-dark">Total: {row.monthlyTotalTiffins}</span>
                    </td>
                    <td>
                      {status === 'PRESENT' && <span className="badge bg-success">PRESENT</span>}
                      {status === 'ABSENT' && <span className="badge bg-danger">ABSENT</span>}
                      {!status && <span className="badge bg-secondary bg-opacity-50">NOT MARKED</span>}
                    </td>
                    <td className="text-end">
                      <div className="btn-group">
                        <button
                          disabled={isSaving}
                          onClick={() => handleMark(row, 'PRESENT')}
                          className={`btn btn-sm attendance-btn ${status === 'PRESENT' ? 'btn-success' : 'btn-outline-success'}`}
                        >
                          <i className="bi bi-check-lg me-1"></i> Present
                        </button>
                        <button
                          disabled={isSaving}
                          onClick={() => handleMark(row, 'ABSENT')}
                          className={`btn btn-sm attendance-btn ${status === 'ABSENT' ? 'btn-danger' : 'btn-outline-danger'}`}
                        >
                          <i className="bi bi-x-lg me-1"></i> Absent
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      {/* Audit History Modal */}
      {auditModal && (
        <div className="modal d-block" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
          <div className="modal-dialog modal-lg modal-dialog-scrollable">
            <div className="modal-content border-0 shadow">
              <div className="modal-header">
                <h5 className="modal-title fw-bold">Attendance Audit History</h5>
                <button type="button" className="btn-close" onClick={() => setAuditModal(false)}></button>
              </div>
              <div className="modal-body p-0">
                <table className="table table-sm table-striped mb-0">
                  <thead className="table-light">
                    <tr><th>Time</th><th>Action</th><th>Old</th><th>New</th><th>By</th><th>Details</th></tr>
                  </thead>
                  <tbody>
                    {auditLogs.length === 0 ? (
                      <tr><td colSpan="6" className="text-center py-4 text-muted">No attendance audit entries yet.</td></tr>
                    ) : auditLogs.map((log) => (
                      <tr key={log.id}>
                        <td className="small">{new Date(log.createdAt).toLocaleString()}</td>
                        <td><span className="badge bg-info text-dark">{log.action}</span></td>
                        <td>{log.oldValue || '-'}</td>
                        <td>{log.newValue || '-'}</td>
                        <td>{log.performedBy}</td>
                        <td className="small">{log.details}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
