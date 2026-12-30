import React from 'react';
import type { Metadata } from 'next';
import Link from 'next/link';

export const metadata: Metadata = {
  title: 'Terms of Service — AI Research OS',
  description: 'Terms of Service for AI Research OS Android App.',
};

export default function TermsPage() {
  return (
    <main style={{ maxWidth: '800px', margin: '0 auto', padding: '48px 24px', lineHeight: 1.7 }}>
      <nav style={{ marginBottom: '24px' }}>
        <Link href="/" style={{ color: '#00D2FF', textDecoration: 'none', fontSize: '14px' }}>
          &larr; Back to Home
        </Link>
      </nav>

      <h1 style={{ color: '#FFFFFF', marginTop: 0 }}>Terms of Service &mdash; AI Research OS</h1>
      <p style={{ color: '#94A3B8' }}>Last Updated: October 12, 2026</p>
      <p style={{ color: '#CBD5E1' }}>
        By using AI Research OS (<code>com.aistudio.airesearchos.kmrxzt</code>), you agree to use
        the research and competitive monitoring tools in compliance with applicable laws.
        AI-generated research briefs and impact scores are provided for informational support and
        should be verified before executing high-impact business decisions.
      </p>
      <p style={{ color: '#CBD5E1' }}>
        Support Contact:{' '}
        <a href="mailto:rkamalesh016@gmail.com" style={{ color: '#00D2FF' }}>
          rkamalesh016@gmail.com
        </a>
      </p>
    </main>
  );
}
