import React from 'react';

export default function PrivacyPolicyPage() {
  return (
    <main style={{ maxWidth: '800px', margin: '0 auto', padding: '48px 24px', lineHeight: 1.7 }}>
      <h1 style={{ color: '#FFFFFF' }}>Privacy Policy — AI Research OS</h1>
      <p style={{ color: '#94A3B8' }}>Effective Date: October 12, 2026</p>

      <h2>1. Information We Collect</h2>
      <p style={{ color: '#CBD5E1' }}>
        AI Research OS collects minimal information required to provide research synthesis, cloud sync, and premium subscription verification:
      </p>
      <ul style={{ color: '#CBD5E1' }}>
        <li>Google Sign-In profile information (Name, Email address, User ID) via Firebase Authentication.</li>
        <li>User-authored research projects, evidence claims, decisions, and monitoring topics stored locally in Room SQLite and optionally synced with Firebase Firestore.</li>
        <li>Payment verification transaction IDs and optional screenshot proof submitted manually by users requesting Premium activation.</li>
      </ul>

      <h2>2. How We Use Information</h2>
      <p style={{ color: '#CBD5E1' }}>
        Data is used strictly to deliver AI research capabilities, maintain multi-tenant data isolation per authenticated user, and verify premium access. We do not sell personal data to third parties.
      </p>

      <h2>3. Data Security & Deletion</h2>
      <p style={{ color: '#CBD5E1' }}>
        All cloud data is transmitted over HTTPS/TLS and isolated by Firebase Authentication UID. Users may delete their local research database or request account data deletion at any time by contacting{' '}
        <a href="mailto:rkamalesh016@gmail.com" style={{ color: '#38BDF8' }}>rkamalesh016@gmail.com</a>.
      </p>
    </main>
  );
}
