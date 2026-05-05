import { useState, useEffect, useCallback, useRef } from 'react';
import StatsBar from '../components/admin/StatsBar';
import ThreatMap from '../components/admin/ThreatMap';
import IncidentLog from '../components/admin/IncidentLog';
import RuleConfig from '../components/admin/RuleConfig';
import '../admin.css';

const API_BASE = 'http://localhost:8080/api/admin';

export default function AdminDashboard() {
  const [stats, setStats] = useState({ totalLoginsToday: 0, suspiciousAttempts: 0, blockedIps: 0, activeThreats: 0 });
  const [mapData, setMapData] = useState([]);
  const [attempts, setAttempts] = useState([]);
  const [lastRefresh, setLastRefresh] = useState(new Date());
  const prevMapIdsRef = useRef(new Set());

  const fetchStats = useCallback(async () => {
    try {
      const res = await fetch(`${API_BASE}/stats`);
      if (res.ok) setStats(await res.json());
    } catch (e) { console.error('Stats fetch failed:', e); }
  }, []);

  const fetchMapData = useCallback(async () => {
    try {
      const res = await fetch(`${API_BASE}/map-data`);
      if (res.ok) {
        const data = await res.json();
        const prevIds = prevMapIdsRef.current;
        const enriched = data.map(d => ({
          ...d,
          isNew: !prevIds.has(d.id)
        }));
        prevMapIdsRef.current = new Set(data.map(d => d.id));
        setMapData(enriched);
      }
    } catch (e) { console.error('Map data fetch failed:', e); }
  }, []);

  const fetchAttempts = useCallback(async () => {
    try {
      const res = await fetch(`${API_BASE}/attempts?limit=100`);
      if (res.ok) setAttempts(await res.json());
    } catch (e) { console.error('Attempts fetch failed:', e); }
  }, []);

  // Initial load
  useEffect(() => {
    fetchStats();
    fetchMapData();
    fetchAttempts();
  }, [fetchStats, fetchMapData, fetchAttempts]);

  // Stats auto-refresh every 30s
  useEffect(() => {
    const id = setInterval(() => {
      fetchStats();
      fetchAttempts();
      setLastRefresh(new Date());
    }, 30000);
    return () => clearInterval(id);
  }, [fetchStats, fetchAttempts]);

  // Map data poll every 10s
  useEffect(() => {
    const id = setInterval(fetchMapData, 10000);
    return () => clearInterval(id);
  }, [fetchMapData]);

  return (
    <div className="admin-dashboard">
      {/* Header */}
      <header className="admin-header">
        <div className="admin-header-left">
          <div className="admin-logo">
            <div className="admin-logo-icon">🛡️</div>
            <div>
              <h1>G-13 Security Operations</h1>
              <p className="admin-subtitle">Fraud Detection Command Center</p>
            </div>
          </div>
        </div>
        <div className="admin-header-right">
          <div className="live-indicator">
            <span className="live-dot" />
            <span>LIVE</span>
          </div>
          <span className="last-refresh">
            Last refresh: {lastRefresh.toLocaleTimeString()}
          </span>
        </div>
      </header>

      {/* Stats Bar */}
      <StatsBar stats={stats} />

      {/* Threat Map */}
      <section className="admin-section">
        <div className="section-header">
          <h2>🌍 Global Threat Map</h2>
          <span className="section-badge">{mapData.length} events today</span>
        </div>
        <ThreatMap data={mapData} />
      </section>

      {/* Incident Log */}
      <section className="admin-section">
        <div className="section-header">
          <h2>📋 Incident Log</h2>
          <span className="section-badge">Last 100 records</span>
        </div>
        <IncidentLog attempts={attempts} />
      </section>

      {/* Rule Configuration */}
      <section className="admin-section">
        <div className="section-header">
          <h2>⚙️ Rule Configuration</h2>
        </div>
        <RuleConfig />
      </section>
    </div>
  );
}
