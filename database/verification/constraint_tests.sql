-- Constraint behaviour tests. Everything runs inside ONE transaction that is rolled back,
-- so no data is kept. Run with:  mysql --force ... < constraint_tests.sql
-- Lines marked "EXPECT ERROR" must fail; lines marked "EXPECT OK" must succeed.
-- NOTE: uses placeholder hashes only to test constraints; nothing is persisted.
SET @h = REPEAT('x', 60);
START TRANSACTION;

INSERT INTO users (name,email,password_hash,role_id,account_status_id) VALUES
 ('T Admin','t.admin@test.invalid',@h,1,2),('T Fac','t.fac@test.invalid',@h,2,2),
 ('T Stu1','t.stu1@test.invalid',@h,3,2),('T Stu2','t.stu2@test.invalid',@h,3,2);
SET @adm=(SELECT user_id FROM users WHERE email='t.admin@test.invalid');
SET @fac=(SELECT user_id FROM users WHERE email='t.fac@test.invalid');
SET @s1 =(SELECT user_id FROM users WHERE email='t.stu1@test.invalid');
SET @s2 =(SELECT user_id FROM users WHERE email='t.stu2@test.invalid');

SELECT 'T01 duplicate email' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO users (name,email,password_hash,role_id) VALUES ('Dup','T.ADMIN@test.invalid',@h,1);

INSERT INTO departments (code,name) VALUES ('CSE','Computer Science');
SET @dep=LAST_INSERT_ID();
INSERT INTO departments (code,name) VALUES ('ECE','Electronics');
SET @dep2=LAST_INSERT_ID();
INSERT INTO programs (department_id,program_level_id,code,name,duration_semesters) VALUES (@dep,2,'BTECH-CSE','B.Tech CSE',8);
SET @prog=LAST_INSERT_ID();

SELECT 'T02 faculty profile on a STUDENT user' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO faculty_profiles (user_id,faculty_number,department_id,designation) VALUES (@s1,'F-X',@dep,'Prof');
SELECT 'T03 admin profile on ADMIN user' AS test, 'EXPECT OK' AS expectation;
INSERT INTO admin_profiles (user_id,administrator_number,designation) VALUES (@adm,'A-1','Registrar');
INSERT INTO faculty_profiles (user_id,faculty_number,department_id,designation) VALUES (@fac,'F-1',@dep,'Professor');

INSERT INTO academic_years (label,start_date,end_date,is_current) VALUES ('2026-2027','2026-07-01','2027-06-30',1);
SET @ay=LAST_INSERT_ID();
SELECT 'T04 second current academic year' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO academic_years (label,start_date,end_date,is_current) VALUES ('2027-2028','2027-07-01','2028-06-30',1);
INSERT INTO semesters (academic_year_id,term_type_id,name,start_date,end_date,is_current) VALUES (@ay,1,'Odd 2026','2026-07-01','2026-12-31',1);
SET @sem=LAST_INSERT_ID();
INSERT INTO class_sections (program_id,semester_id,semester_no,name) VALUES (@prog,@sem,3,'A');
SET @sec=LAST_INSERT_ID();

SELECT 'T05 student with program from another department' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO student_profiles (user_id,student_number,department_id,program_id,admission_year) VALUES (@s1,'S-BAD',@dep2,@prog,2025);
SELECT 'T06 valid students' AS test, 'EXPECT OK' AS expectation;
INSERT INTO student_profiles (user_id,student_number,department_id,program_id,current_semester_no,section_id,admission_year) VALUES (@s1,'S-1',@dep,@prog,3,@sec,2025);
INSERT INTO student_profiles (user_id,student_number,department_id,program_id,current_semester_no,section_id,admission_year) VALUES (@s2,'S-2',@dep,@prog,3,@sec,2025);
SELECT 'T07 duplicate student number' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO users (name,email,password_hash,role_id) VALUES ('S3','s3@test.invalid',@h,3);
INSERT INTO student_profiles (user_id,student_number,department_id,program_id,admission_year) VALUES (LAST_INSERT_ID(),'S-1',@dep,@prog,2025);

