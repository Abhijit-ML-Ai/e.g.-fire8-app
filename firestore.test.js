const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_player_1";
const BOB_UID = "bob_player_2";
const STAFF_UID = "staff_mod_1";
const ADMIN_UID = "admin_owner_1";
const ADMIN_EMAIL = "fireandwin8@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function makeUserPayload(uid, email, role = "user") {
  const now = pastDate(5000);
  return {
    userId: uid,
    email,
    displayName: "Player Name",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    role,
    walletBalance: 0,
    winningBalance: 0,
    totalKills: 0,
    matchesPlayed: 0,
    totalEarnings: 0,
    banned: false,
    createdAt: now,
    updatedAt: now,
  };
}

function makeTournamentPayload(createdBy) {
  const now = pastDate(5000);
  return {
    title: "Bermuda Full Map Pro #101",
    mode: "FULL_MAP",
    mapName: "Bermuda",
    teamType: "SOLO",
    entryFee: 50,
    perKillReward: 25,
    commissionPercent: 20,
    winningPrize: 400,
    maxSlots: 48,
    joinedCount: 0,
    status: "UPCOMING",
    scheduledTimeText: "Today 8:30 PM",
    roomRevealed: false,
    rulesSummary: "No hacks, emulator prohibited.",
    createdBy,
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

test("Unauthenticated user cannot read or write protected collections (except single app_config/settings get)", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("tournaments").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(unauth.collection("app_config").doc("settings").get());
  await assertFails(unauth.collection("app_config").get());
  await assertFails(unauth.collection("admin_alerts").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "a@gmail.com"))
  );
});

test("User creation enforces zero balances, role=user, and PII isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@gmail.com",
    email_verified: true,
  }).firestore();

  // Valid player creation
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice@gmail.com"))
  );

  // Reject self-granted balance or admin role
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob@gmail.com"),
      walletBalance: 5000,
    })
  );
  await assertFails(
    bob.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "bob@gmail.com", "admin"))
  );

  // PII isolation: Bob cannot read Alice's user profile or list all users
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());

  // Alice can update her own IGN & FF UID, but cannot inflate walletBalance or role
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      inGameName: "SNIPER_ALICE",
      ffUid: "9988776655",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      walletBalance: 9999,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "staff",
      updatedAt: pastDate(1000),
    })
  );
});

test("Bootstrapped Admin & Email Spoofing protection", async () => {
  // Spoofed email (email_verified: false) must be rejected from admin actions
  const spoofedAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofedAdmin.collection("users").doc(ADMIN_UID).set(makeUserPayload(ADMIN_UID, ADMIN_EMAIL, "admin"))
  );
  await assertFails(
    spoofedAdmin.collection("tournaments").doc("tour_1").set(makeTournamentPayload(ADMIN_UID))
  );

  // Verified bootstrapped admin succeeds
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    realAdmin.collection("users").doc(ADMIN_UID).set(makeUserPayload(ADMIN_UID, ADMIN_EMAIL, "admin"))
  );
  await assertSucceeds(
    realAdmin.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    realAdmin.collection("tournaments").doc("tour_1").set(makeTournamentPayload(ADMIN_UID))
  );
});

