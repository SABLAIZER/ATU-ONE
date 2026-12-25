import { initializeApp } from "https://www.gstatic.com/firebasejs/11.0.2/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged,
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-auth.js";
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  serverTimestamp,
  query,
  limit,
} from "https://www.gstatic.com/firebasejs/11.0.2/firebase-firestore.js";
import {
  el,
  clearEl,
  isSafeHttpUrl,
  sanitizeId,
  renderOverview,
  renderAlertsSection,
  renderTicketsSection,
  renderStudentsSection,
  renderLecturersSection,
  renderSellersSection,
  renderAnnouncementsSection,
  renderLocationsSection,
  renderLiveClassesSection,
  renderHostelsSection,
  renderBooksSection,
  renderPastQuestionsSection,
} from "./app-views.js";

const DATABASE_ID = "ai-studio-android-atuone-94997345-640a-497e-aab1-6431a038fb4e";
const ADMIN_EMAIL = "sablaizer@gmail.com";

let firebaseApp = null;
let auth = null;
let db = null;

const state = {
  user: null,
  isAdmin: false,
  lecturerProfile: null,
  section: "overview",
  studentSearch: "",
  ticketFilter: "ALL",
  users: [],
  tickets: [],
  lecturers: [],
  sellers: [],
  announcements: [],
  locations: [],
  liveClasses: [],
  hostels: [],
  books: [],
  pastQuestions: [],
  alerts: [],
};

const authScreen = document.getElementById("auth-screen");
const authError = document.getElementById("auth-error");
const googleSigninBtn = document.getElementById("google-signin-btn");
const configSetup = document.getElementById("config-setup");
const configInput = document.getElementById("firebase-config-input");
const applyConfigBtn = document.getElementById("apply-config-btn");

const appShell = document.getElementById("app-shell");
const sidebar = document.getElementById("sidebar");
const mobileMenuBtn = document.getElementById("mobile-menu-btn");
const sectionTitle = document.getElementById("section-title");
const contentEl = document.getElementById("content");
const roleLabel = document.getElementById("role-label");
const signedInName = document.getElementById("signed-in-name");
const signedInEmail = document.getElementById("signed-in-email");
const refreshBtn = document.getElementById("refresh-btn");
const signoutBtn = document.getElementById("signout-btn");
const themeToggleBtn = document.getElementById("theme-toggle-btn");
const toastEl = document.getElementById("toast");

let toastTimer = null;
function showToast(message, isError = false) {
  toastEl.textContent = message;
  toastEl.classList.toggle("error", isError);
  toastEl.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => toastEl.classList.add("hidden"), 3400);
}

function showAuthError(message) {
  if (!message) {
    authError.classList.add("hidden");
    authError.textContent = "";
    return;
  }
  authError.textContent = message;
  authError.classList.remove("hidden");
}

function connectFirebase(config) {
  firebaseApp = initializeApp(config);
  auth = getAuth(firebaseApp);
  db = getFirestore(firebaseApp, DATABASE_ID);
  onAuthStateChanged(auth, handleAuthUser);
}

async function initFirebaseAutomatically() {
  try {
    const res = await fetch("/__/firebase/init.json", { cache: "no-store" });
    if (res.ok) {
      const cfg = await res.json();
      if (cfg && cfg.apiKey && cfg.projectId) {
        connectFirebase(cfg);
        return;
      }
    }
  } catch (_) {
    // Running outside Firebase Hosting — reveal manual in-memory config setup
  }
  configSetup.classList.remove("hidden");
  showAuthError(
    "This page is not running on Firebase Hosting yet. Paste your Firebase Web Config JSON below to connect, or deploy with 'firebase deploy --only hosting'."
  );
}

async function checkIsAdminUser(user) {
  if (!user) return false;
  if ((user.email || "").toLowerCase() === ADMIN_EMAIL && user.emailVerified) {
    return true;
  }
  try {
    const snap = await getDoc(doc(db, "admins", user.uid));
    return snap.exists();
  } catch (_) {
    return false;
  }
}

