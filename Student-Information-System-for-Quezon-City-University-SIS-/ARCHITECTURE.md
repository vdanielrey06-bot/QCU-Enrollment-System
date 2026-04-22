# QCU Enrollment System — Spring Boot Backend Architecture

## Project Structure

```
enrollment-system/
├── pom.xml
├── src/
│   └── main/
│       ├── java/com/qcu/enrollment/
│       │   ├── EnrollmentApplication.java      ← @SpringBootApplication entry
│       │   ├── config/
│       │   │   └── SecurityConfig.java         ← CORS + Spring Security setup
│       │   ├── controller/
│       │   │   ├── StudentController.java       ← /api/students/**
│       │   │   └── CourseController.java        ← /api/courses/**
│       │   ├── service/
│       │   │   ├── StudentService.java
│       │   │   └── CourseService.java
│       │   ├── repository/
│       │   │   ├── StudentRepository.java
│       │   │   ├── CourseRepository.java
│       │   │   ├── EnrollmentRepository.java
│       │   │   ├── AttendanceRepository.java
│       │   │   └── DepartmentRepository.java
│       │   ├── model/
│       │   │   ├── Student.java
│       │   │   ├── Course.java
│       │   │   ├── Enrollment.java
│       │   │   ├── Department.java
│       │   │   ├── User.java
│       │   │   ├── Grade.java
│       │   │   └── Attendance.java
│       │   ├── dto/                             ← request/response shapes
│       │   └── exception/
│       │       ├── ResourceNotFoundException.java
│       │       └── GlobalExceptionHandler.java
│       └── resources/
│           ├── application.properties
│           └── db/migration/
│               └── V1__init_schema.sql          ← rename schema.sql to this
```

---

## API Endpoint Reference

### Students  `/api/students`

| Method | URL | Front-End Call | Description |
|--------|-----|----------------|-------------|
| `GET` | `/api/students` | `enrollment-list.html → renderTable()` | Paginated list with `dept`, `year`, `status`, `q` filters |
| `GET` | `/api/students/{id}` | `enrollment-list.html → viewStudent(id)` | Full student detail for modal |
| `POST` | `/api/students` | `register-student.html → submitRegistration()` | Create / register new student |
| `PUT` | `/api/students/{id}` | *(future edit form)* | Update student fields |
| `DELETE` | `/api/students/{id}` | `enrollment-list.html → removeStudent(id)` | Remove student |
| `GET` | `/api/students/{id}/transcript` | `student-portal.html → section-grades` | Grades + subjects |
| `GET` | `/api/students/{id}/attendance` | `student-portal.html → section-attendance` | Attendance records |
| `GET` | `/api/students/stats` | `dashboard.html → stat-total etc.` | Dashboard statistics |

### Courses  `/api/courses`

| Method | URL | Front-End Call | Description |
|--------|-----|----------------|-------------|
| `GET` | `/api/courses` | `course-selection.html → renderCourses()` | All courses with optional `dept` filter |
| `POST` | `/api/courses/{code}/enroll` | `course-selection.html → enrollCourse(idx)` | Enroll a student; auto-decrements slot |
| `DELETE` | `/api/courses/{code}/enroll?studentId=` | *(future drop button)* | Drop student; auto-restores slot |

---

## Front-End Migration: 3-Step Process

### Step 1 — Include the new `shared.js`
Replace `<script src="../js/shared.js"></script>` with the updated version provided.
The file ships with a **toggle flag**:
```javascript
const USE_API = false;   // keep false during development, flip to true when API is running
```

### Step 2 — Convert pages to `async/await`

**Before (localStorage, `enrollment-list.html`)**
```javascript
let students = loadStudents();          // sync, returns array from localStorage

function renderTable() {
  students.filter(...).forEach(s => { ... });
}
```

**After (REST API)**
```javascript
let students = [];

async function init() {
  students = await loadStudents({ dept: '', year: '', status: '', q: '' });
  renderTable();
}

// renderTable() stays the same – students is still an array
init();
```

**Before (`register-student.html → submitRegistration`)**
```javascript
students.push({ id: newId, firstName, ... });
saveStudents(students);
showToast(`${firstName} registered! ID: ${newId}`);
```

**After**
```javascript
async function submitRegistration() {
  try {
    const created = await saveStudent({
      firstName, lastName, email,
      dept: deptFull[deptValue],
      year: ..., scholarship: ...,
    });
    showToast(`${created.firstName} registered! ID: ${created.studentId}`);
    setTimeout(() => window.location.href = 'enrollment-list.html', 1400);
  } catch (err) {
    showToast(err.message);
  }
}
```

**Before (`enrollment-list.html → removeStudent`)**
```javascript
students = students.filter(s => s.id !== id);
saveStudents(students);
```

**After**
```javascript
async function removeStudent(id) {
  if (!confirm('Remove this student?')) return;
  await deleteStudent(id);
  students = students.filter(s => s.id !== id);
  renderTable();
  showToast('Student removed.');
}
```

### Step 3 — Dashboard stats

**Before**
```javascript
document.getElementById('stat-total').textContent = students.length;
document.getElementById('stat-slots').textContent = courses.reduce((s, c) => s + c.slots, 0);
```

**After**
```javascript
async function loadStats() {
  const stats = await loadDashboardStats();
  document.getElementById('stat-total').textContent = stats.totalEnrolled;
  document.getElementById('stat-slots').textContent = stats.totalSlotsLeft;
  document.getElementById('stat-avg').textContent   = stats.avgUnitsPerStudent.toFixed(1);
}
loadStats();
```

---

## Database Schema Summary

```
departments (dept_code PK)
    │
    ├──< students (dept_code FK) ──< enrollments >──── courses (dept_code FK)
    │        │                           │
    │      users                    attendances
    │      (user_id FK)             grades
    │
    └──< courses (dept_code FK)
```

**Key database features:**
- PostgreSQL **triggers** automatically decrement `available_slots` on `INSERT` into `enrollments` and restore on `UPDATE status = 'Dropped'`
- **Views** `vw_student_transcript` and `vw_dept_summary` simplify reporting queries
- `CITEXT` extension on email columns gives case-insensitive lookups without `LOWER()`
- `gen_random_uuid()` generates UUID primary keys natively in PostgreSQL

---

## Running the Project

```bash
# 1. Create the PostgreSQL database
psql -U postgres -c "CREATE DATABASE qcu_enrollment;"
psql -U postgres -c "CREATE USER qcu_admin WITH PASSWORD 'your_secure_password';"
psql -U postgres -c "GRANT ALL PRIVILEGES ON DATABASE qcu_enrollment TO qcu_admin;"

# 2. Run the schema (or let Flyway do it automatically on first boot)
psql -U qcu_admin -d qcu_enrollment -f schema.sql

# 3. Start the Spring Boot app
./mvnw spring-boot:run

# API is now available at http://localhost:8080/api
```

---

## Security Notes

1. **Passwords** are stored as BCrypt hashes — never plaintext.
2. Add `spring-boot-starter-security` (already in `pom.xml`) and configure JWT or session-based auth before going to production.
3. The `@CrossOrigin` annotation is fine for development; replace with a proper `SecurityFilterChain` CORS configuration for production.
4. Use environment variables (not `application.properties`) for DB credentials in production:
   ```bash
   export SPRING_DATASOURCE_PASSWORD=your_real_password
   ```
