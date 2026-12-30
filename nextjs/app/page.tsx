import React from 'react';
import Link from 'next/link';

export default function HomePage() {
  return (
    <main style={{ maxWidth: '960px', margin: '0 auto', padding: '48px 24px' }}>
      <header
        style={{
          marginBottom: '48px',
          borderBottom: '1px solid #26354E',
          paddingBottom: '28px',
        }}
      >
        <span
          style={{
            display: 'inline-block',
            backgroundColor: '#192338',
            color: '#00D2FF',
            border: '1px solid #26354E',
            padding: '6px 14px',
            borderRadius: '999px',
            fontSize: '13px',
            fontWeight: 600,
          }}
        >
          AI Research OS v1.0 &bull; Android App
        </span>
        <h1
          style={{
            fontSize: 'clamp(32px, 5vw, 44px)',
            margin: '18px 0 12px',
            color: '#FFFFFF',
            letterSpacing: '-0.02em',
          }}
        >
          AI Research OS
        </h1>
        <p style={{ fontSize: '18px', color: '#94A3B8', lineHeight: 1.6, margin: 0 }}>
          Research the world. Remember what matters. Make better decisions with autonomous deep
          research, evidence verification, persistent memory, and real-time monitoring.
        </p>
      </header>

      <section
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))',
          gap: '20px',
          marginBottom: '48px',
        }}
      >
        <article
          style={{
            backgroundColor: '#101726',
            border: '1px solid #26354E',
            borderRadius: '14px',
            padding: '24px',
          }}
        >
          <h2 style={{ marginTop: 0, fontSize: '18px', color: '#00D2FF' }}>
            Deep Research Pipeline
          </h2>
          <p style={{ color: '#94A3B8', fontSize: '14px', lineHeight: 1.6, marginBottom: 0 }}>
            Multi-stage research synthesis with automated claim extraction, confidence scoring, and
            primary source verification.
          </p>
        </article>
        <article
          style={{
            backgroundColor: '#101726',
            border: '1px solid #26354E',
            borderRadius: '14px',
            padding: '24px',
          }}
        >
          <h2 style={{ marginTop: 0, fontSize: '18px', color: '#818CF8' }}>
            24/7 Topic Surveillance
          </h2>
          <p style={{ color: '#94A3B8', fontSize: '14px', lineHeight: 1.6, marginBottom: 0 }}>
            Continuous background monitoring of competitors, market shifts, and strategic decisions
            with smart drift alerts.
          </p>
        </article>
        <article
          style={{
            backgroundColor: '#101726',
            border: '1px solid #26354E',
            borderRadius: '14px',
            padding: '24px',
          }}
        >
          <h2 style={{ marginTop: 0, fontSize: '18px', color: '#10B981' }}>
            Persistent Memory Graph
          </h2>
          <p style={{ color: '#94A3B8', fontSize: '14px', lineHeight: 1.6, marginBottom: 0 }}>
            Structured evidence graph and decision audit trails that evolve non-destructively as new
            facts emerge.
          </p>
        </article>
      </section>

      <footer
        style={{
          borderTop: '1px solid #26354E',
          paddingTop: '24px',
          display: 'flex',
          gap: '24px',
          flexWrap: 'wrap',
          alignItems: 'center',
          fontSize: '14px',
        }}
      >
        <Link href="/privacy-policy/" style={{ color: '#00D2FF', textDecoration: 'none' }}>
          Privacy Policy
        </Link>
        <Link href="/terms/" style={{ color: '#00D2FF', textDecoration: 'none' }}>
          Terms of Service
        </Link>
        <a
          href="mailto:rkamalesh016@gmail.com"
          style={{ color: '#94A3B8', textDecoration: 'none' }}
        >
          rkamalesh016@gmail.com
        </a>
        <span style={{ color: '#64748B' }}>Package ID: com.aistudio.airesearchos.kmrxzt</span>
      </footer>
    </main>
  );
}
