/* eslint-disable max-len */
// functions/index.js (or .ts)
const {onRequest} = require("firebase-functions/v2/https");
const {defineSecret} = require("firebase-functions/params");
const admin = require("firebase-admin");
const fetch = require("node-fetch");

admin.initializeApp();
const db = admin.firestore();

const PROTO = defineSecret("PROTOTYPE_API_KEY");
const BLYNK_BASE = "https://blynk.cloud/external/api";

// eslint-disable-next-line require-jsdoc
function checkApiKey(incoming, secretValue) {
  return incoming && incoming === secretValue;
}

// setPin: deviceId, pin, value
exports.setPin = onRequest({secrets: [PROTO]}, async (req, res) => {
  try {
    if (req.method !== "POST") return res.status(405).send("Method Not Allowed");
    const incomingKey = req.get("x-api-key") || "";
    const protoValue = PROTO.value();
    if (!checkApiKey(incomingKey, protoValue)) return res.status(401).json({error: "unauthorized"});

    const {deviceId, pin, value} = req.body || {};
    if (!deviceId || typeof pin === "undefined" || typeof value === "undefined") {
      return res.status(400).json({error: "deviceId, pin and value are required"});
    }

    const doc = await db.collection("Devices").doc(deviceId).get();
    if (!doc.exists) return res.status(404).json({error: "device not found"});
    const token = doc.data().blynkToken;
    if (!token) return res.status(500).json({error: "device token missing"});

    const url = `${BLYNK_BASE}/update?token=${encodeURIComponent(token)}&v${encodeURIComponent(pin)}=${encodeURIComponent(String(value))}`;
    const resp = await fetch(url, {method: "GET"});
    const txt = await resp.text();
    if (!resp.ok) return res.status(502).json({error: "blynk_error", body: txt, status: resp.status});

    await db.collection("Devices").doc(deviceId).update({lastSeen: admin.firestore.FieldValue.serverTimestamp()});
    return res.json({ok: true, blynk: txt});
  } catch (err) {
    console.error(err);
    return res.status(500).json({error: "internal", message: err.message});
  }
});

// blink: deviceId, pin, intervalMs, durationMs
exports.blink = onRequest({secrets: [PROTO]}, async (req, res) => {
  try {
    if (req.method !== "POST") return res.status(405).send("Method Not Allowed");
    const incomingKey = req.get("x-api-key") || "";
    if (!checkApiKey(incomingKey, PROTO.value())) return res.status(401).json({error: "unauthorized"});

    const {deviceId, pin, intervalMs, durationMs} = req.body || {};
    if (!deviceId || typeof pin === "undefined" || typeof intervalMs === "undefined" || typeof durationMs === "undefined") {
      return res.status(400).json({error: "deviceId, pin, intervalMs, durationMs required"});
    }

    const doc = await db.collection("Devices").doc(deviceId).get();
    if (!doc.exists) return res.status(404).json({error: "device not found"});
    const token = doc.data().blynkToken;
    if (!token) return res.status(500).json({error: "device token missing"});

    const value = `${intervalMs}:${durationMs}`; // e.g., "500:5000"
    const url = `${BLYNK_BASE}/update?token=${encodeURIComponent(token)}&v${encodeURIComponent(pin)}=${encodeURIComponent(value)}`;
    const resp = await fetch(url, {method: "GET"});
    const txt = await resp.text();
    if (!resp.ok) return res.status(502).json({error: "blynk_error", body: txt, status: resp.status});

    await db.collection("Devices").doc(deviceId).update({lastSeen: admin.firestore.FieldValue.serverTimestamp()});
    return res.json({ok: true, blynk: txt});
  } catch (err) {
    console.error(err);
    return res.status(500).json({error: "internal", message: err.message});
  }
});

// setTimer: deviceId, pin, action ("on"/"off"), whenEpochMs (number)
exports.setTimer = onRequest({secrets: [PROTO]}, async (req, res) => {
  try {
    if (req.method !== "POST") return res.status(405).send("Method Not Allowed");
    const incomingKey = req.get("x-api-key") || "";
    if (!checkApiKey(incomingKey, PROTO.value())) return res.status(401).json({error: "unauthorized"});

    const {deviceId, pin, action, whenEpochMs} = req.body || {};
    if (!deviceId || typeof pin === "undefined" || !action || typeof whenEpochMs === "undefined") {
      return res.status(400).json({error: "deviceId, pin, action, whenEpochMs required"});
    }

    const doc = await db.collection("Devices").doc(deviceId).get();
    if (!doc.exists) return res.status(404).json({error: "device not found"});
    const token = doc.data().blynkToken;
    if (!token) return res.status(500).json({error: "device token missing"});

    const value = `${action}:${whenEpochMs}`; // e.g., "on:1710000000000"
    const url = `${BLYNK_BASE}/update?token=${encodeURIComponent(token)}&v${encodeURIComponent(pin)}=${encodeURIComponent(value)}`;
    const resp = await fetch(url, {method: "GET"});
    const txt = await resp.text();
    if (!resp.ok) return res.status(502).json({error: "blynk_error", body: txt, status: resp.status});

    await db.collection("Devices").doc(deviceId).update({lastSeen: admin.firestore.FieldValue.serverTimestamp()});
    return res.json({ok: true, blynk: txt});
  } catch (err) {
    console.error(err);
    return res.status(500).json({error: "internal", message: err.message});
  }
});
