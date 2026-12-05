-- Open in SSMS after creating the CoStudy schema.
USE CoStudy;
GO
CREATE OR ALTER VIEW dbo.v_AccountProfiles AS
SELECT a.id,a.email,a.name,a.role,a.locked,
       JSON_VALUE(p.data,'$.bio') AS bio,
       JSON_VALUE(p.data,'$.goal') AS learning_goal,
       JSON_VALUE(p.data,'$.availability') AS availability,
       shareSkills.names AS skills_to_share,learnSkills.names AS skills_to_learn
FROM dbo.accounts a LEFT JOIN dbo.profiles p ON p.user_id=a.id
OUTER APPLY(SELECT STRING_AGG(s.name,N', ') AS names FROM OPENJSON(p.data,'$.share') j JOIN dbo.skills s ON s.id=j.value) shareSkills
OUTER APPLY(SELECT STRING_AGG(s.name,N', ') AS names FROM OPENJSON(p.data,'$.learn') j JOIN dbo.skills s ON s.id=j.value) learnSkills;
GO
CREATE OR ALTER VIEW dbo.v_StudySchedule AS
SELECT s.id,s.subject,a.name AS proposer_name,b.name AS partner_name,
       s.status,s.minutes,s.mode,s.version,s.start_at,
       DATEADD(hour,7,DATEADD(millisecond,CONVERT(int,s.start_at%60000),DATEADD(minute,CONVERT(int,s.start_at/60000),CONVERT(datetime2,'1970-01-01')))) AS start_vietnam,
       (SELECT COUNT(*) FROM dbo.attendance t WHERE t.session_id=s.id) AS confirmations
FROM dbo.sessions s JOIN dbo.accounts a ON a.id=s.proposer JOIN dbo.accounts b ON b.id=s.partner;
GO
CREATE OR ALTER VIEW dbo.v_ReportTracking AS
SELECT r.id,a.name AS reporter,b.name AS reported_user,r.status,r.detail,r.created_at,
       (SELECT COUNT(*) FROM dbo.report_events e WHERE e.report_id=r.id) AS history_events
FROM dbo.reports r JOIN dbo.accounts a ON a.id=r.owner JOIN dbo.accounts b ON b.id=r.subject;
GO
-- Examples to run manually in SSMS:
-- SELECT * FROM dbo.v_AccountProfiles ORDER BY role,name;
-- SELECT * FROM dbo.v_StudySchedule ORDER BY start_at DESC;
-- SELECT * FROM dbo.v_ReportTracking ORDER BY created_at DESC;
