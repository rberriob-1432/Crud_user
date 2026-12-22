export interface User {
  id: number;
  name: string;
  email: string;
  createdAt: string;
  updatedAt: string;
}

export interface UserRequest {
  name: string;
  email: string;
  password: string;
}

export interface UserUpdateRequest {
  name: string;
  email: string;
  password?: string;
}

export interface ApiProblem {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  errors?: Record<string, string>;
}

export interface UserFormValues {
  name: string;
  email: string;
  password: string;
}
