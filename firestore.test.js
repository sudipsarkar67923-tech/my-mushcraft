const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_farmer_123";
const BOB_UID = "bob_buyer_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    mobileNumber: "+919876543210",
    fullName: "Subrata Das",
    workspaceMode: "FARMER",
    districtKey: "HOWRAH",
    pinCode: "711101",
    passwordHash: "a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4e5f6a1b2",
    passwordSalt: "1234567890abcdef",
    biometricOptIn: true,
    subscriptionPlan: "PRO_MONTHLY",
    proExpiryDateMillis: Date.now() + 86400000,
    farmLat: 22.5958,
    farmLng: 88.2636,
    farmLocationLabel: "Howrah Shed 1",
    lastBackupEpochMs: Date.now(),
    createdAt: now,
    updatedAt: now,
  };
}

function validRecordPayload(uid, now) {
  return {
    userId: uid,
    mobileNumber: "+919876543210",
    recordKind: "BATCH_CHECK",
    localId: 1,
    title: "Oyster Shed Batch A",
    varietyKey: "OYSTER",
    statusLabel: "Optimal",
    numericPrimary: 92,
    numericSecondary: 4500.0,
    timestampEpochMs: Date.now(),
    details: {
      stageDetected: "Active Fruiting",
      checkType: "ROOM_CROP_CHECK",
      tempCelsius: 26.5,
      humidityPercent: 86.0,
    },
    checklistDone: [0, 1],
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write profiles or farm_records", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("farm_records").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("farm_records")
      .doc("BATCH_CHECK_1")
      .set(validRecordPayload(ALICE_UID, now))
  );
});

test("Authenticated owner can create, update, and read own profile and farm_records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Subrata Das (Howrah)",
      biometricOptIn: false,
      lastBackupEpochMs: Date.now(),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("farm_records")
      .doc("BATCH_CHECK_1")
      .set(validRecordPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("farm_records").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("farm_records")
      .doc("BATCH_CHECK_1")
      .update({
        statusLabel: "Ready to Harvest",
        checklistDone: [0, 1, 2],
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Rejects shadow ghost fields, @DocumentId id injection, and immutable createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Shadow field isVerified rejected on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID, created),
      isVerified: true,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validProfilePayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Valid create, then attempt to mutate createdAt or inject id
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("farm_records")
      .doc("BATCH_CHECK_2")
      .set({
        id: "BATCH_CHECK_2",
        ...validRecordPayload(ALICE_UID, created),
      })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice profile or backup records", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const now = new Date(Date.now() - 10000);
    await context.firestore().collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now));
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("farm_records")
      .doc("BATCH_CHECK_1")
      .set(validRecordPayload(ALICE_UID, now));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ fullName: "Hijack" }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("farm_records").get());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("farm_records")
      .doc("BATCH_CHECK_1")
      .delete()
  );
});
