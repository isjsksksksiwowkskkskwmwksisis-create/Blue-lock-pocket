const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-egostrik-a56e79ef-f7eb-406d-9d2b-01af05415448";
const HOST_UID = "host_uid_1";
const GUEST_UID = "guest_uid_2";
const OUTSIDER_UID = "outsider_uid_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTs() {
  return new Date(Date.now() - 1500);
}

function futureTs() {
  return new Date(Date.now() + 300000);
}

function validUserStats(uid, overrides = {}) {
  const ts = pastTs();
  return {
    userId: uid,
    displayName: "ISAGI",
    wins: 2,
    losses: 1,
    goalsScored: 9,
    matchesPlayed: 3,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOnlineMatch(hostUid, roomCode, overrides = {}) {
  const ts = pastTs();
  return {
    hostUid,
    hostName: "ISAGI",
    hostStrikerId: "YOICHI",
    roomCode,
    mode: "ONLINE_1V1",
    status: "waiting",
    memberUids: [hostUid],
    blueScore: 0,
    rivalScore: 0,
    timeRemaining: 90.0,
    phase: "KICKOFF",
    hostX: 700.0,
    hostY: 450.0,
    hostVx: 0.0,
    hostVy: 0.0,
    hostFacingRight: true,
    guestX: 900.0,
    guestY: 450.0,
    guestVx: 0.0,
    guestVy: 0.0,
    guestFacingRight: false,
    guestActionSeq: 0,
    guestActionType: "NONE",
    guestInputX: 0.0,
    guestInputY: 0.0,
    ballX: 800.0,
    ballY: 450.0,
    ballZ: 0.0,
    ballVx: 0.0,
    ballVy: 0.0,
    ballOwnerSide: "NONE",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function dbFor(ctx) {
  // Single-database emulator configured via firebase.json binds to the declared database.
  return ctx.firestore({ databaseId: DATABASE_ID });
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

test("unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = dbFor(testEnv.unauthenticatedContext());
  await assertFails(unauthDb.collection("users").doc(HOST_UID).get());
  await assertFails(unauthDb.collection("users").doc(HOST_UID).set(validUserStats(HOST_UID)));
  await assertFails(unauthDb.collection("online_matches").where("status", "==", "waiting").get());
  await assertFails(unauthDb.collection("online_matches").doc("ROOM01").set(validOnlineMatch(HOST_UID, "ROOM01")));
});

test("user stats owner CRUD, anti-spoofing, and immutability", async () => {
  const hostDb = dbFor(testEnv.authenticatedContext(HOST_UID));
  const guestDb = dbFor(testEnv.authenticatedContext(GUEST_UID));

  // Host creates own stats (no @DocumentId id field)
  await assertSucceeds(hostDb.collection("users").doc(HOST_UID).set(validUserStats(HOST_UID)));

  // Reject spoofed userId, future timestamp, shadow fields, or @DocumentId id key
  await assertFails(hostDb.collection("users").doc("other_doc").set(validUserStats(GUEST_UID)));
  await assertFails(hostDb.collection("users").doc(HOST_UID).set(validUserStats(HOST_UID, { createdAt: futureTs() })));
  await assertFails(hostDb.collection("users").doc(HOST_UID).set(validUserStats(HOST_UID, { isAdmin: true })));
  await assertFails(hostDb.collection("users").doc("fresh_doc").set(validUserStats("fresh_doc", { id: "fresh_doc" })));

  // Guest cannot read or update Host's stats
  await assertFails(guestDb.collection("users").doc(HOST_UID).get());
  await assertFails(guestDb.collection("users").doc(HOST_UID).update({ wins: 99, updatedAt: pastTs() }));

  // Host can update allowed fields without modifying createdAt or userId
  await assertSucceeds(
    hostDb.collection("users").doc(HOST_UID).update({
      wins: 3,
      goalsScored: 12,
      matchesPlayed: 4,
      updatedAt: pastTs(),
    })
  );

  // Host cannot tamper with createdAt on update
  await assertFails(
    hostDb.collection("users").doc(HOST_UID).update({
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
});

test("online match create, discovery, join, host sync, guest input, and terminal lock", async () => {
  const hostDb = dbFor(testEnv.authenticatedContext(HOST_UID));
  const guestDb = dbFor(testEnv.authenticatedContext(GUEST_UID));
  const outsiderDb = dbFor(testEnv.authenticatedContext(OUTSIDER_UID));

  const matchRefHost = hostDb.collection("online_matches").doc("EGO123");
  const matchRefGuest = guestDb.collection("online_matches").doc("EGO123");
  const matchRefOutsider = outsiderDb.collection("online_matches").doc("EGO123");

  // Host creates room EGO123
  await assertSucceeds(matchRefHost.set(validOnlineMatch(HOST_UID, "EGO123")));

  // Reject mismatched roomCode or pre-populated guestUid
  await assertFails(hostDb.collection("online_matches").doc("BAD999").set(validOnlineMatch(HOST_UID, "OTHER1")));
  await assertFails(
    hostDb.collection("online_matches").doc("BAD998").set(validOnlineMatch(HOST_UID, "BAD998", { guestUid: GUEST_UID }))
  );

  // Guest queries waiting rooms (matches OnlineMatchRepository.observeOpenRooms)
  const waitingSnap = await assertSucceeds(
    guestDb.collection("online_matches").where("status", "==", "waiting").get()
  );
  assert.equal(waitingSnap.size, 1);

  // Host cannot join own room
  await assertFails(
    matchRefHost.update({
      guestUid: HOST_UID,
      guestName: "SELF",
      guestStrikerId: "RIN",
      memberUids: [HOST_UID, HOST_UID],
      status: "playing",
      updatedAt: pastTs(),
    })
  );

  // Guest joins EGO123
  await assertSucceeds(
    matchRefGuest.update({
      guestUid: GUEST_UID,
      guestName: "RIN",
      guestStrikerId: "RIN",
      memberUids: [HOST_UID, GUEST_UID],
      status: "playing",
      updatedAt: pastTs(),
    })
  );

  // Member query succeeds; outsider read & unfiltered list fail
  const myMatches = await assertSucceeds(
    guestDb.collection("online_matches").where("memberUids", "array-contains", GUEST_UID).get()
  );
  assert.equal(myMatches.size, 1);
  await assertFails(matchRefOutsider.get());
  await assertFails(outsiderDb.collection("online_matches").get());

  // Host syncs authoritative simulation state (cannot overwrite guestInputX)
  await assertSucceeds(
    matchRefHost.update({
      phase: "PLAYING",
      blueScore: 1,
      timeRemaining: 84.5,
      hostX: 760.0,
      hostY: 420.0,
      hostVx: 180.0,
      hostVy: 0.0,
      hostFacingRight: true,
      guestX: 880.0,
      guestY: 440.0,
      guestVx: -120.0,
      guestVy: 20.0,
      guestFacingRight: false,
      ballX: 778.0,
      ballY: 424.0,
      ballZ: 0.0,
      ballVx: 180.0,
      ballVy: 0.0,
      ballOwnerSide: "BLUE_LOCK",
      cutInTitle: "DIRECT SHOT!",
      updatedAt: pastTs(),
    })
  );
  await assertFails(matchRefHost.update({ guestInputX: 1.0, updatedAt: pastTs() }));

  // Guest sends live inputs (cannot modify score or ball)
  await assertSucceeds(
    matchRefGuest.update({
      guestInputX: -0.9,
      guestInputY: 0.35,
      guestActionSeq: 1,
      guestActionType: "DRIBBLE",
      updatedAt: pastTs(),
    })
  );
  await assertFails(matchRefGuest.update({ rivalScore: 5, updatedAt: pastTs() }));

  // Outsider cannot modify playing match
  await assertFails(matchRefOutsider.update({ guestInputX: 0.5, updatedAt: pastTs() }));

  // Host finishes match -> terminal lock prevents further edits
  await assertSucceeds(
    matchRefHost.update({
      status: "finished",
      phase: "FULL_TIME",
      winnerUid: HOST_UID,
      updatedAt: pastTs(),
    })
  );
  await assertFails(matchRefHost.update({ blueScore: 2, updatedAt: pastTs() }));
  await assertFails(matchRefGuest.update({ guestInputX: 0.0, updatedAt: pastTs() }));
});

test("host can cancel waiting room before join, but not after playing", async () => {
  const hostDb = dbFor(testEnv.authenticatedContext(HOST_UID));
  const guestDb = dbFor(testEnv.authenticatedContext(GUEST_UID));

  await assertSucceeds(hostDb.collection("online_matches").doc("ROOMW1").set(validOnlineMatch(HOST_UID, "ROOMW1")));
  await assertFails(guestDb.collection("online_matches").doc("ROOMW1").delete());
  await assertSucceeds(hostDb.collection("online_matches").doc("ROOMW1").delete());

  // Recreate, join, then delete must fail
  await assertSucceeds(hostDb.collection("online_matches").doc("ROOMW2").set(validOnlineMatch(HOST_UID, "ROOMW2")));
  await assertSucceeds(
    guestDb.collection("online_matches").doc("ROOMW2").update({
      guestUid: GUEST_UID,
      guestName: "BACHIRA",
      guestStrikerId: "BACHIRA",
      memberUids: [HOST_UID, GUEST_UID],
      status: "playing",
      updatedAt: pastTs(),
    })
  );
  await assertFails(hostDb.collection("online_matches").doc("ROOMW2").delete());
});

test("initial zero stats, ONLINE_2V2 creation, and guest forfeit transition succeed", async () => {
  const hostDb = dbFor(testEnv.authenticatedContext(HOST_UID));
  const guestDb = dbFor(testEnv.authenticatedContext(GUEST_UID));

  // Initial zero stats payload (matches OnlineMatchRepository.ensureUserStats)
  await assertSucceeds(
    hostDb.collection("users").doc(HOST_UID).set(
      validUserStats(HOST_UID, { wins: 0, losses: 0, goalsScored: 0, matchesPlayed: 0 })
    )
  );

  // Create ONLINE_2V2 room
  await assertSucceeds(
    hostDb.collection("online_matches").doc("PVP2V2").set(
      validOnlineMatch(HOST_UID, "PVP2V2", { mode: "ONLINE_2V2" })
    )
  );

  // Guest joins and forfeits -> host wins and match locks
  await assertSucceeds(
    guestDb.collection("online_matches").doc("PVP2V2").update({
      guestUid: GUEST_UID,
      guestName: "CHIGIRI",
      guestStrikerId: "CHIGIRI",
      memberUids: [HOST_UID, GUEST_UID],
      status: "playing",
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    guestDb.collection("online_matches").doc("PVP2V2").update({
      status: "finished",
      winnerUid: HOST_UID,
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    hostDb.collection("online_matches").doc("PVP2V2").update({
      blueScore: 1,
      updatedAt: pastTs(),
    })
  );
});
