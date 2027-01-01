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

function validCard(uid, profileId = "prof_alice", visibility = "community", overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    profileId,
    profileName: "ALICE",
    tagline: "Daily 2027 growth",
    accentColorKey: "sage",
    visibility,
    year: 2027,
    dailyCompleted: 4,
    dailyEligible: 9,
    yearlyCompleted: 120,
    yearlyEligible: 200,
    bestStreak: 14,
    topCurrentStreak: 6,
    studyMinutes: 600,
    walkingKm: 25.5,
    workoutMinutes: 300,
    englishMinutes: 180,
    milestonesCompleted: 3,
    skillsCount: 2,
    achievementsUnlocked: 4,
    achievementsTotal: 10,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write users or progress_cards", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(unauthDb.collection("progress_cards").where("visibility", "==", "community").get());
  await assertFails(unauthDb.collection("progress_cards").doc(`${ALICE_UID}_p1`).set(validCard(ALICE_UID)));
});

test("UserAccount PII is strictly isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice K",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner cannot mutate createdAt or add ghost field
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

  // Bob cannot read or modify Alice's private PII doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
});

test("ProgressCard supports community sharing, private isolation, and blocks spoofing/ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const pubCardId = `${ALICE_UID}_public`;
  const privCardId = `${ALICE_UID}_private`;

  // Alice creates a community card and a private card
  await assertSucceeds(aliceDb.collection("progress_cards").doc(pubCardId).set(validCard(ALICE_UID, "public", "community")));
  await assertSucceeds(aliceDb.collection("progress_cards").doc(privCardId).set(validCard(ALICE_UID, "private", "private")));

  // Alice updates her own card (partial update preserving createdAt)
  await assertSucceeds(
    aliceDb.collection("progress_cards").doc(pubCardId).update({
      dailyCompleted: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CAN read Alice's community card and run community query
  await assertSucceeds(bobDb.collection("progress_cards").doc(pubCardId).get());
  await assertSucceeds(bobDb.collection("progress_cards").where("visibility", "==", "community").get());

  // Bob CANNOT read Alice's private card, update her card, delete her card, or run unfiltered list
  await assertFails(bobDb.collection("progress_cards").doc(privCardId).get());
  await assertFails(bobDb.collection("progress_cards").doc(pubCardId).update({ dailyCompleted: 9 }));
  await assertFails(bobDb.collection("progress_cards").doc(pubCardId).delete());
  await assertFails(bobDb.collection("progress_cards").get());

  // Alice's own userId-scoped query succeeds
  await assertSucceeds(aliceDb.collection("progress_cards").where("userId", "==", ALICE_UID).get());

  // Spoofed owner rejected
  await assertFails(
    bobDb.collection("progress_cards").doc(`${BOB_UID}_spoof`).set(validCard(ALICE_UID, "spoof", "community"))
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("progress_cards").doc(`${ALICE_UID}_ghost`).set(validCard(ALICE_UID, "ghost", "community", { id: "extra" }))
  );
  await assertFails(
    aliceDb.collection("progress_cards").doc(`${ALICE_UID}_future`).set(
      validCard(ALICE_UID, "future", "community", { createdAt: new Date(Date.now() + 60000) })
    )
  );
});
