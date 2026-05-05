import { useState, useEffect } from 'react';

const API_BASE = 'http://localhost:8080/api/admin';

export default function RuleConfig() {
  const [config, setConfig] = useState({
    maxFailedAttempts: 5,
    velocityWindowSeconds: 60,
    flaggedCountries: '',
    impossibleTravelEnabled: true,
  });
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);

  // Load current config
  useEffect(() => {
    (async () => {
      try {
        const res = await fetch(`${API_BASE}/config`);
        if (res.ok) {
          const data = await res.json();
          setConfig({
            maxFailedAttempts: data.maxFailedAttempts ?? 5,
            velocityWindowSeconds: data.velocityWindowSeconds ?? 60,
            flaggedCountries: data.flaggedCountries ?? '',
            impossibleTravelEnabled: data.impossibleTravelEnabled ?? true,
          });
        }
      } catch (e) { console.error('Failed to load config:', e); }
    })();
  }, []);

  const handleSave = async () => {
    setSaving(true);
    setSaved(false);
    try {
      const res = await fetch(`${API_BASE}/config`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(config),
      });
      if (res.ok) {
        setSaved(true);
        setTimeout(() => setSaved(false), 3000);
      }
    } catch (e) {
      console.error('Failed to save config:', e);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="rule-config">
      <div className="config-grid">
        {/* Slider: Max Failed Attempts */}
        <div className="config-card">
          <div className="config-card-header">
            <span className="config-icon">🚧</span>
            <h3>Block After Failed Attempts</h3>
          </div>
          <p className="config-desc">
            Block an IP after this many failed login attempts within the velocity window.
          </p>
          <div className="slider-group">
            <input
              type="range"
              min="1"
              max="20"
              value={config.maxFailedAttempts}
              onChange={(e) =>
                setConfig({ ...config, maxFailedAttempts: +e.target.value })
              }
              className="config-slider"
            />
            <span className="slider-value">{config.maxFailedAttempts}</span>
          </div>
        </div>

        {/* Slider: Velocity Window */}
        <div className="config-card">
          <div className="config-card-header">
            <span className="config-icon">⏱️</span>
            <h3>Velocity Window (seconds)</h3>
          </div>
          <p className="config-desc">
            Time window in seconds for counting failed login attempts.
          </p>
          <div className="slider-group">
            <input
              type="range"
              min="10"
              max="300"
              step="5"
              value={config.velocityWindowSeconds}
              onChange={(e) =>
                setConfig({ ...config, velocityWindowSeconds: +e.target.value })
              }
              className="config-slider"
            />
            <span className="slider-value">{config.velocityWindowSeconds}s</span>
          </div>
        </div>

        {/* Text input: Flagged Countries */}
        <div className="config-card">
          <div className="config-card-header">
            <span className="config-icon">🌐</span>
            <h3>Flagged Countries</h3>
          </div>
          <p className="config-desc">
            Comma-separated list of countries to flag as high-risk.
          </p>
          <input
            type="text"
            className="config-input"
            placeholder="e.g. North Korea, Iran, Russia"
            value={config.flaggedCountries}
            onChange={(e) =>
              setConfig({ ...config, flaggedCountries: e.target.value })
            }
          />
        </div>

        {/* Toggle: Impossible Travel */}
        <div className="config-card">
          <div className="config-card-header">
            <span className="config-icon">✈️</span>
            <h3>Impossible Travel Detection</h3>
          </div>
          <p className="config-desc">
            Detects physically impossible logins from distant locations in a short time.
          </p>
          <div className="toggle-group">
            <label className="toggle-switch">
              <input
                type="checkbox"
                checked={config.impossibleTravelEnabled}
                onChange={(e) =>
                  setConfig({ ...config, impossibleTravelEnabled: e.target.checked })
                }
              />
              <span className="toggle-slider" />
            </label>
            <span className={`toggle-label ${config.impossibleTravelEnabled ? 'toggle-on' : 'toggle-off'}`}>
              {config.impossibleTravelEnabled ? 'Enabled' : 'Disabled'}
            </span>
          </div>
        </div>
      </div>

      {/* Save button */}
      <div className="config-actions">
        <button
          className="config-save-btn"
          onClick={handleSave}
          disabled={saving}
        >
          {saving ? (
            <>
              <span className="btn-spinner" />
              Saving...
            </>
          ) : saved ? (
            '✓ Saved Successfully'
          ) : (
            '💾 Save Configuration'
          )}
        </button>
      </div>
    </div>
  );
}
