# QCU Enrollment System

A multi-page HTML/CSS/JS enrollment system for Quezon City University.

## Folder Structure

```
qcu-enrollment/
├── login.html                  ← Entry point — open this first
├── css/
│   └── enrollee.css            ← All styles — edit variables at the top
├── js/
│   └── shared.js               ← Data layer (localStorage). Swap with API calls here.
└── pages/
    ├── dashboard.html          ← Admin: stats + recent enrollments
    ├── enrollment-list.html    ← Admin: search/filter/view/remove students
    ├── register-student.html   ← Admin: 3-step student registration form
    ├── course-selection.html   ← Admin: browse courses and enroll students
    ├── enrollee-portal.html    ← Enrollee: application form + requirements + status
    └── student-portal.html     ← Student: dashboard, attendance, grades, COR
```

## How to Run

Open `login.html` directly in your browser — no build tool needed.
Or use the VS Code **Live Server** extension for auto-reload on save.

## Customisation

### Change the school logo
In every `<aside class="sidebar">`, replace the `<span>QCU</span>` placeholder with:
```html
<img src="../assets/logo.png" alt="QCU" class="logs" style="width:44px;height:44px;object-fit:cover;border-radius:50%;"/>
```

### Change brand colours
Open `css/enrollee.css` and edit the `:root` variables at the top:
```css
:root {
  --sidebar-bg:  #1b3a6b;   /* Main navy — sidebar + dark cards */
  --accent:      #c9a84c;   /* Gold accent                      */
  --bg:          #f4f6fb;   /* Page background                  */
  --card-bg:     #ffffff;   /* Card background                  */
}
```

### Add / edit student data
Open `js/shared.js` and edit `DEFAULT_STUDENTS` array.
Data is seeded into localStorage on first load.
To reset: open browser DevTools → Application → Local Storage → clear `qcu_students`.

### Add / edit courses
Open `js/shared.js` and edit `DEFAULT_COURSES` array.

## Migration to Spring Boot + PostgreSQL

When you are ready to connect a backend, replace the four functions in `js/shared.js`:

| Function           | Replace with                             |
|--------------------|------------------------------------------|
| `loadStudents()`   | `GET  /api/students`                     |
| `saveStudents()`   | `POST /api/students` or `DELETE /api/students/:id` |
| `loadCourses()`    | `GET  /api/courses`                      |
| `saveCourses()`    | `POST /api/courses/:id/enroll/:studentId`|

See the full implementation plan in `QCU_Implementation_Plan.docx` for:
- Complete PostgreSQL schema (7 tables + indexes)
- Spring Boot controller code
- React service layer (axiosClient, authService, studentService, etc.)
