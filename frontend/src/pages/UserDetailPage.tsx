import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { getUser } from '../api/usersApi';
import { getErrorMessage } from '../api/httpClient';
import type { User } from '../types/user';

const dateFormatter = new Intl.DateTimeFormat('es-ES', {
  dateStyle: 'long',
  timeStyle: 'medium',
});

function formatDate(iso: string): string {
  const date = new Date(iso);
  return Number.isNaN(date.getTime()) ? '—' : dateFormatter.format(date);
}

export function UserDetailPage() {
  const { id } = useParams<{ id: string }>();
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    const numericId = Number(id);

    if (!id || !Number.isInteger(numericId) || numericId <= 0) {
      setError('El identificador del usuario no es válido');
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    getUser(numericId)
      .then((data) => {
        if (active) setUser(data);
      })
      .catch((err: unknown) => {
        if (active) setError(getErrorMessage(err));
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id]);

  return (
    <section className="page">
      <div className="page-header">
        <div>
          <Link to="/" className="back-link">
            ← Volver al listado
          </Link>
          <h1>Detalle del usuario</h1>
        </div>
      </div>

      {loading && (
        <div className="card loading-state">
          <span className="spinner" aria-hidden="true" />
          <span>Cargando usuario…</span>
        </div>
      )}

      {!loading && error && (
        <div className="alert alert-error" role="alert">
          {error}
        </div>
      )}

      {!loading && user && (
        <article className="card detail-card">
          <div className="detail-head">
            <span className="avatar avatar-lg" aria-hidden="true">
              {user.name.slice(0, 1).toUpperCase()}
            </span>
            <div>
              <h2>{user.name}</h2>
              <p className="muted">{user.email}</p>
            </div>
            <span className="badge">ID #{user.id}</span>
          </div>

          <dl className="detail-grid">
            <div>
              <dt>Nombre</dt>
              <dd>{user.name}</dd>
            </div>
            <div>
              <dt>Email</dt>
              <dd>{user.email}</dd>
            </div>
            <div>
              <dt>Fecha de creación</dt>
              <dd>{formatDate(user.createdAt)}</dd>
            </div>
            <div>
              <dt>Última actualización</dt>
              <dd>{formatDate(user.updatedAt)}</dd>
            </div>
          </dl>
        </article>
      )}
    </section>
  );
}
