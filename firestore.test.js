const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TENANT_UID = "tenant_001";
const LANDLORD_UID = "landlord_001";
const OTHER_UID = "other_002";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "obbyitmasters@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowMinus(ms = 1000) {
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

test("Unauthenticated users cannot read or write profiles or properties", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(TENANT_UID).get());
  await assertFails(
    db.collection("properties").where("published", "==", true).where("approvalStatus", "==", "approved").get()
  );
  await assertFails(
    db.collection("users").doc(TENANT_UID).set({
      userId: TENANT_UID,
      fullName: "Hacker",
      email: "hack@example.com",
      role: "tenant",
      status: "active",
      language: "sw",
      createdAt: nowMinus(),
      updatedAt: nowMinus(),
    })
  );
});

test("Public signup forbids self-assigning admin role and allows tenant/landlord", async () => {
  const tenantDb = testEnv.authenticatedContext(TENANT_UID, {
    email: "tenant@example.com",
    email_verified: true,
  }).firestore();

  // Cannot self-assign admin
  await assertFails(
    tenantDb.collection("users").doc(TENANT_UID).set({
      userId: TENANT_UID,
      fullName: "Fake Admin",
      email: "tenant@example.com",
      role: "admin",
      status: "active",
      language: "sw",
      createdAt: nowMinus(),
      updatedAt: nowMinus(),
    })
  );

  // Can create tenant profile
  await assertSucceeds(
    tenantDb.collection("users").doc(TENANT_UID).set({
      userId: TENANT_UID,
      fullName: "Asha Juma",
      email: "tenant@example.com",
      phone: "255712000111",
      role: "tenant",
      status: "active",
      region: "Dar es Salaam",
      district: "Kinondoni",
      language: "sw",
      createdAt: nowMinus(5000),
      updatedAt: nowMinus(5000),
    })
  );

  // Cannot escalate own role via update
  await assertFails(
    tenantDb.collection("users").doc(TENANT_UID).update({
      role: "admin",
      updatedAt: nowMinus(),
    })
  );

  // Spoofed unverified admin email cannot act as admin
  const spoofDb = testEnv.authenticatedContext("spoof_999", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("users").get());
});

