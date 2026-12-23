const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sabith_1";
const ADMIN_EMAIL = "sabithvy10@gmail.com";
const USER_UID = "listener_ali_2";
const OTHER_UID = "listener_omar_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTrackPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    title: "Tala al-Badru Alayna",
    mediaType: "AUDIO",
    streamUrl: "https://archive.org/download/example/nasheed.mp3",
    accentIndex: 1,
    visibility: "catalog",
    createdByUid: uid,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPlaylistPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    name: "Morning Nasheeds",
    trackIds: ["track_1"],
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

test("Unauthenticated listeners can read catalog tracks with filter, but cannot write tracks or access playlists", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("tracks").doc("track_1").set(validTrackPayload(ADMIN_UID));
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauthDb.collection("tracks").where("visibility", "==", "catalog").get());
  await assertSucceeds(unauthDb.collection("tracks").doc("track_1").get());
  // Unfiltered list still denied
  await assertFails(unauthDb.collection("tracks").get());
  // Writes denied
  await assertFails(unauthDb.collection("tracks").doc("t1").set(validTrackPayload(ADMIN_UID)));
  await assertFails(unauthDb.collection("tracks").doc("track_1").update({ title: "Tampered", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(unauthDb.collection("tracks").doc("track_1").delete());
  // Playlists stay private
  await assertFails(unauthDb.collection("users").doc(USER_UID).collection("playlists").get());
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
});

test("Verified admin can create, update, and delete catalog tracks; unverified email spoofing fails", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  await assertSucceeds(adminDb.collection("tracks").doc("track_1").set(validTrackPayload(ADMIN_UID)));
  await assertSucceeds(
    adminDb.collection("tracks").doc("track_1").update({
      title: "Updated Nasheed",
      mediaType: "VIDEO",
      streamUrl: "https://archive.org/download/example/nasheed_hd.mp4",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject non-HTTPS streamUrl
  await assertFails(
    adminDb.collection("tracks").doc("track_http").set(
      validTrackPayload(ADMIN_UID, { streamUrl: "http://insecure.example.com/a.mp3" })
    )
  );
  // Reject future timestamp
  await assertFails(
    adminDb.collection("tracks").doc("track_future").set(
      validTrackPayload(ADMIN_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
  // Reject ghost field
  await assertFails(
    adminDb.collection("tracks").doc("track_ghost").set({
      ...validTrackPayload(ADMIN_UID),
      isVerified: true,
    })
  );
  // Reject unverified email spoofing
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("tracks").doc("track_spoof").set(validTrackPayload("spoof_uid")));

  // Second verified admin (mswalihkpm@gmail.com) can also create, update, and delete catalog tracks
  const secondAdminUid = "admin_swalih_2";
  const secondAdminEmail = "mswalihkpm@gmail.com";
  const secondAdminDb = testEnv.authenticatedContext(secondAdminUid, {
    email: secondAdminEmail,
    email_verified: true,
  }).firestore();
  await assertSucceeds(secondAdminDb.collection("tracks").doc("track_swalih").set(validTrackPayload(secondAdminUid)));
  await assertSucceeds(
    secondAdminDb.collection("tracks").doc("track_swalih").update({
      title: "Swalih Updated Nasheed",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(secondAdminDb.collection("tracks").doc("track_swalih").delete());

  // Unverified spoof of second admin must fail
  const spoofSecondDb = testEnv.authenticatedContext("spoof_uid_2", {
    email: secondAdminEmail,
    email_verified: false,
  }).firestore();
  await assertFails(spoofSecondDb.collection("tracks").doc("track_spoof_2").set(validTrackPayload("spoof_uid_2")));

  await assertSucceeds(adminDb.collection("tracks").doc("track_1").delete());
});

test("Regular signed-in user can read catalog with visibility filter but cannot modify tracks or run unfiltered list", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("tracks").doc("track_1").set(validTrackPayload(ADMIN_UID));
  });

  const userDb = testEnv.authenticatedContext(USER_UID, {
    email: "listener@example.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(userDb.collection("tracks").where("visibility", "==", "catalog").get());
  await assertSucceeds(userDb.collection("tracks").doc("track_1").get());
  await assertFails(userDb.collection("tracks").get());
  await assertFails(userDb.collection("tracks").doc("track_2").set(validTrackPayload(USER_UID)));
  await assertFails(userDb.collection("tracks").doc("track_1").update({ title: "Hijacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(userDb.collection("tracks").doc("track_1").delete());
});

test("Playlists are strictly private to their owner", async () => {
  const userDb = testEnv.authenticatedContext(USER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    userDb.collection("users").doc(USER_UID).collection("playlists").doc("pl_1").set(validPlaylistPayload())
  );
  await assertSucceeds(
    userDb.collection("users").doc(USER_UID).collection("playlists").doc("pl_1").update({
      name: "Ramadan Favorites",
      trackIds: ["track_1", "track_2"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    userDb.collection("users").doc(USER_UID).collection("playlists").get()
  );
  await assertFails(
    userDb.collection("users").doc(USER_UID).collection("playlists").doc("pl_1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(otherDb.collection("users").doc(USER_UID).collection("playlists").get());
  await assertFails(otherDb.collection("users").doc(USER_UID).collection("playlists").doc("pl_1").get());
  await assertFails(otherDb.collection("users").doc(USER_UID).collection("playlists").doc("pl_1").delete());
  await assertSucceeds(
    userDb.collection("users").doc(USER_UID).collection("playlists").doc("pl_1").delete()
  );
});
