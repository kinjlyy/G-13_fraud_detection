import { useNavigate, useLocation } from 'react-router-dom';

function Blocked() {
  const navigate = useNavigate();
  const location = useLocation();
  const message =
    location.state?.message ||
    'Your account has been temporarily locked due to suspicious activity.';

  return (
    <div className="page-center">
      <div className="card">
        <div className="blocked-screen">
          <div className="blocked-icon">🚫</div>
          <h2>Access Blocked</h2>
          <p>{message}</p>
          <p className="text-muted text-sm">
            If you believe this is a mistake, please contact support or try
            again later.
          </p>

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
