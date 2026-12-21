import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../AuthContext.jsx';
import Avatar from './Avatar.jsx';

export default function Navbar() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  return (
    <header className="navbar raised">
      <Link to="/" className="brand">
        <span className="brand-mark inset" aria-hidden="true" />
        SprintSync
      </Link>
      {user && (
        <div className="nav-user">
          <Avatar name={user.name} />
          <div className="nav-user-text">
            <Link to="/profile" className="profile-link" title="Edit profile"><strong>{user.name}</strong></Link>
            <span className="muted">{user.role === 'FACULTY' ? 'Faculty (read-only)' : 'Student'}</span>
          </div>
          <button className="btn" onClick={() => { logout(); navigate('/login'); }}>Log out</button>
        </div>
      )}
    </header>
  );
}
