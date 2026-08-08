/* =======================================================
   Student Management System - script.js
   -------------------------------------------------------
   This file is the "glue" between the HTML page and the
   Java backend. It uses the browser's built-in fetch()
   function to send HTTP requests to the Java HTTP server
   and updates the page with whatever comes back.
   ======================================================= */

// Base URL of the Java backend. Change the port here if you
// start Main.java on a different port.
const API_BASE = "http://localhost:8081/api/students";

// Keeps the most recently loaded list of students in memory,
// so editStudent() can quickly find a student's data without
// making another network request.
let currentStudents = [];

// Tracks whether the form is currently in "edit" mode or not.
let isEditMode = false;

// ---------- Grab references to HTML elements once ----------
const form = document.getElementById("studentForm");
const formTitle = document.getElementById("formTitle");
const submitBtn = document.getElementById("submitBtn");
const cancelEditBtn = document.getElementById("cancelEditBtn");
const originalIdField = document.getElementById("originalId");

const idInput = document.getElementById("id");
const nameInput = document.getElementById("name");
const emailInput = document.getElementById("email");
const phoneInput = document.getElementById("phone");
const courseInput = document.getElementById("course");
const marks1Input = document.getElementById("marks1");
const marks2Input = document.getElementById("marks2");
const marks3Input = document.getElementById("marks3");

const tableBody = document.getElementById("studentTableBody");
const emptyState = document.getElementById("emptyState");
const messageBox = document.getElementById("messageBox");

const searchInput = document.getElementById("searchInput");
const searchBtn = document.getElementById("searchBtn");
const clearSearchBtn = document.getElementById("clearSearchBtn");

const statCount = document.getElementById("statCount");
const statAvg = document.getElementById("statAvg");

// =========================================================
// 1. LOAD STUDENTS FROM THE BACKEND AND SHOW THEM
// =========================================================

async function loadStudents() {
  try {
    const response = await fetch(API_BASE);
    if (!response.ok) throw new Error("Server returned status " + response.status);
    const students = await response.json();
    currentStudents = students;
    renderTable(students);
    updateStats(students);
  } catch (error) {
    // Most common cause: the Java server (Main.java) is not running.
    showMessage(
      "Could not reach the backend. Is Main.java running on port 8080? (" + error.message + ")",
      "error"
    );
  }
}

function renderTable(students) {
  tableBody.innerHTML = ""; // clear old rows

  if (students.length === 0) {
    emptyState.hidden = false;
    return;
  }
  emptyState.hidden = true;

  students.forEach((s) => {
    const tr = document.createElement("tr");

    tr.innerHTML = `
      <td>${escapeHtml(s.id)}</td>
      <td>${escapeHtml(s.name)}</td>
      <td>${escapeHtml(s.email)}</td>
      <td>${escapeHtml(s.phone)}</td>
      <td>${escapeHtml(s.course)}</td>
      <td>${s.totalMarks} / 300</td>
      <td>${s.percentage}%</td>
      <td><span class="grade-badge ${gradeClass(s.grade)}">${s.grade}</span></td>
      <td class="row-actions">
        <button class="btn btn--secondary btn--small" data-action="edit" data-id="${escapeHtml(s.id)}">Edit</button>
        <button class="btn btn--danger btn--small" data-action="delete" data-id="${escapeHtml(s.id)}">Delete</button>
      </td>
    `;
    tableBody.appendChild(tr);
  });
}

// Turns a grade like "A+" into a safe CSS class name like "grade-Aplus"
function gradeClass(grade) {
  return "grade-" + grade.replace("+", "plus");
}

function updateStats(students) {
  statCount.textContent = students.length;
  if (students.length === 0) {
    statAvg.textContent = "0%";
    return;
  }
  const total = students.reduce((sum, s) => sum + parseFloat(s.percentage), 0);
  const avg = (total / students.length).toFixed(1);
  statAvg.textContent = avg + "%";
}

// Basic protection against showing raw HTML from stored data on the page.
function escapeHtml(text) {
  const div = document.createElement("div");
  div.textContent = text ?? "";
  return div.innerHTML;
}

// =========================================================
// 2. FORM VALIDATION
// =========================================================

function clearErrors() {
  document.querySelectorAll(".error").forEach((el) => (el.textContent = ""));
  document.querySelectorAll(".field input").forEach((el) => el.classList.remove("invalid"));
}

function markInvalid(input, errorElementId, message) {
  input.classList.add("invalid");
  document.getElementById(errorElementId).textContent = message;
}

