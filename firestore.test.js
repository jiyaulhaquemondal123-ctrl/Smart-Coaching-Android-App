const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated access to any user workspace is denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("batches").doc("b1").set({
      userId: ALICE_UID,
      name: "Batch 1",
      subject: "Physics",
      timing: "4 PM",
      days: "Mon",
      teacherName: "Dr Sen",
      teacherPhone: "99999",
      monthlyFee: 3000,
      capacity: 40,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile create, update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Director",
      email: "alice@smartcoaching.in",
      activePortal: "ADMIN",
      linkedStudentId: "",
      seeded: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Portal switch update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activePortal: "TEACHER",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("students").get()
  );
});

test("Students, Batches, Fees, Attendance, Exams, LiveClasses, Website CRUD and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  // Create Batch
  await assertSucceeds(
    userRef.collection("batches").doc("batch_1").set({
      userId: ALICE_UID,
      name: "Alpha XII Science",
      subject: "Physics & Maths",
      timing: "04:00 PM - 06:00 PM",
      days: "Mon, Wed, Fri",
      teacherName: "Dr. Anirban Sen",
      teacherPhone: "+91 98311 22014",
      monthlyFee: 3500,
      capacity: 40,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject batch with @DocumentId `id` field inside body
  await assertFails(
    userRef.collection("batches").doc("batch_2").set({
      id: "batch_2",
      userId: ALICE_UID,
      name: "Invalid",
      subject: "Math",
      timing: "5 PM",
      days: "Tue",
      teacherName: "Prof",
      teacherPhone: "123",
      monthlyFee: 2000,
      capacity: 30,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Create Student
  await assertSucceeds(
    userRef.collection("students").doc("st_1").set({
      userId: ALICE_UID,
      studentCode: "SCM-2026-101",
      name: "Aarav Mukherjee",
      gradeClass: "Class 12",
      batchId: "batch_1",
      batchName: "Alpha XII Science",
      phone: "+91 90071 11201",
      parentName: "Subhashish Mukherjee",
      parentPhone: "+91 98301 55101",
      parentEmail: "parent@example.com",
      admissionRegNo: "REG-2026-1001",
      admissionDate: "2026-04-05",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Update Student
  await assertSucceeds(
    userRef.collection("students").doc("st_1").update({
      gradeClass: "Class 12-A",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create Fee Invoice & Pay via UPI update
  await assertSucceeds(
    userRef.collection("fees").doc("fee_1").set({
      userId: ALICE_UID,
      studentId: "st_1",
      studentCode: "SCM-2026-101",
      studentName: "Aarav Mukherjee",
      parentPhone: "+91 98301 55101",
      batchName: "Alpha XII Science",
      title: "December Tuition",
      amount: 3500,
      status: "UNPAID",
      paymentMethod: "PENDING",
      transactionId: "",
      receiptNumber: "INV-2026-901",
      dueDate: "2026-12-10",
      paidAtMillis: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    userRef.collection("fees").doc("fee_1").update({
      status: "PAID",
      paymentMethod: "UPI",
      transactionId: "UPI12345678",
      receiptNumber: "RCP-2026-901",
      paidAtMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: once PAID, non-admin user cannot revert to UNPAID
  await assertFails(
    userRef.collection("fees").doc("fee_1").update({
      status: "UNPAID",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // List subcollections (matches Kotlin queries)
  await assertSucceeds(userRef.collection("batches").get());
  await assertSucceeds(userRef.collection("students").get());
  await assertSucceeds(userRef.collection("fees").get());
  await assertSucceeds(userRef.collection("attendance").get());
  await assertSucceeds(userRef.collection("exams").get());
  await assertSucceeds(userRef.collection("examResults").get());
  await assertSucceeds(userRef.collection("liveClasses").get());
  await assertSucceeds(userRef.collection("notifications").get());
  await assertSucceeds(userRef.collection("courses").get());
  await assertSucceeds(userRef.collection("teachers").get());
  await assertSucceeds(userRef.collection("institute").get());
});

test("Reject future timestamp tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const futureTs = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("teachers").doc("t1").set({
      userId: ALICE_UID,
      name: "Dr. Sen",
      subject: "Physics",
      qualification: "PhD",
      experience: "10 yrs",
      phone: "99999",
      email: "t@example.com",
      createdAt: futureTs,
      updatedAt: futureTs,
    })
  );
});
