import { useState, useMemo } from 'react';

function getRowClass(action) {
  if (!action) return '';
  const a = action.toUpperCase();
  if (a === 'BLOCKED' || a === 'BLOCK') return 'row-red';
  if (a === 'MFA' || a === 'MFA_REQUIRED') return 'row-yellow';
  return 'row-green';
}

function getBadgeClass(action) {
  if (!action) return 'badge-green';
  const a = action.toUpperCase();
  if (a === 'BLOCKED' || a === 'BLOCK') return 'badge-red';
  if (a === 'MFA' || a === 'MFA_REQUIRED') return 'badge-yellow';
  return 'badge-green';
}

export default function IncidentLog({ attempts }) {
  const [filter, setFilter] = useState('ALL');
  const [sortBy, setSortBy] = useState('timestamp');
  const [sortDir, setSortDir] = useState('desc');

  const filtered = useMemo(() => {
    let list = [...attempts];

    // Filter
    if (filter !== 'ALL') {
      list = list.filter((a) => {
        const action = (a.actionTaken || '').toUpperCase();
        if (filter === 'ALLOW') return action === 'ALLOWED' || action === 'ALLOW';
        if (filter === 'MFA') return action === 'MFA' || action === 'MFA_REQUIRED';
        if (filter === 'BLOCK') return action === 'BLOCKED' || action === 'BLOCK';
        return true;
      });
    }

    // Sort
    list.sort((a, b) => {
      let valA, valB;
      if (sortBy === 'riskScore') {
        valA = a.riskScore || 0;
        valB = b.riskScore || 0;
      } else {
        valA = a.timestamp || '';
        valB = b.timestamp || '';
      }
      if (valA < valB) return sortDir === 'asc' ? -1 : 1;
      if (valA > valB) return sortDir === 'asc' ? 1 : -1;
      return 0;
    });

    return list;
  }, [attempts, filter, sortBy, sortDir]);

  const handleSort = (field) => {
    if (sortBy === field) {
      setSortDir((d) => (d === 'asc' ? 'desc' : 'asc'));
    } else {
      setSortBy(field);
      setSortDir('desc');
    }
  };

  const sortIcon = (field) => {
    if (sortBy !== field) return ' ↕';
    return sortDir === 'asc' ? ' ↑' : ' ↓';
  };

  return (
    <div className="incident-log">
      {/* Filter bar */}
      <div className="log-filters">
        {['ALL', 'ALLOW', 'MFA', 'BLOCK'].map((f) => (
          <button
            key={f}
            className={`filter-btn ${filter === f ? 'filter-active' : ''} ${f === 'ALLOW' ? 'filter-green' : ''} ${f === 'MFA' ? 'filter-yellow' : ''} ${f === 'BLOCK' ? 'filter-red' : ''}`}
            onClick={() => setFilter(f)}
          >
            {f}
            {f !== 'ALL' && (
              <span className="filter-count">
                {attempts.filter((a) => {
                  const action = (a.actionTaken || '').toUpperCase();
                  if (f === 'ALLOW') return action === 'ALLOWED' || action === 'ALLOW';
                  if (f === 'MFA') return action === 'MFA' || action === 'MFA_REQUIRED';
                  if (f === 'BLOCK') return action === 'BLOCKED' || action === 'BLOCK';
                  return false;
                }).length}
              </span>
            )}
          </button>
        ))}
      </div>

      {/* Table */}
      <div className="log-table-wrapper">
        <table className="log-table">
          <thead>
            <tr>
              <th
                className="sortable"
                onClick={() => handleSort('timestamp')}
              >
                Time{sortIcon('timestamp')}
              </th>
              <th>User Email</th>
              <th>IP Address</th>
              <th>Location</th>
              <th>Device</th>
              <th>Browser</th>
              <th
                className="sortable"
                onClick={() => handleSort('riskScore')}
              >
                Risk Score{sortIcon('riskScore')}
              </th>
              <th>Action</th>
              <th>Reasons</th>
            </tr>
          </thead>
          <tbody>
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={9} className="log-empty">
                  No records found
                </td>
              </tr>
            ) : (
              filtered.map((a, i) => (
                <tr key={a.id || i} className={getRowClass(a.actionTaken)}>
                  <td className="mono td-time">{a.timestamp}</td>
                  <td className="td-email">{a.userEmail || 'Unknown'}</td>
                  <td className="mono">{a.ipAddress}</td>
                  <td>
                    {a.city && a.city !== 'Unknown' ? `${a.city}, ` : ''}
                    {a.country || 'Unknown'}
                  </td>
                  <td>{a.deviceType || '—'}</td>
                  <td>{a.browser || '—'}</td>
                  <td>
                    <span className={`risk-badge ${(a.riskScore || 0) > 70 ? 'risk-high' : (a.riskScore || 0) > 30 ? 'risk-med' : 'risk-low'}`}>
                      {a.riskScore || 0}
                    </span>
                  </td>
                  <td>
                    <span className={`action-badge ${getBadgeClass(a.actionTaken)}`}>
                      {a.actionTaken || 'ALLOWED'}
                    </span>
                  </td>
                  <td className="td-reasons">{a.riskReasons || '—'}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
