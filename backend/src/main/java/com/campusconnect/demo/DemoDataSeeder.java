package com.campusconnect.demo;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import com.campusconnect.academic.entity.Department;
import com.campusconnect.academic.entity.FacultyProfile;
import com.campusconnect.academic.repository.DepartmentRepository;
import com.campusconnect.academic.repository.FacultyProfileRepository;
import com.campusconnect.auth.dto.LoginRequest;
import com.campusconnect.auth.entity.User;
import com.campusconnect.auth.repository.UserRepository;
import com.campusconnect.auth.service.AuthService;
import com.campusconnect.meeting.dto.AvailabilitySlotRequest;
import com.campusconnect.meeting.service.FacultyAvailabilityService;
import com.campusconnect.profile.entity.StudentProfile;
import com.campusconnect.profile.repository.StudentProfileRepository;
import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.ProgramLevel;
import com.campusconnect.reference.enums.Role;
import com.campusconnect.workspace.dto.MeetingRequest;
import com.campusconnect.workspace.dto.OpportunityCreateRequest;
import com.campusconnect.workspace.service.OpportunityManagementService;
import com.campusconnect.workspace.service.WorkspaceService;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo-seed")
public class DemoDataSeeder {

    private static final String DEMO_NAME_PREFIX = "DEMO ONLY - ";
    private static final int PASSWORD_MIN_LENGTH = 12;
    private static final int BCRYPT_MAX_UTF8_BYTES = 72;
    private static final Year ADMISSION_YEAR = Year.of(2026);
    private static final LocalDate FACULTY_JOINED_ON = LocalDate.of(2026, 1, 1);
    private static final List<DepartmentSpec> DEPARTMENTS = List.of(
            new DepartmentSpec("CC-DEMO-COMP", "DEMO ONLY - Computing"),
            new DepartmentSpec("CC-DEMO-BUS", "DEMO ONLY - Business"),
            new DepartmentSpec("CC-DEMO-ENG", "DEMO ONLY - Engineering"));

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final JdbcTemplate jdbc;
    private final OpportunityManagementService opportunityManagementService;
    private final FacultyAvailabilityService facultyAvailabilityService;
    private final WorkspaceService workspaceService;

