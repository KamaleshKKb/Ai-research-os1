import React from 'react';

export default function HomePage() {
  return (
    <main style={{ maxWidth: '960px', margin: '0 auto', padding: '48px 24px' }}>
      <header style={{ marginBottom: '48px', borderBottom: '1px solid #1E293B', paddingBottom: '24px' }}>
        <span
          style={{
            display: 'inline-block',
            backgroundColor: '#1E293B',
            color: '#38BDF8',
            padding: '6px 12px',
            borderRadius: '999px',
            fontSize: '13px',
            fontWeight: 600,
          }}
        >
          AI Research OS v1.0 • Play Store Ready
        </span>
        <h1 style={{ fontSize: '40px', margin: '16px 0 12px', color: '#FFFFFF' }}>
          AI Research OS
        </h1>
        <p style={{ fontSize: '18px', color: '#94A3B8', lineHeight: 1.6, margin: 0 }}>
          Autonomous Deep Research, Evidence Graph Verification, Persistent Memory, and Real-Time Competitive Intelligence Monitoring for Android.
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
        <div style={{ backgroundColor: '#111827', border: '1px solid #1E293B', borderRadius: '12px', padding: '24px' }}>
          <h3 style={{ marginTop: 0, color: '#38BDF8' }}>Deep Research Pipeline</h3>
          <p style={{ color: '#94A3B8', fontSize: '14px', lineHeight: 1.6 }}>
            Multi-stage research synthesis with automated claim extraction, confidence scoring, and source verification.
          </p>
        </div>
        <div style={{ backgroundColor: '#111827', border: '1px solid #1E293B', borderRadius: '12px', padding: '24px' }}>
          <h3 style={{ marginTop: 0, color: '#818CF8' }}>24/7 Topic Surveillance</h3>
          <p style={{ color: '#94A3B8', fontSize: '14px', lineHeight: 1.6 }}>
            Continuous background monitoring of competitors, market shifts, and strategic decisions with smart alerts.
          </p>
        </div>
        <div style={{ backgroundColor: '#111827', border: '1px solid #1E293B', borderRadius: '12px', padding: '24px' }}>
          <h3 style={{ marginTop: 0, color: '#34D399' }}>Persistent Memory Graph</h3>
          <p style={{ color: '#94A3B8', fontSize: '14px', lineHeight: 1.6 }}>
            Structured evidence graph and decision audit trails that evolve non-destructively as new facts emerge.
          </p>
        </div>
      </section>

      <footer style={{ borderTop: '1px solid #1E293B', paddingTop: '24px', display: 'flex', gap: '24px', flexWrap: 'wrap' }}>
        <a href="/privacy-policy" style={{ color: '#38BDF8', textDecoration: 'none' }}>Privacy Policy</a>
        <a href="/terms" style={{ color: '#38BDF8', textDecoration: 'none' }}>Terms of Service</a>
        <span style={{ color: '#64748B' }}>Package ID: com.aistudio.airesearchos.kmrxzt</span>
      </footer>
    </main>
  );
}
