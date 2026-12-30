import {
  BookOpenCheck,
  BriefcaseBusiness,
  Building2,
  CalendarDays,
  ClipboardCheck,
  GraduationCap,
  MapPin,
  Megaphone,
  MessageCircle,
  MessagesSquare,
  Sparkles,
  Target,
  UserRound,
  UsersRound,
} from 'lucide-react'

export const DASHBOARD_CONFIG = {
  ADMIN: {
    label: 'Administrator',
    basePath: '/admin',
    sections: [
      {
        key: 'students',
        label: 'Student management',
        title: 'Student management',
        icon: GraduationCap,
        description: 'Review and manage student profiles and account access.',
        emptyTitle: 'Student management is not connected yet',
      },
      {
        key: 'faculty',
        label: 'Faculty management',
        title: 'Faculty management',
        icon: UsersRound,
        description: 'Provision and maintain faculty profiles for approved accounts.',
        emptyTitle: 'No faculty accounts need profile provisioning',
      },
      {
        key: 'departments',
        label: 'Department management',
        title: 'Department management',
        icon: Building2,
        description: 'Manage the departments used by faculty profiles.',
        emptyTitle: 'No departments are configured yet',
      },
      {
        key: 'opportunities',
        label: 'Opportunities',
        title: 'Opportunity management',
        icon: BriefcaseBusiness,
        description: 'Publish department opportunities and review student applications.',
        emptyTitle: 'No opportunities have been published',
      },
      {
        key: 'approvals',
        label: 'Pending approvals',
        title: 'Pending account approvals',
        icon: ClipboardCheck,
        description: 'Review accounts awaiting administrative approval.',
        emptyTitle: 'Approvals are not connected yet',
      },
      {
        key: 'announcements',
        label: 'Announcements',
        title: 'Announcements',
        icon: Megaphone,
        description: 'Prepare and manage campus-wide announcements.',
        emptyTitle: 'Announcements are not connected yet',
      },
      {
        key: 'users',
        label: 'User management',
        title: 'User management',
        icon: UserRound,
        description: 'Review user accounts and their access status.',
        emptyTitle: 'User management is not connected yet',
      },
      {
        key: 'messages',
        label: 'Messages',
        title: 'Messages',
        icon: MessageCircle,
        description: 'One-to-one messaging with online status, read receipts, and file sharing.',
        emptyTitle: 'No messages yet',
      },
      {
        key: 'classroom',
        label: 'Classroom',
        title: 'Classroom',
        icon: BookOpenCheck,
        description: 'Post coursework, submit assignments, and grade student work.',
        emptyTitle: 'No assignments yet',
      },
    ],
  },
  FACULTY: {
    label: 'Faculty',
    basePath: '/faculty',
    sections: [
      {
        key: 'profile',
        label: 'My Profile',
        title: 'Faculty profile',
        icon: UserRound,
        description: 'View your faculty information maintained by the administration.',
        emptyTitle: 'Your faculty profile has not been provisioned',
      },
      {
        key: 'availability',
        label: 'My Availability',
        title: 'My availability',
        icon: CalendarDays,
        description: 'Publish and manage the dated time slots students can view.',
        emptyTitle: 'Your availability is not connected yet',
      },
      {
        key: 'meetings',
        label: 'Meeting requests',
        title: 'Meeting requests',
        icon: MessagesSquare,
        description: 'Review and respond to student meeting requests.',
        emptyTitle: 'There are no meeting requests',
      },
      {
        key: 'opportunities',
        label: 'Opportunities',
        title: 'Opportunity management',
        icon: BriefcaseBusiness,
        description: 'Publish department opportunities and review student applications.',
        emptyTitle: 'No opportunities have been published',
      },
      {
        key: 'announcements',
        label: 'Announcements',
        title: 'Announcements',
        icon: Megaphone,
        description: 'Read published announcements for your role and department.',
        emptyTitle: 'There are no current announcements',
      },
      {
        key: 'messages',
        label: 'Messages',
        title: 'Messages',
        icon: MessageCircle,
        description: 'One-to-one messaging with online status, read receipts, and file sharing.',
        emptyTitle: 'No messages yet',
      },
      {
        key: 'classroom',
        label: 'Classroom',
        title: 'Classroom',
        icon: BookOpenCheck,
        description: 'Post coursework, submit assignments, and grade student work.',
        emptyTitle: 'No assignments yet',
      },
    ],
  },
  STUDENT: {
    label: 'Student',
    basePath: '/student',
    sections: [
      {
        key: 'faculty',
        label: 'Faculty directory',
        title: 'Faculty directory',
        icon: UsersRound,
        description: 'Browse faculty directory information.',
        emptyTitle: 'The faculty directory is not connected yet',
      },
      {
        key: 'cabins',
        label: 'Faculty cabin locations',
        title: 'Faculty cabin locations',
        icon: MapPin,
        description: 'Find faculty cabin locations on campus.',
        emptyTitle: 'Cabin locations are not connected yet',
      },
      {
        key: 'availability',
        label: 'Faculty availability',
        title: 'Faculty availability',
        icon: CalendarDays,
        description: 'Choose a faculty member and view published availability.',
        emptyTitle: 'Faculty availability is not connected yet',
      },
      {
        key: 'opportunities',
        label: 'Internships & opportunities',
        title: 'Internships and opportunities',
        icon: BriefcaseBusiness,
        description: 'Explore internships, jobs, research, and other opportunities.',
        emptyTitle: 'Opportunities are not connected yet',
      },
      {
        key: 'communication',
        label: 'Meeting requests',
        title: 'Meeting requests',
        icon: MessagesSquare,
        description: 'Request meetings with faculty and check their status.',
        emptyTitle: 'There are no meeting requests',
      },
      {
        key: 'announcements',
        label: 'Announcements',
        title: 'Announcements',
        icon: Megaphone,
        description: 'Read announcements relevant to your campus community.',
        emptyTitle: 'Announcements are not connected yet',
      },
      {
        key: 'messages',
        label: 'Messages',
        title: 'Messages',
        icon: MessageCircle,
        description: 'One-to-one messaging with online status, read receipts, and file sharing.',
        emptyTitle: 'No messages yet',
      },
      {
        key: 'classroom',
        label: 'Classroom',
        title: 'Classroom',
        icon: BookOpenCheck,
        description: 'Post coursework, submit assignments, and grade student work.',
        emptyTitle: 'No assignments yet',
      },
    ],
  },
}

export function getDashboardSection(role, sectionKey) {
  return DASHBOARD_CONFIG[role]?.sections.find((section) => section.key === sectionKey)
}

export function getDashboardPath(role, sectionKey) {
  const config = DASHBOARD_CONFIG[role]
  if (!config) {
    return '/'
  }
  if (!sectionKey) {
    return `${config.basePath}/dashboard`
  }
  return `${config.basePath}/${sectionKey}`
}
