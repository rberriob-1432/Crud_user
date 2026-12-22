import { request } from './httpClient';
import type { User, UserRequest, UserUpdateRequest } from '../types/user';

export function listUsers(): Promise<User[]> {
  return request<User[]>('/users');
}

export function getUser(id: number): Promise<User> {
  return request<User>(`/users/${id}`);
}

export function createUser(payload: UserRequest): Promise<User> {
  return request<User>('/users', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function updateUser(id: number, payload: UserUpdateRequest): Promise<User> {
  return request<User>(`/users/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function deleteUser(id: number): Promise<void> {
  return request<void>(`/users/${id}`, { method: 'DELETE' });
}
