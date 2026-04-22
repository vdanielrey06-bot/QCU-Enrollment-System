// ============================================================
//  shared.js  —  QCU Enrollment System  |  API Data Layer
//
//  MIGRATION GUIDE:
//  This file replaces localStorage-based calls with real
//  fetch() calls to the Spring Boot REST API.
//
//  To switch from localStorage to the API, just change:
//    const USE_API = false;   →   const USE_API = true;
//  ============================================================

const USE_API   = true;                          // flip to true when backend is running
const API_BASE  = 'http://localhost:8080/api';    // matches server.port in application.properties

// ── Auth header helper (attach JWT once Spring Security is wired) ─
function authHeaders() {
  const token = sessionStorage.getItem('qcu_token');
  return {
    'Content-Type': 'application/json',
    ...(token ? { 'Authorization': `Bearer ${token}` } : {})
  };
}

// ════════════════════════════════════════════════════════════════
//  STUDENTS
// ════════════════════════════════════════════════════════════════

/**
 * Load all students.
 *
 * localStorage:  returns DEFAULT_STUDENTS from memory.
 * API:           GET /api/students?page=0&size=100
 *                Returns Page<StudentSummaryDto>; we unwrap .content.
 *
 * Usage (same in both modes):
 *   const students = await loadStudents();
 */
async function loadStudents({ dept = '', year = '', status = '', q = '' } = {}) {
  if (!USE_API) {
    // ── localStorage fallback ──────────────────────────────────
    try {
      const raw = localStorage.getItem('qcu_students');
      return raw ? JSON.parse(raw) : DEFAULT_STUDENTS;
    } catch { return DEFAULT_STUDENTS; }
  }

  // ── REST API call ──────────────────────────────────────────
  const params = new URLSearchParams({ page: 0, size: 100 });
  if (dept)   params.set('dept',   dept);
  if (year)   params.set('year',   year);
  if (status) params.set('status', status);
  if (q)      params.set('q',      q);

  const res = await fetch(`${API_BASE}/students?${params}`, { headers: authHeaders() });
  if (!res.ok) throw new Error(`Failed to load students: ${res.status}`);
  const page = await res.json();
  return page.content;   // Spring Page<> wraps results in a .content array
}

/**
 * Save (create) a new student.
 *
 * localStorage:  pushes into localStorage array.
 * API:           POST /api/students
 *
 * Payload shape must match CreateStudentRequest:
 *   { firstName, lastName, middleName, email, deptCode,
 *     yearLevel, scholarship, studentType, guardianName,
 *     guardianRelation, guardianContact, contactNumber, address }
 */
async function saveStudent(studentData) {
  if (!USE_API) {
    const students = await loadStudents();
    const newId    = `UQ-${2025000 + students.length + 1}`;
    const record   = { id: newId, status: 'Enrolled', units: 6,
                       date: new Date().toISOString().slice(0, 10), ...studentData };
    students.push(record);
    localStorage.setItem('qcu_students', JSON.stringify(students));
    return record;
  }

  // Map from front-end field names → CreateStudentRequest field names
  const body = {
    firstName:        studentData.firstName,
    lastName:         studentData.lastName,
    middleName:       studentData.middleName  || null,
    dateOfBirth:      studentData.dob         || null,
    email:            studentData.email,
    contactNumber:    studentData.contact      || null,
    address:          studentData.address      || null,
    deptCode:         studentData.dept,          // e.g. "BSIT"
    yearLevel:        studentData.year,
    scholarship:      studentData.scholarship  || 'None',
    studentType:      studentData.studentType  || 'Regular',
    guardianName:     studentData.guardian     || null,
    guardianRelation: studentData.relationship || null,
    guardianContact:  studentData.guardianContact || null,
  };

  const res = await fetch(`${API_BASE}/students`, {
    method:  'POST',
    headers: authHeaders(),
    body:    JSON.stringify(body),
  });
  if (!res.ok) {
    const err = await res.json();
    throw new Error(err.error || 'Registration failed');
  }
  return res.json();   // returns StudentDetailDto
}

/**
 * Delete a student.
 *
 * localStorage:  filters array and saves.
 * API:           DELETE /api/students/{id}
 */
