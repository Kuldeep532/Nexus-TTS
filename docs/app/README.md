# Nivara Web App

The web app is served from this folder at `/app/`.

## Included in this first implementation
- Mobile-friendly app shell with Home, Records, Health Guide, Ask Nivara and Settings.
- Local profile setup, period records, symptom notes and daily check-ins.
- Optional Pregnancy Mode switch and due-date note.
- Offline health guide and offline question matching using the repository's current CSV libraries.
- AES-GCM encrypted local browser records, password-based unlock, JSON export and restore, and local record deletion. Backups are encrypted separately with a password chosen by the user. The password cannot be recovered; users should keep it safe.
- PWA manifest and service worker cache for the app shell and bundled CSV files.
- Screen-reader landmarks, labelled controls, keyboard focus styles, skip link and live status messages.

## Important limitations before public launch
- This web implementation is an initial port, not a verified one-to-one replacement for every Android feature.
- Browser records are encrypted in IndexedDB using AES-GCM with a password-derived key. The password is required again when reopening the app. Earlier unencrypted browser records are migrated into the encrypted store after the user sets a password. This is not the same as Android Keystore-backed protection; anyone who knows the password or can access an unlocked session may access records.
- Browser notification scheduling and background reminders are not implemented. A browser cannot reliably promise Android-style scheduled reminders while closed.
- Browser biometric support is not implemented. WebAuthn availability varies by browser and device and is not automatically equivalent to Android biometric-protected storage.
- Cycle estimates are approximate calendar estimates only. Pregnancy Mode is an informational toggle; it does not assess pregnancy or maternal health.
- Manual accessibility, offline, data export/restore and real-device testing is still required.

## Deployment
The repository's existing website is published from `docs/`. The existing GitHub Pages publishing workflow is manual-only and publishes this folder. The existing Vercel project can also publish the same `docs/` folder when manually deployed. No automatic GitHub Actions trigger has been added.