INSERT INTO subjects (department_id,subject_type_id,code,name,credits) VALUES (@dep,1,'CS301','Databases',4);
SET @subj=LAST_INSERT_ID();
INSERT INTO subjects (department_id,subject_type_id,code,name,credits) VALUES (@dep,1,'CS302','Networks',3);
SET @subj2=LAST_INSERT_ID();
INSERT INTO course_offerings (subject_id,semester_id,section_id,faculty_id) VALUES (@subj,@sem,@sec,@fac);
SET @off=LAST_INSERT_ID();
INSERT INTO course_offerings (subject_id,semester_id,section_id,faculty_id) VALUES (@subj2,@sem,@sec,@fac);
SET @off2=LAST_INSERT_ID();
INSERT INTO course_enrollments (offering_id,student_id) VALUES (@off,@s1);
SELECT 'T08 duplicate enrollment' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO course_enrollments (offering_id,student_id) VALUES (@off,@s1);
-- s2 is deliberately NOT enrolled in @off

INSERT INTO classrooms (building,room_number,room_type_id,capacity) VALUES ('Main','101',1,60);
SET @room=LAST_INSERT_ID();
INSERT INTO classrooms (building,room_number,room_type_id,capacity) VALUES ('Main','102',1,60);
SET @room2=LAST_INSERT_ID();
INSERT INTO timetable_periods (period_number,label,start_time,end_time) VALUES (1,'P1','09:00','09:50');
SET @per=LAST_INSERT_ID();
INSERT INTO timetable_entries (offering_id,semester_id,section_id,faculty_id,weekday,period_id,classroom_id) VALUES (@off,@sem,@sec,@fac,1,@per,@room);
SELECT 'T09 faculty/section clash in same period' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO timetable_entries (offering_id,semester_id,section_id,faculty_id,weekday,period_id,classroom_id) VALUES (@off2,@sem,@sec,@fac,1,@per,@room2);
SELECT 'T10 timetable entry with wrong faculty for offering' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO timetable_entries (offering_id,semester_id,section_id,faculty_id,weekday,period_id,classroom_id) VALUES (@off2,@sem,@sec,@adm,2,@per,@room2);

INSERT INTO attendance_sessions (offering_id,session_date,start_time,end_time,marked_by_faculty_id) VALUES (@off,'2026-08-03','09:00','09:50',@fac);
SET @ses=LAST_INSERT_ID();
SELECT 'T11 attendance for enrolled student' AS test, 'EXPECT OK' AS expectation;
INSERT INTO attendance_records (session_id,offering_id,student_id,attendance_status_id) VALUES (@ses,@off,@s1,1);
SELECT 'T12 duplicate attendance per student per session' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO attendance_records (session_id,offering_id,student_id,attendance_status_id) VALUES (@ses,@off,@s1,2);
SELECT 'T13 attendance for NOT-enrolled student' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO attendance_records (session_id,offering_id,student_id,attendance_status_id) VALUES (@ses,@off,@s2,1);
SELECT 'T14 correction request for another student''s record' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO attendance_correction_requests (record_id,student_id,original_status_id,requested_status_id,reason)
 VALUES ((SELECT record_id FROM attendance_records WHERE student_id=@s1 LIMIT 1),@s2,1,2,'x');

INSERT INTO assignments (offering_id,created_by_faculty_id,title,max_marks,due_at) VALUES (@off,@fac,'A1',10,'2026-09-01 23:59:00');
SET @asg=LAST_INSERT_ID();
SELECT 'T15 submission by enrolled student' AS test, 'EXPECT OK' AS expectation;
INSERT INTO assignment_submissions (assignment_id,offering_id,student_id,submitted_at) VALUES (@asg,@off,@s1,NOW());
SELECT 'T16 duplicate submission' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO assignment_submissions (assignment_id,offering_id,student_id,submitted_at) VALUES (@asg,@off,@s1,NOW());
SELECT 'T17 submission by NOT-enrolled student' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO assignment_submissions (assignment_id,offering_id,student_id,submitted_at) VALUES (@asg,@off,@s2,NOW());
SELECT 'T18 submission for assignment of a different offering' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO course_enrollments (offering_id,student_id) VALUES (@off2,@s2);
INSERT INTO assignment_submissions (assignment_id,offering_id,student_id,submitted_at) VALUES (@asg,@off2,@s2,NOW());

