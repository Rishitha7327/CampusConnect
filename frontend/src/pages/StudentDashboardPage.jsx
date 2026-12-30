import {
  ArrowUpRight,
  Bell,
  BookOpenCheck,
  BriefcaseBusiness,
  CalendarDays,
  MapPin,
  Megaphone,
  MessageCircle,
  MessagesSquare,
  Settings2,
  UsersRound,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

const FACULTY_AND_MEETINGS = [
  { label: 'Faculty directory', path: '/student/faculty', icon: UsersRound, desc: 'Browse faculty profiles, departments, and contact info.', iconBg: '#e4f0e2', cardBg: '#ffffff' },
  { label: 'Faculty cabin locations', path: '/student/cabins', icon: MapPin, desc: 'Find buildings, floors, and faculty room numbers.', iconBg: '#d8c5ff', cardBg: '#e9ddff' },
  { label: 'Faculty availability', path: '/student/availability', icon: CalendarDays, desc: 'Check live office hours and pick a meeting slot.', iconBg: '#e4f0e2', cardBg: '#ffffff' },
  { label: 'Meeting requests', path: '/student/communication', icon: MessagesSquare, desc: 'Book, reschedule, or cancel appointments in the interactive calendar.', iconBg: '#e4f0e2', cardBg: '#ffffff' },
]

const CAMPUS_CAREERS = [
  { label: 'Announcements', path: '/student/announcements', icon: Megaphone, desc: 'Read the latest campus and department bulletins.', iconBg: '#fff0d4', cardBg: '#ffffff' },
  { label: 'Messages', path: '/student/messages', icon: MessageCircle, desc: 'Chat in CampusChat with read receipts and file sharing.', iconBg: '#fff0d4', cardBg: '#ffffff' },
  { label: 'Classroom', path: '/student/classroom', icon: BookOpenCheck, desc: 'View coursework, submit assignments, and check grades.', iconBg: '#ffd49b', cardBg: '#ffe4bc' },
  { label: 'Internships & opportunities', path: '/student/opportunities', icon: BriefcaseBusiness, desc: 'Find internships, apply, and track progress with Smart Placement.', iconBg: '#fff0d4', cardBg: '#ffffff' },
]

const ALERTS = [
  { label: 'Notifications', path: '/student/notifications', icon: Bell, desc: 'Review recent alerts and meeting reminders.', iconBg: '#ede9fe', cardBg: '#ffffff' },
  { label: 'Notification preferences', path: '/student/notification-preferences', icon: Settings2, desc: 'Choose how and when you receive updates.', iconBg: '#ede9fe', cardBg: '#ffffff' },
]

function ModuleCard({ label, path, icon: Icon, desc, iconBg, cardBg }) {
  return (
    <Link
      to={path}
      className="workspace-card"
      style={{
        textDecoration: 'none',
        background: cardBg,
        border: '1px solid rgba(15, 23, 42, 0.08)',
        borderRadius: '1rem',
        padding: '1.1rem 1.15rem',
        display: 'grid',
        gap: '0.55rem',
        alignContent: 'start',
      }}
    >
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <span style={{ width: '2.2rem', height: '2.2rem', borderRadius: '0.6rem', background: iconBg, color: '#1e293b', display: 'grid', placeItems: 'center' }}>
          <Icon size={17} />
        </span>
        <ArrowUpRight size={15} color="#475569" />
      </div>
      <strong style={{ fontSize: '0.96rem', color: '#0f172a' }}>{label}</strong>
      <span style={{ fontSize: '0.8rem', color: '#475569', lineHeight: 1.45 }}>{desc}</span>
    </Link>
  )
}

export default function StudentDashboardPage() {
  const { user } = useAuth()
  return (
    <div className="dashboard-page" style={{ display: 'grid', gap: '1.25rem' }}>
      {/* 01 / Split Hero Banner with Campus Field Map */}
      <section
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))',
          borderRadius: '1.35rem',
          overflow: 'hidden',
          boxShadow: '0 14px 36px rgba(46, 16, 101, 0.18)',
        }}
      >
        <div
          style={{
            background: '#3b2478',
            color: '#ffffff',
            padding: '2.2rem 2.3rem',
            display: 'grid',
            alignContent: 'center',
            gap: '0.85rem',
          }}
        >
          <span
            style={{
              justifySelf: 'start',
              fontSize: '0.7rem',
              fontWeight: 800,
              letterSpacing: '0.07em',
              padding: '0.3rem 0.85rem',
              borderRadius: '999px',
              background: '#d9f99d',
              color: '#1a2e05',
            }}
          >
            01 / STUDENT WORKSPACE
          </span>
          <h1 style={{ margin: 0, fontSize: 'clamp(2rem, 3.6vw, 2.9rem)', lineHeight: 1.05, fontWeight: 800, color: '#ffffff' }}>
            Welcome back,
            <br />
            <span style={{ color: '#d9f99d' }}>{user?.name || 'Student'}</span>
          </h1>
          <p style={{ margin: 0, fontSize: '0.92rem', lineHeight: 1.55, color: 'rgba(255,255,255,0.86)', maxWidth: '400px' }}>
            Find faculty and book appointments, submit classroom work, chat in real time, and get AI-powered career guidance.
          </p>
        </div>

        <div
          style={{
            background: '#ede5ff',
            backgroundImage: 'linear-gradient(#d8c5ff 1px, transparent 1px), linear-gradient(90deg, #d8c5ff 1px, transparent 1px)',
            backgroundSize: '22px 22px',
            position: 'relative',
            minHeight: '230px',
            display: 'grid',
            placeItems: 'center',
            padding: '1rem',
          }}
        >
          <span
            style={{
              position: 'absolute',
              top: '14px',
              left: '16px',
              fontSize: '0.66rem',
              fontWeight: 800,
              letterSpacing: '0.07em',
              padding: '0.28rem 0.75rem',
              borderRadius: '999px',
              background: '#3b2478',
              color: '#ffffff',
            }}
          >
            CAMPUS FIELD MAP
          </span>

          <svg viewBox="0 0 380 180" style={{ width: '100%', maxWidth: '380px', height: 'auto' }} aria-hidden="true">
            <rect x="24" y="28" width="66" height="36" rx="6" fill="#c4b5fd" stroke="#7c3aed" strokeWidth="1.5" />
            <rect x="110" y="24" width="56" height="36" rx="6" fill="#fde68a" stroke="#d97706" strokeWidth="1.5" />
            <rect x="206" y="16" width="60" height="44" rx="6" fill="#ffffff" stroke="#7c3aed" strokeWidth="1.5" />
            <rect x="282" y="18" width="42" height="36" rx="6" fill="#c4b5fd" stroke="#7c3aed" strokeWidth="1.5" />
            <rect x="44" y="96" width="52" height="38" rx="6" fill="#ffffff" stroke="#7c3aed" strokeWidth="1.5" />
            <rect x="118" y="122" width="58" height="34" rx="6" fill="#fde68a" stroke="#d97706" strokeWidth="1.5" />
            <rect x="238" y="76" width="68" height="42" rx="6" fill="#fde68a" stroke="#d97706" strokeWidth="1.5" />
            <rect x="292" y="126" width="48" height="34" rx="6" fill="#ffffff" stroke="#7c3aed" strokeWidth="1.5" />
            <path d="M0 84 H74 Q88 84 88 98 V116 Q88 130 102 130 H188 Q202 130 202 116 V74 Q202 60 216 60 H314 Q328 60 328 74 V112 H380" fill="none" stroke="#ffffff" strokeWidth="9" strokeLinecap="round" />
            <path d="M0 84 H74 Q88 84 88 98 V116 Q88 130 102 130 H188 Q202 130 202 116 V74 Q202 60 216 60 H314 Q328 60 328 74 V112 H380" fill="none" stroke="#4c1d95" strokeWidth="2.5" strokeDasharray="4 6" />
            <circle cx="202" cy="96" r="14" fill="#d9f99d" stroke="#3b2478" strokeWidth="2.5" />
            <circle cx="202" cy="96" r="5" fill="#3b2478" />
            <rect x="220" y="84" width="84" height="22" rx="11" fill="#d9f99d" />
            <text x="262" y="99" textAnchor="middle" fontSize="8.5" fontWeight="800" fill="#1a2e05">YOU ARE HERE</text>
            <rect x="18" y="64" width="60" height="20" rx="10" fill="#ffffff" />
            <text x="48" y="77" textAnchor="middle" fontSize="8" fontWeight="800" fill="#3b2478">FACULTY</text>
            <rect x="282" y="102" width="70" height="20" rx="10" fill="#ffffff" />
            <text x="317" y="115" textAnchor="middle" fontSize="8" fontWeight="800" fill="#3b2478">CLASSROOM</text>
          </svg>

          <span
            style={{
              position: 'absolute',
              bottom: '12px',
              left: '16px',
              fontSize: '0.62rem',
              fontWeight: 700,
              letterSpacing: '0.07em',
              color: '#5b21b6',
            }}
          >
            ILLUSTRATIVE MAP / NOT TO SCALE
          </span>
        </div>
      </section>

      {/* Top Header */}
      <header style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'flex-end', gap: '0.75rem' }}>
        <div>
          <span style={{ fontSize: '0.7rem', fontWeight: 700, letterSpacing: '0.07em', color: '#475569' }}>
            02 / FIND YOUR WAY
          </span>
          <h1 style={{ margin: '0.15rem 0 0', fontSize: 'clamp(1.7rem, 3vw, 2.2rem)', color: '#0c2b22', letterSpacing: '-0.02em' }}>
            Workspace modules
          </h1>
        </div>
        <span style={{ fontSize: '0.72rem', fontWeight: 800, letterSpacing: '0.04em', padding: '0.32rem 0.85rem', borderRadius: '999px', background: '#d9f99d', color: '#1a2e05' }}>
          10 TOOLS
        </span>
      </header>

      {/* Group 1 */}
      <section style={{ display: 'grid', gap: '0.55rem' }}>
        <span style={{ fontSize: '0.68rem', fontWeight: 700, letterSpacing: '0.07em', color: '#64748b' }}>
          FACULTY AND MEETINGS
        </span>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '0.85rem' }}>
          {FACULTY_AND_MEETINGS.map((item) => <ModuleCard key={item.path} {...item} />)}
        </div>
      </section>

      {/* Group 2 */}
      <section style={{ display: 'grid', gap: '0.55rem' }}>
        <span style={{ fontSize: '0.68rem', fontWeight: 700, letterSpacing: '0.07em', color: '#64748b' }}>
          CAMPUS, COURSEWORK AND CAREERS
        </span>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '0.85rem' }}>
          {CAMPUS_CAREERS.map((item) => <ModuleCard key={item.path} {...item} />)}
        </div>
      </section>

      {/* Group 3 + CampusCat Banner */}
      <section style={{ display: 'grid', gap: '0.55rem' }}>
        <span style={{ fontSize: '0.68rem', fontWeight: 700, letterSpacing: '0.07em', color: '#64748b' }}>
          ALERTS AND HELP
        </span>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '0.85rem' }}>
          {ALERTS.map((item) => <ModuleCard key={item.path} {...item} />)}
          <div
            style={{
              gridColumn: 'span 2',
              background: '#e9ddff',
              border: '1px solid #d8c5ff',
              borderRadius: '1rem',
              padding: '1.1rem 1.4rem',
              display: 'flex',
              flexWrap: 'wrap',
              alignItems: 'center',
              justifyContent: 'space-between',
              gap: '1rem',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.9rem' }}>
              <svg width="56" height="44" viewBox="0 0 50 38" aria-hidden="true">
                <ellipse cx="28" cy="24" rx="13" ry="9" fill="#7c3aed" />
                <circle cx="15" cy="17" r="9" fill="#7c3aed" />
                <polygon points="8,11 10,3 15,9" fill="#6d28d9" />
                <polygon points="16,9 21,3 22,11" fill="#6d28d9" />
                <circle cx="12" cy="16" r="1.5" fill="#d9f99d" />
                <circle cx="18" cy="16" r="1.5" fill="#d9f99d" />
                <circle cx="15" cy="19.2" r="1.2" fill="#f9a8d4" />
              </svg>
              <div>
                <span style={{ fontSize: '0.68rem', fontWeight: 700, letterSpacing: '0.07em', color: '#5b21b6' }}>
                  ALWAYS-ON AI HELP
                </span>
                <h2 style={{ margin: '0.1rem 0', fontSize: '1.25rem', color: '#2e1065' }}>
                  Meet CampusCat
                </h2>
                <p style={{ margin: 0, fontSize: '0.8rem', color: '#4c1d95' }}>
                  Get instant help in English or Telugu.
                </p>
              </div>
            </div>
            <Link
              to="/student/assistant"
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.35rem',
                padding: '0.55rem 1.05rem',
                borderRadius: '999px',
                background: '#3b1d7a',
                color: '#ffffff',
                fontWeight: 700,
                fontSize: '0.84rem',
                textDecoration: 'none',
              }}
            >
              Ask me <ArrowUpRight size={14} />
            </Link>
          </div>
        </div>
      </section>

      {/* About CampusConnect Band - Expanded */}
      <section
        style={{
          background: '#e9ddff',
          border: '1px solid #d8c5ff',
          borderRadius: '1.35rem',
          padding: '2.2rem 2.3rem',
          display: 'grid',
          gap: '1.4rem',
        }}
      >
        <div style={{ display: 'grid', gap: '0.5rem', maxWidth: '820px' }}>
          <span style={{ fontSize: '0.72rem', fontWeight: 800, letterSpacing: '0.08em', color: '#4c1d95' }}>
            03 / ONE CONNECTED CAMPUS
          </span>
          <h2 style={{ margin: 0, fontSize: 'clamp(1.7rem, 3vw, 2.3rem)', color: '#0c2b22', letterSpacing: '-0.02em' }}>
            About CampusConnect
          </h2>
          <p style={{ margin: 0, color: '#334155', fontSize: '0.96rem', lineHeight: 1.65 }}>
            CampusConnect is a unified university workspace designed to replace scattered spreadsheets, notice boards, emails, and informal chat groups. It brings student–faculty communication, smart appointment scheduling, coursework management, AI-powered career readiness, and bilingual campus assistance into one secure, easy-to-use platform.
          </p>
        </div>

        {/* Highlight Stats Strip */}
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: '0.85rem' }}>
          {[
            { value: '10+', label: 'Integrated Modules' },
            { value: '24/7', label: 'CampusCat AI Support' },
            { value: 'EN / TE', label: 'Bilingual Assistance' },
            { value: '100%', label: 'Role-Based Security' },
          ].map((stat) => (
            <div
              key={stat.label}
              style={{
                background: '#3b2478',
                color: '#ffffff',
                borderRadius: '0.95rem',
                padding: '1rem 1.2rem',
              }}
            >
              <div style={{ fontSize: '1.5rem', fontWeight: 800, color: '#d9f99d' }}>{stat.value}</div>
              <div style={{ fontSize: '0.8rem', opacity: 0.9, marginTop: '0.15rem' }}>{stat.label}</div>
            </div>
          ))}
        </div>

        {/* 4 Core Benefits */}
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '0.9rem' }}>
          {[
            { title: 'Faster communication', text: 'Real-time CampusChat with online presence, blue double-tick read receipts, file sharing, and direct faculty appointment scheduling with automated reminders.' },
            { title: 'Smarter career growth', text: 'Upload any résumé PDF for instant Gemini AI review, skill-gap detection, CGPA eligibility checks, and one-click external opportunity applications.' },
            { title: 'Always-on AI help', text: 'The walking CampusCat AI floats on every page to answer questions about faculty, meetings, announcements, and academic rules in English or Telugu.' },
            { title: 'Organized academics', text: 'Track Google Classroom–style assignments, turn in files, read teacher feedback and grades, check announcements, and locate faculty cabins effortlessly.' },
          ].map((item) => (
            <div key={item.title} style={{ background: '#ffffff', borderRadius: '0.95rem', padding: '1.1rem 1.2rem', display: 'grid', gap: '0.35rem' }}>
              <strong style={{ display: 'block', fontSize: '0.96rem', color: '#0f172a' }}>
                {item.title}
              </strong>
              <span style={{ fontSize: '0.82rem', color: '#475569', lineHeight: 1.55 }}>
                {item.text}
              </span>
            </div>
          ))}
        </div>

        {/* Who It Serves */}
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(230px, 1fr))', gap: '0.9rem' }}>
          {[
            { role: 'For Students', desc: 'Discover faculty cabins, book office hours, submit classroom work, chat directly with teachers, and accelerate placements.' },
            { role: 'For Faculty', desc: 'Publish availability slots, manage appointments with conflict detection, post & grade assignments, and message students easily.' },
            { role: 'For Administrators', desc: 'Oversee users, departments, approvals, campus announcements, opportunities, and platform security in one place.' },
          ].map((item) => (
            <div key={item.role} style={{ background: 'rgba(255,255,255,0.68)', border: '1px solid #d8c5ff', borderRadius: '0.95rem', padding: '1rem 1.15rem' }}>
              <strong style={{ display: 'block', fontSize: '0.88rem', color: '#4c1d95', marginBottom: '0.25rem' }}>
                {item.role}
              </strong>
              <span style={{ fontSize: '0.8rem', color: '#334155', lineHeight: 1.5 }}>
                {item.desc}
              </span>
            </div>
          ))}
        </div>
      </section>
    </div>
  )
}
