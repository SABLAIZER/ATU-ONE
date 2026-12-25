const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_atu_123";
const BOB_UID = "bob_atu_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write user accounts or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Sabilaizer",
      studentId: "01234567B",
      program: "BTech Applied Informatics (INF)",
      level: "Level 100",
      phoneNumber: "0241234567",
      walletBalanceGhs: 0.0,
      feesPaidGhs: 0.0,
      totalFeesGhs: 3500.0,
      savedBookIds: [],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});

test("Authenticated owner can create and partially update their ATU ONE account", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Sabilaizer Mensah",
      studentId: "01234567B",
      program: "BTech Applied Informatics (INF)",
      level: "Level 100",
      phoneNumber: "0241234567",
      email: "sabilaizer@gmail.com",
      pinSalt: "abcd1234",
      pinHash: "hash1234",
      walletBalanceGhs: 0.0,
      feesPaidGhs: 0.0,
      totalFeesGhs: 3500.0,
      savedBookIds: ["book_inf101"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalanceGhs: 50.0,
      savedBookIds: ["book_inf101", "book_inf102"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp or immutable createdAt tamper or ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalanceGhs: 10.0,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's account, wallet transactions, or timetable", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Student",
      studentId: "01234567B",
      program: "BTech Applied Informatics (INF)",
      level: "Level 100",
      phoneNumber: "0241234567",
      walletBalanceGhs: 100.0,
      feesPaidGhs: 0.0,
      totalFeesGhs: 3500.0,
      savedBookIds: [],
      createdAt: past,
      updatedAt: past,
    });
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .set({
        userId: ALICE_UID,
        title: "Top-up",
        subtitle: "MTN MoMo • Today",
        amountGhs: 100.0,
        credit: true,
        createdAtMillis: Date.now() - 5000,
        createdAt: past,
        updatedAt: past,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ fullName: "Hijacked" })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("timetable")
      .doc("tt_1")
      .set({
        userId: BOB_UID,
        dayOfWeek: "Mon",
        courseCode: "INF101",
        courseTitle: "Fake",
        timeSlot: "08:00 AM",
        lecturer: "Dr. X",
        room: "ICT 1",
        entryType: "CLASS",
        eventDateLabel: "",
        eventTimestampMillis: 0,
        reminderEnabled: false,
        reminderLeadMinutes: 15,
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Owner can list and create transactions and timetable entries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_100")
      .set({
        userId: ALICE_UID,
        title: "Top-up",
        subtitle: "MTN MoMo • Today",
        amountGhs: 50.0,
        credit: true,
        createdAtMillis: Date.now() - 3000,
        createdAt: past,
        updatedAt: past,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("timetable")
      .doc("tt_1")
      .set({
        userId: ALICE_UID,
        dayOfWeek: "Mon",
        courseCode: "INF 101",
        courseTitle: "Intro to Applied Informatics",
        timeSlot: "08:00 AM - 10:00 AM",
        lecturer: "Dr. Kwaku Boateng",
        room: "ICT Lab 2",
        entryType: "CLASS",
        eventDateLabel: "",
        eventTimestampMillis: 0,
        reminderEnabled: false,
        reminderLeadMinutes: 15,
        createdAt: past,
        updatedAt: past,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("timetable").get()
  );
});

test("Signed-in students can read announcements, books, hostels, and live classes, but only verified Admin can write or list student directory", async () => {
  const adminUid = "admin_sabilaizer_01";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "student@atu.edu.gh",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "sablaizer@gmail.com",
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  // Admin can create an announcement, book, hostel, and live class
  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_exam_update").set({
      title: "Mid-Semester Timetable Released",
      category: "Academics",
      dateLabel: "Mon • 9:00 AM",
      location: "Main Auditorium",
      summary: "Check your portal for Level 100-400 exam halls.",
      fullDetails: "Carry your ATU Student ID card to all examination venues.",
      urgent: true,
      createdBy: adminUid,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    adminDb.collection("library_books").doc("book_admin_01").set({
      title: "Applied Informatics Handbook",
      authorOrUploader: "ATU Admin",
      courseCode: "INF101",
      level: "Level 100",
      category: "Textbooks",
      pages: 180,
      description: "Official faculty handbook.",
      driveLink: "https://drive.google.com/file/d/example",
      coverColorHex: 0xFF0077CC,
      createdBy: adminUid,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    adminDb.collection("hostels").doc("hostel_admin_01").set({
      name: "Tudu Executive Lodge",
      distanceLabel: "250m from ATU Gate",
      pricePerSemesterGhs: 2800,
      badge: "Verified",
      amenitiesLabel: "Wi-Fi, Security, Study Room",
      nearTudu: true,
      availableNow: true,
      phone: "0241112233",
      whatsappDigits: "233241112233",
      address: "Barnes Road, Tudu",
      description: "Clean student accommodation.",
      createdBy: adminUid,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    adminDb.collection("live_classes").doc("live_admin_01").set({
      courseCode: "INF204",
      courseTitle: "Cloud Architecture",
      timeLabel: "10:00 AM • Dr. Boateng",
      lecturer: "Dr. Boateng",
      level: "Level 200",
      roomName: "ATUONE-INF204-LIVE",
      status: "UPCOMING",
      createdBy: adminUid,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Regular student can read all 4 shared collections
  await assertSucceeds(aliceDb.collection("announcements").get());
  await assertSucceeds(aliceDb.collection("library_books").get());
  await assertSucceeds(aliceDb.collection("hostels").get());
  await assertSucceeds(aliceDb.collection("live_classes").get());

  // Unauthenticated cannot read or write shared collections
  await assertFails(unauthDb.collection("announcements").get());
  await assertFails(unauthDb.collection("hostels").get());

  // Regular student CANNOT create, update, or delete admin collections
  await assertFails(
    aliceDb.collection("announcements").doc("fake_ann").set({
      title: "Fake Notice",
      category: "Events",
      dateLabel: "Today",
      location: "Campus",
      summary: "Unauthorized",
      fullDetails: "Should fail.",
      urgent: false,
      createdBy: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(aliceDb.collection("hostels").doc("hostel_admin_01").delete());

  // Regular student CANNOT list /users directory, Admin CAN list /users directory
  await assertFails(aliceDb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").get());
});

test("FCM device tokens are strictly owner-isolated and push_alerts are admin-write only", async () => {
  const adminUid = "admin_sabilaizer_01";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "student@atu.edu.gh",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@atu.edu.gh",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "sablaizer@gmail.com",
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  // Alice can register and update her own FCM device token
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("devices")
      .doc("dev_abcdef123456")
      .set({
        userId: ALICE_UID,
        fcmToken: "fcm_token_example_1234567890_valid",
        platform: "ANDROID",
        campusNewsAlertsEnabled: true,
        deadlineAlertsEnabled: true,
        programTopic: "atu_prog_inf_l100",
        createdAt: past,
        updatedAt: past,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("devices")
      .doc("dev_abcdef123456")
      .update({
        deadlineAlertsEnabled: false,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Bob and unauthenticated users cannot read or overwrite Alice's token
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("devices")
      .doc("dev_abcdef123456")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("devices")
      .doc("dev_abcdef123456")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("devices")
      .doc("dev_abcdef123456")
      .update({ fcmToken: "hijacked_token_1234567890", updatedAt: new Date(Date.now() - 500) })
  );

  // Admin can create/delete push_alerts; signed-in students can read but not write
  await assertSucceeds(
    adminDb.collection("push_alerts").doc("alert_deadline_01").set({
      title: "Course Registration Deadline Friday",
      body: "Complete SIP course registration before 5:00 PM Friday.",
      alertType: "DEADLINE",
      topic: "atu_deadline_alerts",
      targetRoute: "timetable",
      urgent: true,
      status: "QUEUED",
      audienceScope: "ALL",
      courseCode: "",
      targetProgram: "",
      targetLevel: "",
      createdByRole: "ADMIN",
      createdBy: adminUid,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("push_alerts").get());
  await assertFails(unauthDb.collection("push_alerts").get());
  await assertFails(
    aliceDb.collection("push_alerts").doc("alert_fake").set({
      title: "Unauthorized Broadcast",
      body: "Should fail",
      alertType: "CAMPUS_NEWS",
      topic: "atu_campus_news",
      targetRoute: "home",
      urgent: true,
      status: "QUEUED",
      audienceScope: "ALL",
      courseCode: "",
      targetProgram: "",
      targetLevel: "",
      createdByRole: "ADMIN",
      createdBy: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(aliceDb.collection("push_alerts").doc("alert_deadline_01").delete());
  await assertSucceeds(adminDb.collection("push_alerts").doc("alert_deadline_01").delete());
});

test("Admin manages lecturers, sellers, and campus locations; Lecturer can only send CLASS alerts and cannot delete others' alerts", async () => {
  const adminUid = "admin_sabilaizer_01";
  const lecturerUid = "lecturer_inf_01";
  const sellerUid = "seller_student_01";

  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "sablaizer@gmail.com",
    email_verified: true,
  }).firestore();
  const lecturerDb = testEnv.authenticatedContext(lecturerUid, {
    email: "dr.boateng@atu.edu.gh",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "student@atu.edu.gh",
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  // Student CANNOT grant lecturer or seller roles
  await assertFails(
    aliceDb.collection("lecturers").doc(ALICE_UID).set({
      lecturerUid: ALICE_UID,
      fullName: "Fake Lecturer",
      email: "student@atu.edu.gh",
      department: "INF",
      assignedCourses: ["INF101"],
      active: true,
      grantedBy: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("sellers").doc(ALICE_UID).set({
      sellerUid: ALICE_UID,
      fullName: "Fake Seller",
      studentId: "01234567B",
      businessName: "Fake Shop",
      phoneNumber: "0240000000",
      active: true,
      approvedBy: ALICE_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin CAN grant lecturer and seller roles
  await assertSucceeds(
    adminDb.collection("lecturers").doc(lecturerUid).set({
      lecturerUid,
      fullName: "Dr. Kwaku Boateng",
      email: "dr.boateng@atu.edu.gh",
      department: "Applied Informatics",
      assignedCourses: ["INF101", "INF204"],
      active: true,
      grantedBy: adminUid,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    adminDb.collection("sellers").doc(sellerUid).set({
      sellerUid,
      fullName: "Kofi Asante",
      studentId: "01239999B",
      businessName: "Kofi Campus Tech",
      phoneNumber: "0245678901",
      active: true,
      approvedBy: adminUid,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Lecturer can read own profile; student cannot list lecturers; signed-in students can read sellers
  await assertSucceeds(lecturerDb.collection("lecturers").doc(lecturerUid).get());
  await assertFails(aliceDb.collection("lecturers").get());
  await assertSucceeds(adminDb.collection("lecturers").get());
  await assertSucceeds(aliceDb.collection("sellers").get());

  // Admin CAN add/delete campus locations (including hard-to-find hints); student/lecturer CANNOT
  await assertSucceeds(
    adminDb.collection("campus_locations").doc("loc_innovation_hub").set({
      name: "ATU Innovation Hub",
      shortLabel: "Innovation",
      category: "Labs",
      cibt: false,
      mapX: 0.72,
      mapY: 0.45,
      latitude: 5.5539,
      longitude: -0.2051,
      walkMinutesFromGate: 3,
      distanceLabel: "190m from Tudu Gate",
      openHours: "Mon-Fri 8:00 AM - 6:00 PM",
      roomsAndServices: "Startup Lab, Prototyping, Robotics",
      directionsSummary: "Walk east from Main Library courtyard.",
      stepsFromGate: ["Enter Tudu Gate", "Walk past Central Admin"],
      hardToFind: true,
      floorLevel: "2nd Floor • East Annex",
      landmarkHint: "Behind the white water tank past the B-Block staircase",
      photoUrl: "https://atu.edu.gh/images/campus-hub.jpg",
      createdBy: adminUid,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("campus_locations").get());
  await assertFails(unauthDb.collection("campus_locations").get());
  await assertFails(lecturerDb.collection("campus_locations").doc("loc_innovation_hub").delete());
  await assertFails(aliceDb.collection("campus_locations").doc("loc_innovation_hub").delete());
  await assertFails(
    aliceDb.collection("campus_locations").doc("loc_innovation_hub").update({
      landmarkHint: "Hacked hint",
    })
  );
  await assertFails(
    aliceDb.collection("campus_locations").doc("loc_innovation_hub").update({
      photoUrl: "https://evil.example/hack.jpg",
    })
  );

  // Admin creates an ALL broadcast
  await assertSucceeds(
    adminDb.collection("push_alerts").doc("alert_admin_all").set({
      title: "Campus Holiday Notice",
      body: "No lectures tomorrow.",
      alertType: "CAMPUS_NEWS",
      topic: "atu_campus_news",
      targetRoute: "home",
      urgent: true,
      status: "SENT",
      audienceScope: "ALL",
      courseCode: "",
      targetProgram: "",
      targetLevel: "",
      createdByRole: "ADMIN",
      createdBy: adminUid,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Lecturer CAN send a CLASS-scoped alert
  await assertSucceeds(
    lecturerDb.collection("push_alerts").doc("alert_lec_class").set({
      title: "INF101 Lab Quiz Tomorrow",
      body: "Bring your laptop to ICT Lab 2 at 8 AM.",
      alertType: "DEADLINE",
      topic: "atu_prog_inf_l100",
      targetRoute: "timetable",
      urgent: true,
      status: "SENT",
      audienceScope: "CLASS",
      courseCode: "INF101",
      targetProgram: "BTech Applied Informatics (INF)",
      targetLevel: "Level 100",
      createdByRole: "LECTURER",
      createdBy: lecturerUid,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Lecturer CANNOT send an ALL broadcast or masquerade as ADMIN
  await assertFails(
    lecturerDb.collection("push_alerts").doc("alert_lec_illegal_all").set({
      title: "All Campus Alert",
      body: "Should be denied.",
      alertType: "CAMPUS_NEWS",
      topic: "atu_campus_news",
      targetRoute: "home",
      urgent: true,
      status: "SENT",
      audienceScope: "ALL",
      courseCode: "INF101",
      targetProgram: "",
      targetLevel: "",
      createdByRole: "LECTURER",
      createdBy: lecturerUid,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    lecturerDb.collection("push_alerts").doc("alert_lec_fake_admin").set({
      title: "Spoofed Admin",
      body: "Should be denied.",
      alertType: "CAMPUS_NEWS",
      topic: "atu_campus_news",
      targetRoute: "home",
      urgent: true,
      status: "SENT",
      audienceScope: "CLASS",
      courseCode: "INF101",
      targetProgram: "",
      targetLevel: "",
      createdByRole: "ADMIN",
      createdBy: lecturerUid,
      createdAt: past,
      updatedAt: past,
    })
  );
  // Lecturer CANNOT send CLASS alert without courseCode
  await assertFails(
    lecturerDb.collection("push_alerts").doc("alert_lec_no_course").set({
      title: "Missing Course",
      body: "Should be denied.",
      alertType: "DEADLINE",
      topic: "atu_deadline_alerts",
      targetRoute: "timetable",
      urgent: false,
      status: "SENT",
      audienceScope: "CLASS",
      courseCode: "",
      targetProgram: "",
      targetLevel: "",
      createdByRole: "LECTURER",
      createdBy: lecturerUid,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Lecturer CANNOT delete Admin's alert, CAN delete own alert
  await assertFails(lecturerDb.collection("push_alerts").doc("alert_admin_all").delete());
  await assertSucceeds(lecturerDb.collection("push_alerts").doc("alert_lec_class").delete());
});
