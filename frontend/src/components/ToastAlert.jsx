import React from 'react';

export function FeedbackBanner({ feedback, onClose }) {
  if (!feedback || !feedback.message) return null;
  const isError = feedback.type === 'danger';
  return (
    <div className={`alert alert-${isError ? 'danger' : 'success'} alert-dismissible fade show shadow-sm`} role="alert">
      <i className={`bi ${isError ? 'bi-exclamation-triangle-fill' : 'bi-check-circle-fill'} me-2`}></i>
      {feedback.message}
      <button type="button" className="btn-close" onClick={onClose}></button>
    </div>
  );
}

export function ConfirmModal({ show, title, message, confirmLabel = 'Confirm', confirmVariant = 'danger', onConfirm, onCancel, busy }) {
  if (!show) return null;
  return (
    <div className="modal d-block" tabIndex="-1" style={{ backgroundColor: 'rgba(15,23,42,0.5)' }}>
      <div className="modal-dialog modal-dialog-centered">
        <div className="modal-content border-0 shadow">
          <div className="modal-header">
            <h5 className="modal-title fw-bold">{title}</h5>
            <button type="button" className="btn-close" onClick={onCancel}></button>
          </div>
          <div className="modal-body">{message}</div>
          <div className="modal-footer">
            <button type="button" className="btn btn-light" onClick={onCancel} disabled={busy}>Cancel</button>
            <button type="button" className={`btn btn-${confirmVariant}`} onClick={onConfirm} disabled={busy}>
              {busy ? 'Processing...' : confirmLabel}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
