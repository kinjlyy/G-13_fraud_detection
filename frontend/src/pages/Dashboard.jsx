import { useNavigate } from 'react-router-dom';
import { useEffect, useState } from 'react';

function Dashboard() {
  const navigate = useNavigate();
  const [userInfo, setUserInfo] = useState({ name: '', city: '', country: '' });

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (!token) {
      navigate('/login');
      return;
    }

    setUserInfo({
      name: localStorage.getItem('userName') || 'User',
      city: localStorage.getItem('lastLoginCity') || 'Unknown City',
      country: localStorage.getItem('lastLoginCountry') || 'Unknown Country'
    });
  }, [navigate]);

  const handleLogout = () => {
    localStorage.removeItem('token');
    localStorage.removeItem('userName');
    localStorage.removeItem('lastLoginCity');
    localStorage.removeItem('lastLoginCountry');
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
          Authenticated & Secured
        </div>
        <h2>Welcome Back, {userInfo.name}!</h2>
        <p>
          Your login was successfully verified by the G-13 Risk Engine.
        </p>

        <div className="dashboard-cards">
           <div className="info-card">
              <h3>📍 Last Login Location</h3>
              <p>{userInfo.city}, {userInfo.country}</p>
           </div>
           <div className="info-card">
              <h3>🕒 Session Status</h3>
              <p>Active (JWT Valid)</p>
           </div>
        </div>
      </div>
    </div>
  );
}

export default Dashboard;
