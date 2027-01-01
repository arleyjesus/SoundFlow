BEGIN IMMEDIATE;
CREATE TEMP TABLE gate(ok INTEGER NOT NULL CHECK(ok=1));
INSERT INTO gate SELECT count(*)=6 FROM songs;
WITH RECURSIVE sequence(n) AS (VALUES(7) UNION ALL SELECT n+1 FROM sequence WHERE n<10000)
INSERT INTO songs(id,title,artist,album,genre,year,trackNumber,duration,contentUri,albumArtUri,size,mimeType,bitrate,sampleRate,isHiRes,path,folderUri,folderName,addedAtMs,modifiedAtMs,legacyDateMs)
SELECT n,printf('Catálogo %05d',n),artist,album,genre,year,trackNumber,180000,contentUri,albumArtUri,size,mimeType,bitrate,sampleRate,isHiRes,path,folderUri,folderName,NULL,modifiedAtMs,legacyDateMs FROM sequence JOIN songs ON songs.id=1+(n%6);
INSERT INTO gate SELECT count(*)=10000 FROM songs;
COMMIT;
SELECT count(*),count(addedAtMs),count(modifiedAtMs) FROM songs;
PRAGMA integrity_check;
