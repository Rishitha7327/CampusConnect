package com.campusconnect.reference.converter;

import com.campusconnect.reference.enums.AccountStatus;
import com.campusconnect.reference.enums.AnnouncementStatus;
import com.campusconnect.reference.enums.AssignmentStatus;
import com.campusconnect.reference.enums.AttendanceStatus;
import com.campusconnect.reference.enums.ClubMemberRole;
import com.campusconnect.reference.enums.CorrectionRequestStatus;
import com.campusconnect.reference.enums.EnrollmentStatus;
import com.campusconnect.reference.enums.EventCategory;
import com.campusconnect.reference.enums.EventRegistrationStatus;
import com.campusconnect.reference.enums.EventStatus;
import com.campusconnect.reference.enums.ExamType;
import com.campusconnect.reference.enums.InternshipApplicationStatus;
import com.campusconnect.reference.enums.MeetingStatus;
import com.campusconnect.reference.enums.NotificationStatus;
import com.campusconnect.reference.enums.NotificationType;
import com.campusconnect.reference.enums.OpportunityType;
import com.campusconnect.reference.enums.PriorityLevel;
import com.campusconnect.reference.enums.ProgramLevel;
import com.campusconnect.reference.enums.ResourceType;
import com.campusconnect.reference.enums.Role;
import com.campusconnect.reference.enums.RoomType;
import com.campusconnect.reference.enums.SubmissionStatus;
import com.campusconnect.reference.enums.SubjectType;
import com.campusconnect.reference.enums.TermType;
import com.campusconnect.reference.enums.TokenType;
import jakarta.persistence.Converter;

public final class ReferenceIdConverters {

    private ReferenceIdConverters() {
    }

    @Converter(autoApply = false)
    public static final class RoleConverter extends LookupIdAttributeConverter<Role> {
        public RoleConverter() { super(Role.class); }
    }

    @Converter(autoApply = false)
    public static final class AccountStatusConverter extends LookupIdAttributeConverter<AccountStatus> {
        public AccountStatusConverter() { super(AccountStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class AttendanceStatusConverter extends LookupIdAttributeConverter<AttendanceStatus> {
        public AttendanceStatusConverter() { super(AttendanceStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class CorrectionRequestStatusConverter
            extends LookupIdAttributeConverter<CorrectionRequestStatus> {
        public CorrectionRequestStatusConverter() { super(CorrectionRequestStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class MeetingStatusConverter extends LookupIdAttributeConverter<MeetingStatus> {
        public MeetingStatusConverter() { super(MeetingStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class AssignmentStatusConverter extends LookupIdAttributeConverter<AssignmentStatus> {
        public AssignmentStatusConverter() { super(AssignmentStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class SubmissionStatusConverter extends LookupIdAttributeConverter<SubmissionStatus> {
        public SubmissionStatusConverter() { super(SubmissionStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class NotificationStatusConverter extends LookupIdAttributeConverter<NotificationStatus> {
        public NotificationStatusConverter() { super(NotificationStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class AnnouncementStatusConverter extends LookupIdAttributeConverter<AnnouncementStatus> {
        public AnnouncementStatusConverter() { super(AnnouncementStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class InternshipApplicationStatusConverter
            extends LookupIdAttributeConverter<InternshipApplicationStatus> {
        public InternshipApplicationStatusConverter() { super(InternshipApplicationStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class EventStatusConverter extends LookupIdAttributeConverter<EventStatus> {
        public EventStatusConverter() { super(EventStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class EnrollmentStatusConverter extends LookupIdAttributeConverter<EnrollmentStatus> {
        public EnrollmentStatusConverter() { super(EnrollmentStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class ExamTypeConverter extends LookupIdAttributeConverter<ExamType> {
        public ExamTypeConverter() { super(ExamType.class); }
    }

    @Converter(autoApply = false)
    public static final class SubjectTypeConverter extends LookupIdAttributeConverter<SubjectType> {
        public SubjectTypeConverter() { super(SubjectType.class); }
    }

    @Converter(autoApply = false)
    public static final class ProgramLevelConverter extends LookupIdAttributeConverter<ProgramLevel> {
        public ProgramLevelConverter() { super(ProgramLevel.class); }
    }

    @Converter(autoApply = false)
    public static final class TermTypeConverter extends LookupIdAttributeConverter<TermType> {
        public TermTypeConverter() { super(TermType.class); }
    }

    @Converter(autoApply = false)
    public static final class RoomTypeConverter extends LookupIdAttributeConverter<RoomType> {
        public RoomTypeConverter() { super(RoomType.class); }
    }

    @Converter(autoApply = false)
    public static final class NotificationTypeConverter extends LookupIdAttributeConverter<NotificationType> {
        public NotificationTypeConverter() { super(NotificationType.class); }
    }

    @Converter(autoApply = false)
    public static final class PriorityLevelConverter extends LookupIdAttributeConverter<PriorityLevel> {
        public PriorityLevelConverter() { super(PriorityLevel.class); }
    }

    @Converter(autoApply = false)
    public static final class ResourceTypeConverter extends LookupIdAttributeConverter<ResourceType> {
        public ResourceTypeConverter() { super(ResourceType.class); }
    }

    @Converter(autoApply = false)
    public static final class OpportunityTypeConverter extends LookupIdAttributeConverter<OpportunityType> {
        public OpportunityTypeConverter() { super(OpportunityType.class); }
    }

    @Converter(autoApply = false)
    public static final class ClubMemberRoleConverter extends LookupIdAttributeConverter<ClubMemberRole> {
        public ClubMemberRoleConverter() { super(ClubMemberRole.class); }
    }

    @Converter(autoApply = false)
    public static final class EventCategoryConverter extends LookupIdAttributeConverter<EventCategory> {
        public EventCategoryConverter() { super(EventCategory.class); }
    }

    @Converter(autoApply = false)
    public static final class EventRegistrationStatusConverter
            extends LookupIdAttributeConverter<EventRegistrationStatus> {
        public EventRegistrationStatusConverter() { super(EventRegistrationStatus.class); }
    }

    @Converter(autoApply = false)
    public static final class TokenTypeConverter extends LookupIdAttributeConverter<TokenType> {
        public TokenTypeConverter() { super(TokenType.class); }
    }
}