test("Tournament join, protected room credentials, and staff manual kill settlement", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      walletBalance: 200,
    });
    await db.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "bob@gmail.com"));
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: pastDate(10000),
    });
    await db.collection("tournaments").doc("tour_cs").set({
      ...makeTournamentPayload(STAFF_UID),
      title: "Clash Squad 4v4 #22",
      mode: "CLASH_SQUAD",
      mapName: "Bermuda CS",
      teamType: "4V4",
      maxSlots: 8,
    });
    await db.collection("tournaments").doc("tour_cs").collection("room_credentials").doc("access").set({
      roomId: "88442211",
      roomPassword: "FIRE8",
      note: "Join 10 mins early",
      updatedBy: STAFF_UID,
      updatedAt: pastDate(4000),
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();

  // Before joining, Alice & Bob cannot read room credentials
  await assertFails(alice.collection("tournaments").doc("tour_cs").collection("room_credentials").doc("access").get());
  await assertFails(bob.collection("tournaments").doc("tour_cs").collection("room_credentials").doc("access").get());

  // Alice joins tour_cs (deducts walletBalance, increments matchesPlayed & joinedCount, creates registration)
  const now = pastDate(1000);
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      walletBalance: 150,
      winningBalance: 0,
      matchesPlayed: 1,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("tournaments").doc("tour_cs").collection("registrations").doc(ALICE_UID).set({
      tournamentId: "tour_cs",
      tournamentTitle: "Clash Squad 4v4 #22",
      mode: "CLASH_SQUAD",
      userId: ALICE_UID,
      inGameName: "FF_KING",
      ffUid: "1234567890",
      slotNumber: 1,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      joinedAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("tournaments").doc("tour_cs").update({
      joinedCount: 1,
      updatedAt: now,
    })
  );

  // Now Alice CAN read room credentials; Bob still CANNOT
  await assertSucceeds(alice.collection("tournaments").doc("tour_cs").collection("room_credentials").doc("access").get());
  await assertFails(bob.collection("tournaments").doc("tour_cs").collection("room_credentials").doc("access").get());

  // Alice can list her own registrations via collectionGroup; unfiltered collectionGroup fails
  await assertSucceeds(alice.collectionGroup("registrations").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collectionGroup("registrations").get());

  // Alice cannot modify her own kill count
  await assertFails(
    alice.collection("tournaments").doc("tour_cs").collection("registrations").doc(ALICE_UID).update({
      kills: 10,
      updatedAt: pastDate(500),
    })
  );

  // Staff CAN update manual kills (4 kills * 25 = 100 + 200 bonus = 300) and credit Alice's winningBalance
  await assertSucceeds(
    staff.collection("tournaments").doc("tour_cs").collection("registrations").doc(ALICE_UID).update({
      kills: 4,
      killReward: 100,
      placementBonus: 200,
      totalPayout: 300,
      settled: true,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    staff.collection("users").doc(ALICE_UID).update({
      winningBalance: 300,
      totalKills: 4,
      totalEarnings: 300,
      updatedAt: pastDate(500),
    })
  );

  // Staff cannot escalate own role or read/write /admins
  await assertFails(
    staff.collection("admins").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: STAFF_UID,
      createdAt: pastDate(500),
    })
  );
});

test("Transactions enforce owner query scoping and staff approval terminal locking", async () => {
  const now = pastDate(3000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: pastDate(10000),
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();

  // Alice creates a PENDING eSewa deposit
  await assertSucceeds(
    alice.collection("transactions").doc("tx_dep_1").set({
      userId: ALICE_UID,
      userEmail: "alice@gmail.com",
      inGameName: "FF_KING",
      ffUid: "1234567890",
      type: "DEPOSIT",
      amount: 250,
      status: "PENDING",
      esewaId: "9800000001",
      esewaName: "Alice Gamer",
      utrNumber: "ESW412345678",
      proofScreenshotBase64: "cGF5bWVudF9wcm9vZg==",
      note: "Deposit via eSewa Wallet",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-approve her deposit
  await assertFails(
    alice.collection("transactions").doc("tx_dep_1").set({
      userId: ALICE_UID,
      userEmail: "alice@gmail.com",
      inGameName: "FF_KING",
      ffUid: "1234567890",
      type: "DEPOSIT",
      amount: 250,
      status: "APPROVED",
      note: "Self approved",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query succeeds for Alice; unfiltered & cross-user fail
  await assertSucceeds(alice.collection("transactions").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collection("transactions").get());
  await assertFails(bob.collection("transactions").doc("tx_dep_1").get());

  // Staff approves deposit once; cannot modify again after APPROVED (terminal state lock)
  await assertSucceeds(
    staff.collection("transactions").doc("tx_dep_1").update({
      status: "APPROVED",
      processedBy: STAFF_UID,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    staff.collection("transactions").doc("tx_dep_1").update({
      status: "REJECTED",
      processedBy: STAFF_UID,
      updatedAt: pastDate(200),
    })
  );
});

test("AppConfig enforces admin-only writes and validates eSewa QR payload size", async () => {
  const now = pastDate(2000);
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const validConfig = {
    perKillReward: 25,
    commissionPercent: 20,
    minDeposit: 30,
    minWithdrawal: 200,
    upiId: "9812345678",
    upiDisplayName: "Fire8 Esports",
    esewaId: "9812345678",
    esewaAccountName: "Fire8 Esports",
    esewaQrBase64: "dGVzdF9xcg==",
    supportEmail: "",
    announcement: "Fire8 Live",
    fairPlayPolicy: "Fair play",
    roomRulesPolicy: "Room rules",
    commissionPolicy: "20% commission",
    walletPolicy: "eSewa wallet",
    refundPolicy: "Refund policy",
    privacyPolicy: "Privacy policy",
    updatedBy: ADMIN_UID,
    updatedAt: now,
  };

  await assertFails(alice.collection("app_config").doc("settings").set(validConfig));
  await assertSucceeds(realAdmin.collection("app_config").doc("settings").set(validConfig));
  await assertSucceeds(alice.collection("app_config").doc("settings").get());
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(unauth.collection("app_config").doc("settings").get());
  await assertFails(unauth.collection("app_config").doc("settings").set(validConfig));
  await assertFails(unauth.collection("app_config").get());
  await assertFails(
    realAdmin.collection("app_config").doc("settings").set({
      ...validConfig,
      esewaQrBase64: "x".repeat(350001),
    })
  );
});

test("Users can create Clash Squad rooms with auto-deducted coins, edit settings, and refund mistakes", async () => {
  const now = pastDate(2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      walletBalance: 100,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob@gmail.com"),
      walletBalance: 0,
      winningBalance: 0,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const validUserCs = {
    ...makeTournamentPayload(ALICE_UID),
    title: "Alice CS 4v4 Room",
    mode: "CLASH_SQUAD",
    mapName: "Bermuda",
    teamType: "4V4",
    entryFee: 50,
    maxSlots: 8,
    joinedCount: 1,
    commissionPercent: 20,
    createdByName: "FF_KING",
    creatorRole: "user",
    csRounds: 13,
    csDefaultCoin: 1500,
    csLimitedAmmo: false,
    csCharacterSkill: true,
    csGunAttributes: true,
    csFallDamage: true,
    csAirdrop: false,
    csAllGuns: true,
    csAllowedGuns: ["M1887", "MP40", "Desert Eagle", "Gloo Wall"],
    createdAt: now,
    updatedAt: now,
  };

  // User with 0 coins (Bob) CANNOT create CS room even with entryFee 0
  await assertFails(
    bob.collection("tournaments").doc("bob_cs_zero").set({
      ...validUserCs,
      createdBy: BOB_UID,
      entryFee: 0,
    })
  );

  // Alice has 100 coins so CANNOT create CS room with entryFee 0 or entryFee 200
  await assertFails(
    alice.collection("tournaments").doc("alice_cs_zero_fee").set({
      ...validUserCs,
      entryFee: 0,
    })
  );
  await assertFails(
    alice.collection("tournaments").doc("alice_cs_high_fee").set({
      ...validUserCs,
      entryFee: 200,
    })
  );

  // Creating CS room WITHOUT deducting coins from /users/{uid} MUST fail
  await assertFails(alice.collection("tournaments").doc("user_cs_nodeduct").set(validUserCs));

  // Atomic batch CS creation: deducts 50 coins (100 -> 50), increments matchesPlayed, creates tournament (joinedCount=1), Slot #1 registration, and ENTRY_FEE tx
  const createBatch = alice.batch();
  createBatch.update(alice.collection("users").doc(ALICE_UID), {
    walletBalance: 50,
    winningBalance: 0,
    matchesPlayed: 1,
    updatedAt: now,
  });
  createBatch.set(alice.collection("tournaments").doc("user_cs_1"), validUserCs);
  createBatch.set(alice.collection("tournaments").doc("user_cs_1").collection("registrations").doc(ALICE_UID), {
    tournamentId: "user_cs_1",
    tournamentTitle: "Alice CS 4v4 Room",
    mode: "CLASH_SQUAD",
    userId: ALICE_UID,
    inGameName: "FF_KING",
    ffUid: "1234567890",
    slotNumber: 1,
    entryPaid: 50,
    kills: 0,
    killReward: 0,
    placementBonus: 0,
    totalPayout: 0,
    settled: false,
    joinedAt: now,
    updatedAt: now,
  });
  createBatch.set(alice.collection("transactions").doc("tx_entry_user_cs_1"), {
    userId: ALICE_UID,
    userEmail: "alice@gmail.com",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "ENTRY_FEE",
    amount: 50,
    status: "COMPLETED",
    tournamentId: "user_cs_1",
    note: "Created & Joined CS Room Alice CS 4v4 Room (Slot #1)",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(createBatch.commit());

  // User cannot create FULL_MAP room or change commission from 20%
  await assertFails(
    alice.collection("tournaments").doc("user_fm_1").set({
      ...validUserCs,
      mode: "FULL_MAP",
    })
  );
  await assertFails(
    alice.collection("tournaments").doc("user_cs_bad").set({
      ...validUserCs,
      commissionPercent: 10,
    })
  );

  // Creator can publish room credentials for their own room
  await assertSucceeds(
    alice.collection("tournaments").doc("user_cs_1").collection("room_credentials").doc("access").set({
      roomId: "99112233",
      roomPassword: "CS20",
      note: "Join fast",
      updatedBy: ALICE_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Creator Alice can edit room settings (Manage Room Settings) on her UPCOMING CS room,
  // but CANNOT rename title or alter rulesSummary/notice (Admin/Staff only)
  await assertSucceeds(
    alice.collection("tournaments").doc("user_cs_1").update({
      csRounds: 15,
      csLimitedAmmo: true,
      csAllGuns: false,
      csAllowedGuns: ["M1887", "Desert Eagle"],
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    alice.collection("tournaments").doc("user_cs_1").update({
      title: "Alice Renamed Room",
      updatedAt: pastDate(850),
    })
  );
  await assertFails(
    alice.collection("tournaments").doc("user_cs_1").update({
      rulesSummary: "Hacked notice by user",
      updatedAt: pastDate(850),
    })
  );

  // Nobody can alter commissionPercent away from 20% on user-created CS rooms
  await assertFails(
    realAdmin.collection("tournaments").doc("user_cs_1").update({
      commissionPercent: 15,
      updatedAt: pastDate(800),
    })
  );

  // Creator Alice can atomically cancel her mistake room & self-refund her 50 coins (50 -> 100)
  const refundTime = pastDate(500);
  const refundBatch = alice.batch();
  refundBatch.update(alice.collection("tournaments").doc("user_cs_1").collection("registrations").doc(ALICE_UID), {
    settled: true,
    updatedAt: refundTime,
  });
  refundBatch.update(alice.collection("users").doc(ALICE_UID), {
    walletBalance: 100,
    lastRefundTourId: "user_cs_1",
    updatedAt: refundTime,
  });
  refundBatch.set(alice.collection("transactions").doc("tx_refund_user_cs_1"), {
    userId: ALICE_UID,
    userEmail: "alice@gmail.com",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "REFUND",
    amount: 50,
    status: "COMPLETED",
    tournamentId: "user_cs_1",
    note: "Cancelled CS Room Alice CS 4v4 (Refund)",
    createdAt: refundTime,
    updatedAt: refundTime,
  });
  refundBatch.update(alice.collection("tournaments").doc("user_cs_1"), {
    status: "CANCELLED",
    cancelledAt: refundTime,
    updatedAt: refundTime,
  });
  await assertSucceeds(refundBatch.commit());

  // Creator Alice can delete her CANCELLED room & subcollections when no other players joined
  await assertSucceeds(alice.collection("tournaments").doc("user_cs_1").collection("registrations").doc(ALICE_UID).delete());
  await assertSucceeds(alice.collection("tournaments").doc("user_cs_1").collection("room_credentials").doc("access").delete());
  await assertSucceeds(alice.collection("tournaments").doc("user_cs_1").delete());
});

test("Admin can add, change, and remove Staff Gmails via /staff_emails", async () => {
  const now = pastDate(2000);
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const helper1 = testEnv.authenticatedContext("helper_uid_1", { email: "helper1@gmail.com", email_verified: true }).firestore();
  const helper2 = testEnv.authenticatedContext("helper_uid_2", { email: "helper2@gmail.com", email_verified: true }).firestore();

  // Regular user cannot write staff_emails
  await assertFails(
    alice.collection("staff_emails").doc("helper1@gmail.com").set({
      email: "helper1@gmail.com",
      label: "Fake Staff",
      grantedBy: ALICE_UID,
      updatedAt: now,
    })
  );

  // Admin adds helper1@gmail.com
  await assertSucceeds(
    realAdmin.collection("staff_emails").doc("helper1@gmail.com").set({
      email: "helper1@gmail.com",
      label: "Host 1",
      grantedBy: ADMIN_UID,
      updatedAt: now,
    })
  );

  // helper1 can create their staff user profile and act as Staff (e.g. create Full Map)
  await assertSucceeds(
    helper1.collection("users").doc("helper_uid_1").set(makeUserPayload("helper_uid_1", "helper1@gmail.com", "staff"))
  );
  await assertSucceeds(
    helper1.collection("tournaments").doc("staff_fm_1").set(makeTournamentPayload("helper_uid_1"))
  );

  // Admin changes Staff Gmail from helper1@gmail.com to helper2@gmail.com
  await assertSucceeds(realAdmin.collection("staff_emails").doc("helper1@gmail.com").delete());
  await assertSucceeds(
    realAdmin.collection("staff_emails").doc("helper2@gmail.com").set({
      email: "helper2@gmail.com",
      label: "Host 1 Replaced",
      grantedBy: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Old helper1 is no longer whitelisted staff; helper2 now has staff access
  await assertFails(
    helper1.collection("tournaments").doc("staff_fm_2").set(makeTournamentPayload("helper_uid_1"))
  );
  await assertSucceeds(
    helper2.collection("tournaments").doc("staff_fm_3").set(makeTournamentPayload("helper_uid_2"))
  );
});

test("Staff can delete CANCELLED tournaments and players can upload winning screenshot proofs", async () => {
  const now = pastDate(4000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: now,
    });
    await db.collection("tournaments").doc("tour_upcoming").set({
      ...makeTournamentPayload(STAFF_UID),
      mode: "CLASH_SQUAD",
      teamType: "1V1",
      maxSlots: 2,
      status: "UPCOMING",
      roomRevealed: true,
      joinedCount: 1,
    });
    await db.collection("tournaments").doc("tour_cancelled").set({
      ...makeTournamentPayload(STAFF_UID),
      status: "CANCELLED",
      cancelledAt: now,
    });
    await db.collection("tournaments").doc("tour_cancelled").collection("room_credentials").doc("access").set({
      roomId: "11223344",
      roomPassword: "PASS",
      updatedBy: STAFF_UID,
      updatedAt: now,
    });
    await db.collection("tournaments").doc("tour_cancelled").collection("registrations").doc(ALICE_UID).set({
      tournamentId: "tour_cancelled",
      tournamentTitle: "Bermuda Full Map Pro #101",
      mode: "FULL_MAP",
      userId: ALICE_UID,
      inGameName: "FF_KING",
      ffUid: "1234567890",
      slotNumber: 1,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      joinedAt: now,
      updatedAt: now,
    });
    await db.collection("tournaments").doc("tour_upcoming").collection("registrations").doc(ALICE_UID).set({
      tournamentId: "tour_upcoming",
      tournamentTitle: "Clash Squad 1v1",
      mode: "CLASH_SQUAD",
      userId: ALICE_UID,
      inGameName: "FF_KING",
      ffUid: "1234567890",
      slotNumber: 1,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      joinedAt: now,
      updatedAt: now,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();

  // Joined player Alice can upload both Victory Scoreboard and Game History proof screenshots
  await assertSucceeds(
    alice.collection("tournaments").doc("tour_upcoming").collection("registrations").doc(ALICE_UID).update({
      winningScreenshotBase64: "Ym9veWFoX3Byb29m",
      historyScreenshotBase64: "aGlzdG9yeV9wcm9vZg==",
      screenshotNote: "Booyah Victory",
      screenshotSubmittedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Oversized screenshot (> 460KB) or altering settled/payout is rejected
  await assertFails(
    alice.collection("tournaments").doc("tour_upcoming").collection("registrations").doc(ALICE_UID).update({
      winningScreenshotBase64: "x".repeat(460001),
      screenshotSubmittedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    alice.collection("tournaments").doc("tour_upcoming").collection("registrations").doc(ALICE_UID).update({
      historyScreenshotBase64: "y".repeat(460001),
      screenshotSubmittedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    alice.collection("tournaments").doc("tour_upcoming").collection("registrations").doc(ALICE_UID).update({
      winningScreenshotBase64: "Ym9veWFo",
      totalPayout: 500,
      updatedAt: pastDate(1000),
    })
  );

  // Non-owner Bob cannot upload screenshot to Alice's registration
  await assertFails(
    bob.collection("tournaments").doc("tour_upcoming").collection("registrations").doc(ALICE_UID).update({
      winningScreenshotBase64: "ZmFrZQ==",
      updatedAt: pastDate(1000),
    })
  );

  // Staff CAN delete an UPCOMING tournament as well as CANCELLED tournament & subcollections
  await assertSucceeds(staff.collection("tournaments").doc("tour_upcoming").delete());
  await assertSucceeds(staff.collection("tournaments").doc("tour_cancelled").collection("registrations").doc(ALICE_UID).delete());
  await assertSucceeds(staff.collection("tournaments").doc("tour_cancelled").collection("room_credentials").doc("access").delete());
  await assertSucceeds(staff.collection("tournaments").doc("tour_cancelled").delete());
});

test("10-min CS timer auto-refunds unless player joins + ID/Pass shared, and Staff can ban & deduct penalty for fake proof", async () => {
  const elevenMinsAgo = pastDate(11 * 60 * 1000);
  const twoMinsAgo = pastDate(2 * 60 * 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: elevenMinsAgo,
    });
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      walletBalance: 50,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob@gmail.com"),
      walletBalance: 100,
    });
    // CS room older than 10m with opponent joined, WITHOUT roomRevealed -> timer expired
    await db.collection("tournaments").doc("cs_expired").set({
      ...makeTournamentPayload(ALICE_UID),
      mode: "CLASH_SQUAD",
      teamType: "1V1",
      entryFee: 50,
      maxSlots: 2,
      joinedCount: 2,
      roomRevealed: false,
      creatorRole: "user",
      createdAt: elevenMinsAgo,
      updatedAt: elevenMinsAgo,
    });
    // CS room older than 10m with opponent joined AND roomRevealed == true -> timer STOPPED
    await db.collection("tournaments").doc("cs_ready").set({
      ...makeTournamentPayload(ALICE_UID),
      mode: "CLASH_SQUAD",
      teamType: "1V1",
      entryFee: 50,
      maxSlots: 2,
      joinedCount: 2,
      roomRevealed: true,
      creatorRole: "user",
      createdAt: elevenMinsAgo,
      updatedAt: twoMinsAgo,
    });
    for (const tid of ["cs_expired", "cs_ready"]) {
      await db.collection("tournaments").doc(tid).collection("registrations").doc(ALICE_UID).set({
        tournamentId: tid,
        tournamentTitle: "Clash Squad 1v1",
        mode: "CLASH_SQUAD",
        userId: ALICE_UID,
        inGameName: "FF_KING",
        ffUid: "1234567890",
        slotNumber: 1,
        entryPaid: 50,
        kills: 0,
        killReward: 0,
        placementBonus: 0,
        totalPayout: 0,
        settled: false,
        joinedAt: elevenMinsAgo,
        updatedAt: elevenMinsAgo,
      });
      await db.collection("tournaments").doc(tid).collection("registrations").doc(BOB_UID).set({
        tournamentId: tid,
        tournamentTitle: "Clash Squad 1v1",
        mode: "CLASH_SQUAD",
        userId: BOB_UID,
        inGameName: "BOB_PRO",
        ffUid: "9988776655",
        slotNumber: 2,
        entryPaid: 50,
        kills: 0,
        killReward: 0,
        placementBonus: 0,
        totalPayout: 0,
        settled: false,
        joinedAt: elevenMinsAgo,
        updatedAt: elevenMinsAgo,
      });
    }
  });

  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();

  // Room with joinedCount >= 2 AND roomRevealed == true CANNOT be closed by users (timer stopped!)
  await assertFails(
    bob.collection("tournaments").doc("cs_ready").update({
      status: "CANCELLED",
      cancelledAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Room > 10m with !roomRevealed CAN be closed by participant Bob + atomic self-refund (100 -> 150)
  const closeTime = pastDate(500);
  const bobRefundBatch = bob.batch();
  bobRefundBatch.update(bob.collection("tournaments").doc("cs_expired").collection("registrations").doc(BOB_UID), {
    settled: true,
    updatedAt: closeTime,
  });
  bobRefundBatch.update(bob.collection("users").doc(BOB_UID), {
    walletBalance: 150,
    lastRefundTourId: "cs_expired",
    updatedAt: closeTime,
  });
  bobRefundBatch.set(bob.collection("transactions").doc("tx_bob_timeout"), {
    userId: BOB_UID,
    userEmail: "bob@gmail.com",
    inGameName: "BOB_PRO",
    ffUid: "9988776655",
    type: "REFUND",
    amount: 50,
    status: "COMPLETED",
    tournamentId: "cs_expired",
    note: "10-Min Timeout Auto-Close Refund",
    createdAt: closeTime,
    updatedAt: closeTime,
  });
  bobRefundBatch.update(bob.collection("tournaments").doc("cs_expired"), {
    status: "CANCELLED",
    cancelledAt: closeTime,
    updatedAt: closeTime,
  });
  await assertSucceeds(bobRefundBatch.commit());

  // Creator Alice can also claim her own refund on the now-CANCELLED expired room (50 -> 100)
  const aliceClaimBatch = alice.batch();
  aliceClaimBatch.update(alice.collection("tournaments").doc("cs_expired").collection("registrations").doc(ALICE_UID), {
    settled: true,
    updatedAt: pastDate(400),
  });
  aliceClaimBatch.update(alice.collection("users").doc(ALICE_UID), {
    walletBalance: 100,
    lastRefundTourId: "cs_expired",
    updatedAt: pastDate(400),
  });
  aliceClaimBatch.set(alice.collection("transactions").doc("tx_alice_timeout"), {
    userId: ALICE_UID,
    userEmail: "alice@gmail.com",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "REFUND",
    amount: 50,
    status: "COMPLETED",
    tournamentId: "cs_expired",
    note: "10-Min Timeout Auto-Close Refund",
    createdAt: pastDate(400),
    updatedAt: pastDate(400),
  });
  await assertSucceeds(aliceClaimBatch.commit());

  // Staff can ban a player and deduct a PENALTY amount from their wallet for fake screenshot proof
  const penaltyTime = pastDate(300);
  const penaltyBatch = staff.batch();
  penaltyBatch.update(staff.collection("users").doc(BOB_UID), {
    walletBalance: 100,
    banned: true,
    updatedAt: penaltyTime,
  });
  penaltyBatch.update(staff.collection("tournaments").doc("cs_ready").collection("registrations").doc(BOB_UID), {
    settled: true,
    screenshotNote: "FAKE PROOF BAN",
    updatedAt: penaltyTime,
  });
  penaltyBatch.set(staff.collection("transactions").doc("tx_bob_penalty"), {
    userId: BOB_UID,
    userEmail: "bob@gmail.com",
    inGameName: "BOB_PRO",
    ffUid: "9988776655",
    type: "PENALTY",
    amount: 50,
    status: "COMPLETED",
    tournamentId: "cs_ready",
    note: "Account Banned & Wallet Deducted: Fake winning screenshot",
    processedBy: STAFF_UID,
    createdAt: penaltyTime,
    updatedAt: penaltyTime,
  });
  await assertSucceeds(penaltyBatch.commit());
});

test("Users are blocked from creating FULL_MAP rooms and Staff can manage, cancel LIVE, and delete COMPLETED/empty rooms", async () => {
  const now = pastDate(3000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: now,
    });
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      walletBalance: 500,
    });
    await db.collection("tournaments").doc("staff_empty_fm").set({
      ...makeTournamentPayload(STAFF_UID),
      joinedCount: 0,
      status: "UPCOMING",
    });
    await db.collection("tournaments").doc("live_user_cs").set({
      ...makeTournamentPayload(ALICE_UID),
      mode: "CLASH_SQUAD",
      teamType: "2V2",
      maxSlots: 4,
      joinedCount: 2,
      commissionPercent: 20,
      creatorRole: "user",
      status: "LIVE",
    });
    await db.collection("tournaments").doc("completed_cs").set({
      ...makeTournamentPayload(STAFF_UID),
      mode: "CLASH_SQUAD",
      teamType: "1V1",
      maxSlots: 2,
      joinedCount: 2,
      status: "COMPLETED",
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();

  // User CANNOT create FULL_MAP even with coins
  const userFullMapBatch = alice.batch();
  userFullMapBatch.update(alice.collection("users").doc(ALICE_UID), {
    walletBalance: 450,
    matchesPlayed: 1,
    updatedAt: pastDate(1000),
  });
  userFullMapBatch.set(alice.collection("tournaments").doc("alice_fm_bad"), {
    ...makeTournamentPayload(ALICE_UID),
    mode: "FULL_MAP",
    joinedCount: 1,
    creatorRole: "user",
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  await assertFails(userFullMapBatch.commit());

  // Staff CAN edit everything on a LIVE user CS room (while keeping mode=CLASH_SQUAD and commissionPercent=20)
  await assertSucceeds(
    staff.collection("tournaments").doc("live_user_cs").update({
      title: "Managed CS 2v2",
      csRounds: 15,
      csDefaultCoin: 3000,
      csLimitedAmmo: true,
      updatedAt: pastDate(500),
    })
  );

  // Staff CANNOT change a user CS room's commissionPercent away from 20 or switch mode to FULL_MAP
  await assertFails(
    staff.collection("tournaments").doc("live_user_cs").update({
      commissionPercent: 10,
      updatedAt: pastDate(400),
    })
  );

  // Staff CAN cancel a LIVE room
  await assertSucceeds(
    staff.collection("tournaments").doc("live_user_cs").update({
      status: "CANCELLED",
      cancelledAt: pastDate(300),
      updatedAt: pastDate(300),
    })
  );

  // Staff CAN delete an empty (joinedCount == 0) room and a COMPLETED room
  await assertSucceeds(staff.collection("tournaments").doc("staff_empty_fm").delete());
  await assertSucceeds(staff.collection("tournaments").doc("completed_cs").delete());
});

test("User CS auto-LIVE on public ID/Pass, unanimous WON+LOST auto-payout in either order, and two-sided WON dispute", async () => {
  const t0 = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      winningBalance: 0,
      totalEarnings: 0,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob@gmail.com"),
      winningBalance: 0,
      totalEarnings: 0,
    });
    for (const id of ["cs_order1", "cs_order2", "cs_dispute"]) {
      await db.collection("tournaments").doc(id).set({
        ...makeTournamentPayload(ALICE_UID),
        mode: "CLASH_SQUAD",
        teamType: "1V1",
        entryFee: 50,
        commissionPercent: 20,
        winningPrize: 90,
        maxSlots: 2,
        joinedCount: 2,
        status: id === "cs_order1" ? "UPCOMING" : "LIVE",
        roomRevealed: id !== "cs_order1",
        creatorRole: "user",
        createdAt: t0,
        updatedAt: t0,
      });
      await db.collection("tournaments").doc(id).collection("registrations").doc(ALICE_UID).set({
        tournamentId: id,
        tournamentTitle: "Clash Squad 1v1",
        mode: "CLASH_SQUAD",
        userId: ALICE_UID,
        inGameName: "FF_KING",
        ffUid: "1234567890",
        slotNumber: 1,
        entryPaid: 50,
        kills: 0,
        killReward: 0,
        placementBonus: 0,
        totalPayout: 0,
        settled: false,
        joinedAt: t0,
        updatedAt: t0,
      });
      await db.collection("tournaments").doc(id).collection("registrations").doc(BOB_UID).set({
        tournamentId: id,
        tournamentTitle: "Clash Squad 1v1",
        mode: "CLASH_SQUAD",
        userId: BOB_UID,
        inGameName: "BOB_PRO",
        ffUid: "9988776655",
        slotNumber: 2,
        entryPaid: 50,
        kills: 0,
        killReward: 0,
        placementBonus: 0,
        totalPayout: 0,
        settled: false,
        joinedAt: t0,
        updatedAt: t0,
      });
    }
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();

  // 1. User CS creator CANNOT flip status to LIVE while roomRevealed == false
  await assertFails(
    alice.collection("tournaments").doc("cs_order1").update({
      roomRevealed: false,
      status: "LIVE",
      updatedAt: pastDate(4000),
    })
  );

  // User CS creator publishing ID & Password (roomRevealed: true) atomically transitions status to LIVE
  const pubBatch = alice.batch();
  pubBatch.set(alice.collection("tournaments").doc("cs_order1").collection("room_credentials").doc("access"), {
    roomId: "998877",
    roomPassword: "pass",
    note: "Join now",
    updatedBy: ALICE_UID,
    updatedAt: pastDate(4000),
  });
  pubBatch.update(alice.collection("tournaments").doc("cs_order1"), {
    roomRevealed: true,
    status: "LIVE",
    updatedAt: pastDate(4000),
  });
  await assertSucceeds(pubBatch.commit());

  // 2. Anti-cheat: Alice CANNOT self-pay winningBalance without Bob submitting LOST
  const cheatBatch = alice.batch();
  cheatBatch.update(alice.collection("tournaments").doc("cs_order1").collection("registrations").doc(ALICE_UID), {
    matchResultClaim: "WON",
    winningScreenshotBase64: "dmljdG9yeQ==",
    historyScreenshotBase64: "aGlzdG9yeQ==",
    placementBonus: 90,
    totalPayout: 90,
    settled: true,
    updatedAt: pastDate(3500),
  });
  cheatBatch.update(alice.collection("users").doc(ALICE_UID), {
    winningBalance: 90,
    totalEarnings: 90,
    lastWinTourId: "cs_order1",
    updatedAt: pastDate(3500),
  });
  cheatBatch.update(alice.collection("tournaments").doc("cs_order1"), {
    status: "COMPLETED",
    winnerUserId: ALICE_UID,
    loserUserId: BOB_UID,
    resultDisputed: false,
    updatedAt: pastDate(3500),
  });
  await assertFails(cheatBatch.commit());

  // 3. Order 1: Alice submits WON + 2 proofs first, then Bob clicks I Lost -> auto-payout to Alice & COMPLETED
  const aliceWonBatch = alice.batch();
  aliceWonBatch.update(alice.collection("tournaments").doc("cs_order1").collection("registrations").doc(ALICE_UID), {
    matchResultClaim: "WON",
    winningScreenshotBase64: "dmljdG9yeQ==",
    historyScreenshotBase64: "aGlzdG9yeQ==",
    screenshotNote: "GG 4-1",
    screenshotSubmittedAt: pastDate(3000),
    updatedAt: pastDate(3000),
  });
  aliceWonBatch.update(alice.collection("tournaments").doc("cs_order1"), {
    winnerUserId: ALICE_UID,
    updatedAt: pastDate(3000),
  });
  await assertSucceeds(aliceWonBatch.commit());

  const bobLostSettle = bob.batch();
  bobLostSettle.update(bob.collection("tournaments").doc("cs_order1").collection("registrations").doc(BOB_UID), {
    matchResultClaim: "LOST",
    settled: true,
    screenshotNote: "I Lost",
    screenshotSubmittedAt: pastDate(2500),
    updatedAt: pastDate(2500),
  });
  bobLostSettle.update(bob.collection("tournaments").doc("cs_order1").collection("registrations").doc(ALICE_UID), {
    placementBonus: 90,
    totalPayout: 90,
    settled: true,
    updatedAt: pastDate(2500),
  });
  bobLostSettle.update(bob.collection("users").doc(ALICE_UID), {
    winningBalance: 90,
    totalEarnings: 90,
    lastWinTourId: "cs_order1",
    updatedAt: pastDate(2500),
  });
  bobLostSettle.update(bob.collection("tournaments").doc("cs_order1"), {
    status: "COMPLETED",
    winnerUserId: ALICE_UID,
    loserUserId: BOB_UID,
    resultDisputed: false,
    updatedAt: pastDate(2500),
  });
  bobLostSettle.set(bob.collection("completed_matches").doc("cs_order1"), {
    title: "Clash Squad 1v1",
    mode: "CLASH_SQUAD",
    mapName: "Bermuda",
    teamType: "1V1",
    entryFee: 50,
    winningPrize: 90,
    totalDistributed: 90,
    joinedCount: 2,
    winnerUserId: ALICE_UID,
    winnerName: "FF_KING",
    loserUserId: BOB_UID,
    winnersSummary: "Winner: FF_KING (₹90)",
    participantIds: [BOB_UID, ALICE_UID],
    completedAt: pastDate(2500),
  });
  bobLostSettle.set(bob.collection("transactions").doc("tx_auto_win_order1"), {
    userId: ALICE_UID,
    userEmail: "alice@gmail.com",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "WINNING",
    amount: 90,
    status: "COMPLETED",
    tournamentId: "cs_order1",
    note: "Auto-Payout Winner Prize",
    createdAt: pastDate(2500),
    updatedAt: pastDate(2500),
  });
  await assertSucceeds(bobLostSettle.commit());

  // 4. Order 2: Bob submits LOST first, then Alice submits WON + 2 proofs -> auto-payout to Alice (+90 -> 180) & COMPLETED
  const bobLostFirst = bob.batch();
  bobLostFirst.update(bob.collection("tournaments").doc("cs_order2").collection("registrations").doc(BOB_UID), {
    matchResultClaim: "LOST",
    settled: true,
    screenshotNote: "I Lost",
    screenshotSubmittedAt: pastDate(2000),
    updatedAt: pastDate(2000),
  });
  bobLostFirst.update(bob.collection("tournaments").doc("cs_order2"), {
    loserUserId: BOB_UID,
    updatedAt: pastDate(2000),
  });
  await assertSucceeds(bobLostFirst.commit());

  const aliceWonSettle = alice.batch();
  aliceWonSettle.update(alice.collection("tournaments").doc("cs_order2").collection("registrations").doc(ALICE_UID), {
    matchResultClaim: "WON",
    winningScreenshotBase64: "dmljdG9yeTI=",
    historyScreenshotBase64: "aGlzdG9yeTI=",
    screenshotNote: "Won cleanly",
    screenshotSubmittedAt: pastDate(1500),
    placementBonus: 90,
    totalPayout: 90,
    settled: true,
    updatedAt: pastDate(1500),
  });
  aliceWonSettle.update(alice.collection("users").doc(ALICE_UID), {
    winningBalance: 180,
    totalEarnings: 180,
    lastWinTourId: "cs_order2",
    updatedAt: pastDate(1500),
  });
  aliceWonSettle.update(alice.collection("tournaments").doc("cs_order2"), {
    status: "COMPLETED",
    winnerUserId: ALICE_UID,
    loserUserId: BOB_UID,
    resultDisputed: false,
    updatedAt: pastDate(1500),
  });
  aliceWonSettle.set(alice.collection("transactions").doc("tx_auto_win_order2"), {
    userId: ALICE_UID,
    userEmail: "alice@gmail.com",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "WINNING",
    amount: 90,
    status: "COMPLETED",
    tournamentId: "cs_order2",
    note: "Auto-Payout Winner Prize",
    createdAt: pastDate(1500),
    updatedAt: pastDate(1500),
  });
  await assertSucceeds(aliceWonSettle.commit());

  // 5. Dispute: Alice claims WON, then Bob also claims WON -> flagged resultDisputed = true, stays LIVE
  const aliceDispute = alice.batch();
  aliceDispute.update(alice.collection("tournaments").doc("cs_dispute").collection("registrations").doc(ALICE_UID), {
    matchResultClaim: "WON",
    winningScreenshotBase64: "dmljdG9yeTM=",
    historyScreenshotBase64: "aGlzdG9yeTM=",
    screenshotNote: "Alice won",
    screenshotSubmittedAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  aliceDispute.update(alice.collection("tournaments").doc("cs_dispute"), {
    winnerUserId: ALICE_UID,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(aliceDispute.commit());

  const bobDispute = bob.batch();
  bobDispute.update(bob.collection("tournaments").doc("cs_dispute").collection("registrations").doc(BOB_UID), {
    matchResultClaim: "WON",
    winningScreenshotBase64: "ZmFrZV93aW4=",
    historyScreenshotBase64: "ZmFrZV9oaXN0",
    screenshotNote: "Bob claims win",
    screenshotSubmittedAt: pastDate(800),
    updatedAt: pastDate(800),
  });
  bobDispute.update(bob.collection("tournaments").doc("cs_dispute"), {
    resultDisputed: true,
    updatedAt: pastDate(800),
  });
  await assertSucceeds(bobDispute.commit());

  // 6. After auto-payout, participant Bob can delete COMPLETED custom room + registrations + room_credentials in a single batch
  const cleanupOrder1 = bob.batch();
  cleanupOrder1.delete(bob.collection("tournaments").doc("cs_order1").collection("registrations").doc(ALICE_UID));
  cleanupOrder1.delete(bob.collection("tournaments").doc("cs_order1").collection("registrations").doc(BOB_UID));
  cleanupOrder1.delete(bob.collection("tournaments").doc("cs_order1").collection("room_credentials").doc("access"));
  cleanupOrder1.delete(bob.collection("tournaments").doc("cs_order1"));
  await assertSucceeds(cleanupOrder1.commit());

  // Disputed (unsettled) room CANNOT be deleted by a participant
  await assertFails(bob.collection("tournaments").doc("cs_dispute").delete());
});

test("Blind I-Lost FieldValue.increment auto-payout works without reading winner /users doc, plus 2-strike temp/perm ban & Remove Ban", async () => {
  const t0 = pastDate(10000);
  const path = require("node:path");
  const rutDir = path.dirname(path.dirname(require.resolve("@firebase/rules-unit-testing")));
  const firebase = require(path.join(rutDir, "node_modules/firebase/compat/app")).default;
  require(path.join(rutDir, "node_modules/firebase/compat/firestore"));
  const { FieldValue } = firebase.firestore;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: t0,
    });
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      winningBalance: 20,
      totalEarnings: 20,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob@gmail.com"),
      walletBalance: 100,
    });
    await db.collection("tournaments").doc("cs_blind").set({
      ...makeTournamentPayload(ALICE_UID),
      mode: "CLASH_SQUAD",
      teamType: "1V1",
      entryFee: 50,
      commissionPercent: 20,
      winningPrize: 90,
      maxSlots: 2,
      joinedCount: 2,
      status: "LIVE",
      roomRevealed: true,
      winnerUserId: ALICE_UID,
      creatorRole: "user",
      createdAt: t0,
      updatedAt: t0,
    });
    await db.collection("tournaments").doc("cs_blind").collection("registrations").doc(ALICE_UID).set({
      tournamentId: "cs_blind",
      tournamentTitle: "CS 1v1 Blind",
      mode: "CLASH_SQUAD",
      userId: ALICE_UID,
      inGameName: "FF_KING",
      ffUid: "1234567890",
      slotNumber: 1,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      matchResultClaim: "WON",
      winningScreenshotBase64: "dmljdG9yeQ==",
      historyScreenshotBase64: "aGlzdG9yeQ==",
      joinedAt: t0,
      updatedAt: t0,
    });
    await db.collection("tournaments").doc("cs_blind").collection("registrations").doc(BOB_UID).set({
      tournamentId: "cs_blind",
      tournamentTitle: "CS 1v1 Blind",
      mode: "CLASH_SQUAD",
      userId: BOB_UID,
      inGameName: "BOB_PRO",
      ffUid: "9988776655",
      slotNumber: 2,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      joinedAt: t0,
      updatedAt: t0,
    });
  });

  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();

  // Bob CANNOT read Alice's /users doc directly, yet Bob CAN execute I-Lost auto-payout via FieldValue.increment(90)
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  const now = pastDate(1000);
  const blindLossBatch = bob.batch();
  blindLossBatch.update(bob.collection("tournaments").doc("cs_blind").collection("registrations").doc(BOB_UID), {
    matchResultClaim: "LOST",
    settled: true,
    screenshotNote: "Player confirmed I Lost the Match",
    screenshotSubmittedAt: now,
    updatedAt: now,
  });
  blindLossBatch.update(bob.collection("tournaments").doc("cs_blind").collection("registrations").doc(ALICE_UID), {
    placementBonus: 90,
    totalPayout: 90,
    settled: true,
    updatedAt: now,
  });
  blindLossBatch.update(bob.collection("users").doc(ALICE_UID), {
    winningBalance: FieldValue.increment(90),
    totalEarnings: FieldValue.increment(90),
    lastWinTourId: "cs_blind",
    updatedAt: now,
  });
  blindLossBatch.update(bob.collection("tournaments").doc("cs_blind"), {
    status: "COMPLETED",
    winnerUserId: ALICE_UID,
    loserUserId: BOB_UID,
    resultDisputed: false,
    updatedAt: now,
  });
  blindLossBatch.set(bob.collection("transactions").doc("tx_blind_win"), {
    userId: ALICE_UID,
    userEmail: "",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "WINNING",
    amount: 90,
    status: "COMPLETED",
    tournamentId: "cs_blind",
    note: "Auto-Payout Winner Prize",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(blindLossBatch.commit());

  // 2-Strike progressive ban tests:
  // Strike 1: Staff issues 24h TEMPORARY ban
  const futureBanUntil = new Date(Date.now() + 24 * 60 * 60 * 1000);
  await assertSucceeds(
    staff.collection("users").doc(BOB_UID).update({
      walletBalance: 50,
      banned: true,
      banStrikes: 1,
      banType: "TEMPORARY",
      banUntil: futureBanUntil,
      banReason: "1st fake win claim",
      updatedAt: pastDate(500),
    })
  );

  // While temp ban is active (banUntil in future), Bob CANNOT self-unlock or edit profile
  await assertFails(
    bob.collection("users").doc(BOB_UID).update({
      banned: false,
      banType: "",
      banUntil: null,
      banReason: "",
      updatedAt: pastDate(200),
    })
  );

  // Simulate expired banUntil in past -> Bob CAN auto-unlock expired temp ban (while banStrikes stays 1)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).update({
      banUntil: pastDate(60000),
    });
  });
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).update({
      banned: false,
      banType: "",
      banUntil: null,
      banReason: "",
      updatedAt: pastDate(100),
    })
  );

  // Strike 2: Staff issues PERMANENT ban (banStrikes: 2)
  await assertSucceeds(
    staff.collection("users").doc(BOB_UID).update({
      banned: true,
      banStrikes: 2,
      banType: "PERMANENT",
      banUntil: null,
      banReason: "2nd fake win claim",
      updatedAt: pastDate(50),
    })
  );

  // Bob CANNOT self-unlock a PERMANENT ban
  await assertFails(
    bob.collection("users").doc(BOB_UID).update({
      banned: false,
      banType: "",
      banUntil: null,
      banReason: "",
      updatedAt: pastDate(10),
    })
  );

  // Staff CAN Remove Ban (unban) cleanly
  await assertSucceeds(
    staff.collection("users").doc(BOB_UID).update({
      banned: false,
      banStrikes: 0,
      banType: "",
      banUntil: null,
      banReason: "",
      updatedAt: pastDate(5),
    })
  );
});

test("Mixed-case bootstrap admin, Full Map self-claim rejection, pre-join reveal gate, two-phase 10m timer, and completed_matches archive", async () => {
  const fifteenMinsAgo = pastDate(15 * 60 * 1000);
  const twoMinsAgo = pastDate(2 * 60 * 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      walletBalance: 500,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob@gmail.com"),
      walletBalance: 500,
    });
    // Full Map room (Staff-only verification; players cannot submit WON/LOST)
    await db.collection("tournaments").doc("fm_manual").set({
      ...makeTournamentPayload(ADMIN_UID),
      mode: "FULL_MAP",
      status: "LIVE",
      roomRevealed: true,
      joinedCount: 2,
      createdAt: fifteenMinsAgo,
      updatedAt: twoMinsAgo,
    });
    await db.collection("tournaments").doc("fm_manual").collection("registrations").doc(ALICE_UID).set({
      tournamentId: "fm_manual",
      tournamentTitle: "Bermuda Full Map Pro #101",
      mode: "FULL_MAP",
      userId: ALICE_UID,
      inGameName: "FF_KING",
      ffUid: "1234567890",
      slotNumber: 1,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      joinedAt: fifteenMinsAgo,
      updatedAt: fifteenMinsAgo,
    });

    // User CS room waiting for joiner (joinedCount == 1)
    await db.collection("tournaments").doc("cs_wait_join").set({
      ...makeTournamentPayload(ALICE_UID),
      mode: "CLASH_SQUAD",
      teamType: "1V1",
      entryFee: 50,
      commissionPercent: 20,
      winningPrize: 90,
      maxSlots: 2,
      joinedCount: 1,
      roomRevealed: false,
      creatorRole: "user",
      createdAt: twoMinsAgo,
      updatedAt: twoMinsAgo,
    });
    await db.collection("tournaments").doc("cs_wait_join").collection("registrations").doc(ALICE_UID).set({
      tournamentId: "cs_wait_join",
      tournamentTitle: "Clash Squad 1v1",
      mode: "CLASH_SQUAD",
      userId: ALICE_UID,
      inGameName: "FF_KING",
      ffUid: "1234567890",
      slotNumber: 1,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      joinedAt: twoMinsAgo,
      updatedAt: twoMinsAgo,
    });

    // User CS room created 15m ago, BUT opponent joined 2m ago -> Phase 2 timer NOT expired yet
    await db.collection("tournaments").doc("cs_phase2_fresh").set({
      ...makeTournamentPayload(ALICE_UID),
      mode: "CLASH_SQUAD",
      teamType: "1V1",
      entryFee: 50,
      commissionPercent: 20,
      winningPrize: 90,
      maxSlots: 2,
      joinedCount: 2,
      roomRevealed: false,
      creatorRole: "user",
      opponentJoinedAt: twoMinsAgo,
      createdAt: fifteenMinsAgo,
      updatedAt: twoMinsAgo,
    });
    await db.collection("tournaments").doc("cs_phase2_fresh").collection("registrations").doc(BOB_UID).set({
      tournamentId: "cs_phase2_fresh",
      tournamentTitle: "Clash Squad 1v1",
      mode: "CLASH_SQUAD",
      userId: BOB_UID,
      inGameName: "BOB_PRO",
      ffUid: "9988776655",
      slotNumber: 2,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      joinedAt: twoMinsAgo,
      updatedAt: twoMinsAgo,
    });

    // User CS ready for atomic COMPLETED + completed_matches archive
    await db.collection("tournaments").doc("cs_archive_test").set({
      ...makeTournamentPayload(ALICE_UID),
      mode: "CLASH_SQUAD",
      teamType: "1V1",
      entryFee: 50,
      commissionPercent: 20,
      winningPrize: 90,
      maxSlots: 2,
      joinedCount: 2,
      status: "LIVE",
      roomRevealed: true,
      loserUserId: BOB_UID,
      creatorRole: "user",
      createdAt: fifteenMinsAgo,
      updatedAt: twoMinsAgo,
    });
    await db.collection("tournaments").doc("cs_archive_test").collection("registrations").doc(ALICE_UID).set({
      tournamentId: "cs_archive_test",
      tournamentTitle: "Clash Squad 1v1",
      mode: "CLASH_SQUAD",
      userId: ALICE_UID,
      inGameName: "FF_KING",
      ffUid: "1234567890",
      slotNumber: 1,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      joinedAt: fifteenMinsAgo,
      updatedAt: fifteenMinsAgo,
    });
    await db.collection("tournaments").doc("cs_archive_test").collection("registrations").doc(BOB_UID).set({
      tournamentId: "cs_archive_test",
      tournamentTitle: "Clash Squad 1v1",
      mode: "CLASH_SQUAD",
      userId: BOB_UID,
      inGameName: "BOB_PRO",
      ffUid: "9988776655",
      slotNumber: 2,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      matchResultClaim: "LOST",
      settled: true,
      joinedAt: fifteenMinsAgo,
      updatedAt: twoMinsAgo,
    });
  });

  // 1. Mixed-case bootstrapped admin Gmail works seamlessly
  const mixedCaseAdmin = testEnv.authenticatedContext("mixed_admin_uid", {
    email: "AbhijeetGaming804@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    mixedCaseAdmin.collection("users").doc("mixed_admin_uid").set({
      ...makeUserPayload("mixed_admin_uid", "AbhijeetGaming804@gmail.com", "admin"),
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(mixedCaseAdmin.collection("users").get());

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();

  // 2. Full Map REJECTS self WON/LOST claim updates
  await assertFails(
    alice.collection("tournaments").doc("fm_manual").collection("registrations").doc(ALICE_UID).update({
      matchResultClaim: "WON",
      winningScreenshotBase64: "dmljdG9yeQ==",
      historyScreenshotBase64: "aGlzdG9yeQ==",
      updatedAt: pastDate(500),
    })
  );

  // 3. Host CANNOT publish roomRevealed: true before opponent joins (joinedCount == 1)
  await assertFails(
    alice.collection("tournaments").doc("cs_wait_join").update({
      roomRevealed: true,
      status: "LIVE",
      updatedAt: pastDate(500),
    })
  );

  // Opponent Bob joins slot 2 and stamps opponentJoinedAt -> succeeds, then Alice CAN publish roomRevealed: true
  const joinBatch = bob.batch();
  joinBatch.update(bob.collection("users").doc(BOB_UID), {
    walletBalance: 450,
    matchesPlayed: 1,
    updatedAt: pastDate(400),
  });
  joinBatch.set(bob.collection("tournaments").doc("cs_wait_join").collection("registrations").doc(BOB_UID), {
    tournamentId: "cs_wait_join",
    tournamentTitle: "Clash Squad 1v1",
    mode: "CLASH_SQUAD",
    userId: BOB_UID,
    inGameName: "BOB_PRO",
    ffUid: "9988776655",
    slotNumber: 2,
    entryPaid: 50,
    kills: 0,
    killReward: 0,
    placementBonus: 0,
    totalPayout: 0,
    settled: false,
    joinedAt: pastDate(400),
    updatedAt: pastDate(400),
  });
  joinBatch.update(bob.collection("tournaments").doc("cs_wait_join"), {
    joinedCount: 2,
    opponentJoinedAt: pastDate(400),
    updatedAt: pastDate(400),
  });
  await assertSucceeds(joinBatch.commit());

  await assertSucceeds(
    alice.collection("tournaments").doc("cs_wait_join").update({
      roomRevealed: true,
      status: "LIVE",
      updatedAt: pastDate(300),
    })
  );

  // 4. Phase 2 timer with fresh opponentJoinedAt (2m ago) CANNOT be auto-cancelled even though createdAt was 15m ago
  await assertFails(
    bob.collection("tournaments").doc("cs_phase2_fresh").update({
      status: "CANCELLED",
      cancelledAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // 5. Participant atomic COMPLETED settlement CAN write completed_matches archive; non-participant fraud write FAILS
  await assertFails(
    bob.collection("completed_matches").doc("fake_archive").set({
      title: "Fake Match",
      mode: "CLASH_SQUAD",
      mapName: "Bermuda",
      teamType: "1V1",
      entryFee: 50,
      winningPrize: 90,
      totalDistributed: 90,
      joinedCount: 2,
      winnerUserId: BOB_UID,
      winnerName: "BOB_PRO",
      loserUserId: ALICE_UID,
      winnersSummary: "Fake",
      participantIds: [ALICE_UID, BOB_UID],
      completedAt: pastDate(100),
    })
  );

  const settleArchiveBatch = alice.batch();
  settleArchiveBatch.update(alice.collection("tournaments").doc("cs_archive_test").collection("registrations").doc(ALICE_UID), {
    matchResultClaim: "WON",
    winningScreenshotBase64: "dmljdG9yeQ==",
    historyScreenshotBase64: "aGlzdG9yeQ==",
    screenshotNote: "Win",
    screenshotSubmittedAt: pastDate(100),
    placementBonus: 90,
    totalPayout: 90,
    settled: true,
    updatedAt: pastDate(100),
  });
  settleArchiveBatch.update(alice.collection("users").doc(ALICE_UID), {
    winningBalance: 90,
    totalEarnings: 90,
    lastWinTourId: "cs_archive_test",
    updatedAt: pastDate(100),
  });
  settleArchiveBatch.update(alice.collection("tournaments").doc("cs_archive_test"), {
    status: "COMPLETED",
    winnerUserId: ALICE_UID,
    loserUserId: BOB_UID,
    resultDisputed: false,
    updatedAt: pastDate(100),
  });
  settleArchiveBatch.set(alice.collection("completed_matches").doc("cs_archive_test"), {
    title: "Clash Squad 1v1",
    mode: "CLASH_SQUAD",
    mapName: "Bermuda",
    teamType: "1V1",
    entryFee: 50,
    winningPrize: 90,
    totalDistributed: 90,
    joinedCount: 2,
    winnerUserId: ALICE_UID,
    winnerName: "FF_KING",
    loserUserId: BOB_UID,
    winnersSummary: "Winner: FF_KING (₹90)",
    participantIds: [ALICE_UID, BOB_UID],
    playerPaid: { [ALICE_UID]: 50, [BOB_UID]: 50 },
    playerPayouts: { [ALICE_UID]: 90, [BOB_UID]: 0 },
    completedAt: pastDate(100),
  });
  settleArchiveBatch.set(alice.collection("transactions").doc("tx_win_archive"), {
    userId: ALICE_UID,
    userEmail: "alice@gmail.com",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "WINNING",
    amount: 90,
    status: "COMPLETED",
    tournamentId: "cs_archive_test",
    note: "Auto-Payout Winner Prize",
    createdAt: pastDate(100),
    updatedAt: pastDate(100),
  });
  await assertSucceeds(settleArchiveBatch.commit());

  // Privacy enforcement on completed_matches & registrations:
  // - Bob CANNOT list all completed_matches or read another match where he is not a participant
  // - Bob CAN query completed_matches scoped to participantIds array-contains BOB_UID
  // - Non-participant Charlie CANNOT read cs_archive_test or tour_upcoming registrations
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("completed_matches").doc("other_users_match").set({
      title: "Private Match",
      mode: "CLASH_SQUAD",
      mapName: "Bermuda",
      teamType: "1V1",
      entryFee: 100,
      winningPrize: 180,
      totalDistributed: 180,
      joinedCount: 2,
      winnerUserId: "charlie_uid",
      winnerName: "CHARLIE",
      loserUserId: "dave_uid",
      winnersSummary: "Winner: CHARLIE (₹180)",
      participantIds: ["charlie_uid", "dave_uid"],
      completedAt: pastDate(100),
    });
  });
  const charlie = testEnv.authenticatedContext("charlie_uid", { email: "charlie@gmail.com", email_verified: true }).firestore();
  await assertFails(bob.collection("completed_matches").get());
  await assertFails(bob.collection("completed_matches").doc("other_users_match").get());
  await assertSucceeds(bob.collection("completed_matches").where("participantIds", "array-contains", BOB_UID).get());
  await assertFails(charlie.collection("tournaments").doc("cs_archive_test").collection("registrations").get());
  await assertSucceeds(mixedCaseAdmin.collection("completed_matches").get());
});

test("Full eSewa Deposit & Withdrawal lifecycle (submit, approve, reject & refund, banned check)", async () => {
  const now = pastDate(3000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      winningBalance: 500,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob@gmail.com"),
      winningBalance: 500,
      banned: true,
      banType: "TEMPORARY",
      banUntil: new Date(Date.now() + 3600000),
      banStrikes: 1,
    });
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: pastDate(10000),
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  // 0. Deposit WITHOUT compulsory payment proof screenshot MUST fail
  await assertFails(
    alice.collection("transactions").doc("dep_no_proof").set({
      userId: ALICE_UID,
      userEmail: "alice@gmail.com",
      inGameName: "FF_KING",
      ffUid: "1234567890",
      type: "DEPOSIT",
      amount: 100,
      status: "PENDING",
      utrNumber: "ESW998877",
      note: "eSewa QR Deposit • Ref ESW998877",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 1. Alice submits deposit WITH compulsory payment proof screenshot
  await assertSucceeds(
    alice.collection("transactions").doc("dep_1").set({
      userId: ALICE_UID,
      userEmail: "alice@gmail.com",
      inGameName: "FF_KING",
      ffUid: "1234567890",
      type: "DEPOSIT",
      amount: 100,
      status: "PENDING",
      utrNumber: "ESW998877",
      proofScreenshotBase64: "cGF5bWVudF9wcm9vZl8x",
      note: "eSewa QR Deposit • Ref ESW998877",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Staff approves deposit atomically (credits Alice walletBalance + marks APPROVED)
  const approveDepBatch = staff.batch();
  approveDepBatch.update(staff.collection("users").doc(ALICE_UID), {
    walletBalance: 100,
    updatedAt: pastDate(2000),
  });
  approveDepBatch.update(staff.collection("transactions").doc("dep_1"), {
    status: "APPROVED",
    processedBy: STAFF_UID,
    note: "Deposit Approved by Staff",
    updatedAt: pastDate(2000),
  });
  await assertSucceeds(approveDepBatch.commit());

  // 3. Alice submits second deposit, Admin rejects it
  await assertSucceeds(
    alice.collection("transactions").doc("dep_2").set({
      userId: ALICE_UID,
      userEmail: "alice@gmail.com",
      inGameName: "FF_KING",
      ffUid: "1234567890",
      type: "DEPOSIT",
      amount: 50,
      status: "PENDING",
      utrNumber: "FAKE000",
      proofScreenshotBase64: "cGF5bWVudF9wcm9vZl8y",
      note: "eSewa QR Deposit • Ref FAKE000",
      createdAt: pastDate(1800),
      updatedAt: pastDate(1800),
    })
  );
  await assertSucceeds(
    admin.collection("transactions").doc("dep_2").update({
      status: "REJECTED",
      processedBy: ADMIN_UID,
      note: "Invalid Ref",
      updatedAt: pastDate(1500),
    })
  );

  // 4. Alice submits WITHDRAWAL atomically (deducts winningBalance & creates PENDING tx)
  const withdrawBatch = alice.batch();
  withdrawBatch.update(alice.collection("users").doc(ALICE_UID), {
    winningBalance: 300,
    updatedAt: pastDate(1200),
  });
  withdrawBatch.set(alice.collection("transactions").doc("wd_1"), {
    userId: ALICE_UID,
    userEmail: "alice@gmail.com",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "WITHDRAWAL",
    amount: 200,
    status: "PENDING",
    esewaId: "9801122334",
    esewaName: "Alice Gamer",
    note: "eSewa Withdrawal to Alice Gamer (9801122334)",
    createdAt: pastDate(1200),
    updatedAt: pastDate(1200),
  });
  await assertSucceeds(withdrawBatch.commit());

  // 5. Banned user Bob CANNOT submit withdrawal
  const bannedWithdrawBatch = bob.batch();
  bannedWithdrawBatch.update(bob.collection("users").doc(BOB_UID), {
    winningBalance: 300,
    updatedAt: pastDate(1000),
  });
  bannedWithdrawBatch.set(bob.collection("transactions").doc("wd_banned"), {
    userId: BOB_UID,
    userEmail: "bob@gmail.com",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "WITHDRAWAL",
    amount: 200,
    status: "PENDING",
    esewaId: "9801122335",
    esewaName: "Bob",
    note: "eSewa Withdrawal to Bob (9801122335)",
    createdAt: pastDate(1000),
    updatedAt: pastDate(1000),
  });
  await assertFails(bannedWithdrawBatch.commit());

  // 6. Staff approves Alice's withdrawal with payoutRef (utrNumber)
  await assertSucceeds(
    staff.collection("transactions").doc("wd_1").update({
      status: "APPROVED",
      processedBy: STAFF_UID,
      utrNumber: "PAYOUT_9911",
      note: "Paid to eSewa Alice Gamer (9801122334) • Ref PAYOUT_9911",
      updatedAt: pastDate(800),
    })
  );

  // 7. Alice submits second withdrawal, Admin rejects & refunds winningBalance
  const withdrawBatch2 = alice.batch();
  withdrawBatch2.update(alice.collection("users").doc(ALICE_UID), {
    winningBalance: 100,
    updatedAt: pastDate(600),
  });
  withdrawBatch2.set(alice.collection("transactions").doc("wd_2"), {
    userId: ALICE_UID,
    userEmail: "alice@gmail.com",
    inGameName: "FF_KING",
    ffUid: "1234567890",
    type: "WITHDRAWAL",
    amount: 200,
    status: "PENDING",
    esewaId: "9801122334",
    esewaName: "Alice Gamer",
    note: "eSewa Withdrawal to Alice Gamer (9801122334)",
    createdAt: pastDate(600),
    updatedAt: pastDate(600),
  });
  await assertSucceeds(withdrawBatch2.commit());

  const rejectWithdrawBatch = admin.batch();
  rejectWithdrawBatch.update(admin.collection("users").doc(ALICE_UID), {
    winningBalance: 300,
    updatedAt: pastDate(400),
  });
  rejectWithdrawBatch.update(admin.collection("transactions").doc("wd_2"), {
    status: "REJECTED",
    processedBy: ADMIN_UID,
    note: "Wrong eSewa Name",
    updatedAt: pastDate(400),
  });
  await assertSucceeds(rejectWithdrawBatch.commit());
});

test("Full Map join allows adding exactly 1 slotSheet entry (random slot -> IGN) without overwriting existing slots", async () => {
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const createdAt = pastDate(5000);
  await admin.collection("tournaments").doc("fm_sheet_1").set({
    ...makeTournamentPayload(ADMIN_UID),
    mode: "FULL_MAP",
    maxSlots: 48,
    joinedCount: 0,
    perKillReward: 25,
    slotSheet: {},
    createdAt,
    updatedAt: createdAt,
  });

  // Alice joins random slot #17
  await assertSucceeds(
    alice.collection("tournaments").doc("fm_sheet_1").update({
      joinedCount: 1,
      slotSheet: { "17": "ALICE_FF" },
      updatedAt: pastDate(3000),
    })
  );

  // Bob CANNOT overwrite Alice's slot #17
  await assertFails(
    bob.collection("tournaments").doc("fm_sheet_1").update({
      joinedCount: 2,
      slotSheet: { "17": "HIJACKED_IGN" },
      updatedAt: pastDate(2000),
    })
  );

  // Bob CANNOT delete Alice's slot #17 and add two others
  await assertFails(
    bob.collection("tournaments").doc("fm_sheet_1").update({
      joinedCount: 2,
      slotSheet: { "3": "BOB_FF", "48": "EXTRA_FF" },
      updatedAt: pastDate(2000),
    })
  );

  // Bob CAN add his own single random slot #48 while preserving #17
  await assertSucceeds(
    bob.collection("tournaments").doc("fm_sheet_1").update({
      joinedCount: 2,
      slotSheet: { "17": "ALICE_FF", "48": "BOB_FF" },
      updatedAt: pastDate(1500),
    })
  );
});

test("Agreement signature update, Referral code creation & atomic bonus redemption, and User Disputes lifecycle", async () => {
  const path = require("node:path");
  const rutDir = path.dirname(path.dirname(require.resolve("@firebase/rules-unit-testing")));
  const firebase = require(path.join(rutDir, "node_modules/firebase/compat/app")).default;
  require(path.join(rutDir, "node_modules/firebase/compat/firestore"));
  const { FieldValue } = firebase.firestore;

  const t0 = pastDate(5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: t0,
    });
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      walletBalance: 20,
    });
    await db.collection("users").doc(BOB_UID).set({
      ...makeUserPayload(BOB_UID, "bob@gmail.com"),
      walletBalance: 5,
    });
    await db.collection("app_config").doc("settings").set({
      perKillReward: 25,
      commissionPercent: 20,
      minDeposit: 30,
      minWithdrawal: 200,
      referralBonus: 15,
      upiId: "9812345678",
      upiDisplayName: "Fire8",
      supportEmail: "",
      announcement: "Live",
      fairPlayPolicy: "Fair",
      roomRulesPolicy: "Rules",
      commissionPolicy: "Comm",
      walletPolicy: "Wallet",
      refundPolicy: "Refund",
      privacyPolicy: "Privacy",
      updatedBy: ADMIN_UID,
      updatedAt: t0,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();

  // 1. Agreement signature: owner can save, cross-user denied
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      agreementAccepted: true,
      agreementVersion: "1.1",
      agreementSignatureType: "TYPED",
      agreementSignatureName: "Alice Gamer",
      agreementSignatureData: "Alice Gamer",
      agreementAcceptedAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      agreementAccepted: false,
      agreementVersion: "1.1",
      agreementSignatureType: "TYPED",
      agreementSignatureName: "Evil Bob",
      agreementSignatureData: "Evil Bob",
      agreementAcceptedAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  // 2. Referral code lookup: owner registers code; non-staff cannot list all codes
  const aliceCode = "F8-ALICE1";
  const claimBatch = alice.batch();
  claimBatch.set(alice.collection("referral_codes").doc(aliceCode), {
    code: aliceCode,
    ownerUid: ALICE_UID,
    ownerName: "FF_KING",
    createdAt: pastDate(1800),
  });
  claimBatch.update(alice.collection("users").doc(ALICE_UID), {
    referralCode: aliceCode,
    updatedAt: pastDate(1800),
  });
  await assertSucceeds(claimBatch.commit());
  await assertSucceeds(bob.collection("referral_codes").doc(aliceCode).get());
  await assertFails(bob.collection("referral_codes").get());

  // Self-referral fails
  const selfBatch = alice.batch();
  selfBatch.set(alice.collection("referrals").doc(ALICE_UID), {
    referrerUid: ALICE_UID,
    referrerCode: aliceCode,
    referredUid: ALICE_UID,
    referredName: "FF_KING",
    bonusAmount: 15,
    status: "CREDITED",
    createdAt: pastDate(1200),
  });
  await assertFails(selfBatch.commit());

  // Wrong bonus amount fails (config referralBonus is 15)
  const wrongBonusBatch = bob.batch();
  wrongBonusBatch.set(bob.collection("referrals").doc(BOB_UID), {
    referrerUid: ALICE_UID,
    referrerCode: aliceCode,
    referredUid: BOB_UID,
    referredName: "BOB_PRO",
    bonusAmount: 100,
    status: "CREDITED",
    createdAt: pastDate(1200),
  });
  await assertFails(wrongBonusBatch.commit());

  // Valid atomic referral redemption credits both Bob (5 -> 20) and Alice (20 -> 35)
  const now = pastDate(1000);
  const refBatch = bob.batch();
  refBatch.set(bob.collection("referrals").doc(BOB_UID), {
    referrerUid: ALICE_UID,
    referrerCode: aliceCode,
    referredUid: BOB_UID,
    referredName: "BOB_PRO",
    bonusAmount: 15,
    status: "CREDITED",
    createdAt: now,
  });
  refBatch.update(bob.collection("users").doc(BOB_UID), {
    walletBalance: 20,
    referredByUid: ALICE_UID,
    referredByCode: aliceCode,
    referralEarnings: 15,
    updatedAt: now,
  });
  refBatch.update(bob.collection("users").doc(ALICE_UID), {
    walletBalance: FieldValue.increment(15),
    referralCount: FieldValue.increment(1),
    referralEarnings: FieldValue.increment(15),
    updatedAt: now,
  });
  refBatch.set(bob.collection("transactions").doc("tx_ref_bob"), {
    userId: BOB_UID,
    userEmail: "bob@gmail.com",
    inGameName: "BOB_PRO",
    ffUid: "1234567890",
    type: "REFERRAL_BONUS",
    amount: 15,
    status: "COMPLETED",
    note: "Referral Bonus from F8-ALICE1",
    createdAt: now,
    updatedAt: now,
  });
  refBatch.set(bob.collection("transactions").doc("tx_ref_alice"), {
    userId: ALICE_UID,
    userEmail: "",
    inGameName: "FF_KING",
    ffUid: "",
    type: "REFERRAL_BONUS",
    amount: 15,
    status: "COMPLETED",
    note: "Friend BOB_PRO joined using F8-ALICE1",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(refBatch.commit());

  // Referrer Alice can list her referrals; Bob cannot list all referrals without scoping
  await assertSucceeds(alice.collection("referrals").where("referrerUid", "==", ALICE_UID).get());
  await assertFails(bob.collection("referrals").get());

  // Double redemption fails
  await assertFails(
    bob.collection("referrals").doc(BOB_UID).set({
      referrerUid: ALICE_UID,
      referrerCode: aliceCode,
      referredUid: BOB_UID,
      referredName: "BOB_PRO",
      bonusAmount: 15,
      status: "CREDITED",
      createdAt: pastDate(500),
    })
  );

  // 3. User Disputes & Support Tickets
  const disputePayload = {
    userId: BOB_UID,
    userEmail: "bob@gmail.com",
    inGameName: "BOB_PRO",
    ffUid: "1234567890",
    tournamentId: "",
    tournamentTitle: "",
    category: "WALLET_DEPOSIT",
    subject: "Deposit missing",
    description: "Paid Rs 100 via eSewa 2 hours ago.",
    proofScreenshotBase64: "",
    status: "OPEN",
    adminResponse: "",
    resolvedBy: "",
    createdAt: pastDate(900),
    updatedAt: pastDate(900),
  };
  await assertSucceeds(bob.collection("disputes").doc("disp_1").set(disputePayload));
  // Non-owner Alice cannot read Bob's dispute or list all disputes
  await assertFails(alice.collection("disputes").doc("disp_1").get());
  await assertFails(alice.collection("disputes").get());
  // Owner can query own disputes
  await assertSucceeds(bob.collection("disputes").where("userId", "==", BOB_UID).get());
  // Non-staff cannot update dispute status
  await assertFails(
    bob.collection("disputes").doc("disp_1").update({
      status: "RESOLVED",
      adminResponse: "Self resolved",
      resolvedBy: BOB_UID,
      updatedAt: pastDate(400),
    })
  );
  // Staff CAN list and resolve dispute, CANNOT delete dispute (Admin-only)
  await assertSucceeds(staff.collection("disputes").get());
  await assertSucceeds(
    staff.collection("disputes").doc("disp_1").update({
      ...disputePayload,
      status: "RESOLVED",
      adminResponse: "Verified and credited.",
      resolvedBy: STAFF_UID,
      updatedAt: pastDate(400),
    })
  );
  await assertFails(staff.collection("disputes").doc("disp_1").delete());

  // Admin CAN delete dispute ticket
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(admin.collection("disputes").doc("disp_1").delete());
});

test("Admin-only staff action alerts allow Staff create but block non-Admin reads, updates, and deletes", async () => {
  const now = pastDate(1500);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: now,
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const validAlert = {
    txId: "tx_dep_99",
    action: "APPROVED",
    txType: "DEPOSIT",
    amount: 500,
    playerName: "FF_KING",
    playerEmail: "alice@gmail.com",
    staffUid: STAFF_UID,
    staffName: "Mod One",
    staffEmail: "staff@gmail.com",
    note: "Verified eSewa proof",
    readByAdmin: false,
    createdAt: now,
  };

  // Regular player cannot create alerts
  await assertFails(alice.collection("admin_alerts").doc("alert_bad").set({ ...validAlert, staffUid: ALICE_UID }));

  // Staff cannot spoof another staffUid or pre-mark readByAdmin = true
  await assertFails(staff.collection("admin_alerts").doc("alert_spoof").set({ ...validAlert, staffUid: ADMIN_UID }));
  await assertFails(staff.collection("admin_alerts").doc("alert_read").set({ ...validAlert, readByAdmin: true }));

  // Staff CAN create valid unread alert
  await assertSucceeds(staff.collection("admin_alerts").doc("alert_1").set(validAlert));

  // Regular player and Staff CANNOT read, list, update, or delete admin_alerts
  await assertFails(alice.collection("admin_alerts").doc("alert_1").get());
  await assertFails(alice.collection("admin_alerts").get());
  await assertFails(staff.collection("admin_alerts").doc("alert_1").get());
  await assertFails(staff.collection("admin_alerts").get());
  await assertFails(staff.collection("admin_alerts").doc("alert_1").update({ readByAdmin: true }));
  await assertFails(staff.collection("admin_alerts").doc("alert_1").delete());

  // Admin CAN list, read, mark read, and delete
  await assertSucceeds(admin.collection("admin_alerts").doc("alert_1").get());
  await assertSucceeds(admin.collection("admin_alerts").get());
  await assertSucceeds(admin.collection("admin_alerts").doc("alert_1").update({ readByAdmin: true }));
  await assertSucceeds(admin.collection("admin_alerts").doc("alert_1").delete());
});

test("Admin and Staff updates succeed cleanly across users, tournaments, registrations, and transactions", async () => {
  const now = pastDate(2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: now,
    });
    await db.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com"),
      walletBalance: 100,
      winningBalance: 50,
    });
    await db.collection("tournaments").doc("tour_admin_test").set(makeTournamentPayload(STAFF_UID));
    await db.collection("tournaments").doc("tour_admin_test").collection("registrations").doc(ALICE_UID).set({
      tournamentId: "tour_admin_test",
      tournamentTitle: "Bermuda Full Map Pro #101",
      mode: "FULL_MAP",
      userId: ALICE_UID,
      inGameName: "FF_KING",
      ffUid: "1234567890",
      slotNumber: 1,
      entryPaid: 50,
      kills: 0,
      killReward: 0,
      placementBonus: 0,
      totalPayout: 0,
      settled: false,
      joinedAt: now,
      updatedAt: now,
    });
    await db.collection("transactions").doc("tx_admin_dep").set({
      userId: ALICE_UID,
      userEmail: "alice@gmail.com",
      inGameName: "FF_KING",
      ffUid: "1234567890",
      type: "DEPOSIT",
      amount: 300,
      status: "PENDING",
      proofScreenshotBase64: "cHJvb2Y=",
      note: "Deposit request",
      createdAt: now,
      updatedAt: now,
    });
  });

  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();

  // Admin can adjust user wallet, toggle ban, change role, update tournament, and settle registration
  await assertSucceeds(admin.collection("users").doc(ALICE_UID).update({
    walletBalance: 400,
    winningBalance: 150,
    updatedAt: pastDate(500),
  }));
  await assertSucceeds(admin.collection("users").doc(ALICE_UID).update({
    banned: true,
    banType: "PERMANENT",
    banUntil: null,
    banStrikes: 2,
    banReason: "Admin test ban",
    updatedAt: pastDate(400),
  }));
  await assertSucceeds(admin.collection("users").doc(ALICE_UID).update({
    banned: false,
    banType: "",
    banUntil: null,
    banStrikes: 0,
    banReason: "",
    role: "staff",
    updatedAt: pastDate(300),
  }));
  await assertSucceeds(admin.collection("tournaments").doc("tour_admin_test").update({
    status: "LIVE",
    roomRevealed: true,
    updatedAt: pastDate(300),
  }));
  await assertSucceeds(admin.collection("tournaments").doc("tour_admin_test").collection("registrations").doc(ALICE_UID).update({
    kills: 5,
    killReward: 125,
    placementBonus: 100,
    totalPayout: 225,
    settled: true,
    updatedAt: pastDate(300),
  }));

  // Staff can approve deposit transaction, adjust player wallet/ban, and list users/transactions
  await assertSucceeds(staff.collection("users").get());
  await assertSucceeds(staff.collection("transactions").get());
  await assertSucceeds(staff.collection("transactions").doc("tx_admin_dep").update({
    status: "APPROVED",
    processedBy: STAFF_UID,
    note: "Deposit Approved by Staff",
    updatedAt: pastDate(200),
  }));
  await assertSucceeds(staff.collection("users").doc(ALICE_UID).update({
    walletBalance: 700,
    updatedAt: pastDate(200),
  }));
});

test("ai_employees is strictly Admin-only with schema validation", async () => {
  const now = pastDate(2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff").doc(STAFF_UID).set({
      userId: STAFF_UID,
      email: "staff@gmail.com",
      grantedBy: ADMIN_UID,
      createdAt: now,
    });
  });

  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const staff = testEnv.authenticatedContext(STAFF_UID, { email: "staff@gmail.com", email_verified: true }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();

  const validEmployee = {
    name: "Growth Hawk",
    roleTitle: "Retention & Growth Lead",
    specialty: "GROWTH",
    instructions: "Audit daily match volume and suggest prize tweaks to boost retention.",
    lastReport: "",
    status: "ACTIVE",
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Non-admin user and staff cannot create or read AI employees
  await assertFails(alice.collection("ai_employees").doc("emp_1").set(validEmployee));
  await assertFails(staff.collection("ai_employees").doc("emp_1").set(validEmployee));

  // Admin can create valid AI employee
  await assertSucceeds(admin.collection("ai_employees").doc("emp_1").set(validEmployee));

  // Admin rejected for invalid specialty or forged createdBy
  await assertFails(admin.collection("ai_employees").doc("emp_bad").set({
    ...validEmployee,
    specialty: "UNKNOWN",
  }));
  await assertFails(admin.collection("ai_employees").doc("emp_bad2").set({
    ...validEmployee,
    createdBy: ALICE_UID,
  }));

  // Non-admin and staff cannot read/list/update/delete
  await assertFails(alice.collection("ai_employees").doc("emp_1").get());
  await assertFails(staff.collection("ai_employees").get());
  await assertFails(staff.collection("ai_employees").doc("emp_1").update({
    status: "PAUSED",
    updatedAt: pastDate(1000),
  }));
  await assertFails(staff.collection("ai_employees").doc("emp_1").delete());

  // Admin can read, list, update report/status (preserving createdBy/createdAt), and delete
  await assertSucceeds(admin.collection("ai_employees").doc("emp_1").get());
  await assertSucceeds(admin.collection("ai_employees").get());
  await assertSucceeds(admin.collection("ai_employees").doc("emp_1").update({
    lastReport: "Suggested ₹5 referral bonus spike on weekend CS lobbies.",
    status: "PAUSED",
    monthlySalary: 4500,
    totalPaid: 4500,
    lastPaidMonth: "2027-01",
    lastPaidAt: pastDate(1000),
    updatedAt: pastDate(1000),
  }));
  await assertFails(admin.collection("ai_employees").doc("emp_1").update({
    createdBy: STAFF_UID,
    updatedAt: pastDate(500),
  }));
  await assertSucceeds(admin.collection("ai_employees").doc("emp_1").delete());

  // ai_ceo_payroll is strictly Admin-only and locked to docId 'ceo'
  const validPayroll = {
    ceoMonthlySalary: 15000,
    totalCeoPaid: 15000,
    lastCeoPaidMonth: "2027-01",
    lastCeoPaidAt: now,
    dailyBriefingEnabled: true,
    lastBriefingDate: "2027-01-01",
    lastBriefingText: "आजको नाफा राम्रो छ।",
    preferredLanguage: "ne",
    updatedBy: ADMIN_UID,
    updatedAt: now,
  };
  await assertFails(alice.collection("ai_ceo_payroll").doc("ceo").set(validPayroll));
  await assertFails(staff.collection("ai_ceo_payroll").doc("ceo").set(validPayroll));
  await assertFails(admin.collection("ai_ceo_payroll").doc("other").set(validPayroll));
  await assertSucceeds(admin.collection("ai_ceo_payroll").doc("ceo").set(validPayroll));
  await assertFails(alice.collection("ai_ceo_payroll").doc("ceo").get());
  await assertFails(staff.collection("ai_ceo_payroll").get());
  await assertSucceeds(admin.collection("ai_ceo_payroll").doc("ceo").get());
});


