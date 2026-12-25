# ATU ONE — Separate Administration App Live Map Integration Guide

This guide documents how your **separate Administration App** pushes real-time campus locations (especially hard-to-find labs, annexes, faculty offices, and exam halls) straight to every student's **ATU ONE** Google Map — **with zero admin UI inside the student app**.

## Firebase Connection
- **Project ID:** `gen-lang-client-0611988141`
- **Firestore Database ID:** `ai-studio-android-atuone-94997345-640a-497e-aab1-6431a038fb4e`
- **Collection:** `/campus_locations/{locationId}`
- **Auth Required:** Verified Admin Google Sign-In (`sablaizer@gmail.com` or UID in `/admins/{uid}`)

## Document Schema (`/campus_locations/{locationId}`)

```json
{
  "name": "Engineering Design Annex Lab",
  "shortLabel": "Design Lab",
  "category": "Lecture Halls",
  "cibt": false,
  "mapX": 0.72,
  "mapY": 0.44,
  "latitude": 5.55392,
  "longitude": -0.20514,
  "walkMinutesFromGate": 4,
  "distanceLabel": "280m from Tudu Gate",
  "openHours": "Mon–Fri • 8:00 AM – 6:00 PM",
  "roomsAndServices": "CAD Studio, Room E204, Lab Technician Desk",
  "directionsSummary": "Walk past B-Block and take the narrow east staircase to Floor 2.",
  "stepsFromGate": [
    "Enter through ATU Tudu Main Gate (Barnes Road).",
    "Walk straight past Central Admin toward B-Block.",
    "Turn right behind the white water tank and go up to the 2nd Floor."
  ],
  "hardToFind": true,
  "floorLevel": "2nd Floor • East Annex",
  "landmarkHint": "Behind the white water tank past B-Block stairs",
  "createdBy": "<admin-firebase-uid>",
  "createdAt": "<serverTimestamp>",
  "updatedAt": "<serverTimestamp>"
}
```

## What Happens in the Student App (Real-Time)
- Every student device listening on `campus_locations` receives the new or updated pin **instantly** (no app update needed).
- Setting `"hardToFind": true` highlights the pin in **orange** on Google Maps, adds a **"Hard to Find"** badge, surfaces it under the **"Hard to Find"** filter pill, and displays the **Floor / Wing** and **Landmark Hint** callout box.
- When students grant GPS permission, **ATU ONE** shows their live blue dot, calculates real-time distance & walking ETA to the pin, draws a dashed walking route line, and lets them launch turn-by-turn **Google Maps** navigation.
