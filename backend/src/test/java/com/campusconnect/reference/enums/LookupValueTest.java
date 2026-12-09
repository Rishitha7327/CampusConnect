package com.campusconnect.reference.enums;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.campusconnect.reference.converter.ReferenceIdConverters;
import com.campusconnect.reference.converter.LookupIdAttributeConverter;
import com.campusconnect.reference.exception.UnknownLookupIdException;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.junit.jupiter.api.Test;

class LookupValueTest {

    @Test
    void everyLookupEnumAndConverterMatchesTheSeededIdsAndCodes() {
        assertMappings(Role.values(), new String[]{"ADMIN", "FACULTY", "STUDENT"},
                new ReferenceIdConverters.RoleConverter(), ReferenceIdConverters.RoleConverter.class);
        assertMappings(AccountStatus.values(),
                new String[]{"PENDING", "ACTIVE", "REJECTED", "SUSPENDED", "DEACTIVATED"},
                new ReferenceIdConverters.AccountStatusConverter(),
                ReferenceIdConverters.AccountStatusConverter.class);
        assertMappings(AttendanceStatus.values(),
                new String[]{"PRESENT", "ABSENT", "LATE", "EXCUSED"},
                new ReferenceIdConverters.AttendanceStatusConverter(),
                ReferenceIdConverters.AttendanceStatusConverter.class);
        assertMappings(CorrectionRequestStatus.values(),
                new String[]{"PENDING", "APPROVED", "REJECTED", "CANCELLED"},
                new ReferenceIdConverters.CorrectionRequestStatusConverter(),
                ReferenceIdConverters.CorrectionRequestStatusConverter.class);
        assertMappings(MeetingStatus.values(),
                new String[]{"PENDING", "APPROVED", "REJECTED", "CANCELLED", "COMPLETED"},
                new ReferenceIdConverters.MeetingStatusConverter(),
                ReferenceIdConverters.MeetingStatusConverter.class);
        assertMappings(AssignmentStatus.values(), new String[]{"DRAFT", "PUBLISHED", "CLOSED"},
                new ReferenceIdConverters.AssignmentStatusConverter(),
                ReferenceIdConverters.AssignmentStatusConverter.class);
        assertMappings(SubmissionStatus.values(), new String[]{"SUBMITTED", "LATE", "EVALUATED"},
                new ReferenceIdConverters.SubmissionStatusConverter(),
                ReferenceIdConverters.SubmissionStatusConverter.class);
        assertMappings(NotificationStatus.values(), new String[]{"UNREAD", "READ"},
                new ReferenceIdConverters.NotificationStatusConverter(),
                ReferenceIdConverters.NotificationStatusConverter.class);
        assertMappings(AnnouncementStatus.values(), new String[]{"DRAFT", "PUBLISHED", "ARCHIVED"},
                new ReferenceIdConverters.AnnouncementStatusConverter(),
                ReferenceIdConverters.AnnouncementStatusConverter.class);
        assertMappings(InternshipApplicationStatus.values(),
                new String[]{"APPLIED", "UNDER_REVIEW", "SHORTLISTED", "SELECTED", "REJECTED", "WITHDRAWN"},
                new ReferenceIdConverters.InternshipApplicationStatusConverter(),
                ReferenceIdConverters.InternshipApplicationStatusConverter.class);
        assertMappings(EventStatus.values(), new String[]{"UPCOMING", "ONGOING", "COMPLETED", "CANCELLED"},
                new ReferenceIdConverters.EventStatusConverter(),
                ReferenceIdConverters.EventStatusConverter.class);
        assertMappings(EnrollmentStatus.values(), new String[]{"ENROLLED", "DROPPED", "WITHDRAWN", "COMPLETED"},
                new ReferenceIdConverters.EnrollmentStatusConverter(),
                ReferenceIdConverters.EnrollmentStatusConverter.class);
        assertMappings(ExamType.values(),
                new String[]{"QUIZ", "INTERNAL", "MIDTERM", "PRACTICAL", "FINAL", "SUPPLEMENTARY"},
                new ReferenceIdConverters.ExamTypeConverter(),
                ReferenceIdConverters.ExamTypeConverter.class);
        assertMappings(SubjectType.values(),
                new String[]{"THEORY", "LAB", "THEORY_LAB", "ELECTIVE", "PROJECT", "SEMINAR"},
                new ReferenceIdConverters.SubjectTypeConverter(),
                ReferenceIdConverters.SubjectTypeConverter.class);
        assertMappings(ProgramLevel.values(),
                new String[]{"DIPLOMA", "UNDERGRADUATE", "POSTGRADUATE", "DOCTORAL"},
                new ReferenceIdConverters.ProgramLevelConverter(),
                ReferenceIdConverters.ProgramLevelConverter.class);
        assertMappings(TermType.values(), new String[]{"ODD", "EVEN", "SUMMER"},
                new ReferenceIdConverters.TermTypeConverter(),
                ReferenceIdConverters.TermTypeConverter.class);
        assertMappings(RoomType.values(),
                new String[]{"LECTURE_HALL", "TUTORIAL_ROOM", "LAB", "SEMINAR_HALL", "AUDITORIUM", "OTHER"},
                new ReferenceIdConverters.RoomTypeConverter(),
                ReferenceIdConverters.RoomTypeConverter.class);
        assertMappings(NotificationType.values(),
                new String[]{"ANNOUNCEMENT", "ASSIGNMENT", "SUBMISSION", "EXAM", "ATTENDANCE", "MEETING",
                        "MESSAGE", "EVENT", "INTERNSHIP", "ACCOUNT", "SYSTEM"},
                new ReferenceIdConverters.NotificationTypeConverter(),
                ReferenceIdConverters.NotificationTypeConverter.class);
        assertMappings(PriorityLevel.values(), new String[]{"LOW", "NORMAL", "HIGH", "URGENT"},
                new ReferenceIdConverters.PriorityLevelConverter(),
                ReferenceIdConverters.PriorityLevelConverter.class);
        assertMappings(ResourceType.values(),
                new String[]{"DOCUMENT", "PRESENTATION", "NOTES", "QUESTION_PAPER", "VIDEO", "LINK", "OTHER"},
                new ReferenceIdConverters.ResourceTypeConverter(),
                ReferenceIdConverters.ResourceTypeConverter.class);
        assertMappings(OpportunityType.values(),
                new String[]{"INTERNSHIP", "JOB", "RESEARCH", "FELLOWSHIP", "TRAINING"},
                new ReferenceIdConverters.OpportunityTypeConverter(),
                ReferenceIdConverters.OpportunityTypeConverter.class);
        assertMappings(ClubMemberRole.values(),
                new String[]{"MEMBER", "COORDINATOR", "SECRETARY", "VICE_PRESIDENT", "PRESIDENT"},
                new ReferenceIdConverters.ClubMemberRoleConverter(),
                ReferenceIdConverters.ClubMemberRoleConverter.class);
        assertMappings(EventCategory.values(),
                new String[]{"ACADEMIC", "WORKSHOP", "SEMINAR", "TECHNICAL", "CULTURAL", "SPORTS", "SOCIAL",
                        "OTHER"},
                new ReferenceIdConverters.EventCategoryConverter(),
                ReferenceIdConverters.EventCategoryConverter.class);
        assertMappings(EventRegistrationStatus.values(),
                new String[]{"REGISTERED", "WAITLISTED", "CANCELLED", "ATTENDED", "NO_SHOW"},
                new ReferenceIdConverters.EventRegistrationStatusConverter(),
                ReferenceIdConverters.EventRegistrationStatusConverter.class);
        assertMappings(TokenType.values(), new String[]{"EMAIL_VERIFICATION", "PASSWORD_RESET"},
                new ReferenceIdConverters.TokenTypeConverter(),
                ReferenceIdConverters.TokenTypeConverter.class);
    }

