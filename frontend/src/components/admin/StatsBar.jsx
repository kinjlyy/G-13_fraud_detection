export default function StatsBar({ stats }) {
  const cards = [
    {
      label: 'Total Logins Today',
      value: stats.totalLoginsToday,
      icon: '🔐',
      color: 'stat-green',
      bg: 'stat-bg-green',
    },
    {
      label: 'Suspicious Attempts',
      value: stats.suspiciousAttempts,
      icon: '⚠️',
      color: 'stat-yellow',
      bg: 'stat-bg-yellow',
    },
    {
      label: 'Blocked IPs',
      value: stats.blockedIps,
      icon: '🚫',
      color: 'stat-red',
      bg: 'stat-bg-red',
    },
    {
      label: 'Active Threats',
      value: stats.activeThreats,
      icon: '🔴',
      color: stats.activeThreats > 0 ? 'stat-red stat-pulse' : 'stat-green',
      bg: stats.activeThreats > 0 ? 'stat-bg-red' : 'stat-bg-green',
    },
  ];

  return (
    <div className="stats-bar">
      {cards.map((card, i) => (
        <div key={i} className={`stat-card ${card.bg}`}>
          <div className="stat-icon">{card.icon}</div>
          <div className="stat-info">
            <span className={`stat-value ${card.color}`}>{card.value}</span>
            <span className="stat-label">{card.label}</span>
          </div>
        </div>
      ))}
    </div>
  );
}
