#define BLYNK_TEMPLATE_ID "TMPL3oovsmz1N"
#define BLYNK_TEMPLATE_NAME "ESP32"

#include <WiFi.h>
#include <BlynkSimpleEsp32.h>

char ssid[] = "Airtel_SWIDO";
char pass[] = "SESPL@12345";
char auth[] = "rayznYaz--ud29qeW9dy1XFD2-oLA6m1";

#define LED_PIN 4 

const char* ntpServer = "pool.ntp.org";
const long gmtOffset_sec = 19800; // set your offset if needed
const int daylightOffset_sec = 0;

unsigned long blinkInterval = 0;     // ms between toggles
unsigned long blinkEndTime = 0;      // millis() when blink should stop (0 = running indefinitely)
unsigned long lastBlinkToggle = 0;
bool blinking = false;
bool ledState = false;

// timer schedule
bool timerArmed = false;
unsigned long timerActionAtMs = 0; // epoch milliseconds to trigger
String timerAction = "off";        // "on" or "off"

void startNTP() {
  configTime(gmtOffset_sec, daylightOffset_sec, ntpServer);
}

unsigned long currentEpochMillis() {
  struct timeval now;
  gettimeofday(&now, NULL);
  unsigned long ms = (unsigned long)now.tv_sec * 1000UL + (unsigned long)(now.tv_usec / 1000);
  return ms;
}

// -- Blynk handlers --

BLYNK_WRITE(V1) {
  int v = param.asInt();
  if (v == 1) {
    digitalWrite(LED_PIN, HIGH);
    ledState = true;
  } else {
    digitalWrite(LED_PIN, LOW);
    ledState = false;
  }
  // stop blinking if a direct set happens
  blinking = false;
}

BLYNK_WRITE(V2) {
  // blink command arrives as "interval:duration" in ms, e.g., "500:5000"
  String s = param.asString();
  if (s.length() == 0) return;
  // parse
  int colon = s.indexOf(':');
  if (colon < 0) return;
  String intervalStr = s.substring(0, colon);
  String durStr = s.substring(colon + 1);
  long interval = intervalStr.toInt();
  long duration = durStr.toInt();

  if (interval <= 0) {
    // invalid -> stop blinking
    blinking = false;
    return;
  }
  blinkInterval = (unsigned long)interval;
  if (duration <= 0) {
    blinkEndTime = 0; // run indefinitely
  } else {
    blinkEndTime = millis() + (unsigned long)duration;
  }
  lastBlinkToggle = millis();
  blinking = true;
  // ensure LED starts ON on blink start
  digitalWrite(LED_PIN, LOW);
  ledState = true;
}

BLYNK_WRITE(V3) {
  // schedule: "action:epochMs" e.g., "on:1710000000000"
  String s = param.asString();
  if (s.length() == 0) return;
  int colon = s.indexOf(':');
  if (colon < 0) return;
  String action = s.substring(0, colon);
  String epochStr = s.substring(colon + 1);
  unsigned long when = (unsigned long) (epochStr.toInt()); // may need cast for large epoch
  if (when <= 0) return;

  timerAction = action;
  timerActionAtMs = when;
  timerArmed = true;

  Serial.printf("⏰Timer scheduled\n");
}

// Setup
void setup() {
  pinMode(LED_PIN, OUTPUT);
  digitalWrite(LED_PIN, LOW); // default OFF (adjust if inverted)

  Serial.begin(115200);
  delay(100);

  WiFi.begin(ssid, pass);
  Serial.print("Connecting WiFi");
  int waitCount = 0;
  while (WiFi.status() != WL_CONNECTED && waitCount < 30) {
    delay(500);
    Serial.print(".");
    waitCount++;
  }
  Serial.println();

  startNTP();

  Blynk.begin(auth, ssid, pass);
  Serial.println("Blynk begin");
}

// Main loop
void loop() {
  Blynk.run();

  // blinking handler
  if (blinking && blinkInterval > 0) {
    unsigned long now = millis();
    if (now - lastBlinkToggle >= blinkInterval) {
      lastBlinkToggle = now;
      // toggle
      ledState = !ledState;
      digitalWrite(LED_PIN, ledState ? HIGH : LOW);
    }
    // check end time
    if (blinkEndTime != 0 && now >= blinkEndTime) {
      blinking = false;
      // leave LED OFF after blink ends (or set to last state)
      digitalWrite(LED_PIN, LOW);
      ledState = false;
    }
  }

  // timer handler: check if timer armed and time reached (compare epochs)
  if (timerArmed) {
    unsigned long nowEpochMs = currentEpochMillis();
    if (nowEpochMs >= timerActionAtMs) {
      // execute action
      if (timerAction == "on") {
        digitalWrite(LED_PIN, HIGH);
        ledState = true;
      } else {
        digitalWrite(LED_PIN, LOW);
        ledState = false;
      }
      // disarm
      timerArmed = false;
      Serial.printf("Timer executed");
    }
  }
}
