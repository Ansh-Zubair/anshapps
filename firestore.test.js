const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_alice";
const PARTNER_UID = "partner_raj";
const DRIVER_UID = "driver_vikram";
const OTHER_UID = "stranger_bob";
const ADMIN_EMAIL = "anshxff3@gmail.com";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("restaurants").where("listingActive", "==", true).get());
  await assertFails(unauth.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(unauth.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
});

test("User profile isolation, role escalation guard, and email spoofing guard", async () => {
  const now = new Date(Date.now() - 2000);
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Valid customer create
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      phoneNumber: "+919876543210",
      role: "CUSTOMER",
      preferredLanguage: "EN",
      walletBalance: 0,
      kycStatus: "NONE",
      accountStatus: "ACTIVE",
      onlineActive: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-assigned ADMIN role
  await assertFails(
    bobDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      displayName: "Fake Admin",
      role: "ADMIN",
      preferredLanguage: "EN",
      walletBalance: 0,
      kycStatus: "NONE",
      accountStatus: "ACTIVE",
      onlineActive: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject cross-user PII read
  await assertFails(bobDb.collection("users").doc(CUSTOMER_UID).get());

  // Reject wallet inflation by customer
  await assertFails(
    custDb.collection("users").doc(CUSTOMER_UID).update({
      walletBalance: 5000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Email spoofing test (unverified admin email must fail admin actions)
  const spoofAdmin = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofAdmin.collection("users").get());
  await assertFails(spoofAdmin.collection("platform_settings").doc("config").set({
    platformFee: 5,
    donateFee: 2,
    supplyFee: 3,
    freeDeliveryRadiusKm: 7,
    perKmFeeAboveFree: 12,
    nightFareStartHourIst: 22,
    nightFareBonus: 25,
    updatedAt: now,
  }));
});

test("Restaurant listing, menu items, and filtered Kotlin queries", async () => {
  const now = new Date(Date.now() - 2000);
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    partnerDb.collection("restaurants").doc("rest_1").set({
      ownerId: PARTNER_UID,
      name: "Royal Tandoor",
      cuisine: "North Indian",
      address: "Sector 17, Chandigarh",
      city: "Chandigarh",
      lat: 30.7333,
      lng: 76.7794,
      rating: 4.5,
      prepTimeMinutes: 25,
      vegOnly: false,
      listingActive: false,
      kycApproved: false,
      fssaiNumber: "12345678901234",
      panNumber: "ABCDE1234F",
      virtualNumber: "+91 44 4012 8821",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unapproved restaurant cannot be self-activated by partner
  await assertFails(
    partnerDb.collection("restaurants").doc("rest_1").update({
      listingActive: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin approves restaurant
  await assertSucceeds(
    adminDb.collection("restaurants").doc("rest_1").update({
      kycApproved: true,
      listingActive: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partner adds menu item
  await assertSucceeds(
    partnerDb.collection("restaurants").doc("rest_1").collection("menu_items").doc("dish_1").set({
      restaurantId: "rest_1",
      ownerId: PARTNER_UID,
      name: "Paneer Tikka",
      description: "Char-grilled cottage cheese",
      category: "Starters",
      price: 260,
      veg: true,
      available: true,
      listingActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer filtered query succeeds; unfiltered query on top-level fails
  await assertSucceeds(custDb.collection("restaurants").where("listingActive", "==", true).get());
  await assertFails(custDb.collection("restaurants").get());
  await assertSucceeds(
    custDb.collection("restaurants").doc("rest_1").collection("menu_items").where("listingActive", "==", true).get()
  );
});

test("Order lifecycle, driver claim, OTP pickup, and CallSession signaling", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("restaurants").doc("rest_1").set({
      ownerId: PARTNER_UID,
      name: "Royal Tandoor",
      cuisine: "North Indian",
      address: "Sector 17",
      lat: 30.7333,
      lng: 76.7794,
      listingActive: true,
      kycApproved: true,
      virtualNumber: "+91 44 4012 8821",
      createdAt: now,
      updatedAt: now,
    });
  });

  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const partnerDb = testEnv.authenticatedContext(PARTNER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();

  // Customer places order (zero GST)
  await assertSucceeds(
    custDb.collection("orders").doc("ord_1").set({
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      restaurantId: "rest_1",
      restaurantOwnerId: PARTNER_UID,
      restaurantName: "Royal Tandoor",
      driverId: "",
      itemsSummary: "1x Paneer Tikka",
      itemCount: 1,
      subtotal: 260,
      platformFee: 5,
      donateFee: 2,
      supplyFee: 3,
      deliveryFee: 0,
      totalAmount: 270,
      distanceKm: 3.4,
      paymentMethod: "COD",
      paymentStatus: "COD_DUE",
      status: "PLACED",
      pickupOtp: "4829",
      restaurantLat: 30.7333,
      restaurantLng: 76.7794,
      customerLat: 30.7500,
      customerLng: 76.7900,
      driverLat: 30.7333,
      driverLng: 76.7794,
      driverHeadingDeg: 0,
      trackingMode: "LIVE_GPS",
      deliveryAddress: "Sector 22, Chandigarh",
      restaurantVirtualNumber: "+91 44 4012 8821",
      customerVirtualNumber: "+91 22 4891 1022",
      timeline: ["PLACED|10:00|Order placed"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partner marks READY_FOR_PICKUP
  await assertSucceeds(
    partnerDb.collection("orders").doc("ord_1").update({
      status: "READY_FOR_PICKUP",
      timeline: ["PLACED|10:00|Order placed", "READY_FOR_PICKUP|10:15|Ready"],
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Driver queries open pool & claims order
  await assertSucceeds(
    driverDb.collection("orders").where("status", "==", "READY_FOR_PICKUP").where("driverId", "==", "").get()
  );
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_1").update({
      driverId: DRIVER_UID,
      driverName: "Vikram",
      driverVirtualNumber: "+91 80 4419 7701",
      status: "RIDER_ASSIGNED",
      timeline: ["PLACED|10:00|Order placed", "READY_FOR_PICKUP|10:15|Ready", "RIDER_ASSIGNED|10:16|Vikram assigned"],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Driver updates steering angle / manual bike & delivers
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_1").update({
      status: "DELIVERED",
      driverHeadingDeg: 180,
      trackingMode: "MANUAL_BIKE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: driver cannot mutate DELIVERED order anymore
  await assertFails(
    driverDb.collection("orders").doc("ord_1").update({
      status: "ON_THE_WAY",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // WebRTC virtual call session signaling
  await assertSucceeds(
    custDb.collection("call_sessions").doc("call_1").set({
      orderId: "ord_1",
      callerId: CUSTOMER_UID,
      callerName: "Alice",
      callerRole: "CUSTOMER",
      calleeId: PARTNER_UID,
      calleeName: "Royal Tandoor",
      calleeRole: "PARTNER",
      virtualNumber: "+91 44 4012 8821",
      status: "RINGING",
      offerSdp: "v=0...",
      iceCandidates: [],
      durationSeconds: 0,
      recordingSaved: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    partnerDb.collection("call_sessions").doc("call_1").update({
      status: "ACCEPTED",
      answerSdp: "v=0...",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Admin God Panel Ultra ProMax controls and non-admin guard", async () => {
  const now = new Date(Date.now() - 4000);
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "alice@example.com", email_verified: true }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "CUSTOMER",
      preferredLanguage: "EN",
      walletBalance: 100,
      kycStatus: "NONE",
      accountStatus: "ACTIVE",
      onlineActive: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("restaurants").doc("rest_god").set({
      ownerId: PARTNER_UID,
      name: "Royal Tandoor",
      cuisine: "Indian",
      address: "Sector 17",
      lat: 30.73,
      lng: 76.77,
      listingActive: true,
      kycApproved: true,
      virtualNumber: "+91 44 4012 8821",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("orders").doc("ord_god").set({
      customerId: CUSTOMER_UID,
      customerName: "Alice",
      restaurantId: "rest_god",
      restaurantOwnerId: PARTNER_UID,
      restaurantName: "Royal Tandoor",
      driverId: "",
      totalAmount: 300,
      paymentMethod: "ONLINE",
      paymentStatus: "PENDING_VERIFICATION",
      status: "CONFIRMED",
      pickupOtp: "9921",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Non-admin cannot write /admins or reassign order driver
  await assertFails(custDb.collection("admins").doc(CUSTOMER_UID).set({ uid: CUSTOMER_UID }));
  await assertFails(
    custDb.collection("orders").doc("ord_god").update({
      driverId: DRIVER_UID,
      status: "RIDER_ASSIGNED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin promotes user, edits wallet, adds menu dish on partner's store, and assigns driver
  await assertSucceeds(adminDb.collection("admins").doc(DRIVER_UID).set({ uid: DRIVER_UID }));
  await assertSucceeds(
    adminDb.collection("users").doc(CUSTOMER_UID).update({
      walletBalance: 500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("restaurants").doc("rest_god").collection("menu_items").doc("dish_god").set({
      restaurantId: "rest_god",
      ownerId: PARTNER_UID,
      name: "Admin Special Thali",
      category: "Thali",
      price: 299,
      veg: true,
      available: true,
      listingActive: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_god").update({
      driverId: DRIVER_UID,
      driverName: "Vikram",
      status: "RIDER_ASSIGNED",
      paymentStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Delivery KYC photo data URI upload and Admin approval flow", async () => {
  const now = new Date(Date.now() - 2000);
  const driverDb = testEnv.authenticatedContext(DRIVER_UID, { email: "vikram@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const fakeDataUri = "data:image/jpeg;base64," + "A".repeat(1200);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      displayName: "Vikram Rider",
      email: "vikram@example.com",
      role: "DELIVERY",
      preferredLanguage: "EN",
      walletBalance: 0,
      kycStatus: "NONE",
      accountStatus: "ACTIVE",
      onlineActive: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Delivery partner submits KYC with base64 data URIs (>500 chars, <=150000 chars)
  await assertSucceeds(
    driverDb.collection("kyc_submissions").doc("kyc_driver_1").set({
      userId: DRIVER_UID,
      role: "DELIVERY",
      applicantName: "Vikram Rider",
      phoneNumber: "+919876543210",
      panNumber: "ABCDE1234F",
      dlOrAadharNumber: "DL0120200012345",
      gstinNumber: "",
      vehicleNumber: "PB01AB1234",
      bankAccountNumber: "12345678901",
      ifscCode: "SBIN0001234",
      panPhotoUri: fakeDataUri,
      fssaiPhotoUri: fakeDataUri,
      shopPhotoUri: fakeDataUri,
      selfiePhotoUri: fakeDataUri,
      status: "PENDING",
      adminRemarks: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Driver cannot self-approve their own KYC submission
  await assertFails(
    driverDb.collection("kyc_submissions").doc("kyc_driver_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin approves KYC and updates user status
  await assertSucceeds(
    adminDb.collection("kyc_submissions").doc("kyc_driver_1").update({
      status: "APPROVED",
      adminRemarks: "Documents verified",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(DRIVER_UID).update({
      kycStatus: "APPROVED",
      vehicleNumber: "PB01AB1234",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});