    public DemoDataSeeder(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            FacultyProfileRepository facultyProfileRepository,
            DepartmentRepository departmentRepository,
            PasswordEncoder passwordEncoder,
            AuthService authService,
            JdbcTemplate jdbc,
            OpportunityManagementService opportunityManagementService,
            FacultyAvailabilityService facultyAvailabilityService,
            WorkspaceService workspaceService) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.studentProfileRepository = Objects.requireNonNull(studentProfileRepository);
        this.facultyProfileRepository = Objects.requireNonNull(facultyProfileRepository);
        this.departmentRepository = Objects.requireNonNull(departmentRepository);
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder);
        this.authService = Objects.requireNonNull(authService);
        this.jdbc = Objects.requireNonNull(jdbc);
        this.opportunityManagementService = Objects.requireNonNull(opportunityManagementService);
        this.facultyAvailabilityService = Objects.requireNonNull(facultyAvailabilityService);
        this.workspaceService = Objects.requireNonNull(workspaceService);
    }

    @Transactional
    public SeedSummary seed(String password) {
        validatePassword(password);

        List<DepartmentRef> departments = ensureDepartmentsAndPrograms();
        List<User> faculty = new ArrayList<>();
        for (int index = 1; index <= 5; index++) {
            User user = ensureAccount(accountSpec("faculty", index, Role.FACULTY), password);
            ensureFacultyProfile(user, departments.get((index - 1) % departments.size()), index);
            faculty.add(user);
        }

        List<User> students = new ArrayList<>();
        for (int index = 1; index <= 6; index++) {
            int departmentIndex = (index - 1) % departments.size();
            User user = ensureAccount(accountSpec("student", index, Role.STUDENT), password);
            ensureStudentProfile(user, departments.get(departmentIndex), index);
            students.add(user);
        }

        ensureOpportunities(faculty, departments);
        ensureMeetingRequests(students, faculty);

        for (User user : faculty) {
            authService.login(new LoginRequest(user.getEmail(), password));
        }
        for (User user : students) {
            authService.login(new LoginRequest(user.getEmail(), password));
        }

        return new SeedSummary(faculty.size() + students.size(), 3, 5);
    }

    private List<DepartmentRef> ensureDepartmentsAndPrograms() {
        List<DepartmentRef> result = new ArrayList<>();
        for (int index = 0; index < DEPARTMENTS.size(); index++) {
            DepartmentSpec spec = DEPARTMENTS.get(index);
            Department department = departmentRepository.findByCodeIgnoreCase(spec.code())
                    .orElseGet(() -> createDepartment(spec));
            if (!spec.name().equals(department.getName()) || !department.isActive()) {
                throw new IllegalStateException(
                        "A demo department code already exists with different or inactive data.");
            }

            String programCode = String.format(Locale.ROOT, "CCDEMOP%02d", index + 1);
            String programName = DEMO_NAME_PREFIX + spec.name().substring("DEMO ONLY - ".length())
                    + " Program";
            int programId = ensureProgram(department.getDepartmentId(), programCode, programName);
            result.add(new DepartmentRef(department.getDepartmentId(), programId));
        }
        return List.copyOf(result);
    }

    private Department createDepartment(DepartmentSpec spec) {
        if (departmentRepository.findByNameIgnoreCase(spec.name()).isPresent()) {
            throw new IllegalStateException(
                    "A demo department name already exists with a different code.");
        }
        return departmentRepository.saveAndFlush(
                new Department(spec.code(), spec.name(), "DEMO DATA ONLY"));
    }

    private int ensureProgram(Integer departmentId, String code, String name) {
        List<ProgramRef> existing = jdbc.query("""
                select program_id, department_id, program_level_id, name, is_active
                from programs
                where code = ?
                """, (rs, row) -> new ProgramRef(
                rs.getInt("program_id"),
                rs.getInt("department_id"),
                rs.getInt("program_level_id"),
                rs.getString("name"),
                rs.getBoolean("is_active")), code);
        if (!existing.isEmpty()) {
            ProgramRef program = existing.getFirst();
            if (existing.size() != 1
                    || program.departmentId() != departmentId
                    || program.programLevelId() != ProgramLevel.UNDERGRADUATE.getId()
                    || !program.name().equals(name)
                    || !program.active()) {
                throw new IllegalStateException(
                        "A demo program code already exists with different or inactive data.");
            }
            return program.programId();
        }

        List<String> sameName = jdbc.query(
                "select code from programs where department_id = ? and name = ?",
                (rs, row) -> rs.getString(1), departmentId, name);
        if (!sameName.isEmpty()) {
            throw new IllegalStateException(
                    "A demo program name already exists with a different code.");
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement("""
                    insert into programs (
                        department_id, program_level_id, code, name, duration_semesters, is_active
                    ) values (?, ?, ?, ?, 8, 1)
                    """, java.sql.Statement.RETURN_GENERATED_KEYS);
            statement.setInt(1, departmentId);
            statement.setInt(2, ProgramLevel.UNDERGRADUATE.getId());
            statement.setString(3, code);
            statement.setString(4, name);
            return statement;
        }, keyHolder);
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return a demo program ID.");
        }
        return generatedId.intValue();
    }

    private User ensureAccount(AccountSpec spec, String password) {
        var existing = userRepository.findByEmail(spec.email());
        if (existing.isPresent()) {
            User user = existing.get();
            if (!user.getName().equals(spec.name())
                    || user.getRole() != spec.role()
                    || user.getAccountStatus() != AccountStatus.ACTIVE
                    || user.getEmailVerifiedAt() == null
                    || !passwordEncoder.matches(password, user.getPasswordHash())) {
                throw new IllegalStateException(
                        "A demo account already exists but does not match the supplied demo data and password.");
            }
            return user;
        }

        User user = new User(
                spec.name(),
                spec.email(),
                passwordEncoder.encode(password),
                spec.role(),
                AccountStatus.ACTIVE);
        user.setEmailVerifiedAt(LocalDateTime.now(ZoneOffset.UTC));
        return userRepository.saveAndFlush(user);
    }

    private void ensureFacultyProfile(User user, DepartmentRef department, int index) {
        String facultyNumber = String.format(Locale.ROOT, "DEMO-FAC-%04d", index);
        var existing = facultyProfileRepository.findById(user.getUserId());
        if (existing.isPresent()) {
            FacultyProfile profile = existing.get();
            if (!facultyNumber.equals(profile.getFacultyNumber())
                    || !department.departmentId().equals(profile.getDepartmentId())
                    || !"Demo Faculty".equals(profile.getDesignation())
                    || !profile.isActive()
                    || !profile.isListedInDirectory()) {
                throw new IllegalStateException(
                        "A demo faculty profile already exists with different or inactive data.");
            }
            return;
        }
        if (facultyProfileRepository.existsByFacultyNumber(facultyNumber)) {
            throw new IllegalStateException("A demo faculty number is already assigned.");
        }

        facultyProfileRepository.saveAndFlush(new FacultyProfile(
                user.getUserId(),
                facultyNumber,
                department.departmentId(),
                "Demo Faculty",
                "DEMO DATA ONLY",
                "DEMO DATA ONLY",
                "DEMO DATA ONLY",
                FACULTY_JOINED_ON,
                true));
    }

    private void ensureStudentProfile(User user, DepartmentRef department, int index) {
        String studentNumber = String.format(Locale.ROOT, "DEMO-STU-%04d", index);
        int semester = ((index - 1) % 6) + 1;
        var existing = studentProfileRepository.findById(user.getUserId());
        if (existing.isPresent()) {
            StudentProfile profile = existing.get();
            if (!studentNumber.equals(profile.getStudentNumber())
                    || !department.departmentId().equals(profile.getDepartmentId())
                    || !department.programId().equals(profile.getProgramId())
                    || profile.getCurrentSemesterNumber().intValue() != semester
                    || !ADMISSION_YEAR.equals(profile.getAdmissionYear())) {
                throw new IllegalStateException(
                        "A demo student profile already exists with different data.");
            }
            return;
        }
        if (studentProfileRepository.existsByStudentNumber(studentNumber)) {
            throw new IllegalStateException("A demo student number is already assigned.");
        }

        studentProfileRepository.saveAndFlush(new StudentProfile(
                user.getUserId(),
                studentNumber,
                department.departmentId(),
                department.programId(),
                semester,
                ADMISSION_YEAR));
    }

    private void ensureOpportunities(List<User> faculty, List<DepartmentRef> departments) {
        String[] types = {"INTERNSHIP", "JOB", "RESEARCH"};
        String[] titles = {
            "DEMO DATA - Software Internship",
            "DEMO DATA - Junior Analyst Role",
            "DEMO DATA - Research Assistant Position"
        };
        String[] companies = {"Demo Employer 01", "Demo Employer 02", "Demo Employer 03"};

        for (int index = 0; index < titles.length; index++) {
            User poster = faculty.get(index);
            DepartmentRef department = departments.get(index);
            List<OpportunityRef> existing = jdbc.query("""
                    select posted_by_user_id, opportunity_type_id,
                           department_id, company_name, is_active
                    from opportunities
                    where title = ?
                    """, (rs, row) -> new OpportunityRef(
                    rs.getLong("posted_by_user_id"),
                    rs.getString("company_name"),
                    rs.getBoolean("is_active"),
                    rs.getInt("department_id"),
                    rs.getInt("opportunity_type_id")), titles[index]);
            if (!existing.isEmpty()) {
                OpportunityRef opportunity = existing.getFirst();
                String typeCode = jdbc.queryForObject(
                        "select code from opportunity_types where opportunity_type_id = ?",
                        String.class, opportunity.opportunityTypeId());
                if (existing.size() != 1
                        || opportunity.posterId() != poster.getUserId()
                        || !companies[index].equals(opportunity.companyName())
                        || !opportunity.active()
                        || opportunity.departmentId() != department.departmentId()
                        || !types[index].equals(typeCode)) {
                    throw new IllegalStateException(
                            "A demo opportunity title already exists with different or inactive data.");
                }
                continue;
            }

            opportunityManagementService.createOpportunity(
                    poster.getUserId(),
                    poster.getEmail(),
                    Role.FACULTY.name(),
                    new OpportunityCreateRequest(
                            types[index],
                            titles[index],
                            companies[index],
                            department.departmentId(),
                            "DEMO DATA ONLY opportunity.",
                            "DEMO DATA ONLY eligibility.",
                            "Remote",
                            true,
                            BigDecimal.valueOf(5000),
                            "INR",
                            3,
                            null,
                            null,
                            List.of("Communication", "Problem solving")));
        }
    }

    private void ensureMeetingRequests(List<User> students, List<User> faculty) {
        for (int index = 0; index < 5; index++) {
            User student = students.get(index);
            User facultyMember = faculty.get(index);
            String details = String.format(
                    Locale.ROOT, "DEMO DATA ONLY - seeded meeting %02d", index + 1);
            List<MeetingRef> existing = jdbc.query("""
                    select meeting_id, student_id, faculty_id
                    from meeting_requests
                    where details = ?
                    """, (rs, row) -> new MeetingRef(
                    rs.getLong("meeting_id"),
                    rs.getLong("student_id"),
                    rs.getLong("faculty_id")), details);
            if (!existing.isEmpty()) {
                MeetingRef meeting = existing.getFirst();
                if (existing.size() != 1
                        || meeting.studentId() != student.getUserId()
                        || meeting.facultyId() != facultyMember.getUserId()) {
                    throw new IllegalStateException(
                            "A demo meeting marker already exists with different ownership.");
                }
                continue;
            }

            LocalDate slotDate = LocalDate.now(ZoneOffset.UTC).plusDays(14L + index);
            LocalTime startTime = LocalTime.of(9 + index, 0);
            Long slotId = facultyAvailabilityService
                    .createSlot(
                            facultyMember.getUserId(),
                            new AvailabilitySlotRequest(
                                    slotDate,
                                    startTime,
                                    startTime.plusHours(1),
                                    String.format(
                                            Locale.ROOT,
                                            "DEMO DATA ONLY - meeting slot %02d",
                                            index + 1)))
                    .slotId();
            workspaceService.requestMeeting(
                    student.getUserId(),
                    new MeetingRequest(
                            slotId,
                            String.format(
                                    Locale.ROOT,
                                    "DEMO DATA - academic advising request %02d",
                                    index + 1),
                            details));
        }
    }

    private AccountSpec accountSpec(String accountType, int index, Role role) {
        String accountNumber = String.format(Locale.ROOT, "%02d", index);
        String email = String.format(
                Locale.ROOT,
                "demo.%s%s@campusconnect.test",
                accountType,
                accountNumber);
        String roleName = role == Role.FACULTY ? "Faculty" : "Student";
        return new AccountSpec(
                DEMO_NAME_PREFIX + roleName + " " + accountNumber,
                email,
                role);
    }

    private void validatePassword(String password) {
        if (password == null
                || password.length() < PASSWORD_MIN_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_UTF8_BYTES) {
            throw new IllegalArgumentException(
                    "The demo password must be at least 12 characters and no more than 72 UTF-8 bytes.");
        }
    }

    public record SeedSummary(int accounts, int opportunities, int meetingRequests) {
    }

    private record AccountSpec(String name, String email, Role role) {
    }

    private record DepartmentSpec(String code, String name) {
    }

    private record DepartmentRef(Integer departmentId, Integer programId) {
    }

    private record ProgramRef(
            int programId,
            int departmentId,
            int programLevelId,
            String name,
            boolean active) {
    }

    private record OpportunityRef(
            long posterId,
            String companyName,
            boolean active,
            int departmentId,
            int opportunityTypeId) {
    }

    private record MeetingRef(long meetingId, long studentId, long facultyId) {
    }
}
