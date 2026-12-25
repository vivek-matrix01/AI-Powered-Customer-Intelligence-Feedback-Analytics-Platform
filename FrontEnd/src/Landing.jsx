import { createElement, useState } from 'react';
import {
  ArrowRight, BarChart3, Bot, Check, ChevronRight, Gauge, Layers3,
  LockKeyhole, MessageSquareText, Play, Quote, ShieldCheck, Sparkles, Zap,
} from 'lucide-react';

const capabilities = [
  {
    icon: MessageSquareText,
    title: 'Understand every review',
    copy: 'Detect sentiment, urgency, recurring topics, and the language customers use most.',
  },
  {
    icon: Gauge,
    title: 'Prioritize what matters',
    copy: 'Verified complaint features trigger prioritized support tickets and response deadlines.',
  },
  {
    icon: BarChart3,
    title: 'Turn signals into decisions',
    copy: 'Explore product-level patterns in a dashboard built for support and product leaders.',
  },
];

function Brand() {
  return (
    <div className="brand-lockup" aria-label="Nexus Voice home">
      <span className="brand-mark"><Sparkles size={17} /></span>
      <span>Nexus <b>Voice</b></span>
    </div>
  );
}

export default function Landing({ onGetStarted, onDemo }) {
  const [demoLoading, setDemoLoading] = useState(false);
  const [demoError, setDemoError] = useState('');

  const startDemo = async () => {
    setDemoLoading(true);
    setDemoError('');
    try {
      await onDemo();
    } catch (error) {
      setDemoError(error.message || 'The demo is temporarily unavailable.');
    } finally {
      setDemoLoading(false);
    }
  };

  return (
    <main className="landing-page">
      <nav className="landing-nav">
        <Brand />
        <div className="nav-links" aria-label="Primary navigation">
          <a href="#platform">Platform</a>
          <a href="#workflow">How it works</a>
          <a href="#security">Security</a>
        </div>
        <button className="nav-signin" onClick={onGetStarted}>Sign in <ArrowRight size={15} /></button>
      </nav>

      <section className="hero-section">
        <div className="hero-copy fade-up">
          <div className="eyebrow"><span /> Customer intelligence, made actionable</div>
          <h1>Hear the signal<br />inside every <em>customer voice.</em></h1>
          <p className="hero-lede">
            Nexus Voice transforms scattered product feedback into clear priorities, support tickets and product insights so teams respond faster.
          </p>
          <div className="hero-actions">
            <button className="landing-primary" onClick={onGetStarted}>Start analyzing <ArrowRight size={17} /></button>
            <button className="landing-secondary" onClick={startDemo} disabled={demoLoading}>
              <Play size={16} fill="currentColor" /> {demoLoading ? 'Opening workspace…' : 'Explore live demo'}
            </button>
          </div>
          <div className="hero-proof">
            <span><Check size={14} /> No card required</span>
            <span><Check size={14} /> One-click demo</span>
            <span><ShieldCheck size={14} /> Verified accounts</span>
          </div>
          {demoError && <p className="landing-error" role="alert">{demoError}</p>}
        </div>

        <div className="product-stage fade-up fade-up-d2" aria-label="Product analysis preview">
          <div className="stage-orbit orbit-one" />
          <div className="stage-orbit orbit-two" />
          <div className="product-window">
            <div className="window-bar">
              <div className="window-brand"><span className="brand-mark mini"><Sparkles size={12} /></span> Review intelligence</div>
              <span className="live-pill"><span /> Live</span>
            </div>
            <div className="window-body">
              <aside className="preview-sidebar">
                <span className="side-dot active"><Layers3 size={15} /></span>
                <span className="side-dot"><BarChart3 size={15} /></span>
                <span className="side-dot"><Bot size={15} /></span>
              </aside>
              <div className="preview-content">
                <div className="preview-heading">
                  <div><small>PRODUCT 1042</small><h3>Wireless Headphones</h3></div>
                  <span>Last 30 days</span>
                </div>
                <div className="metric-row">
                  <div><small>Reviews analyzed</small><strong>2,418</strong><span className="trend-up">↗ 18.4%</span></div>
                  <div><small>Positive sentiment</small><strong>74%</strong><span>+6.2 pts</span></div>
                  <div><small>Needs attention</small><strong>36</strong><span className="trend-warn">High priority</span></div>
                </div>
                <div className="preview-grid">
                  <div className="chart-card">
                    <div className="card-title"><span>Sentiment trend</span><small>Weekly</small></div>
                    <svg className="line-chart" viewBox="0 0 330 130" role="img" aria-label="Rising sentiment chart">
                      <path className="chart-grid" d="M0 20H330M0 65H330M0 110H330" />
                      <path className="chart-area" d="M5 102 C45 90,62 98,92 72 S148 82,178 53 S230 64,260 38 S302 31,326 15 L326 126 L5 126 Z" />
                      <path className="chart-line" d="M5 102 C45 90,62 98,92 72 S148 82,178 53 S230 64,260 38 S302 31,326 15" />
                      <circle cx="326" cy="15" r="4" />
                    </svg>
                    <div className="chart-labels"><span>MON</span><span>WED</span><span>FRI</span><span>SUN</span></div>
                  </div>
                  <div className="insight-card">
                    <div className="insight-icon"><Zap size={15} /></div>
                    <small>TOP OPPORTUNITY</small>
                    <h4>Customers love the sound. Comfort is the conversion blocker.</h4>
                    <div className="topic-row"><span>ear comfort</span><b>128 mentions</b></div>
                    <button>View evidence <ChevronRight size={14} /></button>
                  </div>
                </div>
                <div className="review-strip">
                  <Quote size={18} />
                  <p>“The audio is exceptional, but the headband gets uncomfortable after an hour.”</p>
                  <span className="negative-tag">Negative · medium</span>
                </div>
              </div>
            </div>
          </div>
          <div className="floating-chip chip-one"><span className="chip-icon"><Bot size={15} /></span><div><small>AI summary ready</small><b>5 themes extracted</b></div></div>
          <div className="floating-chip chip-two"><span className="pulse-ring" /><div><small>Feedback processed</small><b>+142 today</b></div></div>
        </div>
      </section>

      <section className="trust-strip" aria-label="Platform qualities">
        <span>Built for modern product teams</span>
        <div><LockKeyhole size={16} /> Role-based access</div>
        <div><Zap size={16} /> Automated triage</div>
        <div><Layers3 size={16} /> Multi-service architecture</div>
        <div><ShieldCheck size={16} /> Email verified</div>
      </section>

      <section className="capability-section" id="platform">
        <div className="section-intro">
          <span className="section-kicker">FROM NOISE TO NEXT MOVE</span>
          <h2>One feedback loop.<br />Three decisive advantages.</h2>
          <p>Designed around the decisions teams actually need to make—not another dashboard full of vanity metrics.</p>
        </div>
        <div className="capability-grid">
          {capabilities.map(({ icon: Icon, title, copy }, index) => (
            <article key={title} className="capability-card">
              <span className="cap-number">0{index + 1}</span>
              {createElement(Icon, { size: 22 })}
              <h3>{title}</h3>
              <p>{copy}</p>
              <span className="card-line" />
            </article>
          ))}
        </div>
      </section>

      <section className="workflow-section" id="workflow">
        <div>
          <span className="section-kicker">THE INTELLIGENCE LAYER</span>
          <h2>Feedback enters.<br />Clarity comes out.</h2>
        </div>
        <div className="workflow-steps">
          <div><span>01</span><h3>Capture</h3><p>A customer submits product feedback through the secure workspace.</p></div>
          <div><span>02</span><h3>Enrich</h3><p>AI extracts complaint features and source evidence. Business rules decide which issues need attention.</p></div>
          <div><span>03</span><h3>Resolve</h3><p>Support teams manage prioritized tickets, response deadlines and resolution history.</p></div>
        </div>
      </section>

      <section className="security-section" id="security">
        <div className="security-badge"><ShieldCheck size={28} /></div>
        <div><span className="section-kicker">TRUST BY DESIGN</span><h2>Useful intelligence starts with responsible access.</h2></div>
        <p>Verified accounts, role-based access, isolated demos and rate limits protect the workspace. Complaint decisions follow validated AI features and independent business rules.</p>
        <button className="landing-secondary" onClick={onGetStarted}>Create verified account <ArrowRight size={16} /></button>
      </section>

      <footer className="landing-footer"><Brand /><span>Customer feedback, translated into action.</span><small>© 2026 Nexus Voice</small></footer>
    </main>
  );
}
