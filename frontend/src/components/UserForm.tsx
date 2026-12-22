import { useState } from 'react';
import type { FormEvent } from 'react';
import { ApiError, getErrorMessage } from '../api/httpClient';
import type { User, UserFormValues } from '../types/user';

interface UserFormProps {
  mode: 'create' | 'edit';
  initialUser?: User;
  onSubmit: (values: UserFormValues) => Promise<void>;
  onCancel: () => void;
}

type FieldName = 'name' | 'email' | 'password';
type FieldErrors = Partial<Record<FieldName, string>>;

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export function UserForm({ mode, initialUser, onSubmit, onCancel }: UserFormProps) {
  const [values, setValues] = useState<UserFormValues>({
    name: initialUser?.name ?? '',
    email: initialUser?.email ?? '',
    password: '',
  });
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
  const [serverError, setServerError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const isEdit = mode === 'edit';

  function updateField(field: FieldName, value: string) {
    setValues((prev) => ({ ...prev, [field]: value }));
    setFieldErrors((prev) => ({ ...prev, [field]: undefined }));
  }

  function validate(): FieldErrors {
    const errors: FieldErrors = {};

    if (!values.name.trim()) {
      errors.name = 'El nombre es obligatorio';
    } else if (values.name.trim().length > 100) {
      errors.name = 'El nombre no puede superar los 100 caracteres';
    }

    if (!values.email.trim()) {
      errors.email = 'El email es obligatorio';
    } else if (!EMAIL_REGEX.test(values.email.trim())) {
      errors.email = 'El email no tiene un formato válido';
    } else if (values.email.trim().length > 150) {
      errors.email = 'El email no puede superar los 150 caracteres';
    }

    if (!isEdit) {
      if (!values.password) {
        errors.password = 'La contraseña es obligatoria';
      } else if (values.password.length < 8 || values.password.length > 72) {
        errors.password = 'La contraseña debe tener entre 8 y 72 caracteres';
      }
    } else if (values.password && (values.password.length < 8 || values.password.length > 72)) {
      errors.password = 'La contraseña debe tener entre 8 y 72 caracteres';
    }

    return errors;
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setServerError(null);

    const errors = validate();
    if (Object.keys(errors).length > 0) {
      setFieldErrors(errors);
      return;
    }

    setSubmitting(true);
    try {
      await onSubmit({
        name: values.name.trim(),
        email: values.email.trim(),
        password: values.password,
      });
    } catch (err) {
      if (err instanceof ApiError) {
        setFieldErrors(err.fieldErrors as FieldErrors);
        setServerError(err.message);
      } else {
        setServerError(getErrorMessage(err));
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form className="card form-card" onSubmit={handleSubmit} noValidate>
      <div className="card-header">
        <h2>{isEdit ? 'Editar usuario' : 'Nuevo usuario'}</h2>
        <p className="muted">
          {isEdit
            ? 'Modifica los datos del usuario. Deja la contraseña en blanco para conservarla.'
            : 'Completa los datos para registrar un nuevo usuario.'}
        </p>
      </div>

      {serverError && (
        <div className="alert alert-error" role="alert">
          {serverError}
        </div>
      )}

      <div className="form-grid">
        <div className="field">
          <label htmlFor="user-name">Nombre</label>
          <input
            id="user-name"
            type="text"
            value={values.name}
            onChange={(event) => updateField('name', event.target.value)}
            placeholder="Ana Pérez"
            maxLength={100}
            aria-invalid={Boolean(fieldErrors.name)}
            autoFocus
          />
          {fieldErrors.name && <span className="field-error">{fieldErrors.name}</span>}
        </div>

        <div className="field">
          <label htmlFor="user-email">Email</label>
          <input
            id="user-email"
            type="email"
            value={values.email}
            onChange={(event) => updateField('email', event.target.value)}
            placeholder="ana@example.com"
            maxLength={150}
            aria-invalid={Boolean(fieldErrors.email)}
          />
          {fieldErrors.email && <span className="field-error">{fieldErrors.email}</span>}
        </div>

        <div className="field field-full">
          <label htmlFor="user-password">
            Contraseña {isEdit && <span className="muted">(opcional)</span>}
          </label>
          <input
            id="user-password"
            type="password"
            value={values.password}
            onChange={(event) => updateField('password', event.target.value)}
            placeholder={isEdit ? 'Dejar en blanco para no cambiarla' : 'Mínimo 8 caracteres'}
            maxLength={72}
            autoComplete="new-password"
            aria-invalid={Boolean(fieldErrors.password)}
          />
          {fieldErrors.password && <span className="field-error">{fieldErrors.password}</span>}
        </div>
      </div>

      <div className="form-actions">
        <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={submitting}>
          Cancelar
        </button>
        <button type="submit" className="btn btn-primary" disabled={submitting}>
          {submitting ? 'Guardando…' : isEdit ? 'Guardar cambios' : 'Crear usuario'}
        </button>
      </div>
    </form>
  );
}
