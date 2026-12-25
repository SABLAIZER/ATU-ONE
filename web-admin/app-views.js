export function el(tag, attrs = {}, children = []) {
  const node = document.createElement(tag);
  for (const [key, val] of Object.entries(attrs)) {
    if (val === null || val === undefined || val === false) continue;
    if (key === "className") node.className = val;
    else if (key === "text") node.textContent = String(val);
    else if (key === "checked") node.checked = Boolean(val);
    else if (key === "value") node.value = String(val);
    else if (key.startsWith("on") && typeof val === "function") {
      node.addEventListener(key.slice(2).toLowerCase(), val);
    } else {
      node.setAttribute(key, String(val));
    }
  }
  const list = Array.isArray(children) ? children : [children];
  for (const child of list) {
    if (child === null || child === undefined || child === false) continue;
    node.appendChild(typeof child === "string" || typeof child === "number"
      ? document.createTextNode(String(child))
      : child);
  }
  return node;
}

export function clearEl(node) {
  node.replaceChildren();
}

export function isSafeHttpUrl(raw) {
  try {
    const parsed = new URL(raw);
    return parsed.protocol === "https:" || parsed.protocol === "http:";
  } catch (_) {
    return false;
  }
}

export function sanitizeId(raw) {
  return String(raw || "")
    .replace(/[^a-zA-Z0-9_-]/g, "_")
    .slice(0, 120) || `doc_${Date.now()}`;
}

function makePanel(title, subtitle, body) {
  return el("section", { className: "panel" }, [
    el("div", { className: "panel-header" }, [
      el("div", {}, [
        el("h3", { text: title }),
        subtitle ? el("p", { text: subtitle }) : null,
      ]),
    ]),
    body,
  ]);
}

function makeField(labelText, inputNode, full = false) {
  return el("div", { className: full ? "field full" : "field" }, [
    el("label", { text: labelText }),
    inputNode,
  ]);
}

function runAction(actions, fn) {
  return async (e) => {
    e.preventDefault();
    try {
      await fn();
    } catch (err) {
      actions.toast(err?.message || "Action failed — check permissions.", true);
    }
  };
}

function emptyState(text) {
  return el("div", { className: "empty-state", text });
}

export function renderOverview(state, actions) {
  const wrap = el("div");
  const openTickets = state.tickets.filter((t) => t.status !== "RESOLVED").length;

  const kpis = state.isAdmin
    ? [
        ["Students", state.users.length, "students"],
        ["Open Support Tickets", openTickets, "tickets"],
        ["Approved Lecturers", state.lecturers.length, "lecturers"],
        ["Verified Sellers", state.sellers.length, "sellers"],
        ["Campus Map Pins", state.locations.length, "locations"],
        ["Announcements", state.announcements.length, "announcements"],
        ["Live Classes", state.liveClasses.length, "live-classes"],
        ["Hostels", state.hostels.length, "hostels"],
        ["E-Library Books", state.books.length, "books"],
        ["Push Alerts", state.alerts.length, "alerts"],
      ]
    : [["Push Alerts Sent", state.alerts.length, "alerts"]];

  const grid = el("div", { className: "kpi-grid" }, kpis.map(([label, val, target]) =>
    el("button", {
      className: "kpi-card",
      style: "text-align:left;cursor:pointer;",
      onClick: () => actions.navigate(target),
    }, [
      el("div", { className: "label", text: label }),
      el("div", { className: "value", text: String(val) }),
    ])
  ));
  wrap.appendChild(grid);

  const infoText = state.isAdmin
    ? "You are signed in as a verified ATU ONE Administrator. Student devices run a strictly read-only app — every access grant, support reply, alert, and map/content update happens securely here."
    : "You are signed in as an approved ATU Lecturer. You can broadcast targeted class announcements and deadlines to your students from the Push Alerts tab.";

  wrap.appendChild(makePanel(
    "Portal Status",
    "Connected securely to ATU ONE Cloud",
    el("div", { className: "info-box", text: infoText })
  ));
  return wrap;
}

