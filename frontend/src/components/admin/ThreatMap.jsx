import { useState, memo } from 'react';
import {
  ComposableMap,
  Geographies,
  Geography,
  Marker,
  ZoomableGroup,
} from 'react-simple-maps';

const GEO_URL = 'https://cdn.jsdelivr.net/npm/world-atlas@2/countries-110m.json';

function getMarkerColor(action) {
  if (!action) return '#22c55e';
  const a = action.toUpperCase();
  if (a === 'BLOCKED' || a === 'BLOCK') return '#ef4444';
  if (a === 'MFA' || a === 'MFA_REQUIRED') return '#f59e0b';
  return '#22c55e';
}

function getMarkerGlow(action) {
  if (!action) return 'rgba(34,197,94,0.5)';
  const a = action.toUpperCase();
  if (a === 'BLOCKED' || a === 'BLOCK') return 'rgba(239,68,68,0.5)';
  if (a === 'MFA' || a === 'MFA_REQUIRED') return 'rgba(245,158,11,0.5)';
  return 'rgba(34,197,94,0.5)';
}

const ThreatMap = memo(function ThreatMap({ data }) {
  const [tooltip, setTooltip] = useState(null);
  const [position, setPosition] = useState({ coordinates: [0, 20], zoom: 1 });

  return (
    <div className="threat-map-container">
      {/* Legend */}
      <div className="map-legend">
        <div className="legend-item">
          <span className="legend-dot" style={{ background: '#22c55e' }} />
          <span>ALLOW</span>
        </div>
        <div className="legend-item">
          <span className="legend-dot" style={{ background: '#f59e0b' }} />
          <span>MFA</span>
        </div>
        <div className="legend-item">
          <span className="legend-dot" style={{ background: '#ef4444' }} />
          <span>BLOCK</span>
        </div>
      </div>

      <ComposableMap
        projectionConfig={{ scale: 147, center: [0, 20] }}
        style={{ width: '100%', height: '100%' }}
      >
        <ZoomableGroup
          zoom={position.zoom}
          center={position.coordinates}
          onMoveEnd={setPosition}
          minZoom={1}
          maxZoom={8}
        >
          <Geographies geography={GEO_URL}>
            {({ geographies }) =>
              geographies.map((geo) => (
                <Geography
                  key={geo.rsmKey}
                  geography={geo}
                  fill="#1a2342"
                  stroke="#2a3a5c"
                  strokeWidth={0.5}
                  style={{
                    default: { outline: 'none' },
                    hover: { fill: '#243056', outline: 'none' },
                    pressed: { outline: 'none' },
                  }}
                />
              ))
            }
          </Geographies>

          {data.map((point, idx) => {
            if (!point.latitude || !point.longitude) return null;
            const color = getMarkerColor(point.actionTaken);
            const glow = getMarkerGlow(point.actionTaken);
            return (
              <Marker
                key={point.id || idx}
                coordinates={[point.longitude, point.latitude]}
                onClick={() => setTooltip(tooltip?.id === point.id ? null : point)}
              >
                {/* Glow ring */}
                <circle
                  r={point.isNew ? 12 : 6}
                  fill={glow}
                  className={point.isNew ? 'marker-pulse' : ''}
                  style={{ transition: 'r 0.5s ease' }}
                />
                {/* Core dot */}
                <circle
                  r={4}
                  fill={color}
                  stroke="#0d1525"
                  strokeWidth={1}
                  style={{ cursor: 'pointer' }}
                />
              </Marker>
            );
          })}
        </ZoomableGroup>
      </ComposableMap>

      {/* Tooltip popup */}
      {tooltip && (
        <div className="map-tooltip" onClick={() => setTooltip(null)}>
          <div className="map-tooltip-inner" onClick={(e) => e.stopPropagation()}>
            <button className="tooltip-close" onClick={() => setTooltip(null)}>✕</button>
            <div className="tooltip-header">
              <span
                className="tooltip-action-badge"
                style={{ background: getMarkerColor(tooltip.actionTaken) }}
              >
                {tooltip.actionTaken}
              </span>
              <span className="tooltip-score">
                Score: {tooltip.riskScore}
              </span>
            </div>
            <div className="tooltip-row">
              <span className="tooltip-label">IP</span>
              <span className="tooltip-value mono">{tooltip.ipAddress}</span>
            </div>
            <div className="tooltip-row">
              <span className="tooltip-label">Location</span>
              <span className="tooltip-value">
                {tooltip.city ? `${tooltip.city}, ` : ''}{tooltip.country}
              </span>
            </div>
            <div className="tooltip-row">
              <span className="tooltip-label">Time</span>
              <span className="tooltip-value">{tooltip.timestamp}</span>
            </div>
            {tooltip.riskReasons && (
              <div className="tooltip-reasons">
                <span className="tooltip-label">Reasons</span>
                <span className="tooltip-value">{tooltip.riskReasons}</span>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
});

export default ThreatMap;