INSERT INTO exams (semester_id,exam_type_id,name,start_date,end_date) VALUES (@sem,3,'Mid-term','2026-10-01','2026-10-10');
SET @exam=LAST_INSERT_ID();
INSERT INTO exam_papers (exam_id,semester_id,offering_id,exam_date,max_marks,passing_marks) VALUES (@exam,@sem,@off,'2026-10-02',50,20);
SET @paper=LAST_INSERT_ID();
SELECT 'T19 marks for enrolled student' AS test, 'EXPECT OK' AS expectation;
INSERT INTO exam_marks (exam_paper_id,offering_id,student_id,marks_obtained) VALUES (@paper,@off,@s1,41);
SELECT 'T20 marks for NOT-enrolled student' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO exam_marks (exam_paper_id,offering_id,student_id,marks_obtained) VALUES (@paper,@off,@s2,30);
SELECT 'T21 absent with marks' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO exam_marks (exam_paper_id,offering_id,student_id,marks_obtained,is_absent) VALUES (@paper,@off,@s1,10,1);

INSERT INTO faculty_availability_slots (faculty_id,slot_date,start_time,end_time) VALUES (@fac,'2026-08-05','10:00','10:30');
SET @slot=LAST_INSERT_ID();
INSERT INTO meeting_requests (slot_id,faculty_id,student_id,purpose) VALUES (@slot,@fac,@s1,'Project');
SET @m1=LAST_INSERT_ID();
INSERT INTO meeting_requests (slot_id,faculty_id,student_id,purpose) VALUES (@slot,@fac,@s2,'Doubt');
SET @m2=LAST_INSERT_ID();
SELECT 'T22 same student requests same slot twice' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO meeting_requests (slot_id,faculty_id,student_id,purpose) VALUES (@slot,@fac,@s1,'Again');
SELECT 'T23 approve first meeting (book slot)' AS test, 'EXPECT OK' AS expectation;
INSERT INTO meeting_bookings (slot_id,meeting_id) VALUES (@slot,@m1);
SELECT 'T24 DOUBLE BOOKING same slot with second meeting' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO meeting_bookings (slot_id,meeting_id) VALUES (@slot,@m2);
SELECT 'T25 meeting request with wrong faculty for slot' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO faculty_availability_slots (faculty_id,slot_date,start_time,end_time) VALUES (@fac,'2026-08-06','10:00','10:30');
INSERT INTO meeting_requests (slot_id,faculty_id,student_id,purpose) VALUES (LAST_INSERT_ID(),@adm,@s2,'Bad');

INSERT INTO conversations (is_group,direct_pair_key) VALUES (0,CONCAT(@s1,':',@s2));
SET @conv=LAST_INSERT_ID();
INSERT INTO conversation_participants (conversation_id,user_id) VALUES (@conv,@s1);
SELECT 'T26 duplicate direct conversation for same pair' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO conversations (is_group,direct_pair_key) VALUES (0,CONCAT(@s1,':',@s2));
SELECT 'T27 message from non-participant' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO messages (conversation_id,sender_user_id,body) VALUES (@conv,@s2,'hi');
SELECT 'T28 message from participant' AS test, 'EXPECT OK' AS expectation;
INSERT INTO messages (conversation_id,sender_user_id,body) VALUES (@conv,@s1,'hi');

SELECT 'T29 study material with neither file nor URL' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO study_materials (subject_id,uploaded_by_user_id,resource_type_id,title) VALUES (@subj,@fac,1,'Empty');
SELECT 'T30 study material offering/subject mismatch' AS test, 'EXPECT ERROR' AS expectation;
INSERT INTO study_materials (subject_id,offering_id,uploaded_by_user_id,resource_type_id,title,external_url) VALUES (@subj2,@off,@fac,1,'Bad','https://example.invalid');

SELECT 'T31 audit row survives actor deletion (SET NULL)' AS test, 'EXPECT OK' AS expectation;
INSERT INTO audit_logs (actor_user_id,actor_email,actor_role_code,action) VALUES (@adm,'t.admin@test.invalid','ADMIN','TEST');
SET @aud=LAST_INSERT_ID();
DELETE FROM admin_profiles WHERE user_id=@adm;
DELETE FROM users WHERE user_id=@adm;
SELECT audit_id, actor_user_id, actor_email FROM audit_logs WHERE audit_id=@aud;

SELECT 'T32 delete department that still has programs' AS test, 'EXPECT ERROR' AS expectation;
DELETE FROM departments WHERE department_id=@dep;

ROLLBACK;
SELECT 'ROLLED BACK - users remaining' AS note, COUNT(*) AS users_count FROM users;
