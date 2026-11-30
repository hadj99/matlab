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

test("Unauthenticated user cannot read or write any user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("moveProgress").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      stance: "Orthodox",
      heightCm: 175,
      reachCm: 180,
      gymVisitCount: 0,
      totalXp: 0,
      soreAreas: [],
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update profile, moveProgress, goals, combos, gameplans, and trainingLogs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hadj",
      stance: "Orthodox",
      heightCm: 178,
      reachCm: 182,
      gymVisitCount: 12,
      totalXp: 450,
      soreAreas: ["Shin"],
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gymVisitCount: 13,
      totalXp: 500,
      updatedAt: now,
    })
  );

  // Move Progress
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("moveProgress").doc("jab").set({
      userId: ALICE_UID,
      moveId: "jab",
      goalStatus: "drilling",
      attempts: 10,
      landed: 7,
      xp: 80,
      lastUpdatedMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("moveProgress").get()
  );

  // Goal (no is-prefixed booleans, uses `completed`)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Land 3 calf kicks",
      targetCount: 3,
      currentCount: 1,
      targetDays: 14,
      category: "Kick",
      completed: false,
      lastUpdatedMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Combo
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("combos").doc("combo_1").set({
      userId: ALICE_UID,
      name: "Jab-Low Kick-Level Change",
      mode: "Hybrid MMA",
      stepsSummary: "Jab -> Outside Calf Kick -> Blast Double-Leg",
      transitionNotes: "If sprawled, pummel underhook",
      aiVerified: true,
      aiFeedback: "Solid high-low level change sequence.",
      lastUpdatedMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Gameplan
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("gameplans").doc("plan_1").set({
      userId: ALICE_UID,
      opponentName: "Southpaw Striker",
      experience: "Regional Pro",
      stance: "Southpaw",
      primaryStyle: "Muay Thai / Kickboxing",
      heightCm: 180,
      reachCm: 185,
      weightClass: "Lightweight",
      tendencies: "Heavy rear body kick",
      planSummary: "Win outside lead foot position and counter kicks with inside leg kicks.",
      lastUpdatedMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Training Log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trainingLogs").doc("log_1").set({
      userId: ALICE_UID,
      dateEpochMs: Date.now() - 1000,
      sessionType: "MMA Class",
      durationMinutes: 75,
      rpe: 8,
      gymVisitCounted: true,
      movesSummary: "Jab (7/10), Calf Kick (4/6)",
      notes: "Felt sharp on outside foot battle",
      xpEarned: 120,
      lastUpdatedMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation, ghost fields, invalid timestamps, and bad bounds are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      stance: "Orthodox",
      heightCm: 170,
      reachCm: 172,
      gymVisitCount: 5,
      totalXp: 100,
      soreAreas: [],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot read or write Alice's profile or subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ gymVisitCount: 999, updatedAt: new Date(Date.now() - 1000) })
  );

  // Shadow/ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_bad").set({
      id: "goal_bad",
      userId: ALICE_UID,
      title: "Ghost ID",
      targetCount: 5,
      currentCount: 0,
      targetDays: 30,
      category: "Punch",
      completed: false,
      lastUpdatedMs: Date.now() - 1000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("moveProgress").doc("cross").set({
      userId: ALICE_UID,
      moveId: "cross",
      goalStatus: "drilling",
      attempts: 5,
      landed: 3,
      xp: 30,
      lastUpdatedMs: Date.now(),
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Landed > attempts rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("moveProgress").doc("cross").set({
      userId: ALICE_UID,
      moveId: "cross",
      goalStatus: "drilling",
      attempts: 2,
      landed: 5,
      xp: 30,
      lastUpdatedMs: Date.now(),
      createdAt: past,
      updatedAt: past,
    })
  );
});
