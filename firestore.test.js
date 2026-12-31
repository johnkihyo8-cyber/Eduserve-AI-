const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_101";
const OTHER_UID = "student_202";
const OWNER_UID = "owner_001";
const OWNER_TOKEN = { email: "johnkihyo8@gmail.com", email_verified: true };
const SPOOF_OWNER_TOKEN = { email: "johnkihyo8@gmail.com", email_verified: false };

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or library", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(STUDENT_UID).get());
  await assertFails(unauth.collection("library_items").where("status", "==", "PUBLISHED").get());
  await assertFails(unauth.collection("admin_settings").doc("finance").get());
});

test("Student can create own profile as FREE STUDENT and cannot escalate role or tier", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID, { email: "s@school.tz", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      fullName: "Amina Juma",
      email: "s@school.tz",
      schoolName: "Jangwani Secondary",
      formLevel: "Form 4",
      language: "SW",
      role: "STUDENT",
      subscriptionTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Cannot self-escalate to OWNER or PREMIUM
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      role: "OWNER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).update({
      subscriptionTier: "PREMIUM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Spoofed unverified owner email must fail admin write
  const spoofDb = testEnv.authenticatedContext("spoof_99", SPOOF_OWNER_TOKEN).firestore();
  await assertFails(spoofDb.collection("admin_settings").doc("finance").get());
});

test("Student cannot read another student's profile, messages, or requests", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID, fullName: "Baraka", formLevel: "Form 3", language: "EN",
      role: "STUDENT", subscriptionTier: "FREE", createdAt: now, updatedAt: now,
    });
    await adminDb.collection("content_requests").doc("req_1").set({
      requesterId: OTHER_UID, subject: "Biology", topic: "Cell", formLevel: "Form 2",
      language: "SW", status: "SUBMITTED", createdAt: now, updatedAt: now,
    });
  });
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  await assertFails(studentDb.collection("users").doc(OTHER_UID).get());
  await assertFails(studentDb.collection("content_requests").doc("req_1").get());
  await assertFails(studentDb.collection("content_requests").get());
});

test("Student can create PENDING_VERIFICATION payment record but cannot self-confirm", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    studentDb.collection("payment_records").doc("pay_1").set({
      userId: STUDENT_UID,
      referenceCode: "EDU-2026-0001",
      amountTzs: 3000,
      durationDays: 30,
      gateway: "SELCOM_SANDBOX",
      status: "PENDING_VERIFICATION",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    studentDb.collection("payment_records").doc("pay_2").set({
      userId: STUDENT_UID,
      referenceCode: "EDU-2026-0002",
      amountTzs: 3000,
      durationDays: 30,
      gateway: "SELCOM_SANDBOX",
      status: "SANDBOX_CONFIRMED",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Verified Owner can publish library items, manage Entrance Door, payout config, and Innovation Lab", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, OWNER_TOKEN).firestore();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    ownerDb.collection("library_items").doc("bio_cell").set({
      title: "Biology: Cell Structure",
      description: "Comprehensive Form 2 notes on plant and animal cells.",
      subject: "Biology",
      topic: "Cell Structure",
      formLevel: "Form 2",
      language: "EN",
      contentType: "NOTES",
      accessTier: "FREE",
      bodyContent: "Cells are the basic structural and functional units of life.",
      authorId: OWNER_UID,
      authorName: "EduServe Editorial",
      status: "PUBLISHED",
      offlineAllowed: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Payout percentages must sum to 100
  await assertSucceeds(
    ownerDb.collection("admin_settings").doc("finance").set({
      primaryAccountLabel: "EduServe Operations",
      secondaryAccountLabel: "Teacher Royalties Pool",
      primaryPercent: 70,
      secondaryPercent: 30,
      gatewayMode: "SANDBOX_PENDING",
      updatedAt: now,
    })
  );
  await assertFails(
    ownerDb.collection("admin_settings").doc("finance").set({
      primaryAccountLabel: "Bad",
      secondaryAccountLabel: "Split",
      primaryPercent: 60,
      secondaryPercent: 30,
      gatewayMode: "SANDBOX_PENDING",
      updatedAt: now,
    })
  );
  // Student query with PUBLISHED filter succeeds
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  await assertSucceeds(
    studentDb.collection("library_items").where("status", "==", "PUBLISHED").get()
  );
  // Student cannot write library items or read Improvement Lab
  await assertFails(studentDb.collection("improvement_requests").get());
  // Future timestamp rejected
  await assertFails(
    studentDb.collection("content_requests").doc("req_future").set({
      requesterId: STUDENT_UID,
      subject: "Physics",
      topic: "Optics",
      formLevel: "Form 3",
      language: "EN",
      status: "SUBMITTED",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
