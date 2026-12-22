import { useCallback, useEffect, useState } from 'react';
import { createUser, deleteUser, listUsers, updateUser } from '../api/usersApi';
import { getErrorMessage } from '../api/httpClient';
import type { User, UserRequest, UserUpdateRequest } from '../types/user';

export function useUsers() {
  const [users, setUsers] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const reload = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setUsers(await listUsers());
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void reload();
  }, [reload]);

  const create = useCallback(async (payload: UserRequest) => {
    const created = await createUser(payload);
    setUsers((prev) => [...prev, created].sort((a, b) => a.id - b.id));
    return created;
  }, []);

  const update = useCallback(async (id: number, payload: UserUpdateRequest) => {
    const updated = await updateUser(id, payload);
    setUsers((prev) => prev.map((user) => (user.id === id ? updated : user)));
    return updated;
  }, []);

  const remove = useCallback(async (id: number) => {
    await deleteUser(id);
    setUsers((prev) => prev.filter((user) => user.id !== id));
  }, []);

  return { users, loading, error, reload, create, update, remove };
}
