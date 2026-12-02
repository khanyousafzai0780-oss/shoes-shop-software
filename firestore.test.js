const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_1";
const BOB_UID = "bob_owner_2";
const PROP_ID = "prop_swat_01";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/rooms`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/rooms`).doc("room_101").set({
      userId: ALICE_UID,
      propertyId: PROP_ID,
      roomNumber: "101",
      floor: "1",
      type: "DOUBLE",
      pricePerNight: 8500,
      capacity: 2,
      amenities: "WiFi, Heater",
      status: "AVAILABLE",
      currentBookingId: "",
      notes: "",
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's hotel data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection(`users/${ALICE_UID}/rooms`).doc("room_101").set({
      userId: ALICE_UID,
      propertyId: PROP_ID,
      roomNumber: "101",
      floor: "1",
      type: "DOUBLE",
      pricePerNight: 8500,
      capacity: 2,
      amenities: "WiFi",
      status: "AVAILABLE",
      currentBookingId: "",
      notes: "",
      createdAt: nowPast(),
      updatedAt: nowPast(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/rooms`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/rooms`).doc("room_101").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/rooms`).doc("room_101").update({
      status: "MAINTENANCE",
      currentBookingId: "",
      updatedAt: nowPast(500),
    })
  );
});

test("Property create, partial update, and invalid/ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = nowPast(5000);
  const propRef = aliceDb.collection(`users/${ALICE_UID}/properties`).doc(PROP_ID);

  await assertSucceeds(
    propRef.set({
      userId: ALICE_UID,
      nameEn: "Swat Pine View Hotel",
      nameUr: "سوات پائن ویو ہوٹل",
      city: "Mingora, Swat",
      address: "Fizagat Road, Mingora",
      phone: "0345-9001122",
      ntnNumber: "1234567-8",
      strnNumber: "KP-998877",
      taxRatePercent: 15.0,
      serviceChargePercent: 5.0,
      weekendMultiplier: 1.25,
      invoiceHeader: "Welcome to Swat Pine View",
      invoiceFooter: "Thank you for staying with us!",
      invoiceLangMode: "both",
      preferredLang: "en",
      useUrduDigits: false,
      onboardingCompleted: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update of tax & language settings succeeds
  await assertSucceeds(
    propRef.update({
      taxRatePercent: 16.0,
      preferredLang: "ur",
      useUrduDigits: true,
      updatedAt: nowPast(1000),
    })
  );

  // Reject ghost field
  await assertFails(
    propRef.update({
      taxRatePercent: 10.0,
      isAdmin: true,
      updatedAt: nowPast(500),
    })
  );

  // Reject createdAt tampering
  await assertFails(
    propRef.update({
      createdAt: nowPast(100),
      updatedAt: nowPast(100),
    })
  );
});

test("Rooms, Bookings, and Orders create/update & terminal locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = nowPast(10000);

  // Reject extra `id` field (@DocumentId guard)
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/rooms`).doc("room_bad").set({
      id: "room_bad",
      userId: ALICE_UID,
      propertyId: PROP_ID,
      roomNumber: "102",
      floor: "1",
      type: "SINGLE",
      pricePerNight: 5000,
      capacity: 1,
      amenities: "WiFi",
      status: "AVAILABLE",
      currentBookingId: "",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid Booking create & status update
  const bookingRef = aliceDb.collection(`users/${ALICE_UID}/bookings`).doc("bk_1");
  await assertSucceeds(
    bookingRef.set({
      userId: ALICE_UID,
      propertyId: PROP_ID,
      roomId: "room_101",
      roomNumber: "101",
      guestId: "guest_1",
      guestName: "Ahmed Khan",
      guestPhone: "0300-1234567",
      guestCnic: "15602-1234567-1",
      guestAddress: "Lahore",
      numGuests: 2,
      checkInMillis: Date.now(),
      checkOutMillis: Date.now() + 86400000 * 2,
      nights: 2,
      nightlyRate: 8500.0,
      extraCharges: 0.0,
      restaurantTotal: 0.0,
      discountAmount: 500.0,
      taxAmount: 2475.0,
      serviceChargeAmount: 825.0,
      advancePaid: 5000.0,
      paidAmount: 5000.0,
      paymentMethod: "JAZZCASH",
      paymentRef: "JC-992211",
      status: "CHECKED_IN",
      notes: "Mountain view requested",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial status update
  await assertSucceeds(
    bookingRef.update({
      status: "CANCELLED",
      updatedAt: nowPast(1000),
    })
  );

  // Locked once CANCELLED
  await assertFails(
    bookingRef.update({
      status: "CHECKED_IN",
      updatedAt: nowPast(500),
    })
  );

  // Valid RestaurantOrder with bounded items array
  const orderRef = aliceDb.collection(`users/${ALICE_UID}/orders`).doc("ord_1");
  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      propertyId: PROP_ID,
      orderNumber: "ORD-1001",
      orderType: "DINE_IN",
      tableNumber: "3",
      bookingId: "",
      roomNumber: "",
      guestName: "Walk-in",
      itemsSummary: "2x Chicken Biryani, 1x Peshawari Chai",
      items: ["m1|Chicken Biryani|چکن بریانی|2|450|FULL", "m2|Chai|چائے|1|120|FULL"],
      subtotal: 1020.0,
      taxAmount: 153.0,
      discountAmount: 0.0,
      total: 1173.0,
      status: "NEW",
      paymentMethod: "CASH",
      paymentRef: "",
      paid: false,
      notes: "Less spicy",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    orderRef.update({
      status: "READY",
      updatedAt: nowPast(500),
    })
  );
});

test("Inventory, Expenses, Staff, and immutable ActivityLogs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = nowPast(8000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/inventory`).doc("inv_1").set({
      userId: ALICE_UID,
      propertyId: PROP_ID,
      nameEn: "Basmati Rice",
      nameUr: "باسمتی چاول",
      category: "Kitchen",
      unit: "kg",
      quantity: 45.0,
      minThreshold: 10.0,
      unitCost: 340.0,
      supplierName: "Swat Traders",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/expenses`).doc("exp_1").set({
      userId: ALICE_UID,
      propertyId: PROP_ID,
      title: "WAPDA Electricity Bill",
      category: "Utilities",
      amount: 28500.0,
      paymentMethod: "BANK",
      notes: "November bill",
      expenseDateMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  const staffRef = aliceDb.collection(`users/${ALICE_UID}/staff`).doc("stf_1");
  await assertSucceeds(
    staffRef.set({
      userId: ALICE_UID,
      propertyId: PROP_ID,
      name: "Bilal Ahmed",
      phone: "0312-5554433",
      role: "RECEPTIONIST",
      pinCode: "1234",
      monthlySalary: 35000.0,
      advanceTaken: 5000.0,
      presentToday: true,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/activityLogs`).doc("log_bad").set({
      userId: ALICE_UID,
      propertyId: PROP_ID,
      actorName: "Owner",
      actorRole: "OWNER",
      action: "TEST",
      details: "Future ts",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  const logRef = aliceDb.collection(`users/${ALICE_UID}/activityLogs`).doc("log_1");
  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      propertyId: PROP_ID,
      actorName: "Owner",
      actorRole: "OWNER",
      action: "CHECK_IN",
      details: "Checked in Room 101",
      createdAt: created,
    })
  );

  // ActivityLog is immutable (update forbidden)
  await assertFails(logRef.update({ action: "TAMPERED" }));
});
