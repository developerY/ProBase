# GoSwift Software Requirements Specification (SRS)

## 1. Product Perspective
GoSwift is a non-medical mobile and wearable application designed to help users track and moderate their caffeine consumption by providing deterministic decay metrics. 

## 2. Functional Requirements

### 2.1 Caffeine Intake Logging
* **REQ-1.1**: The system must allow users to log a caffeine dose (in milligrams).
* **REQ-1.2**: The system must record the time of the dose.
* **REQ-1.3**: The system must support modifying or deleting previously logged doses.
* **REQ-1.4**: The system must provide quick-log buttons for standard dose sizes on mobile and Wear OS.

### 2.2 Caffeine Pharmacokinetics (Decay Calculation)
* **REQ-2.1**: The system must deterministically calculate the remaining caffeine in the user's body at any given time using an exponential decay mathematical model.
* **REQ-2.2**: The system must utilize a customizable half-life parameter (default 5.0 hours).
* **REQ-2.3**: The system must project an exact clearance time, indicating when caffeine levels drop below the user's configurable sleep threshold.
* **REQ-2.4**: The system must safely handle timezone changes and Daylight Saving Time boundaries for midnight-to-midnight aggregations.

### 2.3 Health Integration (Android Health Connect)
* **REQ-3.1**: The system shall request explicit user permissions before accessing any local health datastores.
* **REQ-3.2**: The system must write logged caffeine intake back into Android Health Connect as Nutrition Records (if consented).
* **REQ-3.3**: The system must read physiological data (Heart Rate, HRV, Sleep) and visually correlate it against caffeine load (for informational purposes only).

### 2.4 Bounded AI Advisory
* **REQ-4.1**: The system must include an opt-in generative AI agent that reviews caffeine aggregation trends.
* **REQ-4.2**: The system must securely redact physiological data before making network/AI requests (Privacy Wall).
* **REQ-4.3**: The system must gracefully fallback to offline deterministic calculation when offline or opted out.

## 3. Non-Functional Requirements
* **NFR-1**: The app must operate perfectly offline (with the exception of Cloud AI interactions).
* **NFR-2**: All application databases must not be backed up to generic cloud storage (for HIPAA/GDPR alignment).
* **NFR-3**: The UI must adaptively scale to Mobile phones, Foldables/Tablets, and Wear OS watches.
