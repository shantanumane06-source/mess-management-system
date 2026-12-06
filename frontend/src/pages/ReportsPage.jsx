import React, { useEffect, useState } from 'react';
import api, { downloadBlob, extractErrorMessage } from '../api/client';
import { FeedbackBanner } from '../components/ToastAlert';

const REPORT_TYPES = [
  { key: 'DAILY_ATTENDANCE', label: 'Daily Attendance', filter: 'DATE' },
  { key: 'MONTHLY_ATTENDANCE', label: 'Monthly Attendance', filter: 'MONTH' },
  { key: 'CUSTOMER_TIFFIN', label: 'Customer-wise Tiffins', filter: 'MONTH' },
  { key: 'MONTHLY_REVENUE', label: 'Monthly Revenue', filter: 'MONTH' },
  { key: 'PENDING_PAYMENTS', label: 'Pending Payments', filter: 'NONE' },
  { key: 'ADVANCE_PAYMENTS', label: 'Advance Payments', filter: 'NONE' },
  { key: 'CUSTOMERS_STATUS', label: 'Active / Inactive Customers', filter: 'STATUS' }
];

export default function ReportsPage() {
  const now = new Date();
  const [type, setType] = useState('CUSTOMER_TIFFIN');
  const [date, setDate] = useState(now.toISOString().split('T')[0]);
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [status, setStatus] = useState('');
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [feedback, setFeedback] = useState(null);

  const monthNames = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];

  const activeMeta = REPORT_TYPES.find((r) => r.key === type);

  const buildParams = () => {
    const params = {};
    if (activeMeta?.filter === 'DATE') params.date = date;
    if (activeMeta?.filter === 'MONTH') {
      params.year = year;
      params.month = month;
    }
    if (activeMeta?.filter === 'STATUS' && status) params.status = status;
    return params;
  };

  const loadReport = async () => {
    setLoading(true);
    try {
      const { data } = await api.get(`/reports/${type}`, { params: buildParams() });
      setReport(data);
    } catch (err) {
      setFeedback({ type: 'danger', message: extractErrorMessage(err) });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReport();
  }, [type, date, year, month, status]);

  const exportUrl = (fmt) => {
    const qs = new URLSearchParams(buildParams()).toString();
    return `/reports/${type}/export/${fmt}${qs ? '?' + qs : ''}`;
  };

  return (
    <div>
      <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
        <div>
          <h4 className="fw-bold mb-1">Reports & Exports</h4>
          <p className="text-muted small mb-0">View and export attendance, tiffin counts, revenue, pending & advance reports to PDF or Excel</p>
        </div>
        <div className="d-flex gap-2">
          <button className="btn btn-outline-danger btn-sm" onClick={() => downloadBlob(exportUrl('pdf'), `${type.toLowerCase()}.pdf`)}>
            <i className="bi bi-file-earmark-pdf me-1"></i> Export PDF
          </button>
          <button className="btn btn-outline-success btn-sm" onClick={() => downloadBlob(exportUrl('excel'), `${type.toLowerCase()}.xlsx`)}>
            <i className="bi bi-file-earmark-excel me-1"></i> Export Excel
          </button>
        </div>
      </div>

      <FeedbackBanner feedback={feedback} onClose={() => setFeedback(null)} />

      <div className="card card-modern p-3 mb-3">
        <div className="d-flex flex-wrap gap-2 mb-3">
          {REPORT_TYPES.map((r) => (
            <button
              key={r.key}
              className={`btn btn-sm ${type === r.key ? 'btn-primary' : 'btn-outline-secondary'}`}
              onClick={() => setType(r.key)}
            >
              {r.label}
            </button>
          ))}
        </div>

        <div className="row g-2 align-items-center">
          {activeMeta?.filter === 'DATE' && (
            <div className="col-md-3">
              <label className="form-label small fw-semibold mb-1">Select Date</label>
              <input type="date" className="form-control form-control-sm" value={date} onChange={(e) => setDate(e.target.value)} />
            </div>
          )}
          {activeMeta?.filter === 'MONTH' && (
            <>
              <div className="col-6 col-md-2">
                <select className="form-select form-select-sm" value={month} onChange={(e) => setMonth(Number(e.target.value))}>
                  {monthNames.map((m, i) => <option key={m} value={i + 1}>{m}</option>)}
                </select>
              </div>
              <div className="col-6 col-md-2">
                <select className="form-select form-select-sm" value={year} onChange={(e) => setYear(Number(e.target.value))}>
                  {[now.getFullYear() - 1, now.getFullYear(), now.getFullYear() + 1].map((y) => (
                    <option key={y} value={y}>{y}</option>
                  ))}
                </select>
              </div>
            </>
          )}
          {activeMeta?.filter === 'STATUS' && (
            <div className="col-md-3">
              <select className="form-select form-select-sm" value={status} onChange={(e) => setStatus(e.target.value)}>
                <option value="">All (Active & Inactive)</option>
                <option value="ACTIVE">Active Customers Only</option>
                <option value="INACTIVE">Inactive Customers Only</option>
              </select>
            </div>
          )}
        </div>
      </div>

      <div className="card card-modern overflow-hidden">
        <div className="card-header bg-white fw-bold">{report?.title || 'Report'}</div>
        <div className="table-responsive">
          <table className="table table-hover table-sm mb-0">
            <thead className="table-light">
              <tr>
                {report?.headers?.map((h) => <th key={h}>{h}</th>)}
              </tr>
            </thead>
            <tbody>
              {loading ? (
                <tr><td colSpan={report?.headers?.length || 5} className="text-center py-4">Loading report...</td></tr>
              ) : !report?.rows?.length ? (
                <tr><td colSpan={report?.headers?.length || 5} className="text-center py-4 text-muted">No rows found for selected filter.</td></tr>
              ) : report.rows.map((row, idx) => (
                <tr key={idx}>
                  {row.map((cell, cIdx) => <td key={cIdx}>{cell}</td>)}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
