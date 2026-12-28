# Play Console Data Safety Answers: AshBike Phone and Watch

Draft answers based on the code as of December 2026. They must match
[the privacy policy](../data_and_privacy/PRIVACY_POLICY_PUBLIC.md). Review them against
[Google's definitions](https://support.google.com/googleplay/android-developer/answer/10787469)
before submitting; the developer is responsible for the final answers.

## Overview questions

| Question | Answer |
|---|---|
| Does the app collect or share required data types? | Yes |
| Is all collected data encrypted in transit? | Yes. OpenWeather, Yelp, and Firebase all use HTTPS. |
| Can users create an account? | No |
| Can users request that data is deleted? | **Decide first.** Answer Yes only if you will act on emailed requests for Firebase data. |

## Data types to declare

| Data type | Collected | Shared | Optional? | Purpose | Source |
|---|---|---|---|---|---|
| Precise location | Yes | Yes | No | App functionality | OpenWeather (automatic on the phone, on tap on the watch), Yelp (on tap), Google geocoding |
| Approximate location | Yes | Yes | No | App functionality | Same requests when the user grants approximate only |
| Crash logs | Yes | No | Yes | Analytics | Crashlytics |
| Diagnostics | Yes | No | Yes | Analytics | Crashlytics |
| App interactions | Yes | No | Yes | Analytics | Google Analytics for Firebase |
| Device or other IDs | Yes | No | Yes | Analytics | Firebase installation and app instance IDs |

**Why location is marked as shared.** Google exempts user-initiated transfers and transfers made after
a prominent disclosure and consent. The café search and the new disclosure screen may qualify, but
declaring sharing is the safer answer. Do not claim "ephemeral processing", because we do not control
how long OpenWeather or Yelp keep the data.

**Why Firebase is not marked as shared.** Google acts as a service provider for it. Confirm this
against the data-sharing settings in your Google Analytics property.

## Not declared

These stay on the device, so Google does not require them: ride history, name, height, weight,
settings, QR code contents, and records written to Health Connect. Health Connect has its own
declaration.

## Watch app

The watch app uses the same package name, so these answers cover it too. It has Firebase analytics and
crash reporting turned off. Heart rate is shown on the watch and is not saved or sent.
Opening Weather on the watch sends its location to OpenWeather. Rides go to the
user's own phone through the Wearable Data Layer; confirm how Google's definitions treat that transfer.

## Check before submitting

- [ ] Google Analytics event retention is set to 2 months, as the policy states
- [ ] Google Analytics data sharing and Google signals are off
- [ ] Google's own disclosure for the Maps SDK adds nothing to this table
- [ ] The updated policy is live at the public URL
- [ ] Health Connect declaration lists only distance, exercise, and total calories; the phone no longer requests heart rate
- [ ] If the watch app is released: the Play health declaration covers its heart rate permission (live display only)
