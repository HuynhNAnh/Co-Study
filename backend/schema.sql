PRAGMA foreign_keys = ON;
PRAGMA journal_mode = WAL;
CREATE TABLE IF NOT EXISTS accounts (
 id TEXT PRIMARY KEY, email TEXT NOT NULL UNIQUE COLLATE NOCASE, name TEXT NOT NULL,
 password TEXT NOT NULL, role TEXT NOT NULL DEFAULT 'learner' CHECK(role IN ('learner','moderator','admin')),
 locked INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL
);
CREATE TABLE IF NOT EXISTS tokens (hash TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES accounts(id), expires INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS resets (hash TEXT PRIMARY KEY, user_id TEXT NOT NULL REFERENCES accounts(id), expires INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS profiles (user_id TEXT PRIMARY KEY REFERENCES accounts(id), data TEXT NOT NULL DEFAULT '{}');
CREATE TABLE IF NOT EXISTS skills (id TEXT PRIMARY KEY, name TEXT NOT NULL UNIQUE, active INTEGER NOT NULL DEFAULT 1);
CREATE TABLE IF NOT EXISTS invitations (id TEXT PRIMARY KEY, sender TEXT NOT NULL REFERENCES accounts(id), recipient TEXT NOT NULL REFERENCES accounts(id), note TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'pending', created_at INTEGER NOT NULL, CHECK(sender <> recipient));
CREATE UNIQUE INDEX IF NOT EXISTS one_pending_invitation ON invitations(min(sender,recipient),max(sender,recipient)) WHERE status='pending';
CREATE TABLE IF NOT EXISTS connections (id TEXT PRIMARY KEY, a TEXT NOT NULL REFERENCES accounts(id), b TEXT NOT NULL REFERENCES accounts(id), created_at INTEGER NOT NULL, UNIQUE(a,b), CHECK(a < b));
CREATE TABLE IF NOT EXISTS uploads (id TEXT PRIMARY KEY, owner TEXT NOT NULL REFERENCES accounts(id), name TEXT NOT NULL, mime TEXT NOT NULL, size INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS messages (id INTEGER PRIMARY KEY AUTOINCREMENT, thread TEXT NOT NULL REFERENCES connections(id), sender TEXT NOT NULL REFERENCES accounts(id), text TEXT NOT NULL, attachment TEXT REFERENCES uploads(id), client_id TEXT NOT NULL, created_at INTEGER NOT NULL, UNIQUE(sender,client_id));
CREATE INDEX IF NOT EXISTS messages_thread_id ON messages(thread,id);
CREATE TABLE IF NOT EXISTS sessions (id TEXT PRIMARY KEY, proposer TEXT NOT NULL REFERENCES accounts(id), partner TEXT NOT NULL REFERENCES accounts(id), subject TEXT NOT NULL, start_at INTEGER NOT NULL, minutes INTEGER NOT NULL CHECK(minutes BETWEEN 1 AND 480), mode TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'pending', proposal TEXT, change_by TEXT, reason TEXT NOT NULL DEFAULT '', version INTEGER NOT NULL DEFAULT 1, started_at INTEGER, completed_at INTEGER, policy TEXT, created_at INTEGER NOT NULL, CHECK(proposer<>partner));
CREATE TABLE IF NOT EXISTS session_events (id INTEGER PRIMARY KEY AUTOINCREMENT, session_id TEXT NOT NULL REFERENCES sessions(id), actor TEXT NOT NULL REFERENCES accounts(id), action TEXT NOT NULL, at INTEGER NOT NULL, detail TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS attendance (session_id TEXT NOT NULL REFERENCES sessions(id), user_id TEXT NOT NULL REFERENCES accounts(id), at INTEGER NOT NULL, PRIMARY KEY(session_id,user_id));
CREATE TABLE IF NOT EXISTS reviews (session_id TEXT NOT NULL REFERENCES sessions(id), author TEXT NOT NULL REFERENCES accounts(id), recipient TEXT NOT NULL REFERENCES accounts(id), stars INTEGER NOT NULL CHECK(stars BETWEEN 1 AND 5), text TEXT NOT NULL, created_at INTEGER NOT NULL, PRIMARY KEY(session_id,author));
CREATE TABLE IF NOT EXISTS badges (user_id TEXT NOT NULL REFERENCES accounts(id), key TEXT NOT NULL, title TEXT NOT NULL, earned_at INTEGER NOT NULL, PRIMARY KEY(user_id,key));
CREATE TABLE IF NOT EXISTS evidence (id TEXT PRIMARY KEY, owner TEXT NOT NULL REFERENCES accounts(id), skills TEXT NOT NULL, detail TEXT NOT NULL, attachment TEXT REFERENCES uploads(id), status TEXT NOT NULL DEFAULT 'pending', note TEXT NOT NULL DEFAULT '', reviewer TEXT REFERENCES accounts(id), created_at INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS reports (id TEXT PRIMARY KEY, owner TEXT NOT NULL REFERENCES accounts(id), subject TEXT NOT NULL REFERENCES accounts(id), detail TEXT NOT NULL, attachment TEXT REFERENCES uploads(id), status TEXT NOT NULL DEFAULT 'NEW', created_at INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS report_events (id INTEGER PRIMARY KEY AUTOINCREMENT, report_id TEXT NOT NULL REFERENCES reports(id), actor TEXT NOT NULL REFERENCES accounts(id), action TEXT NOT NULL, detail TEXT NOT NULL, attachment TEXT REFERENCES uploads(id), at INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS notifications (id INTEGER PRIMARY KEY AUTOINCREMENT, user_id TEXT NOT NULL REFERENCES accounts(id), title TEXT NOT NULL, kind TEXT NOT NULL, target TEXT NOT NULL, read INTEGER NOT NULL DEFAULT 0, created_at INTEGER NOT NULL);
CREATE INDEX IF NOT EXISTS notifications_owner ON notifications(user_id,id);
CREATE TABLE IF NOT EXISTS calls (id TEXT PRIMARY KEY, thread TEXT NOT NULL REFERENCES connections(id), caller TEXT NOT NULL REFERENCES accounts(id), recipient TEXT NOT NULL REFERENCES accounts(id), video INTEGER NOT NULL, status TEXT NOT NULL DEFAULT 'ringing', created_at INTEGER NOT NULL, ended_at INTEGER, caller_seen INTEGER NOT NULL DEFAULT 0, recipient_seen INTEGER NOT NULL DEFAULT 0);
CREATE TABLE IF NOT EXISTS signals (id INTEGER PRIMARY KEY AUTOINCREMENT, call_id TEXT NOT NULL REFERENCES calls(id), sender TEXT NOT NULL REFERENCES accounts(id), payload TEXT NOT NULL, created_at INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS config (key TEXT PRIMARY KEY, value TEXT NOT NULL);
