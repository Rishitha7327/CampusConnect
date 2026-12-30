# CampusConnect 2.0

A full-stack university workspace platform built with **Spring Boot 4 (Java 21)**, **React 19 (Vite 8)**, **MySQL 8**, and **Google Gemini AI**. CampusConnect unifies student–faculty communication, smart appointment scheduling, Google Classroom–style coursework, career & placement readiness, and bilingual AI assistance in one secure, modern portal.

---

## Key Features

### 1. Smart Faculty Appointment System
- **Live availability & quick picks** with a 7-day horizontal week strip (`Mon`–`Sun`).
- **Interactive monthly calendar** with status counts (`Total`, `Approved`, `Pending`, `Other`), color-coded event pills, and a selected-day agenda drawer.
- **Full meeting lifecycle**: Request, accept, reject, **reschedule** (with conflict detection and row locking), and **cancel** both pending and accepted meetings with optional reasons.
- **Action & outcome modals** with automated reminder updates and email/in-app notifications.

### 2. CampusCat AI Assistant (English & Telugu)
- **Floating walking cat assistant** patrolling every page in the portal (pauses on hover; opens an interactive chat popup on click).
- Powered by **Google Gemini API** (`gemini-flash-lite-latest`) grounded with **live MySQL campus data** (role, upcoming meetings, faculty directory, announcements, opportunities).
- Supports **English, Telugu, and Tenglish** with clickable source references.
- **Knowledge Base API** (`/api/v1/assistant/documents`) for admins to manage official campus handbook documents.

### 3. Smart Placement & Career Portal
- **Direct multimodal PDF/file résumé analysis** via Gemini (`inline_data`), extracting real skills, projects, internships, certifications, and CGPA.
- **Automatic eligibility checking** (`ELIGIBLE` / `CHECK_CRITERIA` / `NOT_ELIGIBLE`) and percentage skill matching against active opportunities.
- **Internships & Opportunities hub** with `Explore`, `Saved`, `My applications`, and `Smart Placement` tabs, collapsible `More filters`, removable active chips, urgent deadline badges (`Closes in X days`), and one-click **external company application** links.
- **Career Tracker (`My Applications`)** with KPI stats (`Total`, `Internal`, `Self-confirmed external`), search/filter history, details panel, and application timeline.

### 4. Real-Time Messaging (`CampusChat`)
- True **edge-to-edge full-screen** layout inside the portal (WhatsApp Web–style).
- One-to-one student–faculty messaging with **online/offline presence**, **unread count badges**, **read receipts** (`✓` / `✓✓`), **file attachments** (PDFs, images, reports), and direct **`View office hours`** links.
- Backend APIs ready for **department discussion groups & group announcements**.

### 5. Google Classroom–Style Coursework (`Classroom`)
- Faculty/Admin can post assignments with subject, title, instructions, due date, and max marks.
- Students can submit text answers and file attachments, and view their status (`PENDING`, `SUBMITTED`, `GRADED`), marks, and teacher feedback.
- Faculty/Admin can review all submissions, download attached files, and save grades + feedback.

### 6. Unified Lavender / Purple / Lime UI
- Redesigned **Login** page with full-bleed campus background.
- **Full-width sidebar-free layout** with a unified top navigation bar, notification bell, and clickable **Profile / Logout** dropdown.
- **Student Overview Dashboard** featuring the split **Campus Field Map** hero banner, grouped **Workspace modules** grid (`10 TOOLS`), **Meet CampusCat** banner, and expanded **About CampusConnect** showcase.
- Styled **Faculty Directory**, **Faculty Cabin Locations** (with route-map hero SVG), **Faculty Availability**, **Announcements**, **Notifications**, and **Notification Preferences**.
- **Lazy-loaded route chunks** for faster page loads (`CampusAssistantPage`, `MessagingPage`, `PlacementPortalPage`, `ClassroomPage`).

---

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Backend** | Java 21, Spring Boot 4.1.1, Spring Security (OAuth2 JWT), Spring Data JPA + JDBC, Thymeleaf, Actuator, Maven 3.10+ |
| **Frontend** | React 19, Vite 8, React Router 7, Axios, Lucide Icons, Oxlint |
| **Database** | MySQL 8 |
| **AI** | Google Gemini API (`generativelanguage.googleapis.com`, multimodal PDF + chat) |

---

## Project Structure