async function deleteStudent(studentId) {
  if (!USE_API) {
    const students = (await loadStudents()).filter(s => s.id !== studentId);
    localStorage.setItem('qcu_students', JSON.stringify(students));
    return;
  }

  const res = await fetch(`${API_BASE}/students/${studentId}`, {
    method:  'DELETE',
    headers: authHeaders(),
  });
  if (!res.ok) throw new Error(`Delete failed: ${res.status}`);
}

/**
 * Get a single student's transcript (grades + subjects).
 * API: GET /api/students/{id}/transcript
 */
async function loadTranscript(studentId) {
  if (!USE_API) return [];   // no localStorage equivalent
  const res = await fetch(`${API_BASE}/students/${studentId}/transcript`, { headers: authHeaders() });
  if (!res.ok) throw new Error('Failed to load transcript');
  return res.json();   // List<TranscriptRowDto>
}

/**
 * Get attendance summary for student portal.
 * API: GET /api/students/{id}/attendance
 */
async function loadAttendance(studentId) {
  if (!USE_API) return [];
  const res = await fetch(`${API_BASE}/students/${studentId}/attendance`, { headers: authHeaders() });
  if (!res.ok) throw new Error('Failed to load attendance');
  return res.json();   // List<AttendanceSummaryDto>
}

/**
 * Dashboard statistics.
 * API: GET /api/students/stats
 */
async function loadDashboardStats() {
  if (!USE_API) {
    const students = await loadStudents();
    const courses  = await loadCourses();
    return {
      totalEnrolled:       students.length,
      totalCourses:        courses.length,
      totalSlotsLeft:      courses.reduce((s, c) => s + c.slots, 0),
      avgUnitsPerStudent:  students.length
                             ? students.reduce((s, st) => s + st.units, 0) / students.length
                             : 0,
    };
  }
  const res = await fetch(`${API_BASE}/students/stats`, { headers: authHeaders() });
  if (!res.ok) throw new Error('Failed to load stats');
  return res.json();   // DashboardStatsDto
}


// ════════════════════════════════════════════════════════════════
//  COURSES
// ════════════════════════════════════════════════════════════════

/**
 * Load all courses with optional department filter.
 * API: GET /api/courses?dept=BSIT
 */
async function loadCourses(dept = '') {
  if (!USE_API) {
    try {
      const raw = localStorage.getItem('qcu_courses');
      const all = raw ? JSON.parse(raw) : DEFAULT_COURSES;
      return dept ? all.filter(c => c.dept === dept) : all;
    } catch { return DEFAULT_COURSES; }
  }

  const params = dept ? `?dept=${dept}` : '';
  const res = await fetch(`${API_BASE}/courses${params}`, { headers: authHeaders() });
  if (!res.ok) throw new Error('Failed to load courses');
  return res.json();   // List<CourseDto>  –  note: field is availableSlots (not slots)
}

/**
 * Enroll a student in a course.
 *
 * localStorage:  decrements slots in localStorage.
 * API:           POST /api/courses/{code}/enroll  { studentId }
 */
async function enrollInCourse(courseCode, studentId) {
  if (!USE_API) {
    const courses = await loadCourses();
    const course  = courses.find(c => c.code === courseCode);
    if (!course || course.slots <= 0) throw new Error('No slots available');
    course.slots--;
    localStorage.setItem('qcu_courses', JSON.stringify(courses));
    return { message: `Enrolled in ${course.name}` };
  }

  const res = await fetch(`${API_BASE}/courses/${courseCode}/enroll`, {
    method:  'POST',
    headers: authHeaders(),
    body:    JSON.stringify({ studentId }),
  });
  if (!res.ok) {
    const err = await res.json();
    throw new Error(err.error || 'Enrollment failed');
  }
  return res.json();   // EnrollmentResponseDto
}