export function renderAlertsSection(state, actions) {
  const wrap = el("div");
  const titleIn = el("input", { type: "text", required: true, placeholder: "e.g. INF101 Room Change" });
  const bodyIn = el("textarea", { required: true, placeholder: "Short message delivered to student phones..." });
  const typeIn = el("select", {}, [
    el("option", { value: "CAMPUS_NEWS", text: "Campus News" }),
    el("option", { value: "DEADLINE", text: "Deadline / Exam" }),
  ]);
  const scopeIn = el("select", {}, [
    state.isAdmin ? el("option", { value: "ALL", text: "All Students" }) : null,
    el("option", { value: "CLASS", text: "Specific Class (Course Code)" }),
  ]);
  const courseIn = el("input", { type: "text", placeholder: "INF101" });
  const routeIn = el("select", {}, [
    "home", "timetable", "live_class", "campus_map", "questions", "e_library", "hostel", "student_portal",
  ].map((r) => el("option", { value: r, text: r })));
  const urgentIn = el("input", { type: "checkbox" });

  const form = el("form", {
    onSubmit: runAction(actions, () => actions.createPushAlert({
      title: titleIn.value,
      body: bodyIn.value,
      alertType: typeIn.value,
      audienceScope: scopeIn.value,
      courseCode: courseIn.value,
      targetRoute: routeIn.value,
      urgent: urgentIn.checked,
    })),
  }, [
    el("div", { className: "form-grid" }, [
      makeField("Title", titleIn),
      makeField("Type", typeIn),
      makeField("Audience", scopeIn),
      makeField("Course Code (required for Class)", courseIn),
      makeField("Open Screen on Tap", routeIn),
      el("label", { className: "checkbox-row" }, [urgentIn, "Mark Urgent (High Priority)"]),
      makeField("Message Body", bodyIn, true),
    ]),
    el("div", { style: "margin-top:12px;" }, [
      el("button", { type: "submit", className: "btn btn-primary", text: "Send Push Alert" }),
    ]),
  ]);

  wrap.appendChild(makePanel("Broadcast Push Alert", "Triggers automatic FCM delivery via Cloud Functions.", form));

  const list = state.alerts.length === 0
    ? emptyState("No push alerts sent yet.")
    : el("div", { className: "item-list" }, state.alerts.map((a) =>
        el("div", { className: "item-row" }, [
          el("div", { className: "item-info" }, [
            el("div", { className: "item-title" }, [
              a.title || "Alert",
              el("span", { className: a.status === "SENT" ? "badge green" : "badge gold", text: a.status || "QUEUED" }),
              el("span", { className: "badge", text: a.audienceScope === "CLASS" ? `CLASS ${a.courseCode}` : "ALL" }),
              a.urgent ? el("span", { className: "badge red", text: "URGENT" }) : null,
            ]),
            el("div", { className: "item-meta", text: a.body || "" }),
            el("div", { className: "item-meta", text: `Topic: ${a.topic || ""} • Route: ${a.targetRoute || "home"}` }),
          ]),
          el("div", { className: "item-actions" }, [
            (state.isAdmin || a.createdBy === state.user?.uid)
              ? el("button", {
                  className: "btn btn-danger btn-sm",
                  text: "Delete",
                  onClick: runAction(actions, () => actions.deleteDocById("push_alerts", a.id, a.title || "alert")),
                })
              : null,
          ]),
        ])
      ));
  wrap.appendChild(makePanel("Alert History", `${state.alerts.length} alerts`, list));
  return wrap;
}

export function renderTicketsSection(state, actions) {
  const wrap = el("div");
  const tabs = ["ALL", "OPEN", "IN_PROGRESS", "RESOLVED"];
  const tabRow = el("div", { className: "tabs-row" }, tabs.map((t) =>
    el("button", {
      className: state.ticketFilter === t ? "tab-pill active" : "tab-pill",
      text: t.replace("_", " "),
      onClick: () => actions.setTicketFilter(t),
    })
  ));

  const filtered = state.ticketFilter === "ALL"
    ? state.tickets
    : state.tickets.filter((t) => t.status === state.ticketFilter);

  const list = filtered.length === 0
    ? emptyState("No support tickets in this queue.")
    : el("div", { className: "item-list" }, filtered.map((t) => {
        const replyIn = el("textarea", { placeholder: "Write reply visible to the student in ATU ONE...", value: t.adminReply || "" });
        const statusSel = el("select", {}, ["OPEN", "IN_PROGRESS", "RESOLVED"].map((s) => {
          const opt = el("option", { value: s, text: s.replace("_", " ") });
          if ((t.status || "OPEN") === s) opt.selected = true;
          return opt;
        }));
        const badgeCls = t.status === "RESOLVED" ? "badge green" : t.status === "IN_PROGRESS" ? "badge gold" : "badge red";
        return el("div", { className: "panel", style: "margin-bottom:10px;background:var(--input);" }, [
          el("div", { className: "item-title" }, [
            t.subject || "Support Request",
            el("span", { className: badgeCls, text: (t.status || "OPEN").replace("_", " ") }),
            el("span", { className: "badge", text: t.category || "OTHER" }),
          ]),
          el("div", { className: "item-meta", text: `From: ${t.studentName || "Student"} (${t.studentId || "No ID"}) • ${t.email || ""}` }),
          el("div", { className: "item-meta", style: "color:var(--text);margin-top:8px;", text: t.message || "" }),
          el("div", { className: "form-grid", style: "margin-top:10px;" }, [
            makeField("Admin Reply", replyIn, true),
            makeField("Status", statusSel),
          ]),
          el("div", { className: "item-actions", style: "margin-top:10px;" }, [
            el("button", {
              className: "btn btn-primary btn-sm",
              text: "Save Reply & Status",
              onClick: runAction(actions, () => actions.replyTicket(t, statusSel.value, replyIn.value)),
            }),
            el("button", {
              className: "btn btn-outline btn-sm",
              text: "Copy Student UID",
              onClick: () => actions.copyText(t.userId, "Student UID"),
            }),
            el("button", {
              className: "btn btn-danger btn-sm",
              text: "Delete",
              onClick: runAction(actions, () => actions.deleteDocById("support_tickets", t.id, "ticket")),
            }),
          ]),
        ]);
      }));

  wrap.appendChild(makePanel(
    "Student Support Tickets",
    "Help students resolve account, fees, timetable, map, or app issues in real time.",
    el("div", {}, [tabRow, list])
  ));
  return wrap;
}

