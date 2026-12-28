const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "owner_admin_uid";
const ADMIN_EMAIL = "mubeenmemon2008@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ts(offsetMs = -1000) {
  return new Date(Date.now() + offsetMs);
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

function adminCtx() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function sampleProduct(overrides = {}) {
  const now = ts(-2000);
  return {
    name: "Heavyweight Boxy Hoodie 520GSM",
    sku: "AUR-HDY-01",
    category: "Hoodies",
    price: 148,
    description: "Drop-shoulder boxy hoodie cut from 520gsm French terry.",
    fabricNotes: "100% Organic Cotton Fleece • 520GSM",
    imageKey: "collection_atelier",
    colorsCsv: "Obsidian,Charcoal",
    sizesCsv: "S,M,L",
    stock: 18,
    featured: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function sampleOrder(userId, overrides = {}) {
  const now = ts(-2000);
  return {
    userId,
    orderNumber: "AUR-4001",
    customerName: "Alice",
    customerPhone: "+15551234567",
    shippingAddress: "100 Mercer St",
    city: "New York",
    paymentMethod: "Card",
    itemsSummary: "1x Heavyweight Boxy Hoodie 520GSM (M, Obsidian)",
    primaryImageKey: "collection_atelier",
    primaryCategory: "Hoodies",
    itemCount: 1,
    subtotal: 148,
    discountAmount: 0,
    shippingFee: 18,
    totalAmount: 166,
    status: "PLACED",
    trackingNumber: "AUR-TRK-4001",
    whatsAppMessage: "New Aurevo Order #AUR-4001",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("products").get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("support_tickets").get());
  await assertFails(db.collection("announcements").get());
  await assertFails(db.collection("store_config").doc("public").get());
});

test("Products: verified admin can CRUD; shoppers can read only; spoofed unverified admin rejected", async () => {
  const adminDb = adminCtx().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const spoofedDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();

  await assertSucceeds(adminDb.collection("products").doc("prod_1").set(sampleProduct()));
  await assertFails(aliceDb.collection("products").doc("prod_2").set(sampleProduct()));
  await assertFails(spoofedDb.collection("products").doc("prod_3").set(sampleProduct()));
  await assertSucceeds(aliceDb.collection("products").get());
  await assertSucceeds(aliceDb.collection("products").doc("prod_1").get());
  await assertFails(aliceDb.collection("products").doc("prod_1").update({ stock: 99, updatedAt: ts(-500) }));
  await assertSucceeds(adminDb.collection("products").doc("prod_1").update({ stock: 9, updatedAt: ts(-500) }));
  // Reject future timestamp & ghost field
  await assertFails(adminDb.collection("products").doc("prod_1").update({ stock: 8, updatedAt: ts(60000) }));
  await assertFails(adminDb.collection("products").doc("prod_bad").set(sampleProduct({ id: "prod_bad" })));
  await assertSucceeds(adminDb.collection("products").doc("prod_1").delete());
});

test("Cart & Wishlist: strictly isolated per user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = ts(-1500);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("item_1").set({
      userId: ALICE_UID,
      productId: "prod_1",
      productName: "Atelier Overcoat",
      imageKey: "collection_atelier",
      unitPrice: 680,
      selectedColor: "Charcoal",
      selectedSize: "M",
      quantity: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("item_1").update({
      quantity: 2,
      updatedAt: ts(-500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").doc("item_1").delete());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").doc("prod_1").set({
      userId: ALICE_UID,
      productId: "prod_1",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("wishlist").get());
});

test("Orders: shopper creates/reads own orders only; admin reads all & advances status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminCtx().firestore();

  await assertSucceeds(aliceDb.collection("orders").doc("ord_1").set(sampleOrder(ALICE_UID)));
  // Cannot spoof userId or start already delivered
  await assertFails(aliceDb.collection("orders").doc("ord_bad1").set(sampleOrder(BOB_UID)));
  await assertFails(aliceDb.collection("orders").doc("ord_bad2").set(sampleOrder(ALICE_UID, { status: "DELIVERED" })));
  // Filtered query works; unfiltered list denied for shopper
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(aliceDb.collection("orders").doc("ord_1").update({ status: "SHIPPED", updatedAt: ts(-500) }));

  // Admin can list all and update status while keeping createdAt immutable
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(adminDb.collection("orders").doc("ord_1").update({ status: "PACKED", updatedAt: ts(-500) }));
  await assertFails(adminDb.collection("orders").doc("ord_1").update({ createdAt: ts(-500), updatedAt: ts(-500) }));
});

test("Support tickets & store_config enforce ownership and admin RBAC", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminCtx().firestore();
  const now = ts(-1500);

  await assertSucceeds(
    aliceDb.collection("support_tickets").doc("tkt_1").set({
      userId: ALICE_UID,
      category: "Sizing & Fit",
      customerName: "Alice",
      message: "Should I size down on the overcoat?",
      status: "Open",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("support_tickets").doc("tkt_1").get());
  await assertFails(aliceDb.collection("support_tickets").doc("tkt_1").update({ status: "Resolved", updatedAt: ts(-500) }));
  await assertSucceeds(adminDb.collection("support_tickets").doc("tkt_1").update({ status: "Resolved", updatedAt: ts(-500) }));

  await assertFails(
    aliceDb.collection("store_config").doc("public").set({
      ownerWhatsApp: "+15550001111",
      supportEmail: "hack@example.com",
      supportPhone: "+15550001111",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("store_config").doc("public").set({
      ownerWhatsApp: "+15550192834",
      supportEmail: "concierge@aurevo.studio",
      supportPhone: "+1 (555) 019-2834",
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("store_config").doc("public").get());
});

test("Staff delegation: owner creates managers & co-owners; managers manage articles/orders only", async () => {
  const ownerDb = adminCtx().firestore();
  const managerEmail = "manager@aurevo.studio";
  const coOwnerEmail = "coowner@aurevo.studio";
  const managerDb = testEnv.authenticatedContext("mgr_uid", {
    email: managerEmail,
    email_verified: true,
  }).firestore();
  const unverifiedManagerDb = testEnv.authenticatedContext("mgr_spoof", {
    email: managerEmail,
    email_verified: false,
  }).firestore();
  const coOwnerDb = testEnv.authenticatedContext("co_uid", {
    email: coOwnerEmail,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = ts(-1500);

  // Primary owner can add a manager and a co-owner
  await assertSucceeds(
    ownerDb.collection("staff").doc(managerEmail).set({
      email: managerEmail,
      role: "MANAGER",
      displayName: "Atelier Manager",
      addedByEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    ownerDb.collection("staff").doc(coOwnerEmail).set({
      email: coOwnerEmail,
      role: "OWNER",
      displayName: "Co-Owner",
      addedByEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Primary owner cannot be overwritten or deleted
  await assertFails(
    coOwnerDb.collection("staff").doc(ADMIN_EMAIL).set({
      email: ADMIN_EMAIL,
      role: "MANAGER",
      displayName: "Demoted",
      addedByEmail: coOwnerEmail,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(coOwnerDb.collection("staff").doc(ADMIN_EMAIL).delete());

  // Shopper cannot read or write /staff
  await assertFails(aliceDb.collection("staff").get());
  await assertFails(aliceDb.collection("staff").doc(managerEmail).get());

  // Manager can read own /staff doc, manage products & orders, and resolve tickets
  await assertSucceeds(managerDb.collection("staff").doc(managerEmail).get());
  await assertFails(managerDb.collection("staff").get());
  await assertSucceeds(managerDb.collection("products").doc("mgr_prod").set(sampleProduct()));
  await assertSucceeds(managerDb.collection("products").doc("mgr_prod").update({ stock: 5, updatedAt: ts(-500) }));

  // Unverified manager email is denied
  await assertFails(unverifiedManagerDb.collection("products").doc("bad_prod").set(sampleProduct()));

  // Alice creates an order; Manager can list & advance it and send shipping notification
  await assertSucceeds(aliceDb.collection("orders").doc("ord_mgr").set(sampleOrder(ALICE_UID)));
  await assertSucceeds(managerDb.collection("orders").get());
  await assertSucceeds(managerDb.collection("orders").doc("ord_mgr").update({ status: "PACKED", updatedAt: ts(-500) }));
  await assertSucceeds(
    managerDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_mgr").set({
      userId: ALICE_UID,
      title: "Order Packed",
      body: "Your order has been packed.",
      type: "SHIPPING",
      read: false,
      createdAt: now,
    })
  );

  // Manager CANNOT change store_config, broadcast announcements, or manage /staff
  await assertFails(
    managerDb.collection("store_config").doc("public").set({
      ownerWhatsApp: "+15550009999",
      supportEmail: "fake@aurevo.studio",
      supportPhone: "+15550009999",
      updatedAt: now,
    })
  );
  await assertFails(
    managerDb.collection("announcements").doc("ann_mgr").set({
      title: "Unauthorized Sale",
      body: "Should fail",
      type: "SALE",
      createdAt: now,
    })
  );
  await assertFails(
    managerDb.collection("staff").doc("hacker@example.com").set({
      email: "hacker@example.com",
      role: "OWNER",
      displayName: "Hacker",
      addedByEmail: managerEmail,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Delegated Co-Owner CAN list/manage staff (except primary owner), store_config, and announcements
  await assertSucceeds(coOwnerDb.collection("staff").get());
  await assertSucceeds(
    coOwnerDb.collection("staff").doc("buyer@aurevo.studio").set({
      email: "buyer@aurevo.studio",
      role: "MANAGER",
      displayName: "Buyer Manager",
      addedByEmail: coOwnerEmail,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    coOwnerDb.collection("staff").doc(managerEmail).update({
      role: "OWNER",
      displayName: "Promoted Owner",
      updatedAt: ts(-500),
    })
  );
  await assertSucceeds(
    coOwnerDb.collection("store_config").doc("public").set({
      ownerWhatsApp: "+15550192834",
      supportEmail: "concierge@aurevo.studio",
      supportPhone: "+1 (555) 019-2834",
      updatedAt: now,
    })
  );
  await assertSucceeds(coOwnerDb.collection("staff").doc("buyer@aurevo.studio").delete());
});

