const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const DATABASE_ID = "ai-studio-android-402f2524-bbc8-4c31-8bd0-af8ea298662d";
const PROJECT_ID = "gen-lang-client-0546835220";
const RULES = fs.readFileSync("firestore.rules", "utf8");

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: RULES,
      databaseId: DATABASE_ID,
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

function validProfile(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Terra Hero",
    coins: 500,
    gems: 40,
    highestStage: 1,
    endlessBestWave: 0,
    loginStreak: 1,
    lastClaimDate: "2026-12-25",
    musicEnabled: true,
    sfxEnabled: true,
    musicVolume: 0.7,
    sfxVolume: 0.85,
    createdAt: now,
    updatedAt: now,
  };
}

test("unauthenticated access denied across user documents", async () => {
  const db = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  await assertFails(db.doc("users/alice").get());
  await assertFails(db.doc("users/alice").set(validProfile("alice")));
  await assertFails(db.collection("users/alice/upgrades").get());
});

test("owner can create, read, and update profile while other users cannot", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);
  await assertSucceeds(aliceDb.doc("users/alice").set(validProfile("alice")));
  await assertSucceeds(aliceDb.doc("users/alice").get());
  await assertFails(bobDb.doc("users/alice").get());
  await assertFails(
    aliceDb.doc("users/alice").update({
      coins: 999,
      updatedAt: new Date(Date.now() - 500),
      hackedField: true,
    })
  );
  await assertSucceeds(
    aliceDb.doc("users/alice").update({
      coins: 750,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("owner can manage upgrades, missions, labWaves, and aiCreations with strict schema", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
  const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.doc("users/alice/upgrades/plant_prism_laser").set({
      userId: "alice",
      category: "plant",
      entityId: "prism_laser",
      level: 2,
      selectedVisualTier: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.doc("users/alice/upgrades/plant_invalid").set({
      userId: "alice",
      category: "plant",
      entityId: "prism_laser",
      level: 9,
      selectedVisualTier: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users/alice/upgrades").get());

  await assertSucceeds(
    aliceDb.doc("users/alice/missions/m_fly_1").set({
      userId: "alice",
      dayKey: "2026-12-25",
      missionType: "defeat_flying",
      title: "Ha 10 Zombie Bay",
      progress: 0,
      target: 10,
      rewardCoins: 200,
      rewardGems: 10,
      claimed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.doc("users/alice/labWaves/preset_1").set({
      userId: "alice",
      name: "Dot Bay Sieu Toc",
      mapId: "canyon",
      startingSun: 400,
      entries: [
        { zombieType: "balloon_raider", lane: 1, count: 4, delaySec: 2, speedMult: 1.2 },
      ],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.doc("users/alice/aiCreations/skin_1").set({
      userId: "alice",
      creationType: "skin",
      title: "Prism Vang 2K",
      prompt: "Golden crystal cartoon sunflower shooting cyan laser",
      imageSize: "2K",
      targetEntityId: "prism_laser",
      createdAt: now,
      updatedAt: now,
    })
  );
});
