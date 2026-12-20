const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_tkd_123";
const BOB_UID = "bob_tkd_456";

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

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Kai Lee",
    activeBeltId: "black",
    dailyGoalMinutes: 30,
    streakDays: 5,
    totalMinutesTrained: 180,
    totalExercisesCompleted: 112,
    voiceCoachEnabled: true,
    soundCuesEnabled: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validDayProgress(ts, beltId = "black", dayNumber = 20) {
  return {
    beltId,
    dayNumber,
    completedCount: 38,
    totalExercises: 55,
    progressPercent: 70,
    elapsedSeconds: 3220,
    lastExerciseIndex: 38,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validWorkoutLog(ts) {
  return {
    beltId: "black",
    dayNumber: 18,
    sessionTitle: "Day 18 · Black I Belt",
    durationSeconds: 4605,
    exercisesCompleted: 55,
    repsCompleted: 1420,
    createdAt: ts,
  };
}

test("Unauthenticated user cannot read or write any athlete data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("dayProgress").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("workoutLogs").get());
});

test("Owner can create and partially update profile while ghost fields and tampering fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeBeltId: "white",
      dailyGoalMinutes: 45,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost/admin field escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject listing users collection
  await assertFails(aliceDb.collection("users").get());
});

test("Owner can create, update, and list dayProgress with strict bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dayProgress")
      .doc("black_day_20")
      .set(validDayProgress(created))
  );

  // List query mirrors Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dayProgress").get()
  );

  // Complete day to 100% with completedAt timestamp
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dayProgress")
      .doc("black_day_20")
      .update({
        completedCount: 55,
        progressPercent: 100,
        lastExerciseIndex: 55,
        completedAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject out-of-bounds progressPercent
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dayProgress")
      .doc("black_day_20")
      .update({
        progressPercent: 150,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dayProgress")
      .doc("black_day_21")
      .set(validDayProgress(new Date(Date.now() + 60000), "black", 21))
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's progress and logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = new Date(Date.now() - 5000);
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts));
    await db.collection("users").doc(ALICE_UID).collection("dayProgress").doc("black_day_18").set(validDayProgress(ts, "black", 18));
    await db.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_1").set(validWorkoutLog(ts));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dayProgress").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("dayProgress").doc("black_day_18").update({ progressPercent: 0 }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workoutLogs").get());
});

test("Workout logs are append-only (no update) and reject unexpected id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_1").set(validWorkoutLog(ts))
  );

  // Immutable log update must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutLogs").doc("log_1").update({ repsCompleted: 9999 })
  );

  // Reject redundant @DocumentId `id` field inside body
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workoutLogs")
      .doc("log_2")
      .set({ id: "log_2", ...validWorkoutLog(ts) })
  );
});
