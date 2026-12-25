import { useEffect, useState } from 'react';
import { ArrowLeft, ArrowRight, Check, Eye, EyeOff, KeyRound, MailCheck, Play, ShieldCheck, Sparkles } from 'lucide-react';
import { saveSession } from './lib/session';

const BACKEND_URL = (import.meta.env.VITE_BACKEND_URL?.trim() || 'http://localhost:8080').replace(/\/+$/, '');

async function readResponse(response) {
  const payload = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(payload.error || payload.message || 'Request failed');
  return payload;
}

export default function Auth({ onLogin, onBack, onDemo }) {
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ name: '', email: '', password: '' });
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  useEffect(() => {
    const token = new URLSearchParams(window.location.search).get('verify');
    if (!token) return;

    setLoading(true);
    fetch(`${BACKEND_URL}/auth/verify-email?token=${encodeURIComponent(token)}`)
      .then(readResponse)
      .then((data) => {
        setNotice(data.message);
        setMode('login');
        window.history.replaceState({}, '', window.location.pathname);
      })
      .catch((verificationError) => setError(verificationError.message))
      .finally(() => setLoading(false));
  }, []);

  const update = (field) => (event) => setForm((current) => ({ ...current, [field]: event.target.value }));

  const handleSubmit = async (event) => {
    event.preventDefault();
    setLoading(true);
    setError('');
    setNotice('');

    try {
      if (mode === 'login') {
        const response = await fetch(`${BACKEND_URL}/auth/login`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ email: form.email, password: form.password }),
        });
        const auth = await readResponse(response);
        saveSession(auth);
        onLogin(auth);
        return;
      }

      const response = await fetch(`${BACKEND_URL}/user/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(form),
      });
      const data = await readResponse(response);
      setNotice(data.message);
      setMode('login');
      setForm((current) => ({ ...current, password: '' }));
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setLoading(false);
    }
  };

  const switchMode = (nextMode) => {
    setMode(nextMode);
    setError('');
    setNotice('');
  };

  const openDemo = async () => {
    setLoading(true);
    setError('');
    try {
      await onDemo();
    } catch (demoError) {
      setError(demoError.message || 'The demo workspace is temporarily unavailable.');
      setLoading(false);
    }
  };

  return (
    <main className="auth-page">
      <button className="auth-back" onClick={onBack}><ArrowLeft size={16} /> Back to overview</button>
      <section className="auth-story">
        <div className="brand-lockup"><span className="brand-mark"><Sparkles size={17} /></span><span>Nexus <b>Voice</b></span></div>
        <div className="auth-story-copy">
          <span className="section-kicker">CUSTOMER INTELLIGENCE WORKSPACE</span>
          <h1>Make every review count.</h1>
          <p>Analyze customer language, surface urgent issues, and turn recurring themes into product decisions.</p>
          <ul>
            <li><Check size={16} /> Structured sentiment and severity</li>
            <li><Check size={16} /> Product-level analytics</li>
            <li><Check size={16} /> Secure, role-aware access</li>
          </ul>
        </div>
        <div className="auth-quote"><p>“The fastest path from customer frustration to a better product decision.”</p><span>Nexus product principle</span></div>
      </section>

      <section className="auth-panel">
        <div className="auth-form-wrap">
          <div className="auth-heading">
            <span className="auth-icon"><KeyRound size={20} /></span>
            <h2>{mode === 'login' ? 'Welcome back' : 'Create your workspace'}</h2>
            <p>{mode === 'login' ? 'Sign in to continue to your intelligence workspace.' : 'Verify your email to activate a secure workspace.'}</p>
          </div>

          <div className="auth-tabs">
            <button className={mode === 'login' ? 'active' : ''} onClick={() => switchMode('login')}>Sign in</button>
            <button className={mode === 'register' ? 'active' : ''} onClick={() => switchMode('register')}>Create account</button>
          </div>

          <form onSubmit={handleSubmit} className="auth-form">
            {mode === 'register' && (
              <label>Full name<input type="text" value={form.name} onChange={update('name')} placeholder="Alex Morgan" autoComplete="name" maxLength={80} required /></label>
            )}
            <label>Email address<input type="email" value={form.email} onChange={update('email')} placeholder="you@company.com" autoComplete="email" required /></label>
            <label>Password
              <span className="password-field">
                <input type={showPassword ? 'text' : 'password'} value={form.password} onChange={update('password')} placeholder={mode === 'register' ? 'At least 8 characters' : 'Enter your password'} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} minLength={mode === 'register' ? 8 : undefined} required />
                <button type="button" onClick={() => setShowPassword((visible) => !visible)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={17} /> : <Eye size={17} />}</button>
              </span>
            </label>

            {error && <div className="auth-alert error" role="alert">{error}</div>}
            {notice && <div className="auth-alert success"><MailCheck size={17} /> {notice}</div>}

            <button className="auth-submit" type="submit" disabled={loading}>
              {loading ? 'Please wait…' : mode === 'login' ? 'Sign in to workspace' : 'Create verified account'}
              {!loading && <ArrowRight size={17} />}
            </button>
          </form>

          <div className="auth-divider"><span>or explore without signing up</span></div>
          <button className="demo-auth-button" onClick={openDemo} disabled={loading}><Play size={15} fill="currentColor" /> Open demo workspace</button>
          <p className="auth-security"><ShieldCheck size={14} /> Demo sessions use isolated access and require no personal information.</p>
        </div>
      </section>
    </main>
  );
}
