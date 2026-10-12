import React from 'react';

export const metadata = {
  title: 'AI Research OS — Autonomous Research & Intelligence Platform',
  description: 'Official Web Portal, Play Store Landing Page & Privacy Policy for AI Research OS Android App.',
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="en">
      <body
        style={{
          margin: 0,
          fontFamily: 'system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif',
          backgroundColor: '#0B0F19',
          color: '#F8FAFC',
        }}
      >
        {children}
      </body>
    </html>
  );
}