export function renderStudentsSection(state, actions) {
  const wrap = el("div");
  const q = state.studentSearch.trim().toLowerCase();
  const filtered = state.users.filter((u) =>
    !q ||
    (u.fullName || "").toLowerCase().includes(q) ||
    (u.studentId || "").toLowerCase().includes(q) ||
    (u.email || "").toLowerCase().includes(q) ||
    (u.program || "").toLowerCase().includes(q) ||
    (u.level || "").toLowerCase().includes(q)
  );

  const searchIn = el("input", {
    type: "text",
    placeholder: "Search by name, Student ID, email, program, or level...",
    value: state.studentSearch,
    onInput: (e) => actions.setStudentSearch(e.target.value),
  });

  const list = filtered.length === 0
    ? emptyState("No matching student accounts found.")
    : el("div", { className: "item-list" }, filtered.map((u) =>
        el("div", { className: "item-row" }, [
          el("div", { className: "item-info" }, [
            el("div", { className: "item-title" }, [
              u.fullName || "ATU Student",
              el("span", { className: "badge gold", text: u.studentId || "No ID" }),
              el("span", { className: "badge", text: u.level || "" }),
            ]),
            el("div", { className: "item-meta", text: `${u.program || ""} • ${u.email || "No email"} • ${u.phoneNumber || ""}` }),
            el("div", { className: "item-meta", text: `Wallet: GHS ${Number(u.walletBalanceGhs || 0).toFixed(2)} • Fees Paid: GHS ${Number(u.feesPaidGhs || 0).toFixed(2)} / ${Number(u.totalFeesGhs || 0).toFixed(2)} • Saved Books: ${(u.savedBookIds || []).length}` }),
            el("div", { className: "item-meta", text: `UID: ${u.userId || u.id}` }),
          ]),
          el("div", { className: "item-actions" }, [
            el("button", {
              className: "btn btn-outline btn-sm",
              text: "Copy UID",
              onClick: () => actions.copyText(u.userId || u.id, "Student UID"),
            }),
          ]),
        ])
      ));

  wrap.appendChild(makePanel(
    "Student Directory (Read-Only)",
    "Look up students to assist with issues or copy their UID to grant Lecturer/Seller access. Wallet & fees stay protected under owner-only database rules.",
    el("div", {}, [el("div", { className: "search-row" }, [searchIn]), list])
  ));
  return wrap;
}

export function renderLecturersSection(state, actions) {
  const wrap = el("div");
  const uidIn = el("input", { type: "text", required: true, placeholder: "Firebase Auth UID" });
  const nameIn = el("input", { type: "text", required: true, placeholder: "Dr. Kwame Mensah" });
  const emailIn = el("input", { type: "email", placeholder: "lecturer@atu.edu.gh" });
  const deptIn = el("input", { type: "text", placeholder: "Computer Science" });
  const coursesIn = el("input", { type: "text", placeholder: "INF101, INF202" });
  const activeIn = el("input", { type: "checkbox", checked: true });

  const form = el("form", {
    onSubmit: runAction(actions, () => actions.upsertLecturer({
      lecturerUid: uidIn.value,
      fullName: nameIn.value,
      email: emailIn.value,
      department: deptIn.value,
      assignedCourses: coursesIn.value,
      active: activeIn.checked,
    })),
  }, [
    el("div", { className: "form-grid" }, [
      makeField("Lecturer Firebase UID", uidIn),
      makeField("Full Name", nameIn),
      makeField("Google Email", emailIn),
      makeField("Department", deptIn),
      makeField("Assigned Courses (comma-separated)", coursesIn),
      el("label", { className: "checkbox-row" }, [activeIn, "Active Access"]),
    ]),
    el("div", { style: "margin-top:12px;" }, [
      el("button", { type: "submit", className: "btn btn-primary", text: "Grant / Update Lecturer Access" }),
    ]),
  ]);

  wrap.appendChild(makePanel(
    "Grant Lecturer Access",
    "Approved lecturers can sign in via this web portal or atuone://staff-portal to send class alerts.",
    form
  ));

  const list = state.lecturers.length === 0
    ? emptyState("No lecturers approved yet.")
    : el("div", { className: "item-list" }, state.lecturers.map((l) =>
        el("div", { className: "item-row" }, [
          el("div", { className: "item-info" }, [
            el("div", { className: "item-title" }, [
              l.fullName || "Lecturer",
              el("span", { className: l.active ? "badge green" : "badge red", text: l.active ? "ACTIVE" : "PAUSED" }),
            ]),
            el("div", { className: "item-meta", text: `${l.department || ""} • ${l.email || ""} • Courses: ${(l.assignedCourses || []).join(", ") || "None"}` }),
            el("div", { className: "item-meta", text: `UID: ${l.lecturerUid || l.id}` }),
          ]),
          el("div", { className: "item-actions" }, [
            el("button", {
              className: l.active ? "btn btn-outline btn-sm" : "btn btn-success btn-sm",
              text: l.active ? "Pause" : "Activate",
              onClick: runAction(actions, () => actions.toggleLecturerActive(l)),
            }),
            el("button", {
              className: "btn btn-danger btn-sm",
              text: "Revoke",
              onClick: runAction(actions, () => actions.deleteDocById("lecturers", l.id, l.fullName || "lecturer")),
            }),
          ]),
        ])
      ));
  wrap.appendChild(makePanel("Approved Lecturers", `${state.lecturers.length} accounts`, list));
  wrap.appendChild(makePanel(
    "Secondary Admin Access",
    "Locked to server console for maximum safety.",
    el("div", {
      className: "info-box",
      text: "To grant another person full Admin access, add their Firebase Auth UID as a document ID in Firestore under /admins/{uid}. Secondary admins cannot be self-promoted from the app or web browser.",
    })
  ));
  return wrap;
}

