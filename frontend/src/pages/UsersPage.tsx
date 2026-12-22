import { useState } from 'react';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { UserForm } from '../components/UserForm';
import { UserTable } from '../components/UserTable';
import { getErrorMessage } from '../api/httpClient';
import { useUsers } from '../hooks/useUsers';
import type { User, UserFormValues, UserUpdateRequest } from '../types/user';

type FormMode = 'create' | 'edit' | null;

export function UsersPage() {
  const { users, loading, error, reload, create, update, remove } = useUsers();
  const [formMode, setFormMode] = useState<FormMode>(null);
  const [editingUser, setEditingUser] = useState<User | null>(null);
  const [userToDelete, setUserToDelete] = useState<User | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  function openCreateForm() {
    setEditingUser(null);
    setFormMode('create');
  }

  function openEditForm(user: User) {
    setEditingUser(user);
    setFormMode('edit');
  }

  function closeForm() {
    setFormMode(null);
    setEditingUser(null);
  }

  async function handleSubmit(values: UserFormValues) {
    if (formMode === 'create') {
      await create({
        name: values.name,
        email: values.email,
        password: values.password,
      });
    } else if (formMode === 'edit' && editingUser) {
      const payload: UserUpdateRequest = {
        name: values.name,
        email: values.email,
      };
      if (values.password.trim() !== '') {
        payload.password = values.password;
      }
      await update(editingUser.id, payload);
    }
    closeForm();
  }

  function askDelete(user: User) {
    setDeleteError(null);
    setUserToDelete(user);
  }

  async function confirmDelete() {
    if (!userToDelete) return;
    setDeleting(true);
    setDeleteError(null);
    try {
      await remove(userToDelete.id);
      setUserToDelete(null);
    } catch (err) {
      setDeleteError(getErrorMessage(err));
    } finally {
      setDeleting(false);
    }
  }

  return (
    <section className="page">
      <div className="page-header">
        <div>
          <h1>Usuarios</h1>
          <p className="muted">Gestiona el alta, consulta, edición y eliminación de usuarios.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreateForm}>
          <span aria-hidden="true">＋</span> Nuevo usuario
        </button>
      </div>

      {formMode && (
        <UserForm
          key={formMode === 'edit' ? `edit-${editingUser?.id}` : 'create'}
          mode={formMode}
          initialUser={editingUser ?? undefined}
          onSubmit={handleSubmit}
          onCancel={closeForm}
        />
      )}

      {error && (
        <div className="alert alert-error alert-row" role="alert">
          <span>{error}</span>
          <button type="button" className="btn btn-secondary btn-sm" onClick={() => void reload()}>
            Reintentar
          </button>
        </div>
      )}

      {loading ? (
        <div className="card loading-state">
          <span className="spinner" aria-hidden="true" />
          <span>Cargando usuarios…</span>
        </div>
      ) : (
        !error && (
          <UserTable users={users} onEdit={openEditForm} onDelete={askDelete} />
        )
      )}

      {userToDelete && (
        <ConfirmDialog
          title="Eliminar usuario"
          message={`¿Seguro que quieres eliminar a «${userToDelete.name}» (${userToDelete.email})? Esta acción no se puede deshacer.`}
          confirmLabel="Eliminar"
          loading={deleting}
          error={deleteError}
          onConfirm={() => void confirmDelete()}
          onCancel={() => setUserToDelete(null)}
        />
      )}
    </section>
  );
}
