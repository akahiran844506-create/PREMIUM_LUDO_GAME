# Online multiplayer setup status

Online multiplayer is not implemented or activated in this build. There are no room buttons that simulate a server, and the Android manifest has no network permission.

## Provider evaluation and recommendation

Supabase is the recommended first option because the free plan currently includes Edge Function invocations and Realtime quotas, which can support a small prototype without adding payment details. Current published limits include 500,000 Edge Function invocations/month, 2 million Realtime messages/month, 200 peak Realtime connections, and 500 MB database per project; free projects pause after a week of inactivity. [Supabase plan details](https://supabase.com/docs/guides/platform/billing-on-supabase), [free project behavior](https://supabase.com/kb/faqs/platform/free-postgres-for-side-projects).

Firebase offers a Spark no-cost plan, but Cloud Functions require the Blaze billing plan, so deploying the server-authoritative move validator would require a linked billing account and can incur usage charges. [Firebase plan comparison](https://firebase.google.com/docs/projects/billing/firebase-pricing-plans).

These quotas can change. Monitor use and check provider terms before launch; no service is claimed to be unlimited or permanently free.

## Recommended architecture

Use Supabase Realtime for room presence and state delivery, with a Supabase Edge Function as the authority for creating rooms, rolling dice, accepting a move, and advancing the match. Clients should subscribe to committed snapshots, submit intent with a room ID, player ID, action ID, and expected state version, and never supply an accepted dice result. The function validates turn ownership, legal token index, authoritative random dice, exact move rules, and the version before committing. Unique action IDs and state versions prevent duplicate or stale actions. Reconnection fetches the latest committed snapshot. Host departure should transfer host role to the earliest remaining player; if no players remain the room expires.

Firebase is also viable, but secure authoritative turns require callable Cloud Functions and restrictive Firestore rules; a client-only Realtime Database design is not acceptable. Both products have changing free quotas and usage limits. Neither should be described as unlimited or permanently free. Check the current pricing and quota pages before deployment.

## Required implementation before enabling online mode

1. Create a Supabase project and Edge Function project; set function secrets only through Supabase secret configuration.
2. Implement schema for rooms, members, state version, action IDs, timestamps, and expiry, with row-level security that denies clients direct authoritative state writes.
3. Implement and deploy server-side rule validation and server-side dice generation, including request throttling and room-code collision checks.
4. Add Android auth/session handling and a repository using HTTPS and Realtime subscriptions. Use only publishable client configuration in the app; service-role keys must stay server side.
5. Add integration tests for synchronization, duplicate actions, host disconnect, and reconnection against a disposable backend project.
6. Add the project URL and anon/publishable key through secure build configuration, then enable network permission and room UI.

No credentials were available in this workspace. There is no backend project or online APK to test. Free-tier availability and quotas are subject to provider changes.
