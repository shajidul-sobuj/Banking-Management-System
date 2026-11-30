import React from 'react';

export default function AuditLogViewer({ auditData, onRefresh }) {
  const entries = auditData?.entries || [];

  return (
    <section className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">Server-Side File Handling — Live Audit Log</h2>
          <p className="card-subtitle">
            Read directly from backend file{' '}
            <code className="mono">{auditData?.file || 'storage/logs/bank-audit.log'}</code> using
            Java NIO (<code>java.nio.file.Files</code>)
          </p>
        </div>

        <button type="button" className="btn btn-secondary" onClick={onRefresh}>
          Refresh Log File
        </button>
      </div>

      <div className="card-body">
        {entries.length === 0 ? (
          <div className="empty-state">No audit entries written yet.</div>
        ) : (
          <div className="log-terminal" role="log" aria-label="Backend audit log entries">
            {entries.map((line, index) => (
              <div key={index} className="log-line">
                {line}
              </div>
            ))}
          </div>
        )}
      </div>
    </section>
  );
}
