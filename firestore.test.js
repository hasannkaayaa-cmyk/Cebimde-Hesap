const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user cannot read or write any user finance collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_1").set({
      userId: ALICE_UID,
      bankName: "Ziraat",
      accountName: "Vadesiz",
      accountType: "VADESIZ",
      currency: "TRY",
      balance: 1000,
      flexLimit: 500,
      creditLimit: 0,
      currentDebt: 0,
      salaryAccount: true,
      archived: false,
      deleted: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can create and partially update transactions and accounts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      workplace: "Teknoloji A.Ş.",
      jobTitle: "Mühendis",
      careerLocked: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      careerLocked: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("acc_1").set({
      userId: ALICE_UID,
      bankName: "Garanti BBVA",
      accountName: "Maaş Hesabı",
      accountType: "VADESIZ",
      currency: "TRY",
      balance: 25000,
      flexLimit: 10000,
      flexDebt: 1500,
      flexStatementDay: 12,
      creditLimit: 0,
      currentDebt: 0,
      last4Digits: "4821",
      salaryAccount: true,
      archived: false,
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      kind: "EXPENSE",
      regular: true,
      title: "Doğalgaz Faturası",
      category: "Doğalgaz",
      amount: 1250,
      currency: "TRY",
      amountTry: 1250,
      vatRate: 20,
      vatAmount: 208.33,
      accountId: "acc_1",
      cardLast4: "4821",
      invoiceNo: "INV-2026-01",
      invoiceTime: "14:30",
      contractNo: "SOZ-998811",
      installationNo: "TES-445566",
      utilityProvider: "Meram Elektrik",
      consumptionUnit: "kWh",
      readingDays: 30,
      familyMember: "Aile",
      invoiceDateEpoch: Date.now() - 86400000 * 7,
      recordDateEpoch: Date.now(),
      paymentDateEpoch: Date.now(),
      dueDay: 29,
      reminderEpoch: Date.now() + 86400000,
      sortOrder: 1,
      variableBill: true,
      autoPay: true,
      isPaid: false,
      contractEnded: false,
      hidden: false,
      archived: false,
      deleted: false,
      aiFlagged: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      contractEnded: true,
      contractEndedAtEpoch: Date.now(),
      autoPay: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      contractEndedAtEpoch: -1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      contractEnded: "yes",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      deleted: true,
      deletedAtEpoch: Date.now(),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      id: "tx_2",
      userId: ALICE_UID,
      kind: "EXPENSE",
      regular: false,
      title: "Market",
      category: "Market",
      amount: 400,
      currency: "TRY",
      amountTry: 400,
      vatRate: 10,
      vatAmount: 36.36,
      paymentDateEpoch: Date.now(),
      variableBill: false,
      autoPay: false,
      hidden: false,
      archived: false,
      deleted: false,
      aiFlagged: false,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user access to debts and reminders is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobDb = context.firestore();
    await bobDb.collection("users").doc(BOB_UID).collection("debts").doc("debt_1").set({
      userId: BOB_UID,
      direction: "BORROWED",
      regular: false,
      title: "Altın Borcu",
      personOrBank: "Ahmet",
      currency: "GRAM_ALTIN",
      originalAmount: 5,
      remainingAmount: 5,
      rateAtBorrowDate: 3000,
      borrowDateEpoch: Date.now() - 10000,
      savingsGoalTry: 18000,
      sortOrder: 1,
      hidden: false,
      archived: false,
      deleted: false,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("debts").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("debts").doc("debt_1").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("debts").doc("debt_1").update({
      remainingAmount: 0,
    })
  );
});

test("Owner can save payroll schedule fields and toggle hidden flag on transactions and debts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      salaryPayDay: 5,
      salaryPayHour: 21,
      salaryPayMinute: 0,
      salaryPaidNextMonth: true,
      careerLocked: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      salaryPayHour: 25,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      salaryPayMinute: 60,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_hide").set({
      userId: ALICE_UID,
      kind: "EXPENSE",
      regular: false,
      title: "Özel Harcama",
      category: "Diğer",
      amount: 500,
      currency: "TRY",
      amountTry: 500,
      vatRate: 20,
      vatAmount: 83.33,
      paymentDateEpoch: Date.now(),
      variableBill: false,
      autoPay: false,
      hidden: false,
      archived: false,
      deleted: false,
      aiFlagged: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_hide").update({
      hidden: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_hide").set({
      userId: ALICE_UID,
      direction: "BORROWED",
      regular: false,
      title: "Gizli Borç",
      personOrBank: "Ali",
      currency: "TRY",
      originalAmount: 1000,
      remainingAmount: 1000,
      rateAtBorrowDate: 1,
      borrowDateEpoch: Date.now() - 10000,
      hidden: false,
      archived: false,
      deleted: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debts").doc("debt_hide").update({
      hidden: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("appPrefs/default allows owner create/update/get and rejects unauth, cross-user, and invalid payloads", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const payload = JSON.stringify({
    s: { pinned_tx_ids: "tx_1,tx_2", locked_tx_ids: "tx_1" },
    b: { show_salary_globally: true },
  });

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").get()
  );

  // Valid owner create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").set({
      userId: ALICE_UID,
      schemaVersion: 1,
      payloadJson: payload,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid owner get & partial update (preserving createdAt)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").update({
      schemaVersion: 1,
      payloadJson: JSON.stringify({ s: { pinned_tx_ids: "tx_1,tx_2,tx_3" } }),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").update({
      payloadJson: "{}",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-default doc id denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("other").set({
      userId: ALICE_UID,
      schemaVersion: 1,
      payloadJson: "{}",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unexpected extra key denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").update({
      extraField: "nope",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid schemaVersion or future timestamp denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").update({
      schemaVersion: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("appPrefs").doc("default").update({
      payloadJson: "{}",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Transaction with ALL optional fields populated creates and updates cleanly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const fullTx = {
    userId: ALICE_UID,
    kind: "EXPENSE",
    regular: true,
    title: "Meram Elektrik",
    category: "Elektrik",
    amount: 450.5,
    currency: "TRY",
    amountTry: 450.5,
    vatRate: 20,
    vatAmount: 75.08,
    accountId: "acc_1",
    targetAccountId: "acc_2",
    cardLast4: "4821",
    familyMember: "Aile",
    recipient: "Meram Elektrik A.Ş.",
    invoiceNo: "ME-2026-001",
    invoiceTime: "15:40",
    contractNo: "SOZ-123456",
    installationNo: "TES-654321",
    utilityProvider: "Meram Elektrik",
    consumptionAmount: 185.2,
    consumptionUnit: "kWh",
    readingDays: 30,
    tenantName: "Hasan",
    rentRaiseMonth: 1,
    rentRaiseDay: 15,
    lastRaiseAppliedYear: 2026,
    receiptHash: "abc123def456",
    invoiceDateEpoch: Date.now() - 86400000 * 7,
    recordDateEpoch: Date.now(),
    paymentDateEpoch: Date.now(),
    dueDay: 29,
    reminderEpoch: Date.now(),
    sortOrder: 5,
    variableBill: true,
    autoPay: true,
    isPaid: false,
    contractEnded: false,
    contractEndedAtEpoch: 0,
    notes: "Test notu",
    lineItemsJson: "[]",
    hidden: false,
    archived: false,
    deleted: false,
    archivedAtEpoch: 0,
    deletedAtEpoch: 0,
    aiFlagged: false,
    aiSuggestion: "Normal",
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_full").set(fullTx)
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_full").update({
      title: "Meram Elektrik Güncel",
      contractEnded: true,
      contractEndedAtEpoch: Date.now(),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
