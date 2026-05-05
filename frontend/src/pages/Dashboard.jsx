import { useNavigate } from 'react-router-dom';

function Dashboard() {
  const navigate = useNavigate();

  const handleLogout = () => {
    localStorage.removeItem('token');
    navigate('/login');
  };

  return (
    <div className="dashboard">
      <div className="dashboard-header">
        <h1>🛡️ G-13 Dashboard</h1>
        <button className="btn-logout" onClick={handleLogout}>
          Sign Out
        </button>
      </div>

      <div className="dashboard-welcome">
        <div className="status-badge">
          <span className="status-dot" />
          Authenticated
        </div>
        <h2>Welcome Back!</h2>
        <p>
          Your login was verified by the G-13 Fraud Detection Engine.
          <br />
          Risk scoring and analytics dashboard coming in Part 2.
        </p>
      </div>
    </div>
  );
}

export default Dashboard;