async function checkLecturerProfile(user) {
  if (!user) return null;
  try {
    const snap = await getDoc(doc(db, "lecturers", user.uid));
    if (!snap.exists()) return null;
    const data = snap.data() || {};
    return data.active === true ? { id: snap.id, ...data } : null;
  } catch (_) {
    return null;
  }
}

async function handleAuthUser(user) {
  if (!user) {
    state.user = null;
    state.isAdmin = false;
    state.lecturerProfile = null;
    appShell.classList.add("hidden");
    authScreen.classList.remove("hidden");
    return;
  }

  const [isAdmin, lecProfile] = await Promise.all([
    checkIsAdminUser(user),
    checkLecturerProfile(user),
  ]);

  if (!isAdmin && !lecProfile) {
    await signOut(auth);
    showAuthError(
      "Access denied: this Google account is not a verified ATU ONE Administrator or active Lecturer."
    );
    return;
  }

  showAuthError("");
  state.user = user;
  state.isAdmin = isAdmin;
  state.lecturerProfile = lecProfile;

  signedInName.textContent = user.displayName || (isAdmin ? "ATU Admin" : "ATU Lecturer");
  signedInEmail.textContent = user.email || user.uid;
  roleLabel.textContent = isAdmin ? "Verified Admin" : "Approved Lecturer";

  document.querySelectorAll(".admin-only").forEach((node) => {
    node.classList.toggle("hidden", !isAdmin);
  });

  if (!isAdmin && state.section !== "overview" && state.section !== "alerts" && state.section !== "past-questions") {
    state.section = "alerts";
  }

  authScreen.classList.add("hidden");
  appShell.classList.remove("hidden");
  await refreshAllData();
}

async function loadCollectionDocs(name, maxDocs = 150) {
  const snap = await getDocs(query(collection(db, name), limit(maxDocs)));
  return snap.docs.map((d) => ({ id: d.id, ...d.data() }));
}

async function refreshAllData() {
  if (!db || !state.user) return;
  refreshBtn.disabled = true;
  try {
    const [alerts, pqDocs] = await Promise.all([
      loadCollectionDocs("push_alerts", 100),
      loadCollectionDocs("past_questions", 150).catch(() => []),
    ]);
    state.alerts = alerts.sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
    state.pastQuestions = pqDocs.sort((a, b) => tsMillis(b.updatedAt) - tsMillis(a.updatedAt));

    if (state.isAdmin) {
      const [users, tickets, lecturers, sellers, announcements, locations, liveClasses, hostels, books] =
        await Promise.all([
          loadCollectionDocs("users", 200),
          loadCollectionDocs("support_tickets", 150),
          loadCollectionDocs("lecturers", 100),
          loadCollectionDocs("sellers", 100),
          loadCollectionDocs("announcements", 100),
          loadCollectionDocs("campus_locations", 120),
          loadCollectionDocs("live_classes", 100),
          loadCollectionDocs("hostels", 100),
          loadCollectionDocs("library_books", 120),
        ]);
      state.users = users;
      state.tickets = tickets.sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      state.lecturers = lecturers;
      state.sellers = sellers;
      state.announcements = announcements.sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      state.locations = locations.sort((a, b) => (a.name || "").localeCompare(b.name || ""));
      state.liveClasses = liveClasses;
      state.hostels = hostels;
      state.books = books;
    }

    updateBadges();
    renderCurrentSection();
  } catch (err) {
    showToast(`Sync failed: ${err.message || "check permissions"}`, true);
  } finally {
    refreshBtn.disabled = false;
  }
}

function tsMillis(val) {
  if (!val) return 0;
  if (typeof val.toMillis === "function") return val.toMillis();
  if (typeof val.seconds === "number") return val.seconds * 1000;
  return 0;
}

function updateBadges() {
  const openTickets = state.tickets.filter((t) => t.status !== "RESOLVED").length;
  setText("count-alerts", state.alerts.length);
  setText("count-tickets", openTickets);
  setText("count-students", state.users.length);
  setText("count-lecturers", state.lecturers.length);
  setText("count-sellers", state.sellers.length);
  setText("count-announcements", state.announcements.length);
  setText("count-locations", state.locations.length);
  setText("count-live", state.liveClasses.length);
  setText("count-hostels", state.hostels.length);
  setText("count-books", state.books.length);
  setText("count-pq", state.pastQuestions.length);
}

