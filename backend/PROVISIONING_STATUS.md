# Ark Backend Provisioning Status

Last checked: 2026-12-03 (Asia/Kolkata)

## Completed infrastructure

- D1 database `thearkspadata` is present. Read-only verification confirms the Admin credential, sessions, login throttling, appointments, audit, backups, revisions and storage tables exist.
- Approved website defaults were seeded; multi-person appointment columns were smoke-tested.
- R2 bindings and dependencies have been removed from Worker source and configuration.
- Worker `the-ark-spa-api` is deployed with D1 binding, Admin email and the GitHub Pages origin.
- Worker session secret is provisioned.
- The `ADMIN_SETUP_CODE` Worker secret is now provisioned. Its value is not stored in this repository.
- One-time bootstrap endpoint and setup page `admin-setup.worker.html` are deployed/staged; it hashes the chosen password using PBKDF2-SHA-256 and closes bootstrap after first account creation.
- Staged public/Admin pages and API adapters remain separate from original live pages.
- Personal Admin PWA now lives under `personal-admin/`; its manifest and service worker scope are limited to that directory. The legacy root entry unregisters only the old Ark root-scoped worker and redirects to the isolated app.

## Remaining before acceptance / live cutover

- Create the first Admin credential through the one-time setup page using the privately delivered setup code and a password of at least 14 characters. The D1 `admin_credentials` table was checked and is currently empty; no Admin password has been created.
- Verify Worker health and actual browser API requests, then test login/logout/session expiry/throttling, content edits, appointments, image upload/read/delete and backup export/read-back.
- Test Android Chrome and desktop installation/use, including static-site fallback on API outage.
- Verify GitHub Pages has published the latest app files and test the deployed app URL.
- Only after all tests pass, promote staged HTML to live filenames. Keep original Supabase project and original HTML files for rollback.

## Limits

- Public image uploads are limited to 1 MB each to fit D1 row-size constraints.
- D1 quotas and provider outages remain possible; download periodic backups and keep an independent copy.
- No R2 subscription, bucket, GitHub write token or paid storage service is required.
- Worker deployment is active; Admin password initialization, end-to-end acceptance and live website cutover are not complete.