export function renderSellersSection(state, actions) {
  const wrap = el("div");
  const uidIn = el("input", { type: "text", required: true, placeholder: "Student Firebase UID" });
  const nameIn = el("input", { type: "text", required: true, placeholder: "Ama Boateng" });
  const idIn = el("input", { type: "text", placeholder: "01240012B" });
  const bizIn = el("input", { type: "text", required: true, placeholder: "Ama Campus Kitchen" });
  const phoneIn = el("input", { type: "text", placeholder: "024 000 0000" });
  const activeIn = el("input", { type: "checkbox", checked: true });

  const form = el("form", {
    onSubmit: runAction(actions, () => actions.upsertSeller({
      sellerUid: uidIn.value,
      fullName: nameIn.value,
      studentId: idIn.value,
      businessName: bizIn.value,
      phoneNumber: phoneIn.value,
      active: activeIn.checked,
    })),
  }, [
    el("div", { className: "form-grid" }, [
      makeField("Seller Firebase UID", uidIn),
      makeField("Full Name", nameIn),
      makeField("Student ID", idIn),
      makeField("Business Name", bizIn),
      makeField("WhatsApp / Phone", phoneIn),
      el("label", { className: "checkbox-row" }, [activeIn, "Verified & Active"]),
    ]),
    el("div", { style: "margin-top:12px;" }, [
      el("button", { type: "submit", className: "btn btn-primary", text: "Approve / Update Seller" }),
    ]),
  ]);

  wrap.appendChild(makePanel("Approve Marketplace Seller", "Grants verified seller badge in the student Marketplace.", form));

  const list = state.sellers.length === 0
    ? emptyState("No sellers approved yet.")
    : el("div", { className: "item-list" }, state.sellers.map((s) =>
        el("div", { className: "item-row" }, [
          el("div", { className: "item-info" }, [
            el("div", { className: "item-title" }, [
              s.businessName || "Shop",
              el("span", { className: s.active ? "badge green" : "badge red", text: s.active ? "ACTIVE" : "PAUSED" }),
            ]),
            el("div", { className: "item-meta", text: `${s.fullName || ""} (${s.studentId || "No ID"}) • ${s.phoneNumber || ""}` }),
            el("div", { className: "item-meta", text: `UID: ${s.sellerUid || s.id}` }),
          ]),
          el("div", { className: "item-actions" }, [
            el("button", {
              className: s.active ? "btn btn-outline btn-sm" : "btn btn-success btn-sm",
              text: s.active ? "Pause" : "Approve",
              onClick: runAction(actions, () => actions.toggleSellerActive(s)),
            }),
            el("button", {
              className: "btn btn-danger btn-sm",
              text: "Remove",
              onClick: runAction(actions, () => actions.deleteDocById("sellers", s.id, s.businessName || "seller")),
            }),
          ]),
        ])
      ));
  wrap.appendChild(makePanel("Marketplace Sellers", `${state.sellers.length} records`, list));
  return wrap;
}