function setText(id, val) {
  const node = document.getElementById(id);
  if (node) node.textContent = String(val);
}

const SECTION_TITLES = {
  overview: "Overview",
  alerts: "Push Alerts & Broadcasts",
  tickets: "Student Support Tickets",
  students: "Student Directory",
  lecturers: "Authorized Lecturers",
  sellers: "Verified Marketplace Sellers",
  announcements: "Campus Announcements",
  locations: "Campus Map Pins",
  "live-classes": "Live Classes (VClass)",
  hostels: "Student Hostels",
  books: "E-Library Books",
  "past-questions": "Past Questions & Quizzes",
};

function navigate(section) {
  state.section = section;
  sidebar.classList.remove("open");
  document.querySelectorAll(".nav-btn").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.section === section);
  });
  sectionTitle.textContent = SECTION_TITLES[section] || "ATU ONE Admin";
  renderCurrentSection();
}

const actions = {
  navigate,
  toast: showToast,
  setStudentSearch(val) {
    state.studentSearch = val;
    renderCurrentSection();
  },
  setTicketFilter(val) {
    state.ticketFilter = val;
    renderCurrentSection();
  },
  async copyText(text, label) {
    try {
      await navigator.clipboard.writeText(text);
      showToast(`Copied ${label}`);
    } catch (_) {
      showToast(`${label}: ${text}`);
    }
  },
  async createPushAlert(payload) {
    const id = sanitizeId(`alert_${Date.now()}`);
    const isAdmin = state.isAdmin;
    const scope = isAdmin ? payload.audienceScope : "CLASS";
    const course = (payload.courseCode || "").trim().toUpperCase().replace(/\s+/g, "").slice(0, 30);
    if (scope === "CLASS" && course.length < 2) {
      showToast("Course code is required for class alerts.", true);
      return;
    }
    const topic = scope === "CLASS"
      ? `atu_course_${course.toLowerCase().replace(/[^a-z0-9]/g, "")}`.slice(0, 64)
      : payload.alertType === "DEADLINE"
        ? "atu_deadline_alerts"
        : "atu_campus_news";
    await setDoc(doc(db, "push_alerts", id), {
      title: payload.title.trim().slice(0, 140),
      body: payload.body.trim().slice(0, 500),
      alertType: payload.alertType,
      topic,
      targetRoute: payload.targetRoute,
      urgent: Boolean(payload.urgent),
      status: "QUEUED",
      audienceScope: scope,
      courseCode: course,
      targetProgram: (payload.targetProgram || "").trim().slice(0, 80),
      targetLevel: (payload.targetLevel || "").trim().slice(0, 30),
      createdByRole: isAdmin ? "ADMIN" : "LECTURER",
      createdBy: state.user.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast("Push alert queued for FCM delivery.");
    await refreshAllData();
  },
  async deleteDocById(col, id, label) {
    await deleteDoc(doc(db, col, id));
    showToast(`Deleted ${label}`);
    await refreshAllData();
  },
  async replyTicket(ticket, status, adminReply) {
    await updateDoc(doc(db, "support_tickets", ticket.id), {
      status,
      adminReply: adminReply.trim().slice(0, 1500),
      updatedAt: serverTimestamp(),
    });
    showToast(`Ticket updated to ${status}`);
    await refreshAllData();
  },
  async upsertLecturer(payload) {
    const uid = sanitizeId(payload.lecturerUid.trim());
    if (!uid) {
      showToast("Enter a valid Firebase Auth UID.", true);
      return;
    }
    const courses = payload.assignedCourses
      .split(",")
      .map((s) => s.trim().toUpperCase().replace(/\s+/g, ""))
      .filter(Boolean)
      .slice(0, 30);
    const ref = doc(db, "lecturers", uid);
    const existing = await getDoc(ref);
    const common = {
      lecturerUid: uid,
      fullName: payload.fullName.trim().slice(0, 100) || "ATU Lecturer",
      email: payload.email.trim().slice(0, 120),
      department: payload.department.trim().slice(0, 100) || "General Studies",
      assignedCourses: courses,
      active: Boolean(payload.active),
      grantedBy: state.user.uid,
      updatedAt: serverTimestamp(),
    };
    if (existing.exists()) {
      await updateDoc(ref, common);
      showToast("Lecturer access updated.");
    } else {
      await setDoc(ref, { ...common, createdAt: serverTimestamp() });
      showToast("Lecturer access granted.");
    }
    await refreshAllData();
  },
  async toggleLecturerActive(lec) {
    await updateDoc(doc(db, "lecturers", lec.id), {
      active: !lec.active,
      grantedBy: state.user.uid,
      updatedAt: serverTimestamp(),
    });
    showToast(lec.active ? "Lecturer paused." : "Lecturer reactivated.");
    await refreshAllData();
  },
  async upsertSeller(payload) {
    const uid = sanitizeId(payload.sellerUid.trim());
    if (!uid) {
      showToast("Enter a valid Firebase Auth UID.", true);
      return;
    }
    const ref = doc(db, "sellers", uid);
    const existing = await getDoc(ref);
    const common = {
      sellerUid: uid,
      fullName: payload.fullName.trim().slice(0, 100) || "ATU Student",
      studentId: payload.studentId.trim().slice(0, 30),
      businessName: payload.businessName.trim().slice(0, 100) || "Verified Shop",
      phoneNumber: payload.phoneNumber.trim().slice(0, 30),
      active: Boolean(payload.active),
      approvedBy: state.user.uid,
      updatedAt: serverTimestamp(),
    };
    if (existing.exists()) {
      await updateDoc(ref, common);
      showToast("Seller updated.");
    } else {
      await setDoc(ref, { ...common, createdAt: serverTimestamp() });
      showToast("Seller approved.");
    }
    await refreshAllData();
  },
  async toggleSellerActive(seller) {
    await updateDoc(doc(db, "sellers", seller.id), {
      active: !seller.active,
      approvedBy: state.user.uid,
      updatedAt: serverTimestamp(),
    });
    showToast(seller.active ? "Seller paused." : "Seller reactivated.");
    await refreshAllData();
  },
  async createAnnouncement(payload) {
    const id = sanitizeId(`ann_${Date.now()}`);
    await setDoc(doc(db, "announcements", id), {
      title: payload.title.trim().slice(0, 140),
      category: payload.category.trim().slice(0, 40) || "General",
      dateLabel: payload.dateLabel.trim().slice(0, 60) || "Today",
      location: payload.location.trim().slice(0, 100),
      summary: payload.summary.trim().slice(0, 240),
      fullDetails: payload.fullDetails.trim().slice(0, 2000) || payload.summary.trim().slice(0, 240),
      urgent: Boolean(payload.urgent),
      createdBy: state.user.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast("Announcement published live.");
    await refreshAllData();
  },
  async createLocation(payload) {
    const photoUrl = (payload.photoUrl || "").trim();
    if (photoUrl && !isSafeHttpUrl(photoUrl)) {
      showToast("Photo URL must start with http:// or https://", true);
      return;
    }
    const id = sanitizeId(payload.id || `loc_${Date.now()}`);
    const steps = (payload.stepsText || "")
      .split("\n")
      .map((s) => s.trim())
      .filter(Boolean)
      .slice(0, 12);
    await setDoc(doc(db, "campus_locations", id), {
      name: payload.name.trim().slice(0, 120),
      shortLabel: (payload.shortLabel || payload.name).trim().slice(0, 40),
      category: payload.category,
      cibt: Boolean(payload.cibt),
      mapX: 0.5,
      mapY: 0.5,
      latitude: Number(payload.latitude),
      longitude: Number(payload.longitude),
      walkMinutesFromGate: Math.max(0, Math.min(180, Number(payload.walkMinutesFromGate) || 3)),
      distanceLabel: (payload.distanceLabel || "Near ATU Tudu Gate").trim().slice(0, 100),
      openHours: (payload.openHours || "Mon–Fri • 8:00 AM – 5:00 PM").trim().slice(0, 120),
      roomsAndServices: (payload.roomsAndServices || "").trim().slice(0, 400),
      directionsSummary: (payload.directionsSummary || "").trim().slice(0, 500),
      stepsFromGate: steps,
      hardToFind: Boolean(payload.hardToFind),
      floorLevel: (payload.floorLevel || "").trim().slice(0, 80),
      landmarkHint: (payload.landmarkHint || "").trim().slice(0, 300),
      photoUrl,
      createdBy: state.user.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast("Campus pin published to student map.");
    await refreshAllData();
  },
  async createLiveClass(payload) {
    const id = sanitizeId(`live_${Date.now()}`);
    await setDoc(doc(db, "live_classes", id), {
      courseCode: payload.courseCode.trim().toUpperCase().slice(0, 30),
      courseTitle: payload.courseTitle.trim().slice(0, 120),
      timeLabel: payload.timeLabel.trim().slice(0, 80),
      lecturer: payload.lecturer.trim().slice(0, 80),
      level: payload.level.trim().slice(0, 30),
      roomName: payload.roomName.trim().slice(0, 80),
      status: payload.status,
      createdBy: state.user.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast("Live class saved.");
    await refreshAllData();
  },
  async updateLiveClassStatus(cls, newStatus) {
    await updateDoc(doc(db, "live_classes", cls.id), {
      status: newStatus,
      updatedAt: serverTimestamp(),
    });
    showToast(`Live class set to ${newStatus}`);
    await refreshAllData();
  },
  async createHostel(payload) {
    const id = sanitizeId(`hostel_${Date.now()}`);
    await setDoc(doc(db, "hostels", id), {
      name: payload.name.trim().slice(0, 120),
      distanceLabel: payload.distanceLabel.trim().slice(0, 100),
      pricePerSemesterGhs: Math.max(100, Math.min(50000, Number(payload.pricePerSemesterGhs) || 1500)),
      badge: (payload.badge || "Verified").trim().slice(0, 40),
      amenitiesLabel: (payload.amenitiesLabel || "Wi-Fi • Water • Security").trim().slice(0, 240),
      nearTudu: Boolean(payload.nearTudu),
      availableNow: Boolean(payload.availableNow),
      phone: (payload.phone || "").trim().slice(0, 30),
      whatsappDigits: (payload.whatsappDigits || "").replace(/\D/g, "").slice(0, 20),
      address: (payload.address || "").trim().slice(0, 160),
      description: (payload.description || "").trim().slice(0, 600),
      createdBy: state.user.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast("Hostel listing saved.");
    await refreshAllData();
  },
  async toggleHostelAvailability(hostel) {
    await updateDoc(doc(db, "hostels", hostel.id), {
      availableNow: !hostel.availableNow,
      updatedAt: serverTimestamp(),
    });
    showToast("Hostel availability updated.");
    await refreshAllData();
  },
  async createBook(payload) {
    const driveLink = (payload.driveLink || "").trim();
    if (driveLink && !isSafeHttpUrl(driveLink)) {
      showToast("Book link must start with http:// or https://", true);
      return;
    }
    const id = sanitizeId(`book_${Date.now()}`);
    await setDoc(doc(db, "library_books", id), {
      title: payload.title.trim().slice(0, 140),
      authorOrUploader: payload.authorOrUploader.trim().slice(0, 100),
      courseCode: payload.courseCode.trim().toUpperCase().slice(0, 30),
      level: payload.level.trim().slice(0, 30),
      category: payload.category.trim().slice(0, 40),
      pages: Math.max(1, Math.min(10000, Number(payload.pages) || 50)),
      description: (payload.description || "").trim().slice(0, 1200),
      driveLink,
      coverColorHex: 0xff1e3a8a,
      createdBy: state.user.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast("E-Library book added.");
    await refreshAllData();
  },
  async createPastQuestion(payload) {
    const code = (payload.courseCode || "").trim().toUpperCase().replace(/\s+/g, "").slice(0, 30);
    const title = (payload.courseTitle || "").trim().slice(0, 140);
    const fileName = (payload.fileName || "").trim().slice(0, 160);
    if (code.length < 2 || title.length < 2 || fileName.length < 2) {
      showToast("Course code, title, and paper name are required.", true);
      return;
    }
    const questions = String(payload.questionsText || "")
      .split("\n")
      .map((line) => line.trim())
      .filter((line) => line.length >= 4)
      .slice(0, 30);
    const id = sanitizeId(`pq_${code.toLowerCase()}_${(payload.year || "2025").replace(/\D/g, "")}_${Date.now()}`);
    await setDoc(doc(db, "past_questions", id), {
      courseCode: code,
      courseTitle: title,
      department: (payload.department || "Applied Sciences").trim().slice(0, 100),
      level: (payload.level || "Level 100").trim().slice(0, 30),
      fileName,
      semester: (payload.semester || "Semester 1").trim().slice(0, 40),
      year: (payload.year || "2025").trim().slice(0, 20),
      pages: Math.max(1, Math.min(500, Number(payload.pages) || 6)),
      sizeLabel: (payload.sizeLabel || "1.2 MB").trim().slice(0, 30),
      questions,
      createdBy: state.user.uid,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    showToast(`Published ${code} (${questions.length} quiz questions).`);
    await refreshAllData();
  },
  async updatePastQuestionQuestions(pq, rawText) {
    const questions = String(rawText || "")
      .split("\n")
      .map((line) => line.trim())
      .filter((line) => line.length >= 4)
      .slice(0, 30);
    await updateDoc(doc(db, "past_questions", pq.id), {
      questions,
      updatedAt: serverTimestamp(),
    });
    showToast(`Updated quiz questions (${questions.length} saved).`);
    await refreshAllData();
  },
};

function renderCurrentSection() {
  clearEl(contentEl);
  let node;
  switch (state.section) {
    case "alerts":
      node = renderAlertsSection(state, actions);
      break;
    case "tickets":
      node = renderTicketsSection(state, actions);
      break;
    case "students":
      node = renderStudentsSection(state, actions);
      break;
    case "lecturers":
      node = renderLecturersSection(state, actions);
      break;
    case "sellers":
      node = renderSellersSection(state, actions);
      break;
    case "announcements":
      node = renderAnnouncementsSection(state, actions);
      break;
    case "locations":
      node = renderLocationsSection(state, actions);
      break;
    case "live-classes":
      node = renderLiveClassesSection(state, actions);
      break;
    case "hostels":
      node = renderHostelsSection(state, actions);
      break;
    case "books":
      node = renderBooksSection(state, actions);
      break;
    case "past-questions":
      node = renderPastQuestionsSection(state, actions);
      break;
    default:
      node = renderOverview(state, actions);
  }
  contentEl.appendChild(node);
}

googleSigninBtn.addEventListener("click", async () => {
  if (!auth) {
    showAuthError("Connect a Firebase project first.");
    return;
  }
  googleSigninBtn.disabled = true;
  showAuthError("");
  try {
    const provider = new GoogleAuthProvider();
    provider.setCustomParameters({ prompt: "select_account" });
    await signInWithPopup(auth, provider);
  } catch (err) {
    showAuthError(err.message || "Google sign-in failed.");
  } finally {
    googleSigninBtn.disabled = false;
  }
});

applyConfigBtn.addEventListener("click", () => {
  try {
    const parsed = JSON.parse(configInput.value.trim());
    if (!parsed.apiKey || !parsed.projectId) {
      showAuthError("Config JSON must include at least apiKey and projectId.");
      return;
    }
    showAuthError("");
    configSetup.classList.add("hidden");
    connectFirebase(parsed);
    showToast("Connected to Firebase project.");
  } catch (_) {
    showAuthError("Invalid JSON format. Copy the exact firebaseConfig object.");
  }
});

document.querySelectorAll(".nav-btn").forEach((btn) => {
  btn.addEventListener("click", () => navigate(btn.dataset.section));
});

refreshBtn.addEventListener("click", refreshAllData);
signoutBtn.addEventListener("click", () => auth && signOut(auth));
themeToggleBtn.addEventListener("click", () => document.body.classList.toggle("light"));
mobileMenuBtn.addEventListener("click", () => sidebar.classList.toggle("open"));

initFirebaseAutomatically();
