const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DRIVER_UID = "driver_amen_123";
const PASSENGER_UID = "passenger_salma_456";
const OTHER_UID = "stranger_karim_789";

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

function pastDate(ms = 2000) {
  return new Date(Date.now() - ms);
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users_public").get());
  await assertFails(db.collection("users_private").doc(DRIVER_UID).get());
  await assertFails(db.collection("rides").where("status", "==", "OPEN").get());
  await assertFails(db.collection("bookings").where("passengerId", "==", PASSENGER_UID).get());
  await assertFails(db.collection("conversations").where("memberUids", "array-contains", PASSENGER_UID).get());
});

test("Split profile PII isolation: owner writes both, others read only public", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    driverDb.collection("users_public").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      fullName: "Amine Ben Ali",
      role: "DRIVER",
      homeGovernorateId: "tunis",
      verified: false,
      vehicleBrand: "Peugeot",
      vehicleModel: "208",
      vehicleColor: "Gris",
      vehicleYear: 2021,
      vehicleAc: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    driverDb.collection("users_private").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      email: "amine@example.tn",
      phone: "+216 52 123 456",
      vehiclePlate: "215 TUN 4820",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Passenger can read public profile, cannot read private PII
  await assertSucceeds(passengerDb.collection("users_public").doc(DRIVER_UID).get());
  await assertFails(passengerDb.collection("users_private").doc(DRIVER_UID).get());

  // Driver cannot self-verify
  await assertFails(
    driverDb.collection("users_public").doc(DRIVER_UID).update({
      verified: true,
      updatedAt: pastDate(500),
    })
  );
  // Shadow field rejected
  await assertFails(
    driverDb.collection("users_public").doc(DRIVER_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Rides: 24-governorate validation, zone query, driver-only updates", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const now = pastDate();

  const ridePayload = {
    driverId: DRIVER_UID,
    driverName: "Amine Ben Ali",
    driverVerified: false,
    fromGovernorateId: "tunis",
    toGovernorateId: "sousse",
    routeGovernorates: ["tunis", "sousse"],
    meetingPoint: "Station Métro Barcelone",
    departureDate: "2026-12-25",
    departureTime: "08:30",
    seatsTotal: 3,
    seatsAvailable: 3,
    priceTnd: 15.0,
    vehicleInfo: "Peugeot 208 Gris",
    hasAc: true,
    allowSmoking: false,
    luggageSize: "MOYEN",
    notes: "Départ ponctuel",
    status: "OPEN",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(driverDb.collection("rides").doc("ride_1").set(ridePayload));

  // Invalid governorate rejected
  await assertFails(
    driverDb.collection("rides").doc("ride_bad_gov").set({
      ...ridePayload,
      toGovernorateId: "paris",
      routeGovernorates: ["tunis", "paris"],
    })
  );

  // @DocumentId `id` inside payload rejected
  await assertFails(
    driverDb.collection("rides").doc("ride_with_id").set({
      id: "ride_with_id",
      ...ridePayload,
    })
  );

  // Future timestamp rejected
  await assertFails(
    driverDb.collection("rides").doc("ride_future").set({
      ...ridePayload,
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Passenger zone query matching Kotlin repo succeeds
  await assertSucceeds(
    passengerDb
      .collection("rides")
      .where("status", "==", "OPEN")
      .where("routeGovernorates", "array-contains", "sousse")
      .get()
  );

  // Passenger cannot edit driver's ride
  await assertFails(
    passengerDb.collection("rides").doc("ride_1").update({
      priceTnd: 1.0,
      updatedAt: pastDate(500),
    })
  );

  // Driver updates available seats
  await assertSucceeds(
    driverDb.collection("rides").doc("ride_1").update({
      seatsAvailable: 2,
      updatedAt: pastDate(500),
    })
  );
});

test("Bookings lifecycle, permissions, and immutable rating creation", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = pastDate(5000);

  await driverDb.collection("rides").doc("ride_10").set({
    driverId: DRIVER_UID,
    driverName: "Amine Ben Ali",
    driverVerified: false,
    fromGovernorateId: "sfax",
    toGovernorateId: "gabes",
    routeGovernorates: ["sfax", "gabes"],
    meetingPoint: "Gare SNCFT Sfax",
    departureDate: "2026-12-26",
    departureTime: "10:00",
    seatsTotal: 3,
    seatsAvailable: 3,
    priceTnd: 18.0,
    vehicleInfo: "Renault Clio",
    hasAc: true,
    allowSmoking: false,
    luggageSize: "PETIT",
    status: "OPEN",
    createdAt: now,
    updatedAt: now,
  });

  // Passenger books 1 seat
  await assertSucceeds(
    passengerDb.collection("bookings").doc("book_1").set({
      rideId: "ride_10",
      driverId: DRIVER_UID,
      driverName: "Amine Ben Ali",
      passengerId: PASSENGER_UID,
      passengerName: "Salma Trabelsi",
      fromGovernorateId: "sfax",
      toGovernorateId: "gabes",
      departureDate: "2026-12-26",
      departureTime: "10:00",
      seatsRequested: 1,
      totalPriceTnd: 18.0,
      note: "Un sac à dos",
      status: "PENDING",
      ratedByPassenger: false,
      memberUids: [PASSENGER_UID, DRIVER_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Stranger cannot read booking
  await assertFails(strangerDb.collection("bookings").doc("book_1").get());

  // Rating before completion rejected
  await assertFails(
    passengerDb.collection("ratings").doc("book_1").set({
      bookingId: "book_1",
      rideId: "ride_10",
      driverId: DRIVER_UID,
      passengerId: PASSENGER_UID,
      passengerName: "Salma Trabelsi",
      punctuality: 5,
      safety: 5,
      cleanliness: 5,
      communication: 5,
      overall: 5.0,
      comment: "Top!",
      createdAt: pastDate(1000),
    })
  );

  // Passenger cannot self-accept booking
  await assertFails(
    passengerDb.collection("bookings").doc("book_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(500),
    })
  );

  // Driver accepts then completes booking
  await assertSucceeds(
    driverDb.collection("bookings").doc("book_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(400),
    })
  );
  await assertSucceeds(
    driverDb.collection("bookings").doc("book_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(300),
    })
  );

  // Passenger submits multi-criteria rating and marks booking rated
  await assertSucceeds(
    passengerDb.collection("ratings").doc("book_1").set({
      bookingId: "book_1",
      rideId: "ride_10",
      driverId: DRIVER_UID,
      passengerId: PASSENGER_UID,
      passengerName: "Salma Trabelsi",
      punctuality: 5,
      safety: 5,
      cleanliness: 4,
      communication: 5,
      overall: 4.75,
      comment: "Très ponctuel et conduite souple.",
      createdAt: pastDate(200),
    })
  );
  await assertSucceeds(
    passengerDb.collection("bookings").doc("book_1").update({
      ratedByPassenger: true,
      updatedAt: pastDate(100),
    })
  );
});

test("Real-time chat conversations & messages isolate non-members", async () => {
  const passengerDb = testEnv.authenticatedContext(PASSENGER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = pastDate(3000);
  const convId = "ride_10_" + PASSENGER_UID;

  await assertSucceeds(
    passengerDb.collection("conversations").doc(convId).set({
      rideId: "ride_10",
      fromGovernorateId: "sfax",
      toGovernorateId: "gabes",
      departureDate: "2026-12-26",
      driverId: DRIVER_UID,
      driverName: "Amine Ben Ali",
      passengerId: PASSENGER_UID,
      passengerName: "Salma Trabelsi",
      memberUids: [PASSENGER_UID, DRIVER_UID],
      lastMessageText: "Bonjour, le départ est bien devant la gare ?",
      lastMessageSenderId: PASSENGER_UID,
      lastMessageAt: now,
      unreadCountDriver: 1,
      unreadCountPassenger: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    passengerDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").set({
      conversationId: convId,
      senderId: PASSENGER_UID,
      senderName: "Salma Trabelsi",
      text: "Bonjour, le départ est bien devant la gare ?",
      memberUids: [PASSENGER_UID, DRIVER_UID],
      readByRecipient: false,
      createdAt: now,
    })
  );

  // Driver reads and marks read
  await assertSucceeds(
    driverDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .where("memberUids", "array-contains", DRIVER_UID)
      .get()
  );
  await assertSucceeds(
    driverDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").update({
      readByRecipient: true,
    })
  );

  // Stranger denied
  await assertFails(strangerDb.collection("conversations").doc(convId).get());
  await assertFails(
    strangerDb.collection("conversations").doc(convId).collection("messages").doc("msg_1").get()
  );
});