export function renderAnnouncementsSection(state, actions) {
  const wrap = el("div");
  const titleIn = el("input", { type: "text", required: true, placeholder: "Mid-Semester Registration Reminder" });
  const catIn = el("input", { type: "text", placeholder: "Academics" });
  const dateIn = el("input", { type: "text", placeholder: "Dec 23, 2026" });
  const locIn = el("input", { type: "text", placeholder: "Tudu Campus" });
  const sumIn = el("input", { type: "text", required: true, placeholder: "Short summary shown on Home card" });
  const detIn = el("textarea", { placeholder: "Full announcement details..." });
  const urgIn = el("input", { type: "checkbox" });

  wrap.appendChild(makePanel("Publish Announcement", "Updates the student Home screen instantly.", el("form", {
    onSubmit: runAction(actions, () => actions.createAnnouncement({
      title: titleIn.value, category: catIn.value, dateLabel: dateIn.value,
      location: locIn.value, summary: sumIn.value, fullDetails: detIn.value, urgent: urgIn.checked,
    })),
  }, [
    el("div", { className: "form-grid" }, [
      makeField("Title", titleIn),
      makeField("Category", catIn),
      makeField("Date Label", dateIn),
      makeField("Location", locIn),
      makeField("Summary", sumIn, true),
      makeField("Full Details", detIn, true),
      el("label", { className: "checkbox-row" }, [urgIn, "Mark Urgent"]),
    ]),
    el("div", { style: "margin-top:12px;" }, [el("button", { type: "submit", className: "btn btn-primary", text: "Publish Announcement" })]),
  ])));

  const list = state.announcements.length === 0 ? emptyState("No announcements yet.") : el("div", { className: "item-list" }, state.announcements.map((a) =>
    el("div", { className: "item-row" }, [
      el("div", { className: "item-info" }, [
        el("div", { className: "item-title" }, [
          a.title,
          el("span", { className: "badge", text: a.category || "General" }),
          a.urgent ? el("span", { className: "badge red", text: "URGENT" }) : null,
        ]),
        el("div", { className: "item-meta", text: `${a.dateLabel || ""} • ${a.location || ""} — ${a.summary || ""}` }),
      ]),
      el("div", { className: "item-actions" }, [
        el("button", { className: "btn btn-danger btn-sm", text: "Delete", onClick: runAction(actions, () => actions.deleteDocById("announcements", a.id, a.title)) }),
      ]),
    ])
  ));
  wrap.appendChild(makePanel("Published Announcements", `${state.announcements.length} items`, list));
  return wrap;
}

export function renderLocationsSection(state, actions) {
  const wrap = el("div");
  const nameIn = el("input", { type: "text", required: true, placeholder: "Engineering Annex Lab" });
  const shortIn = el("input", { type: "text", placeholder: "Annex Lab" });
  const catIn = el("select", {}, ["Block", "Lecture Halls", "Library", "Admin", "Canteen", "Auditorium", "Bank", "Clinic", "CIBT", "Other"].map((c) => el("option", { value: c, text: c })));
  const latIn = el("input", { type: "number", step: "any", required: true, value: "5.5539" });
  const lngIn = el("input", { type: "number", step: "any", required: true, value: "-0.2051" });
  const walkIn = el("input", { type: "number", value: "4" });
  const distIn = el("input", { type: "text", placeholder: "250 m from Tudu Gate" });
  const hoursIn = el("input", { type: "text", value: "Mon–Fri • 8:00 AM – 6:00 PM" });
  const floorIn = el("input", { type: "text", placeholder: "2nd Floor, East Wing" });
  const hintIn = el("input", { type: "text", placeholder: "Behind the white water tank" });
  const photoIn = el("input", { type: "url", placeholder: "https://..." });
  const roomsIn = el("input", { type: "text", placeholder: "CAD Studio, Room E204" });
  const stepsIn = el("textarea", { placeholder: "One walking step per line..." });
  const cibtIn = el("input", { type: "checkbox" });
  const hardIn = el("input", { type: "checkbox" });

  wrap.appendChild(makePanel("Add Campus Map Pin", "Publishes directly to the student app's read-only Campus Map.", el("form", {
    onSubmit: runAction(actions, () => actions.createLocation({
      name: nameIn.value, shortLabel: shortIn.value, category: catIn.value, latitude: latIn.value,
      longitude: lngIn.value, walkMinutesFromGate: walkIn.value, distanceLabel: distIn.value,
      openHours: hoursIn.value, floorLevel: floorIn.value, landmarkHint: hintIn.value,
      photoUrl: photoIn.value, roomsAndServices: roomsIn.value, stepsText: stepsIn.value,
      cibt: cibtIn.checked, hardToFind: hardIn.checked,
    })),
  }, [
    el("div", { className: "form-grid" }, [
      makeField("Place Name", nameIn), makeField("Short Label", shortIn), makeField("Category", catIn),
      makeField("Latitude", latIn), makeField("Longitude", lngIn), makeField("Walk Mins from Gate", walkIn),
      makeField("Distance Label", distIn), makeField("Open Hours", hoursIn), makeField("Floor / Wing", floorIn),
      makeField("Landmark Hint", hintIn), makeField("Photo URL (optional https://)", photoIn),
      makeField("Rooms & Services", roomsIn), makeField("Walking Steps (one per line)", stepsIn, true),
      el("label", { className: "checkbox-row" }, [hardIn, "Mark Hard to Find"]),
      el("label", { className: "checkbox-row" }, [cibtIn, "CIBT Annex Campus"]),
    ]),
    el("div", { style: "margin-top:12px;" }, [el("button", { type: "submit", className: "btn btn-primary", text: "Publish Map Pin" })]),
  ])));

  const list = state.locations.length === 0 ? emptyState("No live map pins added yet.") : el("div", { className: "item-list" }, state.locations.map((loc) =>
    el("div", { className: "item-row" }, [
      el("div", { className: "item-info" }, [
        el("div", { className: "item-title" }, [
          loc.name,
          el("span", { className: "badge", text: loc.category || "Campus" }),
          loc.hardToFind ? el("span", { className: "badge gold", text: "Hard to Find" }) : null,
        ]),
        el("div", { className: "item-meta", text: `${loc.latitude}, ${loc.longitude} • ${loc.floorLevel || "Ground"} • ${loc.landmarkHint || ""}` }),
      ]),
      el("div", { className: "item-actions" }, [
        el("button", { className: "btn btn-danger btn-sm", text: "Delete", onClick: runAction(actions, () => actions.deleteDocById("campus_locations", loc.id, loc.name)) }),
      ]),
    ])
  ));
  wrap.appendChild(makePanel("Live Campus Pins", `${state.locations.length} pins`, list));
  return wrap;
}

