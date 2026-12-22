import { BrowserRouter, Link, Navigate, Route, Routes } from 'react-router-dom';
import { UserDetailPage } from './pages/UserDetailPage';
import { UsersPage } from './pages/UsersPage';

export default function App() {
  return (
    <BrowserRouter>
      <div className="app">
        <header className="topbar">
          <div className="topbar-inner">
            <Link to="/" className="brand">
              <span className="brand-mark" aria-hidden="true">
                U
              </span>
              <span>
                Users<span className="brand-accent">CRUD</span>
              </span>
            </Link>
            <nav className="topnav" aria-label="Navegación principal">
              <Link to="/">Usuarios</Link>
            </nav>
          </div>
        </header>

        <main className="container">
          <Routes>
            <Route path="/" element={<UsersPage />} />
            <Route path="/users/:id" element={<UserDetailPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </main>

        <footer className="footer">
          Spring Boot 3 · Java 21 · PostgreSQL · React + TypeScript
        </footer>
      </div>
    </BrowserRouter>
  );
}