test("Properties: landlord creates pending, admin approves, tenant lists approved only", async () => {
  const landlordDb = testEnv.authenticatedContext(LANDLORD_UID, {
    email: "landlord@example.com",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const tenantDb = testEnv.authenticatedContext(TENANT_UID, {
    email: "tenant@example.com",
    email_verified: true,
  }).firestore();

  const propData = {
    ownerId: LANDLORD_UID,
    ownerName: "Baraka Mushi",
    ownerPhone: "255754111222",
    title: "Mikocheni Modern Apt",
    description: "Nyumba ya kisasa vyumba viwili karibu na barabara.",
    region: "Dar es Salaam",
    district: "Kinondoni",
    ward: "Mikocheni",
    locationText: "Karibu na Mwenge",
    houseType: "Apartment",
    monthlyRentTzs: 650000,
    roomsCount: 4,
    availableRooms: 2,
    imageKey: "apt",
    amenities: "Maji, Umeme, Maegesho",
    published: true,
    approvalStatus: "pending",
    createdAt: nowMinus(10000),
    updatedAt: nowMinus(10000),
  };

  // Landlord cannot self-approve
  await assertFails(
    landlordDb.collection("properties").doc("prop_bad").set({
      ...propData,
      approvalStatus: "approved",
    })
  );

  // Landlord creates pending property
  await assertSucceeds(landlordDb.collection("properties").doc("prop_1").set(propData));

  // Admin approves property
  await assertSucceeds(
    adminDb.collection("properties").doc("prop_1").update({
      approvalStatus: "approved",
      updatedAt: nowMinus(),
    })
  );

  // Tenant filtered query succeeds
  await assertSucceeds(
    tenantDb.collection("properties")
      .where("published", "==", true)
      .where("approvalStatus", "==", "approved")
      .get()
  );

  // Tenant unfiltered query fails
  await assertFails(tenantDb.collection("properties").get());
});

test("Selcom payment integrity: tenant cannot mark invoice paid or create completed payment", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("rent_invoices").doc("inv_1").set({
      tenantId: TENANT_UID,
      tenantName: "Asha Juma",
      landlordId: LANDLORD_UID,
      propertyId: "prop_1",
      propertyTitle: "Mikocheni Modern Apt",
      periodLabel: "Disemba 2026",
      dueDate: "2026-12-30",
      amountTzs: 650000,
      status: "unpaid",
      createdAt: nowMinus(20000),
      updatedAt: nowMinus(20000),
    });
  });

  const tenantDb = testEnv.authenticatedContext(TENANT_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Other user cannot read tenant's invoice
  await assertFails(otherDb.collection("rent_invoices").doc("inv_1").get());

  // Tenant cannot mark invoice paid directly
  await assertFails(
    tenantDb.collection("rent_invoices").doc("inv_1").update({
      status: "paid",
      updatedAt: nowMinus(),
    })
  );

  // Tenant cannot create a pre-completed payment
  await assertFails(
    tenantDb.collection("rent_payments").doc("pay_fake").set({
      tenantId: TENANT_UID,
      tenantName: "Asha Juma",
      landlordId: LANDLORD_UID,
      invoiceId: "inv_1",
      propertyTitle: "Mikocheni Modern Apt",
      periodLabel: "Disemba 2026",
      phoneNumber: "255712000111",
      provider: "SELCOM",
      channel: "MPESA",
      reference: "MK-FAKE-001",
      amountTzs: 650000,
      status: "completed",
      createdAt: nowMinus(),
      updatedAt: nowMinus(),
    })
  );

  // Tenant creates awaiting_verification payment and marks invoice pending_payment
  await assertSucceeds(
    tenantDb.collection("rent_payments").doc("pay_1").set({
      tenantId: TENANT_UID,
      tenantName: "Asha Juma",
      landlordId: LANDLORD_UID,
      invoiceId: "inv_1",
      propertyTitle: "Mikocheni Modern Apt",
      periodLabel: "Disemba 2026",
      phoneNumber: "255712000111",
      provider: "SELCOM",
      channel: "MPESA",
      reference: "MK-REAL-001",
      amountTzs: 650000,
      status: "awaiting_verification",
      createdAt: nowMinus(2000),
      updatedAt: nowMinus(2000),
    })
  );
  await assertSucceeds(
    tenantDb.collection("rent_invoices").doc("inv_1").update({
      status: "pending_payment",
      lastPaymentRef: "MK-REAL-001",
      updatedAt: nowMinus(),
    })
  );

  // Admin verifies payment and marks invoice paid
  await assertSucceeds(
    adminDb.collection("rent_payments").doc("pay_1").update({
      status: "completed",
      receiptNumber: "RCP-1001",
      updatedAt: nowMinus(),
    })
  );
  await assertSucceeds(
    adminDb.collection("rent_invoices").doc("inv_1").update({
      status: "paid",
      paidAt: nowMinus(),
      updatedAt: nowMinus(),
    })
  );
});

test("Messages and subscriptions enforce strict participant and ownership isolation", async () => {
  const tenantDb = testEnv.authenticatedContext(TENANT_UID).firestore();
  const landlordDb = testEnv.authenticatedContext(LANDLORD_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(
    tenantDb.collection("messages").doc("msg_1").set({
      senderId: TENANT_UID,
      senderName: "Asha Juma",
      recipientId: LANDLORD_UID,
      propertyId: "prop_1",
      propertyTitle: "Mikocheni Modern Apt",
      participantIds: [TENANT_UID, LANDLORD_UID],
      body: "Je nyumba bado ipo?",
      createdAt: nowMinus(2000),
      updatedAt: nowMinus(2000),
    })
  );

  await assertSucceeds(
    landlordDb.collection("messages").where("participantIds", "array-contains", LANDLORD_UID).get()
  );
  await assertFails(otherDb.collection("messages").doc("msg_1").get());

  // Landlord starts free trial once; cannot self-activate paid subscription
  await assertSucceeds(
    landlordDb.collection("landlord_subscriptions").doc(LANDLORD_UID).set({
      landlordId: LANDLORD_UID,
      planId: "free_trial",
      planName: "Majaribio Bure",
      status: "trial",
      startedAt: nowMinus(2000),
      expiresAt: new Date(Date.now() + 14 * 86400000),
      createdAt: nowMinus(2000),
      updatedAt: nowMinus(2000),
    })
  );
  await assertFails(
    landlordDb.collection("landlord_subscriptions").doc(LANDLORD_UID).update({
      status: "active",
      updatedAt: nowMinus(),
    })
  );
});
