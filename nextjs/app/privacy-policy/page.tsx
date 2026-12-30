import React from 'react';
import type { Metadata } from 'next';
import Link from 'next/link';

export const metadata: Metadata = {
  title: 'Privacy Policy — AI Research OS',
  description: 'Privacy Policy and data handling details for AI Research OS Android App.',
};

export default function PrivacyPolicyPage() {
  return (
    <main style={{ maxWidth: '800px', margin: '0 auto', padding: '48px 24px', lineHeight: 1.7 }}>
      <nav style={{ marginBottom: '24px' }}>
        <Link href="/" style={{ color: '#00D2FF', textDecoration: 'none', fontSize: '14px' }}>
          &larr; Back to Home
        </Link>
      </nav>

      <h1 style={{ color: '#FFFFFF', marginTop: 0 }}>Privacy Policy &mdash; AI Research OS</h1>
      <p style={{ color: '#94A3B8' }}>
        <strong>Package ID:</strong> <code>com.aistudio.airesearchos.kmrxzt</code>
        <br />
        <strong>Effective Date:</strong> October 12, 2026
      </p>

      <h2>1. Information We Collect</h2>
      <p style={{ color: '#CBD5E1' }}>
        AI Research OS collects minimal information required to provide research synthesis, cloud
        sync, and premium subscription verification:
      </p>
      <ul style={{ color: '#CBD5E1' }}>
        <li>
          Google Sign-In profile information (Name, Email address, User ID) via Firebase
          Authentication.
        </li>
        <li>
          User-authored research projects, evidence claims, decisions, and monitoring topics stored
          locally in Room SQLite and optionally synced with Firebase Firestore.
        </li>
        <li>
          Payment verification transaction IDs and optional screenshot proof submitted manually by
          users requesting Premium activation.
        </li>
      </ul>

      <h2>2. App Permissions</h2>
      <ul style={{ color: '#CBD5E1' }}>
        <li>
          <strong>INTERNET &amp; ACCESS_NETWORK_STATE:</strong> Required for AI research queries
          and cloud synchronization.
        </li>
        <li>
          <strong>POST_NOTIFICATIONS:</strong> Used to deliver smart alerts when monitored topics
          change.
        </li>
        <li>
          <strong>RECEIVE_BOOT_COMPLETED:</strong> Restores scheduled background competitor checks
          after device restart.
        </li>
        <li>
          <strong>RECORD_AUDIO:</strong> Optional voice input for entering research queries.
        </li>
      </ul>

      <h2>3. How We Use Information</h2>
      <p style={{ color: '#CBD5E1' }}>
        Data is used strictly to deliver AI research capabilities, maintain multi-tenant data
        isolation per authenticated user, and verify premium access. We do not sell personal data to
        third parties.
      </p>

      <h2>4. Data Security &amp; Deletion</h2>
      <p style={{ color: '#CBD5E1' }}>
        All cloud data is transmitted over HTTPS/TLS and isolated by Firebase Authentication UID.
        Users may delete their local research database or request account data deletion at any time
        by contacting{' '}
        <a href="mailto:rkamalesh016@gmail.com" style={{ color: '#00D2FF' }}>
          rkamalesh016@gmail.com
        </a>
        .
      </p>
    </main>
  );
}
