const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const FARMER_UID = "farmer_101";
const BUYER_UID = "buyer_202";
const OTHER_UID = "other_303";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validProfilePayload(uid, overrides = {}) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    displayName: "Ravi Kumar",
    role: "FARMER",
    farmOrBusinessName: "Sunlit Valley Farm",
    location: "Kadapa",
    bio: "Direct organic vegetables harvested daily.",
    verifiedFarmer: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validListingPayload(farmerId = FARMER_UID, overrides = {}) {
  const ts = pastDate(10000);
  return {
    farmerId,
    farmerName: "Ravi Kumar",
    farmName: "Sunlit Valley Farm",
    location: "Kadapa",
    title: "Organic Heirloom Tomatoes",
    category: "VEGETABLES",
    description: "Sun-ripened red heirloom tomatoes picked at sunrise.",
    pricePerUnit: 2.5,
    marketRetailPrice: 4.5,
    unit: "kg",
    availableQty: 120,
    minOrderQty: 5,
    harvestDate: "Picked Today",
    organic: true,
    status: "ACTIVE",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validOrderPayload(listingId = "listing_1", overrides = {}) {
  const ts = pastDate(5000);
  return {
    listingId,
    listingTitle: "Organic Heirloom Tomatoes",
    category: "VEGETABLES",
    farmerId: FARMER_UID,
    farmerName: "Ravi Kumar",
    farmName: "Sunlit Valley Farm",
    buyerId: BUYER_UID,
    buyerName: "Elena Kitchen",
    participantUids: [BUYER_UID, FARMER_UID],
    quantity: 10,
    unit: "kg",
    unitPrice: 2.5,
    totalAmount: 25.0,
    estimatedSavings: 20.0,
    deliveryNote: "Morning pickup please.",
    fulfillmentType: "FARM_PICKUP",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("listings").where("status", "==", "ACTIVE").get());
  await assertFails(db.collection("listings").doc("listing_1").set(validListingPayload()));
  await assertFails(db.collection("users").doc(FARMER_UID).get());
  await assertFails(db.collection("orders").where("participantUids", "array-contains", BUYER_UID).get());
  await assertFails(db.collection("conversations").where("participantUids", "array-contains", BUYER_UID).get());
});

test("User profile: owner create/update works; cross-user and verifiedFarmer spoofing fail", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // Reject self-assigned verifiedFarmer: true
  await assertFails(
    farmerDb.collection("users").doc(FARMER_UID).set(validProfilePayload(FARMER_UID, { verifiedFarmer: true }))
  );

  // Reject extra @DocumentId field "id"
  await assertFails(
    farmerDb.collection("users").doc(FARMER_UID).set(validProfilePayload(FARMER_UID, { id: FARMER_UID }))
  );

  // Valid create
  await assertSucceeds(
    farmerDb.collection("users").doc(FARMER_UID).set(validProfilePayload(FARMER_UID))
  );

  // Valid partial update (preserving userId, verifiedFarmer, createdAt)
  await assertSucceeds(
    farmerDb.collection("users").doc(FARMER_UID).update({
      displayName: "Ravi K.",
      farmOrBusinessName: "Sunlit Organic Farm",
      updatedAt: pastDate(1000),
    })
  );

  // Cannot escalate verifiedFarmer on update
  await assertFails(
    farmerDb.collection("users").doc(FARMER_UID).update({
      verifiedFarmer: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read & write denied
  await assertFails(otherDb.collection("users").doc(FARMER_UID).get());
  await assertFails(otherDb.collection("users").doc(FARMER_UID).update({ displayName: "Hacked" }));
});

test("Saved bookmarks subcollection strictly isolated to owner", async () => {
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    buyerDb.collection("users").doc(BUYER_UID).collection("saved").doc("listing_1").set({
      listingId: "listing_1",
      title: "Organic Tomatoes",
      farmName: "Sunlit Valley Farm",
      pricePerUnit: 2.5,
      unit: "kg",
      category: "VEGETABLES",
      createdAt: pastDate(1000),
    })
  );

  await assertSucceeds(buyerDb.collection("users").doc(BUYER_UID).collection("saved").get());
  await assertFails(otherDb.collection("users").doc(BUYER_UID).collection("saved").get());
  await assertSucceeds(buyerDb.collection("users").doc(BUYER_UID).collection("saved").doc("listing_1").delete());
});

test("Listings: active marketplace query aligned, paused hidden from non-owners, future timestamps rejected", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();

  // Reject future timestamp
  await assertFails(
    farmerDb.collection("listings").doc("listing_future").set(
      validListingPayload(FARMER_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Create ACTIVE and PAUSED listings
  await assertSucceeds(
    farmerDb.collection("listings").doc("listing_1").set(validListingPayload())
  );
  await assertSucceeds(
    farmerDb.collection("listings").doc("listing_paused").set(validListingPayload(FARMER_UID, { status: "PAUSED" }))
  );

  // Kotlin aligned queries succeed
  await assertSucceeds(buyerDb.collection("listings").where("status", "==", "ACTIVE").get());
  await assertSucceeds(farmerDb.collection("listings").where("farmerId", "==", FARMER_UID).get());

  // Unfiltered list fails for buyers
  await assertFails(buyerDb.collection("listings").get());

  // Paused listing hidden from buyers
  await assertFails(buyerDb.collection("listings").doc("listing_paused").get());

  // Buyer cannot modify or delete farmer's listing
  await assertFails(buyerDb.collection("listings").doc("listing_1").update({ pricePerUnit: 0.1, updatedAt: pastDate(500) }));
  await assertFails(buyerDb.collection("listings").doc("listing_1").delete());

  // Farmer partial update succeeds
  await assertSucceeds(
    farmerDb.collection("listings").doc("listing_1").update({ pricePerUnit: 2.25, updatedAt: pastDate(500) })
  );
});

test("Orders: exists() check, self-order denied, tiered state transitions & terminal locking", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await farmerDb.collection("listings").doc("listing_1").set(validListingPayload());

  // Cannot order nonexistent listing
  await assertFails(
    buyerDb.collection("orders").doc("order_bad").set(validOrderPayload("missing_listing"))
  );

  // Farmer cannot self-order
  await assertFails(
    farmerDb.collection("orders").doc("order_self").set(
      validOrderPayload("listing_1", { buyerId: FARMER_UID, participantUids: [FARMER_UID, FARMER_UID] })
    )
  );

  // Buyer places direct order
  await assertSucceeds(
    buyerDb.collection("orders").doc("order_1").set(validOrderPayload("listing_1"))
  );

  // Aligned participant query succeeds; outsider & unfiltered fail
  await assertSucceeds(buyerDb.collection("orders").where("participantUids", "array-contains", BUYER_UID).get());
  await assertSucceeds(farmerDb.collection("orders").where("participantUids", "array-contains", FARMER_UID).get());
  await assertFails(otherDb.collection("orders").doc("order_1").get());
  await assertFails(buyerDb.collection("orders").get());

  // Buyer cannot skip straight to CONFIRMED
  await assertFails(
    buyerDb.collection("orders").doc("order_1").update({ status: "CONFIRMED", updatedAt: pastDate(300) })
  );

  // Farmer advances PENDING -> CONFIRMED -> READY -> COMPLETED
  await assertSucceeds(
    farmerDb.collection("orders").doc("order_1").update({ status: "CONFIRMED", updatedAt: pastDate(300) })
  );
  await assertSucceeds(
    farmerDb.collection("orders").doc("order_1").update({ status: "READY", updatedAt: pastDate(200) })
  );
  await assertSucceeds(
    buyerDb.collection("orders").doc("order_1").update({ status: "COMPLETED", updatedAt: pastDate(100) })
  );

  // Terminal state locked
  await assertFails(
    farmerDb.collection("orders").doc("order_1").update({ status: "CANCELLED", updatedAt: pastDate(50) })
  );
});

test("Conversations & messages: participant isolation, direct offers, append-only log", async () => {
  const farmerDb = testEnv.authenticatedContext(FARMER_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BUYER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const convId = `${BUYER_UID}_${FARMER_UID}`;
  const ts = pastDate(5000);

  await assertSucceeds(
    buyerDb.collection("conversations").doc(convId).set({
      participantUids: [BUYER_UID, FARMER_UID],
      farmerId: FARMER_UID,
      farmerName: "Ravi Kumar",
      farmName: "Sunlit Valley Farm",
      buyerId: BUYER_UID,
      buyerName: "Elena Kitchen",
      lastMessage: "Interested in 20 kg of tomatoes",
      lastListingTitle: "Organic Heirloom Tomatoes",
      lastSenderId: BUYER_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Send direct offer message (optional offerPrice/offerQty present)
  await assertSucceeds(
    buyerDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      senderId: BUYER_UID,
      senderName: "Elena Kitchen",
      participantUids: [BUYER_UID, FARMER_UID],
      text: "Can we do $2.10/kg for 20 kg?",
      offerPrice: 2.1,
      offerQty: 20,
      createdAt: pastDate(3000),
    })
  );

  // Reply without optional offer fields (omitted keys)
  await assertSucceeds(
    farmerDb.collection("conversations").doc(convId).collection("messages").doc("msg_2").set({
      senderId: FARMER_UID,
      senderName: "Ravi Kumar",
      participantUids: [BUYER_UID, FARMER_UID],
      text: "Deal! Ready at 6 AM tomorrow.",
      createdAt: pastDate(1000),
    })
  );

  // Aligned list queries succeed
  await assertSucceeds(
    buyerDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", BUYER_UID).get()
  );

  // Outsider blocked from conversation, direct message get, unfiltered list, and buyer-scoped list
  await assertFails(otherDb.collection("conversations").doc(convId).get());
  await assertFails(
    otherDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    otherDb.collection("conversations").doc(convId).collection("messages").get()
  );
  await assertFails(
    otherDb.collection("conversations").doc(convId).collection("messages")
      .where("participantUids", "array-contains", BUYER_UID).get()
  );

  // Append-only: update/delete denied
  await assertFails(
    buyerDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").update({ text: "Edited" })
  );
  await assertFails(
    buyerDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").delete()
  );
});
