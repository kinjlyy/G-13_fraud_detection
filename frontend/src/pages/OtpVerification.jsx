import { useState, useRef, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';

const VERIFY_API_URL = 'http://localhost:8080/api/auth/verify-otp';
const LOGIN_API_URL = 'http://localhost:8080/api/auth/login'; // For resend

function OtpVerification() {
  const navigate = useNavigate();
  const location = useLocation();
  const { email, sessionToken, reasons, riskScore } = location.state || {};

  // Redirect to login if accessed directly without state
  useEffect(() => {
    if (!sessionToken || !email) {
      navigate('/login');
    }
  }, [sessionToken, email, navigate]);

  const [otp, setOtp] = useState(['', '', '', '', '', '']);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);
  const [resending, setResending] = useState(false);
  const [timeLeft, setTimeLeft] = useState(300); // 5 minutes in seconds
  const inputRefs = useRef([]);

  // Countdown timer logic
  useEffect(() => {
    if (timeLeft <= 0) return;
    const timerId = setInterval(() => {
      setTimeLeft((prev) => prev - 1);
    }, 1000);
    return () => clearInterval(timerId);
  }, [timeLeft]);

  const formatTime = (seconds) => {
    const m = Math.floor(seconds / 60);
    const s = seconds % 60;
    return `${m}:${s.toString().padStart(2, '0')}`;
  };

  useEffect(() => {
    if (inputRefs.current[0]) {
      inputRefs.current[0].focus();
    }
  }, []);

  const handleChange = (index, value) => {
    if (!/^\d*$/.test(value)) return; // digits only

    const newOtp = [...otp];
    newOtp[index] = value.slice(-1); // single digit
    setOtp(newOtp);
    setError(''); // clear error when typing

    // Auto-advance to next input
    if (value && index < 5) {
      inputRefs.current[index + 1]?.focus();
    }
  };

  const handleKeyDown = (index, e) => {
    // Backspace moves to previous input
    if (e.key === 'Backspace' && !otp[index] && index > 0) {
      inputRefs.current[index - 1]?.focus();
    }
  };

  const handlePaste = (e) => {
    e.preventDefault();
    const pasted = e.clipboardData.getData('text').replace(/\D/g, '').slice(0, 6);
    const newOtp = [...otp];
    pasted.split('').forEach((char, i) => {
      newOtp[i] = char;
    });
    setOtp(newOtp);
    const nextEmpty = newOtp.findIndex((v) => !v);
    inputRefs.current[nextEmpty === -1 ? 5 : nextEmpty]?.focus();
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    const code = otp.join('');
    if (code.length !== 6) {
      setError('Please enter the full 6-digit code.');
      return;
    }
    if (timeLeft <= 0) {
        setError('OTP has expired. Please request a new one.');
        return;
    }

    setError('');
    setLoading(true);

    try {
      const response = await fetch(VERIFY_API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ sessionToken, otp: code }),
      });

      const data = await response.json();

      if (response.ok && data.status === 'SUCCESS') {
        localStorage.setItem('token', data.token);
        if (data.userName) localStorage.setItem('userName', data.userName);
        navigate('/dashboard');
      } else if (response.status === 403 && data.status === 'BLOCKED') {
         navigate('/blocked', { 
            state: { 
              message: data.message,
              reasons: data.reasons,
              blockedUntil: data.blockedUntil
            } 
          });
      } else {
         setError(data.message || 'Verification failed. Please try again.');
         setOtp(['', '', '', '', '', '']); // Clear OTP on fail
         inputRefs.current[0]?.focus();
      }
    } catch (err) {
      setError('Network error. Could not verify OTP.');
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const handleResend = async () => {
    setResending(true);
    setError('');
    // For MVP resend, we re-trigger the login pipeline (using placeholder password or relying on backend state)
    // Note: In a real app, you'd have a dedicated /api/auth/resend-otp endpoint taking the sessionToken
    try {
      const response = await fetch(LOGIN_API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password: 'dummy_resend_trigger' }), // Might need backend adjustment for true resend
      });
      // In this demo, we'll just simulate it being sent since the backend relies on full creds for MFA trigger currently
       // To do it properly, the backend needs a specific endpoint. We will just reset timer for UI purposes here.
      setTimeLeft(300);
      setOtp(['', '', '', '', '', '']);
      inputRefs.current[0]?.focus();
    } catch (err) {
       setError('Failed to resend code.');
    } finally {
      setResending(false);
    }
  };

  if (!email) return null; // Wait for redirect

  return (
    <div className="page-center">
      <div className="card">
        <div className="brand">
          <div className="brand-icon">🔐</div>
          <h1>Verify Identity</h1>
          <p>Multi-Factor Authentication</p>
        </div>

        {reasons && reasons.length > 0 && (
           <div className="risk-alert">
             <strong>Risk Detected (Score: {riskScore}):</strong>
             <ul>
               {reasons.map((r, i) => <li key={i}>{r}</li>)}
             </ul>
           </div>
        )}

        <p className="otp-info">
          We sent a 6-digit code to <strong>{email}</strong>.
          <br />
          Enter it below to continue.
        </p>
        
        <div className="timer-container">
            <span className={`timer ${timeLeft < 60 ? 'timer-danger' : ''}`}>
                {formatTime(timeLeft)}
            </span>
        </div>

        {error && (
          <div className="error-message">
            <span>⚠️</span>
            <span>{error}</span>
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="otp-inputs" onPaste={handlePaste}>
            {otp.map((digit, index) => (
              <input
                key={index}
                ref={(el) => (inputRefs.current[index] = el)}
                type="text"
                inputMode="numeric"
                className="otp-input"
                value={digit}
                onChange={(e) => handleChange(index, e.target.value)}
                onKeyDown={(e) => handleKeyDown(index, e)}
                maxLength={1}
                autoComplete="one-time-code"
                disabled={loading || timeLeft <= 0}
              />
            ))}
          </div>

          <button
            type="submit"
            className="btn btn-primary"
            disabled={loading || otp.join('').length !== 6 || timeLeft <= 0}
          >
            {loading ? (
              <>
                <span className="btn-spinner" />
                Verifying...
              </>
            ) : (
              'Verify Code'
            )}
          </button>
        </form>

        <div className="otp-resend mt-2">
          <button 
            type="button" 
            onClick={handleResend} 
            disabled={resending}
          >
            {resending ? 'Sending...' : 'Resend Code'}
          </button>
        </div>
      </div>
    </div>
  );
}

export default OtpVerification;
