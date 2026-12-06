import React, { useEffect, useState } from 'react';
import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  BarElement,
  PointElement,
  LineElement,
  ArcElement,
  Title,
  Tooltip,
  Legend,
  Filler
} from 'chart.js';
import { Bar, Line, Doughnut } from 'react-chartjs-2';
import api, { formatINR, extractErrorMessage } from '../api/client';

ChartJS.register(
  CategoryScale,
  LinearScale,
  BarElement,
  PointElement,
  LineElement,
  ArcElement,
  Title,
  Tooltip,
  Legend,
  Filler
);

export default function DashboardPage() {
  const now = new Date();
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadDashboard = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await api.get('/dashboard', { params: { year, month } });
      setData(res.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load dashboard data'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, [year, month]);

  const monthNames = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];

  const kpis = data ? [
    { label: 'Total Registered Customers', value: data.totalCustomers, icon: 'bi-people-fill', color: 'primary' },
    { label: 'Active Customers', value: data.activeCustomers, icon: 'bi-person-check-fill', color: 'success' },
    { label: "Today's Lunch Attendance", value: data.todayLunchAttendance, icon: 'bi-sun-fill', color: 'warning' },
    { label: "Today's Dinner Attendance", value: data.todayDinnerAttendance, icon: 'bi-moon-stars-fill', color: 'info' },
    { label: 'Monthly Tiffins Served', value: data.monthlyTotalTiffins, icon: 'bi-box2-heart-fill', color: 'secondary' },
    { label: 'Monthly Revenue (Billed/Est.)', value: formatINR(data.monthlyRevenue), icon: 'bi-graph-up-arrow', color: 'success' },
    { label: 'Pending Customer Payments', value: formatINR(data.pendingCustomerPayments), icon: 'bi-exclamation-circle-fill', color: 'danger' },
    { label: 'Advance Balance Held', value: formatINR(data.advancePaymentsBalance), icon: 'bi-wallet2', color: 'primary' }
  ] : [];

  const attendanceChartData = {
    labels: data?.dailyAttendanceChart?.map((p) => p.date) || [],
    datasets: [
      {
        label: 'Lunch Tiffins',
        data: data?.dailyAttendanceChart?.map((p) => p.lunchCount) || [],
        backgroundColor: 'rgba(249, 115, 22, 0.8)',
        borderRadius: 5
      },
      {
        label: 'Dinner Tiffins',
        data: data?.dailyAttendanceChart?.map((p) => p.dinnerCount) || [],
        backgroundColor: 'rgba(37, 99, 235, 0.8)',
        borderRadius: 5
      }
    ]
  };

  const revenueChartData = {
    labels: data?.monthlyRevenueChart?.map((p) => p.monthLabel) || [],
    datasets: [
      {
        label: 'Billed Revenue (₹)',
        data: data?.monthlyRevenueChart?.map((p) => Number(p.billedRevenue)) || [],
        borderColor: '#1d4ed8',
        backgroundColor: 'rgba(29, 78, 216, 0.12)',
        fill: true,
        tension: 0.35
      },
      {
        label: 'Payments Collected (₹)',
        data: data?.monthlyRevenueChart?.map((p) => Number(p.collectedAmount)) || [],
        borderColor: '#16a34a',
        backgroundColor: 'rgba(22, 163, 74, 0.08)',
        fill: true,
        tension: 0.35
      }
    ]
  };

  const customerDoughnutData = {
    labels: ['Active Customers', 'Inactive Customers'],
    datasets: [
      {
        data: [data?.activeCustomers || 0, data?.inactiveCustomers || 0],
        backgroundColor: ['#16a34a', '#94a3b8'],
        borderWidth: 0
      }
    ]
  };

  return (
    <div>
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-3 mb-4">
        <div>
          <h4 className="fw-bold mb-1">Owner Dashboard</h4>
          <p className="text-muted small mb-0">Live overview of customers, daily meals, revenue, and pending collections</p>
        </div>
        <div className="d-flex gap-2">
          <select className="form-select form-select-sm" value={month} onChange={(e) => setMonth(Number(e.target.value))}>
            {monthNames.map((m, idx) => (
              <option key={m} value={idx + 1}>{m}</option>
            ))}
          </select>
          <select className="form-select form-select-sm" value={year} onChange={(e) => setYear(Number(e.target.value))}>
            {[now.getFullYear() - 1, now.getFullYear(), now.getFullYear() + 1].map((y) => (
              <option key={y} value={y}>{y}</option>
            ))}
          </select>
        </div>
      </div>

      {error && <div className="alert alert-danger">{error}</div>}

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" role="status"></div>
        </div>
      ) : data && (
        <>
          <div className="row g-3 mb-4">
            {kpis.map((kpi) => (
              <div key={kpi.label} className="col-12 col-sm-6 col-xl-3">
                <div className="card stat-card h-100 p-3">
                  <div className="d-flex align-items-center justify-content-between">
                    <div>
                      <div className="text-muted small fw-medium mb-1">{kpi.label}</div>
                      <div className="fs-4 fw-bold text-dark">{kpi.value}</div>
                    </div>
                    <div className={`stat-icon bg-${kpi.color} bg-opacity-10 text-${kpi.color}`}>
                      <i className={`bi ${kpi.icon}`}></i>
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>

          <div className="row g-3">
            <div className="col-12 col-lg-7">
              <div className="card card-modern p-3 p-md-4 h-100">
                <div className="d-flex justify-content-between align-items-center mb-3">
                  <h6 className="fw-bold mb-0">Daily Lunch & Dinner Attendance ({monthNames[month - 1]} {year})</h6>
                </div>
                <div style={{ height: 290 }}>
                  <Bar
                    data={attendanceChartData}
                    options={{
                      responsive: true,
                      maintainAspectRatio: false,
                      plugins: { legend: { position: 'top' } },
                      scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
                    }}
                  />
                </div>
              </div>
            </div>

            <div className="col-12 col-lg-5">
              <div className="card card-modern p-3 p-md-4 h-100">
                <h6 className="fw-bold mb-3">Customer Status Split</h6>
                <div style={{ height: 220 }} className="d-flex justify-content-center">
                  <Doughnut
                    data={customerDoughnutData}
                    options={{ responsive: true, maintainAspectRatio: false }}
                  />
                </div>
                <div className="mt-3 pt-2 border-top d-flex justify-content-between small">
                  <span>Monthly Payments Collected:</span>
                  <strong className="text-success">{formatINR(data.monthlyCollectedPayments)}</strong>
                </div>
              </div>
            </div>

            <div className="col-12">
              <div className="card card-modern p-3 p-md-4">
                <h6 className="fw-bold mb-3">6-Month Revenue & Collection Overview</h6>
                <div style={{ height: 280 }}>
                  <Line
                    data={revenueChartData}
                    options={{
                      responsive: true,
                      maintainAspectRatio: false,
                      plugins: { legend: { position: 'top' } },
                      scales: { y: { beginAtZero: true } }
                    }}
                  />
                </div>
              </div>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
