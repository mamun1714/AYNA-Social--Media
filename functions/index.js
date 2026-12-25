const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const crypto = require("crypto");

initializeApp();
const db = getFirestore();

exports.sendStars = onCall(
  { region: "asia-south1", enforceAppCheck: true, maxInstances: 10 },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Please sign in first.");
    }

    const senderUid = request.auth.uid;
    const creatorUid = request.data && request.data.creatorUid;
    const stars = request.data && request.data.stars;
    const requestId = request.data && request.data.requestId;

    if (typeof creatorUid !== "string" || creatorUid.length < 1 || creatorUid.length > 128) {
      throw new HttpsError("invalid-argument", "Invalid creator account.");
    }
    if (creatorUid === senderUid) {
      throw new HttpsError("invalid-argument", "You cannot send Stars to yourself.");
    }
    if (!Number.isSafeInteger(stars) || stars < 1 || stars > 100000) {
      throw new HttpsError("invalid-argument", "Stars must be between 1 and 100000.");
    }
    if (typeof requestId !== "string" || !/^[a-f0-9-]{32,36}$/i.test(requestId)) {
      throw new HttpsError("invalid-argument", "Invalid transaction request.");
    }

    const senderWallet = db.doc(`users/${senderUid}/private/starWallet`);
    const creatorWallet = db.doc(`users/${creatorUid}/private/starWallet`);
    const platformWallet = db.doc("platformWallets/ayna");
    const creatorUser = db.doc(`users/${creatorUid}`);
    const transactionRef = db.collection("starTransactions").doc();
    const idempotencyRef = db.doc(`starRequests/${senderUid}_${requestId}`);

    const platformShare = Math.floor((stars * 30) / 100);
    const creatorShare = stars - platformShare;

    try {
      return await db.runTransaction(async (tx) => {
        const prior = await tx.get(idempotencyRef);
        if (prior.exists) {
          return { success: true, duplicate: true, transactionId: prior.get("transactionId") };
        }

        const [senderDoc, creatorDoc, platformDoc, creatorProfile] = await Promise.all([
          tx.get(senderWallet), tx.get(creatorWallet), tx.get(platformWallet), tx.get(creatorUser)
        ]);

        if (!creatorProfile.exists) {
          throw new HttpsError("not-found", "Creator account not found.");
        }

        const senderBalance = Number(senderDoc.get("balanceStars") || 0);
        const creatorBalance = Number(creatorDoc.get("balanceStars") || 0);
        const platformBalance = Number(platformDoc.get("balanceStars") || 0);

        if (![senderBalance, creatorBalance, platformBalance].every(Number.isSafeInteger) ||
            senderBalance < 0 || creatorBalance < 0 || platformBalance < 0) {
          throw new HttpsError("failed-precondition", "Wallet balance is invalid.");
        }
        if (senderBalance < stars) {
          throw new HttpsError("failed-precondition", "Insufficient Star Balance.");
        }
        if (creatorBalance + creatorShare > Number.MAX_SAFE_INTEGER ||
            platformBalance + platformShare > Number.MAX_SAFE_INTEGER) {
          throw new HttpsError("out-of-range", "Wallet balance limit exceeded.");
        }

        tx.set(senderWallet, {
          balanceStars: senderBalance - stars,
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });

        tx.set(creatorWallet, {
          balanceStars: creatorBalance + creatorShare,
          totalStarsReceived: FieldValue.increment(creatorShare),
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });

        tx.set(platformWallet, {
          balanceStars: platformBalance + platformShare,
          totalStarsReceived: FieldValue.increment(platformShare),
          updatedAt: FieldValue.serverTimestamp()
        }, { merge: true });

        tx.set(transactionRef, {
          senderUid, creatorUid, sentStars: stars,
          platformShareStars: platformShare,
          creatorShareStars: creatorShare,
          status: "RECORDED",
          createdAt: FieldValue.serverTimestamp()
        });

        tx.create(idempotencyRef, {
          transactionId: transactionRef.id,
          createdAt: FieldValue.serverTimestamp()
        });

        return { success: true, duplicate: false, transactionId: transactionRef.id };
      });
    } catch (error) {
      if (error instanceof HttpsError) throw error;
      console.error("sendStars failed", error);
      throw new HttpsError("internal", "Star transfer could not be completed.");
    }
  }
);


const { onDocumentCreated } = require("firebase-functions/v2/firestore");

async function notifyAdmins(event, kind, title, message) {
  const data = event.data && event.data.data();
  if (!data) return;

  const admins = await db.collection("users").where("admin", "==", true).get();
  if (admins.empty) {
    console.warn("No users with admin=true found for AYNA security notification.");
    return;
  }

  const batch = db.batch();
  admins.docs.forEach((adminDoc) => {
    const notification = db.collection("notifications").doc();
    batch.set(notification, {
      userId: adminDoc.id,
      fromUserId: "AYNA_SYSTEM",
      type: kind,
      title,
      relatedId: event.params.reportId || event.params.payoutId,
      message,
      read: false,
      createdAt: FieldValue.serverTimestamp()
    });
  });
  await batch.commit();
}

exports.notifyAdminsOfReport = onDocumentCreated(
  { document: "reports/{reportId}", region: "asia-south1" },
  (event) => notifyAdmins(
    event, "admin_report", "নতুন Report এসেছে",
    "AYNA-তে নতুন একটি রিপোর্ট পর্যালোচনার অপেক্ষায় আছে।"
  )
);

exports.notifyAdminsOfPayout = onDocumentCreated(
  { document: "payoutRequests/{payoutId}", region: "asia-south1" },
  (event) => notifyAdmins(
    event, "admin_payout", "নতুন Payout আবেদন",
    "একটি নতুন payout আবেদন অনুমোদনের অপেক্ষায় আছে।"
  )
);
