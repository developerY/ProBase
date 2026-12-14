# Google Play Data Safety Form Answers

1. **Does your app collect or share any of the required user data types?**
   No. GoSwift processes data on-device. If the user explicitly opts into the Cloud AI feature, a sanitized, anonymous payload of basic numbers (with no PII, Account Info, or Health Data) is generated. Because no Health/Fitness data, identifiable data, or personal info is collected off-device, the app does not "collect" data per Google's definition (off-device transmission). 

2. **Is all of the user data collected by your app encrypted in transit?**
   Yes. The optional Cloud AI request operates strictly over HTTPS.

3. **Do you provide a way for users to request that their data be deleted?**
   Yes. Because GoSwift is a local-first application, users can delete all of their data instantly by clearing the app's data in system settings or uninstalling the app.

## Data Types (Health Connect)
- **Health info (Health Connect)**: Processed On-Device only. Not transmitted off-device. Not shared. Purpose: App functionality.
- **Fitness info (Health Connect)**: Processed On-Device only. Not transmitted off-device. Not shared. Purpose: App functionality.

*Note: Since Health Connect data never leaves the user's device, under Google Play's Data Safety guidelines, this data is not considered "Collected" or "Shared."*