function validateForm() {
  clearErrors();
  let valid = true;

  if (idInput.value.trim() === "") {
    markInvalid(idInput, "err-id", "Student ID is required.");
    valid = false;
  }
  if (nameInput.value.trim() === "") {
    markInvalid(nameInput, "err-name", "Name is required.");
    valid = false;
  }
  const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  if (!emailPattern.test(emailInput.value.trim())) {
    markInvalid(emailInput, "err-email", "Enter a valid email address.");
    valid = false;
  }
  const phonePattern = /^[0-9]{7,15}$/;
  if (!phonePattern.test(phoneInput.value.trim())) {
    markInvalid(phoneInput, "err-phone", "Enter a valid phone number (digits only).");
    valid = false;
  }
  if (courseInput.value.trim() === "") {
    markInvalid(courseInput, "err-course", "Course is required.");
    valid = false;
  }

  [marks1Input, marks2Input, marks3Input].forEach((input) => {
    const value = Number(input.value);
    if (input.value === "" || isNaN(value) || value < 0 || value > 100) {
      document.getElementById("err-marks").textContent = "Marks must be numbers between 0 and 100.";
      input.classList.add("invalid");
      valid = false;
    }
  });

  return valid;
}

// =========================================================
// 3. ADD / UPDATE (form submit)
// =========================================================

form.addEventListener("submit", async (event) => {
  event.preventDefault();
  if (!validateForm()) return;

  const studentPayload = {
    id: idInput.value.trim(),
    name: nameInput.value.trim(),
    email: emailInput.value.trim(),
    phone: phoneInput.value.trim(),
    course: courseInput.value.trim(),
    marks1: Number(marks1Input.value),
    marks2: Number(marks2Input.value),
    marks3: Number(marks3Input.value),
  };

  try {
    let response;
    if (isEditMode) {
      // PUT /api/students/{id} -> update the student we started editing
      const idBeingEdited = originalIdField.value;
      response = await fetch(`${API_BASE}/${encodeURIComponent(idBeingEdited)}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(studentPayload),
      });
    } else {
      // POST /api/students -> add a brand new student
      response = await fetch(API_BASE, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(studentPayload),
      });
    }

    const result = await response.json();

    if (!response.ok) {
      // The Java backend sends back { "error": "..." } on failure.
      throw new Error(result.error || "Something went wrong.");
    }

    showMessage(
      isEditMode ? `Student ${studentPayload.id} updated successfully.` : `Student ${studentPayload.id} added successfully.`,
      "success"
    );
    resetForm();
    loadStudents();
  } catch (error) {
    showMessage(error.message, "error");
  }
});

// =========================================================
// 4. EDIT / DELETE (button clicks inside the table)
// =========================================================

tableBody.addEventListener("click", (event) => {
  const button = event.target.closest("button[data-action]");
  if (!button) return;

  const id = button.dataset.id;
  if (button.dataset.action === "edit") {
    startEdit(id);
  } else if (button.dataset.action === "delete") {
    deleteStudent(id);
  }
});

function startEdit(id) {
  const student = currentStudents.find((s) => s.id === id);
  if (!student) return;

  isEditMode = true;
  originalIdField.value = student.id;

  idInput.value = student.id;
  nameInput.value = student.name;
  emailInput.value = student.email;
  phoneInput.value = student.phone;
  courseInput.value = student.course;
  marks1Input.value = student.marks1;
  marks2Input.value = student.marks2;
  marks3Input.value = student.marks3;

  formTitle.textContent = "Edit Student";
  submitBtn.textContent = "Save Changes";
  cancelEditBtn.hidden = false;

  form.scrollIntoView({ behavior: "smooth", block: "start" });
}

cancelEditBtn.addEventListener("click", resetForm);

function resetForm() {
  form.reset();
  clearErrors();
  isEditMode = false;
  originalIdField.value = "";
  formTitle.textContent = "Add New Student";
  submitBtn.textContent = "Add Student";
  cancelEditBtn.hidden = true;
}

async function deleteStudent(id) {
  const confirmed = confirm(`Delete student ${id}? This cannot be undone.`);
  if (!confirmed) return;

  try {
    const response = await fetch(`${API_BASE}/${encodeURIComponent(id)}`, { method: "DELETE" });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "Could not delete student.");

    showMessage(`Student ${id} deleted.`, "success");
    loadStudents();
  } catch (error) {
    showMessage(error.message, "error");
  }
}

// =========================================================
// 5. SEARCH
// =========================================================

searchBtn.addEventListener("click", performSearch);
searchInput.addEventListener("keyup", (event) => {
  if (event.key === "Enter") performSearch();
});
clearSearchBtn.addEventListener("click", () => {
  searchInput.value = "";
  loadStudents();
});

async function performSearch() {
  const query = searchInput.value.trim();
  if (query === "") {
    loadStudents();
    return;
  }
  try {
    const response = await fetch(`${API_BASE}/search?q=${encodeURIComponent(query)}`);
    if (!response.ok) throw new Error("Search failed.");
    const students = await response.json();
    currentStudents = students;
    renderTable(students);
    updateStats(students);
  } catch (error) {
    showMessage(error.message, "error");
  }
}

// =========================================================
// 6. MESSAGE BANNER (success / error)
// =========================================================

let messageTimeout;
function showMessage(text, type) {
  messageBox.textContent = text;
  messageBox.className = "message message--" + type;
  messageBox.hidden = false;

  clearTimeout(messageTimeout);
  messageTimeout = setTimeout(() => {
    messageBox.hidden = true;
  }, 4000);
}

// =========================================================
// 7. INITIAL LOAD - runs as soon as the page opens
// =========================================================

loadStudents();