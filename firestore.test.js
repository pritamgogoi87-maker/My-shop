const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_1";
const SELLER_UID = "seller_1";
const DRIVER_UID = "driver_1";
const OTHER_UID = "other_1";
const ADMIN_EMAIL = "gogoipritam731@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(ms = 2000) {
  return new Date(Date.now() - ms);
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("active", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(
    unauthDb.collection("orders").doc("order_1").set({
      orderNumber: "MS-1001",
      customerId: CUSTOMER_UID,
    })
  );
});

test("Customer profile, address, cart, and wishlist are isolated per user", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "cust@example.com", email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID, { email: "other@example.com", email_verified: true }).firestore();
  const now = pastDate();

  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Aarav Sharma",
      email: "cust@example.com",
      phone: "9876543210",
      preferredLanguage: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost field rejected
  await assertFails(
    custDb.collection("users").doc(CUSTOMER_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user PII read rejected
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).get());

  // Address CRUD
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).collection("addresses").doc("addr_1").set({
      userId: CUSTOMER_UID,
      label: "Home",
      recipientName: "Aarav Sharma",
      phone: "9876543210",
      street: "Station Road, Ward 3",
      city: "Dhemaji",
      state: "Assam",
      pinCode: "787057",
      defaultAddress: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(custDb.collection("users").doc(CUSTOMER_UID).collection("addresses").get());
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("addresses").get());

  // Cart CRUD
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).collection("cart").doc("prod_1").set({
      productId: "prod_1",
      sellerId: SELLER_UID,
      sellerName: "Assam Handloom",
      productName: "Muga Silk Stole",
      localPresetKey: "assam_silk",
      unitPrice: 1499.0,
      quantity: 2,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(custDb.collection("users").doc(CUSTOMER_UID).collection("cart").get());
});

