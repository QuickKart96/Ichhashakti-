const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "(default)";
const ADMIN_PHONE = "+919242881123";

let testEnv;

function pastDate() {
  return new Date(Date.now() - 1500);
}

function dbFor(context) {
  return context.firestore();
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DATABASE_ID,
      rules: fs.readFileSync("firestore.rules", "utf8"),
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

test("1. Public visitors (no sign-in) can read public NGO info & cannot list private PII", async () => {
  const pub = dbFor(testEnv.unauthenticatedContext());
  const admin = dbFor(testEnv.authenticatedContext("admin1", { phone_number: ADMIN_PHONE }));

  await assertSucceeds(
    admin.collection("ngo_config").doc("main").set({
      ngoNameBn: "ইচ্ছাশক্তি",
      ngoNameEn: "ICHCHASHAKTI",
      upiId: "ichchashakti@sbi",
      updatedAt: pastDate(),
    })
  );

  // Public visitors can read public NGO config, stats, announcements, events, expenses
  await assertSucceeds(pub.collection("ngo_config").doc("main").get());
  await assertSucceeds(pub.collection("ngo_stats").doc("summary").get());
  await assertSucceeds(pub.collection("announcements").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(pub.collection("events").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(pub.collection("expenses").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(pub.collection("blood_donors").where("consentToShare", "==", true).get());
  await assertSucceeds(pub.collection("blood_requests").where("status", "==", "VERIFIED").get());

  // Public visitors CANNOT list private PII collections or admins
  await assertFails(pub.collection("members").get());
  await assertFails(pub.collection("donations").get());
  await assertFails(pub.collection("volunteers").get());
  await assertFails(pub.collection("help_requests").get());
  await assertFails(pub.collection("event_registrations").get());
  await assertFails(pub.collection("blood_donors").get());
  await assertFails(pub.collection("admins").get());
});

test("2. Public member registration without sign-in, duplicate mobile lock, and Admin-only approval", async () => {
  const pub = dbFor(testEnv.unauthenticatedContext());
  const admin = dbFor(testEnv.authenticatedContext("admin1", { phone_number: ADMIN_PHONE }));

  const docId = "memAutoId1234567890abcd";
  const validMember = {
    userId: "pub_device_alpha12345",
    membershipId: "ICH-MEM-2026-1001",
    fullName: "Arjun Das",
    parentName: "Subrata Das",
    dob: "1995-04-12",
    gender: "MALE",
    bloodGroup: "O+",
    mobileNumber: "9876543210",
    whatsappNumber: "9876543210",
    email: "a@example.com",
    fullAddress: "12 Station Road",
    village: "Shantipur",
    postOffice: "Shantipur",
    policeStation: "Shantipur",
    district: "Nadia",
    state: "West Bengal",
    pinCode: "741404",
    membershipCategory: "GENERAL",
    registrationDate: "2026-12-12",
    status: "PENDING",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  };

  // Public member registration succeeds with 20+ char auto-ID
  await assertSucceeds(
    pub.collection("mobile_registry").doc("9876543210").set({
      userId: "pub_device_alpha12345",
      membershipId: "ICH-MEM-2026-1001",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(pub.collection("members").doc(docId).set(validMember));

  // Invalid blood group rejected
  await assertFails(
    pub.collection("members").doc("memAutoIdInvalidBlood123").set({ ...validMember, bloodGroup: "X+" })
  );

  // Duplicate mobile number blocked
  await assertFails(
    pub.collection("mobile_registry").doc("9876543210").set({
      userId: "pub_device_other99999",
      membershipId: "ICH-MEM-2026-1002",
      createdAt: pastDate(),
    })
  );

  // Short guessable ID rejected for public create/get
  await assertFails(pub.collection("members").doc("mem1").set(validMember));

  // Public visitor CANNOT self-approve on create or update
  await assertFails(
    pub.collection("members").doc("memAutoId9999999999xxxx").set({ ...validMember, status: "APPROVED" })
  );
  await assertFails(
    pub.collection("members").doc(docId).update({ status: "APPROVED", updatedAt: pastDate() })
  );

  // Admin approves member; submitter's device can read status by exact unguessable docId
  await assertSucceeds(
    admin.collection("members").doc(docId).update({
      status: "APPROVED",
      adminRemarks: "Verified documents",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(pub.collection("members").doc(docId).get());

  // Public visitor CANNOT edit profile or enable editAllowed when editAllowed is false
  await assertFails(
    pub.collection("members").doc(docId).update({ editAllowed: true, updatedAt: pastDate() })
  );
  await assertFails(
    pub.collection("members").doc(docId).update({ fullName: "Hacked Name", updatedAt: pastDate() })
  );

  // Public visitor CANNOT create member_edit_unlock
  await assertFails(
    pub.collection("member_edit_unlock").doc("9876543210").set({
      memberDocId: docId,
      membershipId: "ICH-MEM-2026-1001",
      updatedAt: pastDate(),
    })
  );

  // Admin unlocks editing for the member + creates mobile edit pointer; member can read pointer, update form/photo once (resetting editAllowed=false & status=PENDING), and clean up pointer
  await assertSucceeds(
    admin.collection("members").doc(docId).update({ editAllowed: true, updatedAt: pastDate() })
  );
  await assertSucceeds(
    admin.collection("member_edit_unlock").doc("9876543210").set({
      memberDocId: docId,
      membershipId: "ICH-MEM-2026-1001",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(pub.collection("member_edit_unlock").doc("9876543210").get());
  // Cannot delete unlock pointer while editAllowed is still true (unless Admin)
  await assertFails(pub.collection("member_edit_unlock").doc("9876543210").delete());

  await assertSucceeds(
    pub.collection("members").doc(docId).update({
      fullName: "Arjun K. Das",
      photoMediaId: "newPhotoAutoId12345678",
      editAllowed: false,
      status: "PENDING",
      updatedAt: pastDate(),
    })
  );
  // Once editAllowed is false, public client can clean up the expired unlock pointer
  await assertSucceeds(pub.collection("member_edit_unlock").doc("9876543210").delete());
  // Second edit fails because editAllowed reset to false
  await assertFails(
    pub.collection("members").doc(docId).update({
      fullName: "Another Edit",
      editAllowed: false,
      status: "PENDING",
      updatedAt: pastDate(),
    })
  );
});

test("3. Public donation + private screenshot upload and Admin-only verification", async () => {
  const pub = dbFor(testEnv.unauthenticatedContext());
  const admin = dbFor(testEnv.authenticatedContext("admin1", { phone_number: ADMIN_PHONE }));

  const shotId = "shotAutoId1234567890abc";
  const donId = "donAutoId1234567890abcd";

  // Public user uploads private payment screenshot
  await assertSucceeds(
    pub.collection("media_assets").doc(shotId).set({
      ownerId: "pub_device_alpha12345",
      category: "PAYMENT_SCREENSHOT",
      visibility: "PRIVATE",
      mimeType: "image/jpeg",
      dataBase64: "dGVzdC1wYXltZW50LXNjcmVlbnNob3QtZGF0YQ==",
      createdAt: pastDate(),
    })
  );

  // Public user CANNOT upload PUBLIC media
  await assertFails(
    pub.collection("media_assets").doc("pubBadAutoId1234567890").set({
      ownerId: "pub_device_alpha12345",
      category: "EVENT_PHOTO",
      visibility: "PUBLIC",
      mimeType: "image/jpeg",
      dataBase64: "dGVzdC1wdWJsaWMtZGF0YQ==",
      createdAt: pastDate(),
    })
  );

  // Public user submits PENDING donation
  const validDonation = {
    userId: "pub_device_alpha12345",
    receiptNumber: "ICH-RCP-2026-5001",
    donorName: "Arjun Das",
    mobileNumber: "9876543210",
    amount: 500,
    purpose: "Education Support",
    paymentScreenshotMediaId: shotId,
    upiReference: "UTR12345678",
    status: "PENDING",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  };
  await assertSucceeds(pub.collection("donations").doc(donId).set(validDonation));

  // Public user CANNOT submit VERIFIED donation or self-verify
  await assertFails(pub.collection("donations").doc("donBadAutoId1234567890").set({ ...validDonation, status: "VERIFIED" }));
  await assertFails(pub.collection("donations").doc(donId).update({ status: "VERIFIED", updatedAt: pastDate() }));

  // Admin can view screenshot and verify donation
  await assertSucceeds(admin.collection("media_assets").doc(shotId).get());
  await assertSucceeds(
    admin.collection("donations").doc(donId).update({
      status: "VERIFIED",
      verifiedBy: ADMIN_PHONE,
      adminNote: "Confirmed in bank statement",
      updatedAt: pastDate(),
    })
  );
});

test("4. Public blood donor registration, consent-gated search, and Admin blood request verification", async () => {
  const pub = dbFor(testEnv.unauthenticatedContext());
  const admin = dbFor(testEnv.authenticatedContext("admin1", { phone_number: ADMIN_PHONE }));

  const donor1Id = "donorAutoId1234567890aa";
  const donor2Id = "donorAutoId1234567890bb";

  await assertSucceeds(
    pub.collection("blood_donors").doc(donor1Id).set({
      userId: "pub_donor_1",
      donorName: "Rina Sen",
      mobileNumber: "9830011223",
      bloodGroup: "O+",
      district: "Kolkata",
      block: "Salt Lake",
      village: "Sector 2",
      available: true,
      consentToShare: true,
      status: "PENDING",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Public donor CANNOT self-approve on create
  await assertFails(
    pub.collection("blood_donors").doc("donorAutoIdSelfApprove12").set({
      userId: "pub_donor_bad",
      donorName: "Bad Donor",
      mobileNumber: "9830011229",
      bloodGroup: "A+",
      district: "Kolkata",
      block: "Salt Lake",
      village: "Sector 1",
      available: true,
      consentToShare: true,
      status: "APPROVED",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    pub.collection("blood_donors").doc(donor2Id).set({
      userId: "pub_donor_2",
      donorName: "Private Donor",
      mobileNumber: "9830099887",
      bloodGroup: "O+",
      district: "Kolkata",
      block: "Behala",
      village: "Ward 12",
      available: true,
      consentToShare: false,
      status: "PENDING",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Consented query succeeds; unfiltered list fails for public
  await assertSucceeds(pub.collection("blood_donors").where("consentToShare", "==", true).get());
  await assertFails(pub.collection("blood_donors").get());

  // Donor device can toggle availability/consent on own auto-ID but CANNOT tamper mobile/name or self-approve status
  await assertSucceeds(
    pub.collection("blood_donors").doc(donor1Id).update({ available: false, consentToShare: true, updatedAt: pastDate() })
  );
  await assertFails(
    pub.collection("blood_donors").doc(donor1Id).update({ mobileNumber: "1111111111", updatedAt: pastDate() })
  );
  await assertFails(
    pub.collection("blood_donors").doc(donor1Id).update({ status: "APPROVED", updatedAt: pastDate() })
  );
  // Admin CAN approve blood donor status
  await assertSucceeds(
    admin.collection("blood_donors").doc(donor1Id).update({ status: "APPROVED", updatedAt: pastDate() })
  );

  // Public emergency blood request starts PENDING; Admin verifies
  const reqId = "bloodReqAutoId123456789";
  await assertSucceeds(
    pub.collection("blood_requests").doc(reqId).set({
      userId: "pub_requester_1",
      patientName: "Suman Roy",
      hospitalName: "SSKM Hospital",
      bloodGroup: "B+",
      unitsNeeded: 2,
      hospitalLocation: "Kolkata",
      contactNumber: "9007011223",
      emergencyDate: "2026-12-13",
      status: "PENDING",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(pub.collection("blood_requests").doc(reqId).update({ status: "VERIFIED", updatedAt: pastDate() }));
  await assertSucceeds(admin.collection("blood_requests").doc(reqId).update({ status: "VERIFIED", updatedAt: pastDate() }));
  await assertSucceeds(pub.collection("blood_requests").where("status", "==", "VERIFIED").get());
});

test("5. Admin-only security: anti-spoofing, QR/UPI config protection, events, and help desk", async () => {
  const pub = dbFor(testEnv.unauthenticatedContext());
  const nonAdminPhone = dbFor(testEnv.authenticatedContext("userA", { phone_number: "+919999999999" }));
  const oldGmailUser = dbFor(testEnv.authenticatedContext("gmailUser", { email: "bsmrajit84@gmail.com", email_verified: true }));
  const realAdmin = dbFor(testEnv.authenticatedContext("admin1", { phone_number: ADMIN_PHONE }));

  // Unauthenticated, unauthorized phone number, and Gmail-only users CANNOT become admin or modify QR/UPI
  await assertFails(pub.collection("admins").doc("pub1").set({ userId: "pub1", email: "+919999999999", name: "X", createdAt: pastDate() }));
  await assertFails(nonAdminPhone.collection("admins").doc("userA").set({ userId: "userA", email: "+919999999999", name: "A", createdAt: pastDate() }));
  await assertFails(oldGmailUser.collection("ngo_config").doc("main").set({ ngoNameBn: "ইচ্ছাশক্তি", ngoNameEn: "ICHCHASHAKTI", upiId: "fake@upi", updatedAt: pastDate() }));
  await assertFails(nonAdminPhone.collection("ngo_config").doc("main").set({ ngoNameBn: "ইচ্ছাশক্তি", ngoNameEn: "ICHCHASHAKTI", upiId: "fake@upi", updatedAt: pastDate() }));
  await assertFails(pub.collection("ngo_config").doc("main").set({ ngoNameBn: "ইচ্ছাশক্তি", ngoNameEn: "ICHCHASHAKTI", upiId: "fake@upi", updatedAt: pastDate() }));

  // Real Admin updates QR/UPI & creates event
  await assertSucceeds(
    realAdmin.collection("ngo_config").doc("main").set({
      ngoNameBn: "ইচ্ছাশক্তি",
      ngoNameEn: "ইচ্ছাশক্তি",
      registrationNumber: "S0057909",
      upiId: "ichchashakti@sbi",
      donationQrDataUrl: "data:image/jpeg;base64,dGVzdC1xci1jb2Rl",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    realAdmin.collection("events").doc("ev1").set({
      title: "Blood Donation Camp",
      titleBn: "রক্তদান শিবির",
      category: "BLOOD_CAMP",
      description: "Community voluntary blood donation camp.",
      eventDate: "2026-12-20",
      location: "Kolkata",
      status: "UPCOMING",
      visibility: "PUBLIC",
      photoMediaIds: [],
      createdByUid: "admin1",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Public visitor registers for real event; orphan eventId rejected
  await assertSucceeds(
    pub.collection("event_registrations").doc("evRegAutoId1234567890aa").set({
      eventId: "ev1",
      eventTitle: "Blood Donation Camp",
      userId: "pub_visitor_1",
      attendeeName: "Arjun Das",
      mobileNumber: "9876543210",
      createdAt: pastDate(),
    })
  );
  await assertFails(
    pub.collection("event_registrations").doc("evRegAutoId1234567890bb").set({
      eventId: "nonexistent_event",
      eventTitle: "Fake Event",
      userId: "pub_visitor_1",
      attendeeName: "Arjun Das",
      mobileNumber: "9876543210",
      createdAt: pastDate(),
    })
  );

  // Public visitor submits Help Request; only Admin can resolve/respond
  const helpId = "helpReqAutoId1234567890";
  await assertSucceeds(
    pub.collection("help_requests").doc(helpId).set({
      userId: "pub_visitor_1",
      requesterName: "Arjun Das",
      mobileNumber: "9876543210",
      category: "MEDICAL",
      subject: "Medicine Assistance",
      description: "Need urgent assistance for elderly patient medicine.",
      district: "Nadia",
      status: "SUBMITTED",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
  await assertFails(pub.collection("help_requests").doc(helpId).update({ status: "RESOLVED", adminResponse: "Hack", updatedAt: pastDate() }));
  await assertSucceeds(realAdmin.collection("help_requests").doc(helpId).update({ status: "RESOLVED", adminResponse: "Medicine arranged.", updatedAt: pastDate() }));
});

test("6. Privacy-preserving mobile + name lookup for ID Card & Receipt download", async () => {
  const pub = dbFor(testEnv.unauthenticatedContext());
  const validHash = "a".repeat(64);
  const memberDocId = "memberAutoId1234567890xy";
  const don1Id = "donAutoId1234567890aaaa";
  const don2Id = "donAutoId1234567890bbbb";

  // Valid 64-char SHA-256 member_lookup create & direct get succeed; list and short keys fail
  await assertSucceeds(
    pub.collection("member_lookup").doc(validHash).set({
      memberDocId,
      membershipId: "ICH-MEM-2026-55555",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(pub.collection("member_lookup").doc(validHash).get());
  await assertFails(pub.collection("member_lookup").get());
  await assertFails(pub.collection("member_lookup").doc("shortkey123").set({
    memberDocId,
    membershipId: "ICH-MEM-2026-55555",
    createdAt: pastDate(),
  }));
  await assertFails(pub.collection("member_lookup").doc(validHash).update({
    memberDocId: "memberAutoId1234567890zz",
    membershipId: "ICH-MEM-2026-99999",
    createdAt: pastDate(),
  }));

  // Valid donation_lookup create + append-only update succeed; wiping previous IDs or listing fails
  await assertSucceeds(
    pub.collection("donation_lookup").doc(validHash).set({
      donationIds: [don1Id],
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    pub.collection("donation_lookup").doc(validHash).update({
      donationIds: [don1Id, don2Id],
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(pub.collection("donation_lookup").doc(validHash).get());
  await assertFails(pub.collection("donation_lookup").get());
  await assertFails(
    pub.collection("donation_lookup").doc(validHash).update({
      donationIds: [don2Id],
      updatedAt: pastDate(),
    })
  );

  // Valid blood_donor_lookup create & direct get succeed; list, invalid bloodGroup, and short key fail
  const donorDocId = "donorAutoId1234567890xy";
  await assertSucceeds(
    pub.collection("blood_donor_lookup").doc(validHash).set({
      donorDocId,
      bloodGroup: "O+",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(pub.collection("blood_donor_lookup").doc(validHash).get());
  await assertFails(pub.collection("blood_donor_lookup").get());
  await assertFails(
    pub.collection("blood_donor_lookup").doc("b".repeat(64)).set({
      donorDocId,
      bloodGroup: "INVALID",
      createdAt: pastDate(),
    })
  );
  await assertFails(
    pub.collection("blood_donor_lookup").doc("shortkey123").set({
      donorDocId,
      bloodGroup: "O+",
      createdAt: pastDate(),
    })
  );
});