```text
CampusConnect/
├── backend/
│   ├── src/main/java/com/campusconnect/
│   │   ├── assistant/      # GeminiClient, CampusAssistantController/Service, KnowledgeDocumentController
│   │   ├── classroom/      # ClassroomController (assignments, submissions, grading)
│   │   ├── messaging/      # MessagingController/Service (1-to-1, presence, file sharing, groups)
│   │   ├── placement/      # PlacementController/Service (multimodal resume analysis & matching)
│   │   ├── meeting/        # Faculty availability slots & conflict detection
│   │   ├── workspace/      # Meetings lifecycle, opportunities, applications, reminders
│   │   └── ...             # auth, academic, announcement, notification, common
│   ├── .env.example
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── components/     # AppointmentCalendar, FloatingCatAssistant, NotificationBell, etc.
│   │   ├── layouts/        # DashboardLayout (topbar + profile dropdown + CampusCat)
│   │   ├── pages/          # StudentDashboard, Login, Meetings, Opportunities, Applications, Placement, Messaging, Classroom, etc.
│   │   ├── routes/         # AppRoutes (lazy loading), dashboardConfig
│   │   ├── services/       # API clients (assistant, classroom, messaging, placement, workspace, etc.)
│   │   └── styles/         # global.css, notifications.css, polish.css
│   └── package.json
└── database/               # Schema, seeds, verification scripts
```

---

## Getting Started

### Prerequisites
- **Java 21+** and **Maven 3.9+**
- **Node.js 20+** and **npm**
- **MySQL 8**
- A **Google Gemini API key** (free from [Google AI Studio](https://aistudio.google.com/apikey))

### 1. Configure Environment Variables
Copy `backend/.env.example` to `backend/.env` and set your database credentials and Gemini API key:

```env
DB_URL=jdbc:mysql://localhost:3306/campusconnect_v2_dev
DB_USERNAME=your_mysql_user
DB_PASSWORD=your_mysql_password
GEMINI_API_KEY=your_gemini_api_key
```

> **Note:** Never commit `backend/.env` or print API keys in logs or source files.

### 2. Run the Backend
```powershell
cd backend
mvn spring-boot:run
```

### 3. Run the Frontend
```powershell
cd frontend
npm install
npm run dev
```

Open **`http://localhost:5173`** in your browser.

---

## Key API Endpoints

| Module | Method & Path | Access |
| --- | --- | --- |
| **Meetings** | `POST /api/v1/student/meetings/{id}/reschedule` | `STUDENT` |
| **Meetings** | `POST /api/v1/student/meetings/{id}/cancel` | `STUDENT` |
| **Meetings** | `POST /api/v1/faculty/meetings/{id}/reschedule` | `FACULTY` |
| **Meetings** | `POST /api/v1/faculty/meetings/{id}/cancel` | `FACULTY` |
| **AI Assistant** | `POST /api/v1/assistant/chat` | `STUDENT`, `FACULTY`, `ADMIN` |
| **Knowledge Docs** | `GET / POST / DELETE /api/v1/assistant/documents` | `ALL` (`GET`), `ADMIN` (`POST`/`DELETE`) |
| **Placement** | `POST /api/v1/student/placement/analyze` | `STUDENT` |
| **Messaging** | `GET /api/v1/messages/contacts` | `STUDENT`, `FACULTY`, `ADMIN` |
| **Messaging** | `GET /api/v1/messages/conversation/{otherUserId}` | `STUDENT`, `FACULTY`, `ADMIN` |
| **Messaging** | `POST /api/v1/messages/send` | `STUDENT`, `FACULTY`, `ADMIN` |
| **Group Chat** | `GET /api/v1/messages/groups/{departmentId}` | `STUDENT`, `FACULTY`, `ADMIN` |
| **Group Chat** | `POST /api/v1/messages/groups/send` | `STUDENT`, `FACULTY`, `ADMIN` |
| **Classroom** | `GET / POST /api/v1/classroom/assignments` | `ALL` (`GET`), `FACULTY`/`ADMIN` (`POST`) |
| **Classroom** | `POST /api/v1/classroom/assignments/{id}/submit` | `STUDENT` |
| **Classroom** | `GET /api/v1/classroom/assignments/{id}/submissions` | `FACULTY`, `ADMIN` |
| **Classroom** | `POST /api/v1/classroom/submissions/{id}/grade` | `FACULTY`, `ADMIN` |

---

## Testing & Verification

### Backend
```powershell
cd backend
mvn test
```

### Frontend
```powershell
cd frontend
npm run lint
npm test
npm run build
```

---

## License
Academic / University project — built for CampusConnect 2.0.
