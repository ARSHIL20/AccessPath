const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across all private and community collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("private_profile").doc("main").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("accessibility_preferences").doc("main").get()
  );
  await assertFails(unauthDb.collection("community_venues").get());
  await assertFails(unauthDb.collection("community_reviews").get());
  await assertFails(unauthDb.collection("barrier_reports").get());
});

test("Private profile and accessibility preferences enforce strict owner-only access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("private_profile")
      .doc("main")
      .set({
        userId: ALICE_UID,
        fullName: "Alice Rivera",
        email: "alice@example.org",
        phone: "+1 555 0100",
        location: "Prayagraj, India",
        bio: "Step-free transit advocate",
        avatarIndex: 1,
        preferredProfileId: "passport_wheelchair",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Cross-user read & write rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private_profile").doc("main").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("private_profile")
      .doc("main")
      .update({ fullName: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("private_profile")
      .doc("main")
      .update({ isAdmin: true, updatedAt: new Date(Date.now() - 500) })
  );

  // Preferences private isolation
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("accessibility_preferences")
      .doc("main")
      .set({
        userId: ALICE_UID,
        activeProfileId: "passport_wheelchair",
        essentialRequirements: ["step_free_entry"],
        preferredRequirements: ["accessible_lift"],
        familyModeEnabled: false,
        minimizeLocationCollection: true,
        shareProfileInReviews: false,
        hidePersonalChecklistNotes: true,
        preferredLanguage: "en",
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("accessibility_preferences")
      .doc("main")
      .get()
  );
});

test("Bookmarks and Visit Plans isolate user data and reject ID poisoning", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("place_1").set({
      userId: ALICE_UID,
      placeId: "place_1",
      createdAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );

  // Reject mismatched placeId or invalid chars in ID
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("place$bad").set({
      userId: ALICE_UID,
      placeId: "place$bad",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("visit_plans").doc("place_1").set({
      userId: ALICE_UID,
      placeId: "place_1",
      plannedDateLabel: "Sat 10:00 AM",
      notes: "Use North ramp entrance",
      checklistItems: ["Check lift status"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("visit_plans").doc("place_1").get()
  );
});

test("Community venues, reviews, and barrier reports validate authorship, bounds, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("community_venues").doc("venue_bad_ts").set({
      authorUid: ALICE_UID,
      name: "Future Venue",
      category: "Park",
      address: "100 Main St",
      neighborhood: "Civil Lines",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid venue create & author query
  await assertSucceeds(
    aliceDb.collection("community_venues").doc("venue_1").set({
      authorUid: ALICE_UID,
      name: "Sangam Riverside Walkway",
      category: "Park",
      address: "Sangam Road",
      neighborhood: "Prayagraj",
      description: "Level promenade path",
      openingHours: "6 AM - 8 PM",
      lat: 25.4358,
      lng: 81.8463,
      supportedTags: ["STEP_FREE"],
      amenityDetails: ["Level path"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("community_venues").where("authorUid", "==", ALICE_UID).get()
  );

  // Bob cannot delete Alice's venue
  await assertFails(bobDb.collection("community_venues").doc("venue_1").delete());

  // Valid review + helpful increment + reject author impersonation
  await assertFails(
    bobDb.collection("community_reviews").doc("rev_spoof").set({
      authorUid: ALICE_UID,
      placeId: "place_1",
      authorDisplayName: "Bob",
      authorRole: "Wheelchair User",
      stepFreeRating: 5,
      liftsRating: 5,
      washroomsRating: 4,
      seatingRating: 4,
      wayfindingRating: 5,
      comment: "Impersonated author UID",
      helpfulCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("community_reviews").doc("rev_1").set({
      authorUid: ALICE_UID,
      placeId: "place_1",
      authorDisplayName: "Alice R.",
      authorRole: "Wheelchair User",
      stepFreeRating: 5,
      liftsRating: 4,
      washroomsRating: 5,
      seatingRating: 4,
      wayfindingRating: 5,
      comment: "Level curb cut and wide entrance.",
      helpfulCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can increment helpfulCount by 1
  await assertSucceeds(
    bobDb.collection("community_reviews").doc("rev_1").update({
      helpfulCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Bob cannot jump helpfulCount by +50
  await assertFails(
    bobDb.collection("community_reviews").doc("rev_1").update({
      helpfulCount: 50,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Barrier report lifecycle & terminal lock on RESOLVED
  await assertSucceeds(
    aliceDb.collection("barrier_reports").doc("bar_1").set({
      authorUid: ALICE_UID,
      placeId: "place_1",
      stageId: "INTERNAL_MOVEMENT",
      title: "East elevator under maintenance",
      description: "Main north lift works normally.",
      severityName: "HIGH",
      statusName: "ACTIVE",
      confirmationsCount: 1,
      disputesCount: 0,
      expiresAtMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("barrier_reports").doc("bar_1").update({
      statusName: "RESOLVED",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Once RESOLVED, further updates must fail (terminal state lock)
  await assertFails(
    aliceDb.collection("barrier_reports").doc("bar_1").update({
      confirmationsCount: 2,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