    @Test
    void unknownAndNullDatabaseIdsAreHandledExplicitly() {
        LookupIdAttributeConverter<Role> converter = new ReferenceIdConverters.RoleConverter();

        assertThat(converter.convertToEntityAttribute(null)).isNull();
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThatThrownBy(() -> converter.convertToEntityAttribute((byte) 99))
                .isInstanceOf(UnknownLookupIdException.class)
                .hasMessage("Unknown database lookup ID 99 for Role");
    }

    private static <E extends Enum<E> & LookupValue> void assertMappings(
            E[] values,
            String[] codes,
            AttributeConverter<E, Byte> converter,
            Class<?> converterType) {
        assertThat(values).hasSameSizeAs(codes);
        Converter annotation = converterType.getAnnotation(Converter.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.autoApply()).isFalse();
        for (int index = 0; index < values.length; index++) {
            int expectedId = index + 1;
            E value = values[index];
            assertThat(value.getId()).isEqualTo(expectedId);
            assertThat(value.getCode()).isEqualTo(codes[index]);
            assertThat(value.isActive()).isTrue();
            assertThat(converter.convertToEntityAttribute((byte) expectedId)).isSameAs(value);
            assertThat(converter.convertToDatabaseColumn(value)).isEqualTo((byte) expectedId);
        }
        assertThat(converter.convertToEntityAttribute(null)).isNull();
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
    }
}