export function renderLiveClassesSection(state, actions) {
  const wrap = el("div");
  const codeIn = el("input", { type: "text", required: true, placeholder: "INF101" });
  const titleIn = el("input", { type: "text", required: true, placeholder: "Introduction to Informatics" });
  const timeIn = el("input", { type: "text", required: true, placeholder: "10:00 AM – 12:00 PM" });
  const lecIn = el("input", { type: "text", required: true, placeholder: "Dr. Mensah" });
  const lvlIn = el("input", { type: "text", required: true, value: "Level 100" });
  const roomIn = el("input", { type: "text", required: true, placeholder: "ATUONE-INF101-LIVE" });
  const statusIn = el("select", {}, ["UPCOMING", "LIVE_NOW", "ENDED"].map((s) => el("option", { value: s, text: s })));

  wrap.appendChild(makePanel("Schedule Live Class", "Syncs straight into the student VClass lobby.", el("form", {
    onSubmit: runAction(actions, () => actions.createLiveClass({
      courseCode: codeIn.value, courseTitle: titleIn.value, timeLabel: timeIn.value,
      lecturer: lecIn.value, level: lvlIn.value, roomName: roomIn.value, status: statusIn.value,
    })),
  }, [
    el("div", { className: "form-grid" }, [
      makeField("Course Code", codeIn), makeField("Course Title", titleIn), makeField("Time Label", timeIn),
      makeField("Lecturer", lecIn), makeField("Level", lvlIn), makeField("Jitsi Room Code", roomIn), makeField("Status", statusIn),
    ]),
    el("div", { style: "margin-top:12px;" }, [el("button", { type: "submit", className: "btn btn-primary", text: "Save Live Class" })]),
  ])));

  const list = state.liveClasses.length === 0 ? emptyState("No live classes scheduled.") : el("div", { className: "item-list" }, state.liveClasses.map((c) =>
    el("div", { className: "item-row" }, [
      el("div", { className: "item-info" }, [
        el("div", { className: "item-title" }, [
          `${c.courseCode} — ${c.courseTitle}`,
          el("span", { className: c.status === "LIVE_NOW" ? "badge green" : "badge gold", text: c.status }),
        ]),
        el("div", { className: "item-meta", text: `${c.timeLabel} • ${c.lecturer} • Room: ${c.roomName}` }),
      ]),
      el("div", { className: "item-actions" }, [
        el("button", { className: "btn btn-success btn-sm", text: "Go Live", onClick: runAction(actions, () => actions.updateLiveClassStatus(c, "LIVE_NOW")) }),
        el("button", { className: "btn btn-outline btn-sm", text: "End", onClick: runAction(actions, () => actions.updateLiveClassStatus(c, "ENDED")) }),
        el("button", { className: "btn btn-danger btn-sm", text: "Delete", onClick: runAction(actions, () => actions.deleteDocById("live_classes", c.id, c.courseCode)) }),
      ]),
    ])
  ));
  wrap.appendChild(makePanel("Live Class Schedule", `${state.liveClasses.length} rooms`, list));
  return wrap;
}