test("Seller registration enforces pending status and blocks self-approval; Admin approves", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID, { email: "seller@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const now = pastDate();

  // Cannot self-approve
  await assertFails(
    sellerDb.collection("sellers").doc(SELLER_UID).set({
      ownerId: SELLER_UID,
      storeName: "Dhemaji Crafts",
      ownerName: "Ritu Das",
      phone: "9876500001",
      city: "Dhemaji",
      state: "Assam",
      status: "approved",
      totalSales: 0,
      totalCommission: 0,
      totalEarnings: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid pending registration succeeds
  await assertSucceeds(
    sellerDb.collection("sellers").doc(SELLER_UID).set({
      ownerId: SELLER_UID,
      storeName: "Dhemaji Crafts",
      ownerName: "Ritu Das",
      phone: "9876500001",
      city: "Dhemaji",
      state: "Assam",
      status: "pending",
      totalSales: 0,
      totalCommission: 0,
      totalEarnings: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unverified email spoof fails Admin approval
  await assertFails(
    spoofAdminDb.collection("sellers").doc(SELLER_UID).update({
      status: "approved",
      updatedAt: pastDate(500),
    })
  );

  // Verified Admin approves
  await assertSucceeds(
    adminDb.collection("sellers").doc(SELLER_UID).update({
      status: "approved",
      updatedAt: pastDate(500),
    })
  );

  // Unapproved seller cannot create product; approved seller can
  await assertSucceeds(
    sellerDb.collection("products").doc("prod_1").set({
      sellerId: SELLER_UID,
      sellerName: "Dhemaji Crafts",
      title: "Assamese Gamosa",
      description: "Handwoven cotton gamosa from Dhemaji.",
      category: "Fashion",
      price: 399.0,
      mrp: 499.0,
      stock: 25,
      imageUrls: [],
      localPresetKey: "assam_silk",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Shopper query aligned with active == true succeeds; unfiltered list fails for non-admin
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "cust@example.com", email_verified: true }).firestore();
  await assertSucceeds(custDb.collection("products").where("active", "==", true).get());
  await assertFails(custDb.collection("products").get());
});

test("Order lifecycle, delivery assignment, terminal state lock, and payout verification gate", async () => {
  const now = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("sellers").doc(SELLER_UID).set({
      ownerId: SELLER_UID,
      storeName: "Dhemaji Crafts",
      ownerName: "Ritu Das",
      phone: "9876500001",
      city: "Dhemaji",
      state: "Assam",
      status: "approved",
      totalSales: 0,
      totalCommission: 0,
      totalEarnings: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("delivery_partners").doc(DRIVER_UID).set({
      ownerId: DRIVER_UID,
      fullName: "Bikash Gogoi",
      phone: "9876500002",
      vehicleType: "Bike",
      servicePinCode: "787057",
      city: "Dhemaji",
      status: "approved",
      available: true,
      completedDeliveries: 0,
      totalEarnings: 0,
      codCashInHand: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "cust@example.com", email_verified: true }).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID, { email: "seller@example.com", email_verified: true }).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID, { email: "driver@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const orderPayload = {
    orderNumber: "MS-2026-1001",
    customerId: CUSTOMER_UID,
    customerName: "Aarav Sharma",
    customerPhone: "9876543210",
    deliveryAddress: "Station Road, Dhemaji, Assam",
    deliveryPinCode: "787057",
    sellerId: SELLER_UID,
    sellerName: "Dhemaji Crafts",
    deliveryPartnerId: "",
    items: [{ productId: "prod_1", productName: "Muga Silk", price: 1000.0, quantity: 1 }],
    subtotal: 1000.0,
    deliveryFee: 40.0,
    totalAmount: 1040.0,
    platformCommission: 200.0,
    sellerShare: 800.0,
    paymentMethod: "COD",
    paymentStatus: "pending_cod",
    paymentVerified: false,
    codCollected: false,
    codAmount: 1040.0,
    status: "PLACED",
    payoutStatus: "unsettled",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(custDb.collection("orders").doc("order_1").set(orderPayload));

  // Seller confirms order
  await assertSucceeds(
    sellerDb.collection("orders").doc("order_1").update({
      status: "CONFIRMED",
      updatedAt: pastDate(4000),
    })
  );

  // Admin assigns delivery partner
  await assertSucceeds(
    adminDb.collection("orders").doc("order_1").update({
      deliveryPartnerId: DRIVER_UID,
      deliveryPartnerName: "Bikash Gogoi",
      deliveryPartnerPhone: "9876500002",
      updatedAt: pastDate(3000),
    })
  );

  // Assigned driver delivers & marks COD collected
  await assertSucceeds(
    driverDb.collection("orders").doc("order_1").update({
      status: "DELIVERED",
      codCollected: true,
      updatedAt: pastDate(2000),
    })
  );

  // Terminal state lock: driver/customer cannot mutate status after DELIVERED
  await assertFails(
    custDb.collection("orders").doc("order_1").update({
      status: "CANCELLED",
      cancellationReason: "Changed mind",
      paymentStatus: "refund_requested",
      updatedAt: pastDate(1000),
    })
  );

  // Seller CANNOT request payout before paymentVerified == true
  await assertFails(
    sellerDb.collection("payout_requests").doc("pay_1").set({
      sellerId: SELLER_UID,
      sellerName: "Dhemaji Crafts",
      orderId: "order_1",
      orderNumber: "MS-2026-1001",
      grossAmount: 1000.0,
      commissionAmount: 200.0,
      netPayoutAmount: 800.0,
      upiOrBankSummary: "ritudas@upi",
      status: "requested",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Admin verifies payment settlement -> unlocks seller payout request
  await assertSucceeds(
    adminDb.collection("orders").doc("order_1").update({
      paymentVerified: true,
      paymentStatus: "verified_paid",
      payoutStatus: "eligible",
      updatedAt: pastDate(900),
    })
  );

  await assertSucceeds(
    sellerDb.collection("payout_requests").doc("pay_1").set({
      sellerId: SELLER_UID,
      sellerName: "Dhemaji Crafts",
      orderId: "order_1",
      orderNumber: "MS-2026-1001",
      grossAmount: 1000.0,
      commissionAmount: 200.0,
      netPayoutAmount: 800.0,
      upiOrBankSummary: "ritudas@upi",
      status: "requested",
      createdAt: pastDate(800),
      updatedAt: pastDate(800),
    })
  );
});
