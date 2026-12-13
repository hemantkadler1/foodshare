import { render, screen } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import { LoginPage } from '../modules/auth/LoginPage';
import { AuthProvider } from '../app/AuthContext';

vi.mock('../services/api', async () => {
  const actual = await vi.importActual<typeof import('../services/api')>('../services/api');
  return {
    ...actual,
    api: {
      post: vi.fn().mockRejectedValue(new Error('not signed in')),
      get: vi.fn(),
    },
  };
});

describe('LoginPage', () => {
  it('renders FOODSHARE branding and sign-in form', () => {
    render(
      <AuthProvider>
        <LoginPage />
      </AuthProvider>
    );
    expect(screen.getByText('FOODSHARE')).toBeInTheDocument();
    expect(screen.getByPlaceholderText('you@college.edu')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /sign in/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /register partner organisation/i })).toBeInTheDocument();
  });
});