// ════════════════════════════════════════════════════════════════
//  DEFAULT DATA  (used only when USE_API = false)
// ════════════════════════════════════════════════════════════════
const DEFAULT_STUDENTS = [
  { id:'24-1819',    firstName:'Jimuel',  lastName:'Japitana',  middleName:'J.', email:'japitanajimuelj@qcu.edu.ph',   contact:'09171234561', dept:'BSIT', year:'2nd Year', units:6, status:'Enrolled', date:'2026-04-05', scholarship:'Tertiary',            studentType:'Regular',   guardian:'Joselyn Juarez',   relationship:'Mother', guardianContact:'09181234561', address:'Quezon City' },
  { id:'UQ-2025001', firstName:'Maria',   lastName:'Santos',    middleName:'R.', email:'maria.santos@uq.edu.ph',        contact:'09171234561', dept:'CS',   year:'2nd Year', units:6, status:'Enrolled', date:'2026-04-05', scholarship:'None',                studentType:'Regular',   guardian:'Santos Juan',      relationship:'Father', guardianContact:'09181234561', address:'Quezon City' },
  { id:'UQ-2025002', firstName:'Jose',    lastName:'Reyes',     middleName:'M.', email:'jose.reyes@uq.edu.ph',          contact:'09171234562', dept:'BSIT', year:'3rd Year', units:6, status:'Enrolled', date:'2026-04-05', scholarship:'Academic Scholar',     studentType:'Regular',   guardian:'Reyes Ana',        relationship:'Mother', guardianContact:'09181234562', address:'Manila' },
  { id:'UQ-2025003', firstName:'Ana',     lastName:'Garcia',    middleName:'L.', email:'ana.garcia@uq.edu.ph',          contact:'09171234563', dept:'BSBA', year:'1st Year', units:6, status:'Enrolled', date:'2026-04-05', scholarship:'Financial Assistance', studentType:'Irregular', guardian:'Garcia Pedro',     relationship:'Father', guardianContact:'09181234563', address:'Caloocan' },
  { id:'UQ-2025004', firstName:'Carlos',  lastName:'Mendoza',   middleName:'A.', email:'carlos.mendoza@uq.edu.ph',      contact:'09171234564', dept:'BSED', year:'4th Year', units:6, status:'Enrolled', date:'2026-04-05', scholarship:'None',                studentType:'Regular',   guardian:'Mendoza Rosa',     relationship:'Mother', guardianContact:'09181234564', address:'Pasig' },
  { id:'UQ-2025005', firstName:'Lea',     lastName:'Torres',    middleName:'B.', email:'lea.torres@uq.edu.ph',          contact:'09171234565', dept:'CS',   year:'2nd Year', units:6, status:'Enrolled', date:'2026-04-05', scholarship:'Sports Scholar',      studentType:'Regular',   guardian:'Torres Mario',     relationship:'Father', guardianContact:'09181234565', address:'Marikina' }
];

const DEFAULT_COURSES = [
  { code:'CS101', name:'Introduction to Programming',  dept:'CS',   units:3, slots:35 },
  { code:'CS201', name:'Data Structures & Algorithms', dept:'CS',   units:3, slots:28 },
  { code:'CS301', name:'Operating Systems',            dept:'CS',   units:3, slots:22 },
  { code:'CS401', name:'Software Engineering',         dept:'CS',   units:3, slots:18 },
  { code:'IT101', name:'IT Fundamentals',              dept:'BSIT', units:3, slots:40 },
  { code:'IT201', name:'Network Administration',       dept:'BSIT', units:3, slots:32 },
  { code:'IT301', name:'Web Development',              dept:'BSIT', units:3, slots:30 },
  { code:'BA101', name:'Principles of Management',     dept:'BSBA', units:3, slots:45 },
  { code:'BA201', name:'Financial Accounting',         dept:'BSBA', units:3, slots:38 },
  { code:'BA301', name:'Marketing Management',         dept:'BSBA', units:3, slots:42 },
  { code:'ED101', name:'Child Development',            dept:'BSED', units:3, slots:50 },
  { code:'ED201', name:'Curriculum & Instruction',     dept:'BSED', units:3, slots:44 }
];

// Legacy sync wrappers (keep these so old HTML pages don't break
// before you convert each page to async/await):
function loadStudentsSync()  { try { const r = localStorage.getItem('qcu_students'); return r ? JSON.parse(r) : DEFAULT_STUDENTS; } catch { return DEFAULT_STUDENTS; } }
function saveStudentsSync(s) { localStorage.setItem('qcu_students', JSON.stringify(s)); }
function loadCoursesSync()   { try { const r = localStorage.getItem('qcu_courses');  return r ? JSON.parse(r) : DEFAULT_COURSES;  } catch { return DEFAULT_COURSES;  } }
function saveCoursesSync(c)  { localStorage.setItem('qcu_courses',  JSON.stringify(c)); }
