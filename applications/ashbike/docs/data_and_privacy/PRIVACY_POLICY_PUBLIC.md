# Privacy Policy for AshBike

**Last Updated:** December 2026

This Privacy Policy applies to the AshBike Android application (`com.zoewave.probase.ashbike`), published by **ZoeWave** ("we", "us", "our"). It explains what data the app uses, where that data goes, and how you can control it.

**In short**

* Your ride history and rider profile are stored on your device. We do not run servers that receive them.
* Some features send your location to other companies: **OpenWeather** for weather, **Yelp** for cafés, and **Google** for maps and place names.
* Crash reports and usage statistics go to **Google Firebase**. You can turn both off in Settings.
* We do not sell your data or show ads, and you do not need an account.

---

## 1. Location

AshBike asks for precise and approximate location. You choose which to allow. Rides cannot be measured with approximate location only.

### How it is used on your device

* To measure speed, distance, and elevation, and to record your route during a ride.
* A ride keeps recording when the screen is off, using a foreground service with a notification. Recording ends when you stop the ride.
* When the dashboard opens, the app gets your current position to show it on the dashboard and fetch the weather.
* The app does not request Android's background location permission.

### When it leaves your device

| Recipient | What is sent | When | Why |
|---|---|---|---|
| [OpenWeather](https://openweather.co.uk/privacy-policy) | Your current coordinates | When the phone dashboard opens, or when you open Weather on the watch | To show local weather |
| [Yelp](https://terms.yelp.com/privacy/en_us/) | Coordinates and a search radius: your current position, or the centre of a saved ride | Only when you tap to find cafés | To list nearby cafés |
| [Google](https://policies.google.com/privacy) (Maps) | The map area being viewed, and technical data described in Google's policy | When a map is shown | To draw maps |
| [Google](https://policies.google.com/privacy) (Android geocoding service; the provider can vary by device) | One coordinate from a saved ride | When you open a ride's details | To show a place name |

We do not send your name, profile, or ride history with these requests. As with any internet request, the recipient also receives your IP address. Each company handles the data under its own privacy policy. Requests to OpenWeather and Yelp are encrypted in transit.

If you do not want location used at all, you can refuse the permission or remove it later in Android Settings. AshBike cannot be used without location.

---

## 2. Ride History and Rider Profile

* Rides, routes, statistics, your settings, and the name, height, and weight you enter are stored in the app's private storage on your device.
* Height and weight are optional, and are used only to estimate calories.
* If you use AshBike on a Wear OS watch, completed rides are sent from the watch to your phone through Google Play services.
* If you allow it, the watch reads your heart rate and shows it on the watch. Heart rate is not saved or shared.
* The watch app does not send analytics or crash reports.
* AshBike excludes its data from Android cloud backup and device-to-device transfer. Your rides, profile, and settings will not move to a new phone.

---

## 3. Health Connect

If you grant permission, and only when you choose to sync, AshBike writes completed rides to Android Health Connect on your device:

* Exercise session (`WRITE_EXERCISE`)
* Distance (`WRITE_DISTANCE`)
* Total calories burned (`WRITE_TOTAL_CALORIES_BURNED`)

AshBike does not read any data from Health Connect. Other apps you have authorised in Health Connect may read what AshBike writes. We do not use health data for advertising or sell it.

---

## 4. Other Permissions

* **Notifications:** requested when you start a ride, to show ride status while recording. You can refuse and still record.
* **Camera:** the QR scanner in Settings is provided by Google Play services, which processes the image on your device and returns only the code's contents to AshBike. AshBike does not record or store camera images.

---

## 5. Crash Reports and Usage Statistics

The AshBike phone app uses Google Firebase. Both services are **on by default**, and each can be turned off in **Settings**.

* **Firebase Crashlytics:** crash details, device model, operating system version, app state, and an installation identifier.
* **Google Analytics for Firebase:** app usage events, basic device information, approximate region derived from IP address, and an app instance identifier.

Advertising ID collection is disabled. We use this information only to fix problems and improve the app. See [Firebase privacy information](https://firebase.google.com/support/privacy).

---

## 6. Retention and Deletion

* **On your device:** data is kept until you delete it. You can delete single rides or all ride history in **History**. Clearing the app's storage or uninstalling AshBike removes everything it stored on that device.
* **Health Connect:** records stay there after you delete a ride or uninstall AshBike. Remove them in Health Connect.
* **Crash reports:** kept by Firebase for 90 days.
* **Usage statistics:** event data is kept by Google Analytics for 2 months.
* **OpenWeather, Yelp, and Google:** retention is set by each company's privacy policy.

To ask about or request deletion of data, email us at the address below. We do not hold your rides or profile, so we cannot retrieve or delete them for you.

---

## 7. Security

Data on your device is kept in private app storage protected by Android.

---

## 8. Changes and Contact

We will update this page and its date when our practices change.

* **App:** AshBike (`com.zoewave.probase.ashbike`)
* **Developer:** ZoeWave
* **Email:** developer@zoewave.com
