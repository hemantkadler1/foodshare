import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import { StatusBadge } from '../components/ui';

describe('StatusBadge', () => {
  it('renders HAVING and PENDING badges with readable text', () => {
    render(
      <div>
        <StatusBadge status="HAVING" />
        <StatusBadge status="NOT_HAVING" />
        <StatusBadge status="PENDING" />
      </div>
    );
    expect(screen.getByText('HAVING')).toBeInTheDocument();
    expect(screen.getByText('NOT HAVING')).toBeInTheDocument();
    expect(screen.getByText('PENDING')).toBeInTheDocument();
  });
});
