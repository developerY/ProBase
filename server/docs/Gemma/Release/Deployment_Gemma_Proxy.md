# Gemma Proxy Deployment Guide (Server-Side)

## Overview
This document covers the deployment and setup of the zero-cost Cloudflare Worker proxy used for secure, keyless AI inference using the Gemini and Gemma API. By routing requests through this proxy, we enforce Firebase App Check verification while entirely removing raw API keys from the Android client, neutralizing scraping and quota abuse.

## Current Production State
*   **Infrastructure**: Cloudflare Workers
*   **Authentication**: Firebase App Check (RS256 JWT Verification against Google JWKS)
*   **Target Models**: `gemma-4-26b-a4b-it`, `gemini-flash-lite-latest`, `gemini-3.8-flash`
*   **Timeout Bounds**: Client-side enforcement at `10_000ms` (10 seconds)
*   **Secrets Management**: Handled exclusively via Cloudflare encrypted environment variables

## Architectural Invariants
1.  **No API Keys on Client**: The Android APK (KoColor) must never compile with or request the raw `GEMINI_API_KEY`.
2.  **App Check Enforcement**: Every proxy execution must extract and strictly validate the `X-Firebase-AppCheck` HTTP header against the Google JWKS (`https://firebaseappcheck.googleapis.com/v1/jwks`).
3.  **Model Restrictions**: The worker proxy restricts model invocation payload variables. Only whitelisted Google models will successfully bridge to the Generative Language API.
4.  **Error Transparency**: Invalid App Check JWTs, missing prompts, or Google capacity overloads (503s) are transparently returned to the Android client with exact status codes (401, 400, 503) so the client's `Gemma4Rest` engine can properly execute local fallback or exponential backoff behavior.

## Deployment Steps

1.  **Firebase Registration**
    *   Ensure your active Firebase Project Number (`FIREBASE_PROJECT_NUMBER`) is recorded.
    *   Ensure Play Integrity App Check is active on the Firebase console.
2.  **Wrangler Initialization**
    *   Scaffold the worker directory using `npm create cloudflare@latest . -- --type=hello-world --ts --no-deploy`.
    *   Install the JSON Web Token validation dependency: `npm install jose`.
3.  **Environment Variables (`wrangler.jsonc`)**
    *   Map `FIREBASE_PROJECT_NUMBER` under the `vars` block to the Firebase project recorded in Step 1.
4.  **Secure Injection**
    *   Run `npx wrangler secret put GEMINI_API_KEY`.
    *   Paste the raw `AIzaSy...` key generated from Google AI Studio.
5.  **Publish**
    *   Execute `npx wrangler deploy`. The worker is now live at `https://kocolor-gemma-proxy.<subdomain>.workers.dev`.
