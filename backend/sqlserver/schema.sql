-- Run in the dedicated CoStudy database. This script only creates missing objects.
-- Use NVARCHAR for Vietnamese, BIGINT Unix milliseconds, and integer 0/1 for API flags.
SET XACT_ABORT ON;
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET ARITHABORT ON;
SET NUMERIC_ROUNDABORT OFF;
GO
IF OBJECT_ID(N'dbo.accounts',N'U') IS NULL
CREATE TABLE dbo.accounts (
 id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY,
 email nvarchar(254) COLLATE Latin1_General_100_CI_AS_SC NOT NULL UNIQUE,
 name nvarchar(100) NOT NULL, password nvarchar(256) NOT NULL,
 role nvarchar(20) NOT NULL DEFAULT N'learner' CHECK(role IN(N'learner',N'moderator',N'admin')),
 locked int NOT NULL DEFAULT 0 CHECK(locked IN(0,1)), created_at bigint NOT NULL
);
GO
IF OBJECT_ID(N'dbo.tokens',N'U') IS NULL
CREATE TABLE dbo.tokens (hash nvarchar(64) NOT NULL PRIMARY KEY,user_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),expires bigint NOT NULL);
IF OBJECT_ID(N'dbo.resets',N'U') IS NULL
CREATE TABLE dbo.resets (hash nvarchar(64) NOT NULL PRIMARY KEY,user_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),expires bigint NOT NULL);
IF OBJECT_ID(N'dbo.profiles',N'U') IS NULL
CREATE TABLE dbo.profiles (user_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY REFERENCES dbo.accounts(id),data nvarchar(max) NOT NULL DEFAULT N'{}' CHECK(ISJSON(data)=1));
IF OBJECT_ID(N'dbo.skills',N'U') IS NULL
CREATE TABLE dbo.skills (id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY,name nvarchar(100) NOT NULL UNIQUE,active int NOT NULL DEFAULT 1 CHECK(active IN(0,1)));
GO
IF OBJECT_ID(N'dbo.invitations',N'U') IS NULL
CREATE TABLE dbo.invitations (
 id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY,
 sender nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),
 recipient nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),
 note nvarchar(1000) NOT NULL,status nvarchar(24) NOT NULL DEFAULT N'pending',created_at bigint NOT NULL,
 sender_low AS (CASE WHEN sender<recipient THEN sender ELSE recipient END) PERSISTED,
 sender_high AS (CASE WHEN sender<recipient THEN recipient ELSE sender END) PERSISTED,
 CHECK(sender<>recipient)
);
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.invitations') AND name=N'one_pending_invitation')
CREATE UNIQUE INDEX one_pending_invitation ON dbo.invitations(sender_low,sender_high) WHERE status=N'pending';
IF OBJECT_ID(N'dbo.connections',N'U') IS NULL
CREATE TABLE dbo.connections (id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY,a nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),b nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),created_at bigint NOT NULL,UNIQUE(a,b),CHECK(a<b));
IF OBJECT_ID(N'dbo.uploads',N'U') IS NULL
CREATE TABLE dbo.uploads (id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY,owner nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),name nvarchar(200) NOT NULL,mime nvarchar(150) NOT NULL,size int NOT NULL CHECK(size BETWEEN 1 AND 8388608));
IF OBJECT_ID(N'dbo.messages',N'U') IS NULL
CREATE TABLE dbo.messages (id bigint IDENTITY(1,1) NOT NULL PRIMARY KEY,thread nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.connections(id),sender nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),[text] nvarchar(max) NOT NULL CHECK(LEN([text])<=5000),attachment nvarchar(64) COLLATE Latin1_General_100_BIN2 REFERENCES dbo.uploads(id),client_id nvarchar(100) NOT NULL,created_at bigint NOT NULL,UNIQUE(sender,client_id));
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.messages') AND name=N'messages_thread_id')
CREATE INDEX messages_thread_id ON dbo.messages(thread,id);
GO
IF OBJECT_ID(N'dbo.sessions',N'U') IS NULL
CREATE TABLE dbo.sessions (
 id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY,
 proposer nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),
 partner nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),
 subject nvarchar(200) NOT NULL,start_at bigint NOT NULL,minutes int NOT NULL CHECK(minutes BETWEEN 1 AND 480),mode nvarchar(200) NOT NULL,
 status nvarchar(30) NOT NULL DEFAULT N'pending',proposal nvarchar(max),change_by nvarchar(64) COLLATE Latin1_General_100_BIN2 REFERENCES dbo.accounts(id),
 reason nvarchar(1000) NOT NULL DEFAULT N'',version int NOT NULL DEFAULT 1,started_at bigint,completed_at bigint,policy nvarchar(max),created_at bigint NOT NULL,
 CHECK(proposer<>partner),CHECK(proposal IS NULL OR ISJSON(proposal)=1),CHECK(policy IS NULL OR ISJSON(policy)=1)
);
IF OBJECT_ID(N'dbo.session_events',N'U') IS NULL
CREATE TABLE dbo.session_events (id bigint IDENTITY(1,1) NOT NULL PRIMARY KEY,session_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.sessions(id),actor nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),action nvarchar(40) NOT NULL,at bigint NOT NULL,detail nvarchar(2000) NOT NULL);
IF OBJECT_ID(N'dbo.attendance',N'U') IS NULL
CREATE TABLE dbo.attendance (session_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.sessions(id),user_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),at bigint NOT NULL,PRIMARY KEY(session_id,user_id));
IF OBJECT_ID(N'dbo.reviews',N'U') IS NULL
CREATE TABLE dbo.reviews (session_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.sessions(id),author nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),recipient nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),stars int NOT NULL CHECK(stars BETWEEN 1 AND 5),[text] nvarchar(2000) NOT NULL,created_at bigint NOT NULL,PRIMARY KEY(session_id,author));
IF OBJECT_ID(N'dbo.badges',N'U') IS NULL
CREATE TABLE dbo.badges (user_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),[key] nvarchar(128) NOT NULL,title nvarchar(200) NOT NULL,earned_at bigint NOT NULL,PRIMARY KEY(user_id,[key]));
GO
IF OBJECT_ID(N'dbo.evidence',N'U') IS NULL
CREATE TABLE dbo.evidence (id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY,owner nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),skills nvarchar(max) NOT NULL CHECK(ISJSON(skills)=1),detail nvarchar(2000) NOT NULL,attachment nvarchar(64) COLLATE Latin1_General_100_BIN2 REFERENCES dbo.uploads(id),status nvarchar(24) NOT NULL DEFAULT N'pending',note nvarchar(2000) NOT NULL DEFAULT N'',reviewer nvarchar(64) COLLATE Latin1_General_100_BIN2 REFERENCES dbo.accounts(id),created_at bigint NOT NULL);
IF OBJECT_ID(N'dbo.reports',N'U') IS NULL
CREATE TABLE dbo.reports (id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY,owner nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),subject nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),detail nvarchar(2000) NOT NULL,attachment nvarchar(64) COLLATE Latin1_General_100_BIN2 REFERENCES dbo.uploads(id),status nvarchar(24) NOT NULL DEFAULT N'NEW',created_at bigint NOT NULL);
IF OBJECT_ID(N'dbo.report_events',N'U') IS NULL
CREATE TABLE dbo.report_events (id bigint IDENTITY(1,1) NOT NULL PRIMARY KEY,report_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.reports(id),actor nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),action nvarchar(40) NOT NULL,detail nvarchar(2000) NOT NULL,attachment nvarchar(64) COLLATE Latin1_General_100_BIN2 REFERENCES dbo.uploads(id),at bigint NOT NULL);
IF OBJECT_ID(N'dbo.notifications',N'U') IS NULL
CREATE TABLE dbo.notifications (id bigint IDENTITY(1,1) NOT NULL PRIMARY KEY,user_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),title nvarchar(2000) NOT NULL,kind nvarchar(30) NOT NULL,target nvarchar(128) NOT NULL,[read] int NOT NULL DEFAULT 0 CHECK([read] IN(0,1)),created_at bigint NOT NULL);
IF NOT EXISTS(SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.notifications') AND name=N'notifications_owner')
CREATE INDEX notifications_owner ON dbo.notifications(user_id,id);
GO
IF OBJECT_ID(N'dbo.calls',N'U') IS NULL
CREATE TABLE dbo.calls (id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL PRIMARY KEY,thread nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.connections(id),caller nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),recipient nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),video int NOT NULL CHECK(video IN(0,1)),status nvarchar(24) NOT NULL DEFAULT N'ringing',created_at bigint NOT NULL,ended_at bigint,caller_seen bigint NOT NULL DEFAULT 0,recipient_seen bigint NOT NULL DEFAULT 0);
IF OBJECT_ID(N'dbo.signals',N'U') IS NULL
CREATE TABLE dbo.signals (id bigint IDENTITY(1,1) NOT NULL PRIMARY KEY,call_id nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.calls(id),sender nvarchar(64) COLLATE Latin1_General_100_BIN2 NOT NULL REFERENCES dbo.accounts(id),payload nvarchar(max) NOT NULL CHECK(ISJSON(payload)=1),created_at bigint NOT NULL);
IF OBJECT_ID(N'dbo.config',N'U') IS NULL
CREATE TABLE dbo.config ([key] nvarchar(100) NOT NULL PRIMARY KEY,value nvarchar(max) NOT NULL CHECK(ISJSON(value)=1));
GO
