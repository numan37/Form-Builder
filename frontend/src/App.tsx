import { Link, Navigate, Route, Routes } from 'react-router-dom';

function HomePage() {
  return (
    <main className="shell">
      <header className="topbar"><span className="brand-mark">F</span><strong>Form-Builder</strong></header>
      <section className="welcome">
        <p className="eyebrow">FORM PLATFORM</p>
        <h1>Build forms. Manage submissions.</h1>
        <p className="intro">Your workspace for designing forms and connecting submitted data to the systems you use.</p>
        <div className="status"><span className="status-dot" /> Application scaffold is ready</div>
        <div className="cards">
          <article><span className="card-icon">01</span><h2>Design forms</h2><p>Create versioned forms with JSON Schema validation.</p></article>
          <article><span className="card-icon">02</span><h2>Collect records</h2><p>Accept submissions and process them asynchronously.</p></article>
          <article><span className="card-icon">03</span><h2>Connect systems</h2><p>Deliver events to external services through integrations.</p></article>
        </div>
        <p className="docs-link">Read the <Link to="/architecture">architecture overview</Link>.</p>
      </section>
    </main>
  );
}

function ArchitecturePage() {
  return <main className="shell"><header className="topbar"><Link to="/">← Back</Link><strong>Architecture</strong></header><section className="welcome"><p className="eyebrow">PROJECT GUIDE</p><h1>Implementation in progress</h1><p className="intro">The backend, frontend, integrations, and deployment components are being delivered in stages. See <code>docs/ARCHITECTURE.md</code> in the repository for the complete target design.</p></section></main>;
}

export default function App() {
  return <Routes><Route path="/" element={<HomePage />} /><Route path="/architecture" element={<ArchitecturePage />} /><Route path="*" element={<Navigate to="/" replace />} /></Routes>;
}
