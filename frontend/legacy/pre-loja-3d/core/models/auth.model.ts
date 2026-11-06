export interface TokenDTO {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  role: string;
  clienteId: number | null;
}

export interface LoginDTO {
  username: string;
  password: string;
}

export interface RegisterDTO {
  username: string;
  password: string;
  clienteId?: number | null;
}

export interface CurrentUser {
  username: string;
  role: 'ADMIN' | 'USER';
  clienteId: number | null;
}

