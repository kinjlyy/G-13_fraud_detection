import { useNavigate, useLocation } from 'react-router-dom';
import { useState, useEffect } from 'react';

function Blocked() {
  const navigate = useNavigate();
  const location = useLocation();
  const { message, reasons, blockedUntil } = location.state || {};

  const defaultMessage = 'Your account has been temporarily locked due to suspicious activity.';
  const displayMessage = message || defaultMessage;

  const [timeLeft, setTimeLeft] = useState(0);

  useEffect(() => {
    if (!blockedUntil) return;

    const targetDate = new Date(blockedUntil).getTime();

    const updateTimer = () => {
      const now = new Date().getTime();
      const difference = targetDate - now;

      if (difference <= 0) {
        setTimeLeft(0);
      } else {
        setTimeLeft(Math.floor(difference / 1000));
      }
    };

    updateTimer(); // Initial call
    const intervalId = setInterval(updateTimer, 1000);

    return () => clearInterval(intervalId);
  }, [blockedUntil]);

  const formatTime = (seconds) => {
    if (seconds <= 0) return '00:00';
    const m = Math.floor(seconds / 60);
    const s = seconds % 60;
    return `${m}:${s.toString().padStart(2, '0')}`;
  };

  return (
    <div className="page-center">
      <div className="card blocked-card">
        <div className="blocked-screen">
          <div className="blocked-icon-container">
            <div className="blocked-icon">🚫</div>
            <div className="blocked-pulse"></div>
          </div>
          <h2>Access Blocked</h2>
          <p className="blocked-message">{displayMessage}</p>

          {reasons && reasons.length > 0 && (
            <div className="block-reasons">
              <h3>Reasons for block:</h3>
              <ul>
                {reasons.map((r, i) => <li key={i}>{r}</li>)}
              </ul>
            </div>
          )}

          {blockedUntil && timeLeft > 0 ? (
            <div className="block-timer">
              <p>Account unlocks in:</p>
              <div className="timer-display">{formatTime(timeLeft)}</div>
            </div>
          ) : (
             <p className="text-muted text-sm mt-3">
              If you believe this is a mistake, please contact support.
            </p>
          )}

          <button
            className="btn btn-primary mt-3"
            onClick={() => navigate('/login')}
          >
            Back to Login
          </button>
        </div>
      </div>
    </div>
  );
}

export default Blocked;