export function renderHostelsSection(state, actions) {
  const wrap = el("div");
  const nameIn = el("input", { type: "text", required: true, placeholder: "Victory Student Hostel" });
  const distIn = el("input", { type: "text", required: true, placeholder: "4 mins walk from Tudu Gate" });
  const priceIn = el("input", { type: "number", required: true, value: "2200" });
  const badgeIn = el("input", { type: "text", value: "Verified" });
  const phoneIn = el("input", { type: "text", placeholder: "024 000 0000" });
  const waIn = el("input", { type: "text", placeholder: "233240000000" });
  const addrIn = el("input", { type: "text", placeholder: "Tudu, Accra" });
  const amenIn = el("input", { type: "text", placeholder: "Wi-Fi • Water • Security" });
  const nearIn = el("input", { type: "checkbox", checked: true });
  const availIn = el("input", { type: "checkbox", checked: true });

  wrap.appendChild(makePanel("Add Hostel Listing", "Updates Hostel Finder for incoming freshers.", el("form", {
    onSubmit: runAction(actions, () => actions.createHostel({
      name: nameIn.value, distanceLabel: distIn.value, pricePerSemesterGhs: priceIn.value,
      badge: badgeIn.value, phone: phoneIn.value, whatsappDigits: waIn.value,
      address: addrIn.value, amenitiesLabel: amenIn.value, nearTudu: nearIn.checked, availableNow: availIn.checked,
    })),
  }, [
    el("div", { className: "form-grid" }, [
      makeField("Hostel Name", nameIn), makeField("Distance Label", distIn), makeField("Price / Sem (GHS)", priceIn),
      makeField("Badge", badgeIn), makeField("Phone", phoneIn), makeField("WhatsApp Digits (233...)", waIn),
      makeField("Address", addrIn), makeField("Amenities", amenIn),
      el("label", { className: "checkbox-row" }, [nearIn, "Near Tudu Gate"]),
      el("label", { className: "checkbox-row" }, [availIn, "Rooms Available"]),
    ]),
    el("div", { style: "margin-top:12px;" }, [el("button", { type: "submit", className: "btn btn-primary", text: "Save Hostel" })]),
  ])));

  const list = state.hostels.length === 0 ? emptyState("No live hostel listings added yet.") : el("div", { className: "item-list" }, state.hostels.map((h) =>
    el("div", { className: "item-row" }, [
      el("div", { className: "item-info" }, [
        el("div", { className: "item-title" }, [
          h.name,
          el("span", { className: h.availableNow ? "badge green" : "badge red", text: h.availableNow ? "AVAILABLE" : "FULL" }),
          el("span", { className: "badge gold", text: `GHS ${h.pricePerSemesterGhs}` }),
        ]),
        el("div", { className: "item-meta", text: `${h.distanceLabel || ""} • ${h.phone || ""}` }),
      ]),
      el("div", { className: "item-actions" }, [
        el("button", { className: "btn btn-outline btn-sm", text: h.availableNow ? "Mark Full" : "Mark Open", onClick: runAction(actions, () => actions.toggleHostelAvailability(h)) }),
        el("button", { className: "btn btn-danger btn-sm", text: "Delete", onClick: runAction(actions, () => actions.deleteDocById("hostels", h.id, h.name)) }),
      ]),
    ])
  ));
  wrap.appendChild(makePanel("Hostel Listings", `${state.hostels.length} hostels`, list));
  return wrap;
}

export function renderBooksSection(state, actions) {
  const wrap = el("div");
  const titleIn = el("input", { type: "text", required: true, placeholder: "Applied Mathematics I Notes" });
  const authIn = el("input", { type: "text", required: true, placeholder: "ATU Math Dept" });
  const codeIn = el("input", { type: "text", required: true, placeholder: "MATH103" });
  const lvlIn = el("input", { type: "text", required: true, value: "Level 100" });
  const catIn = el("input", { type: "text", required: true, value: "Textbooks" });
  const pagesIn = el("input", { type: "number", value: "120" });
  const linkIn = el("input", { type: "url", placeholder: "https://drive.google.com/..." });
  const descIn = el("textarea", { placeholder: "Brief book description..." });

  wrap.appendChild(makePanel("Add E-Library Book", "Adds a cloud resource visible inside the student E-Library.", el("form", {
    onSubmit: runAction(actions, () => actions.createBook({
      title: titleIn.value, authorOrUploader: authIn.value, courseCode: codeIn.value,
      level: lvlIn.value, category: catIn.value, pages: pagesIn.value, driveLink: linkIn.value, description: descIn.value,
    })),
  }, [
    el("div", { className: "form-grid" }, [
      makeField("Title", titleIn), makeField("Author / Dept", authIn), makeField("Course Code", codeIn),
      makeField("Level", lvlIn), makeField("Category", catIn), makeField("Pages", pagesIn),
      makeField("PDF / Drive Link (https://)", linkIn, true),
      makeField("Description", descIn, true),
    ]),
    el("div", { style: "margin-top:12px;" }, [el("button", { type: "submit", className: "btn btn-primary", text: "Add Book" })]),
  ])));

  const list = state.books.length === 0 ? emptyState("No cloud books added yet.") : el("div", { className: "item-list" }, state.books.map((b) =>
    el("div", { className: "item-row" }, [
      el("div", { className: "item-info" }, [
        el("div", { className: "item-title" }, [b.title, el("span", { className: "badge gold", text: b.courseCode || "" })]),
        el("div", { className: "item-meta", text: `${b.authorOrUploader || ""} • ${b.level || ""} • ${b.category || ""} • ${b.pages || 0} pages` }),
      ]),
      el("div", { className: "item-actions" }, [
        el("button", { className: "btn btn-danger btn-sm", text: "Delete", onClick: runAction(actions, () => actions.deleteDocById("library_books", b.id, b.title)) }),
      ]),
    ])
  ));
  wrap.appendChild(makePanel("Cloud E-Library Books", `${state.books.length} books`, list));
  return wrap;
}

