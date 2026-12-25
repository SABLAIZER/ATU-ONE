const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { logger } = require("firebase-functions");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-atuone-94997345-640a-497e-aab1-6431a038fb4e";

const ALLOWED_ROUTES = new Set([
  "home",
  "timetable",
  "questions",
  "hostel",
  "profile",
  "cgpa_calculator",
  "student_portal",
  "campus_map",
  "live_class",
  "e_library",
]);

const TOPIC_PATTERN = /^[a-zA-Z0-9_\-.~%]{1,64}$/;

/**
 * Automatically delivers an FCM push notification whenever a verified admin
 * creates a new document in /push_alerts/{alertId}.
 */
exports.sendCampusPushAlert = onDocumentCreated(
  {
    document: "push_alerts/{alertId}",
    database: DATABASE_ID,
    region: "europe-west3",
  },
  async (event) => {
    const snapshot = event.data;
    if (!snapshot) {
      return;
    }

    const data = snapshot.data() || {};
    if (data.status && data.status !== "QUEUED") {
      return;
    }

    const alertId = event.params.alertId;
    const isDeadline = String(data.alertType || "").toUpperCase() === "DEADLINE";
    const defaultTopic = isDeadline ? "atu_deadline_alerts" : "atu_campus_news";
    const rawTopic = String(data.topic || defaultTopic).trim();
    const topic = TOPIC_PATTERN.test(rawTopic) ? rawTopic : defaultTopic;

    const rawRoute = String(data.targetRoute || "").trim().toLowerCase();
    const targetRoute = ALLOWED_ROUTES.has(rawRoute)
      ? rawRoute
      : isDeadline
        ? "timetable"
        : "home";

    const title = String(data.title || (isDeadline ? "ATU Deadline Alert" : "ATU Campus News"))
      .trim()
      .slice(0, 140);
    const body = String(data.body || "Open ATU ONE for details.")
      .trim()
      .slice(0, 500);
    const channelId = isDeadline ? "atu_deadline_alerts" : "atu_campus_news_alerts";
    const urgent = Boolean(data.urgent);

    const message = {
      topic,
      notification: {
        title,
        body,
      },
      data: {
        alertId: String(alertId),
        type: isDeadline ? "DEADLINE" : "CAMPUS_NEWS",
        title,
        body,
        route: targetRoute,
        urgent: urgent ? "true" : "false",
      },
      android: {
        priority: urgent ? "high" : "normal",
        notification: {
          channelId,
          priority: urgent ? "PRIORITY_HIGH" : "PRIORITY_DEFAULT",
        },
      },
    };

    try {
      const messageId = await admin.messaging().send(message);
      logger.info("Sent FCM campus push alert", { alertId, topic, messageId });

      const db = getFirestore(DATABASE_ID);
      await db.collection("push_alerts").doc(alertId).update({
        status: "SENT",
        updatedAt: FieldValue.serverTimestamp(),
      });
    } catch (err) {
      logger.error("Failed to send FCM campus push alert", { alertId, topic, error: err?.message });
      throw err;
    }
  }
);
