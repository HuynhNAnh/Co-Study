-- Run once in SSMS with a login that can create databases.
-- Keeps all other databases on this SQL Server instance unchanged.
USE master;
GO
IF DB_ID(N'CoStudy') IS NULL
    CREATE DATABASE CoStudy COLLATE Latin1_General_100_CI_AS_SC;
GO
USE CoStudy;
GO
-- Then open schema.sql in this folder and execute it against CoStudy.