export function renderPastQuestionsSection(state, actions) {
  const wrap = el("div");
  const codeIn = el("input", { type: "text", required: true, placeholder: "e.g. INF101" });
  const titleIn = el("input", { type: "text", required: true, placeholder: "e.g. Introduction to Computing" });
  const deptIn = el("input", { type: "text", value: "Computer Science", placeholder: "Department" });
  const lvlIn = el("input", { type: "text", required: true, value: "Level 100" });
  const fileIn = el("input", { type: "text", required: true, placeholder: "e.g. INF101_End_of_Sem_2025.pdf" });
  const semIn = el("select", {}, [
    el("option", { value: "Semester 1", text: "Semester 1" }),
    el("option", { value: "Semester 2", text: "Semester 2" }),
    el("option", { value: "Mid-Sem", text: "Mid-Sem" }),
  ]);
  const yearIn = el("input", { type: "text", required: true, value: "2025" });
  const pagesIn = el("input", { type: "number", value: "6", min: "1", max: "500" });
  const sizeIn = el("input", { type: "text", value: "1.2 MB" });
  const quizIn = el("textarea", {
    placeholder: "Enter one practice quiz question per line (up to 30 questions)...",
    rows: 4,
  });

  wrap.appendChild(makePanel(
    "Add Past Question Paper & Quiz",
    "Publishes straight to students' Past Questions & Quick Practice Quiz mode (cached offline after sync).",
    el("form", {
      onSubmit: runAction(actions, () => actions.createPastQuestion({
        courseCode: codeIn.value,
        courseTitle: titleIn.value,
        department: deptIn.value,
        level: lvlIn.value,
        fileName: fileIn.value,
        semester: semIn.value,
        year: yearIn.value,
        pages: pagesIn.value,
        sizeLabel: sizeIn.value,
        questionsText: quizIn.value,
      })),
    }, [
      el("div", { className: "form-grid" }, [
        makeField("Course Code", codeIn),
        makeField("Course Title", titleIn),
        makeField("Department", deptIn),
        makeField("Level", lvlIn),
        makeField("Paper Name", fileIn),
        makeField("Semester", semIn),
        makeField("Exam Year", yearIn),
        makeField("Pages", pagesIn),
        makeField("File Size Label", sizeIn),
        makeField("Practice Quiz Questions (1 per line)", quizIn, true),
      ]),
      el("div", { style: "margin-top:12px;" }, [
        el("button", { type: "submit", className: "btn btn-primary", text: "Publish Paper & Quiz" }),
      ]),
    ])
  ));

  const list = state.pastQuestions.length === 0
    ? emptyState("No cloud past question papers published yet.")
    : el("div", { className: "item-list" }, state.pastQuestions.map((pq) => {
      const canManage = state.isAdmin || (pq.createdBy && state.user && pq.createdBy === state.user.uid);
      const existingQs = Array.isArray(pq.questions) ? pq.questions : [];
      const editorBox = el("div", { className: "hidden", style: "margin-top:10px;width:100%;" });
      const editTa = el("textarea", { rows: 4, value: existingQs.join("\n") });
      editorBox.appendChild(el("div", { style: "display:flex;flex-direction:column;gap:8px;" }, [
        editTa,
        el("div", { className: "item-actions" }, [
          el("button", {
            className: "btn btn-primary btn-sm",
            text: "Save Quiz Questions",
            onClick: runAction(actions, () => actions.updatePastQuestionQuestions(pq, editTa.value)),
          }),
          el("button", {
            className: "btn btn-outline btn-sm",
            text: "Cancel",
            onClick: () => editorBox.classList.add("hidden"),
          }),
        ]),
      ]));

      return el("div", { className: "item-row", style: "flex-wrap:wrap;" }, [
        el("div", { className: "item-info" }, [
          el("div", { className: "item-title" }, [
            pq.fileName || pq.courseCode,
            el("span", { className: "badge gold", text: pq.courseCode || "" }),
            el("span", { className: "badge", text: `${existingQs.length} quiz Qs` }),
          ]),
          el("div", {
            className: "item-meta",
            text: `${pq.courseTitle || ""} • ${pq.department || ""} • ${pq.level || ""} • ${pq.semester || ""} ${pq.year || ""} • ${pq.pages || 1} pgs`,
          }),
        ]),
        canManage ? el("div", { className: "item-actions" }, [
          el("button", {
            className: "btn btn-blue btn-sm",
            text: "Edit Quiz",
            onClick: () => editorBox.classList.toggle("hidden"),
          }),
          el("button", {
            className: "btn btn-danger btn-sm",
            text: "Delete",
            onClick: runAction(actions, () => actions.deleteDocById("past_questions", pq.id, pq.fileName || pq.courseCode)),
          }),
        ]) : null,
        canManage ? editorBox : null,
      ]);
    }));

  wrap.appendChild(makePanel("Published Past Questions", `${state.pastQuestions.length} papers`, list));
  return wrap;
}

