import { useState } from 'react';
import { useNavigate } from 'react-router-dom';

const API_URL = 'http://localhost:8080/api/auth/login';

function Login() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      const response = await fetch(API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      });

      const data = await response.json();

      switch (data.status) {
        case 'SUCCESS':
          // Store token and user info for future requests/dashboard
          if (data.token) localStorage.setItem('token', data.token);
          if (data.userName) localStorage.setItem('userName', data.userName);
          if (data.lastLoginCity) localStorage.setItem('lastLoginCity', data.lastLoginCity);
          if (data.lastLoginCountry) localStorage.setItem('lastLoginCountry', data.lastLoginCountry);
          navigate('/dashboard');
          break;

        case 'MFA_REQUIRED':
          navigate('/otp', { 
            state: { 
              email, 
              sessionToken: data.sessionToken,
              reasons: data.reasons,
              riskScore: data.riskScore
            } 
          });
          break;

        case 'BLOCKED':
          navigate('/blocked', { 
            state: { 
              message: data.message,
              reasons: data.reasons,
              blockedUntil: data.blockedUntil
            } 
          });
          break;

        case 'INVALID_CREDENTIALS':
          setError(data.message || 'Invalid email or password.');
          break;

        default:
          setError('An unexpected error occurred.');
      }
    } catch (err) {
      setError('Unable to connect to the server. Please try again.');
      console.error('Login error:', err);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="page-center">
      <div className={`card ${loading ? 'scanning' : ''}`}>
        {loading && <div className="scanner-line"></div>}
        {/* Brand */}
        <div className="brand">
          <div className="brand-icon">🛡️</div>
          <h1>G-13 Sentinel</h1>
          <p>Fraud Detection System</p>
        </div>

        {/* Error */}
        {error && (
          <div className="error-message">
            <span>⚠️</span>
            <span>{error}</span>
          </div>
        )}

        {/* Login Form */}
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="email">
              Email Address
            </label>
            <input
              id="email"
              type="email"
              className="form-input"
              placeholder="you@example.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              autoComplete="email"
              autoFocus
              disabled={loading}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="password">
              Password
            </label>
            <input
              id="password"
              type="password"
              className="form-input"
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              autoComplete="current-password"
              disabled={loading}
            />
          </div>

          <button
            type="submit"
            className="btn btn-primary"
            disabled={loading || !email || !password}
          >
            {loading ? (
              <>
                <span className="btn-spinner" />
                Analyzing Risk...
              </>
            ) : (
              'Sign In'
            )}
          </button>
        </form>

        <p className="text-center text-muted text-sm mt-3">
          Protected by G-13 Fraud Detection Engine
        </p>
      </div>
    </div>
  );
}

export default Login;
