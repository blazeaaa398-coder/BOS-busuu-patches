# BOS audit — Busuu + Google Photos patches (2027-01-01)

Upstream: kasimeka/morphe-patches stable **v1.3.5** (toolkit fixes #10
trash-provider resolution + #12 Safe Offload stale clearance, cherry-picked
7c88647 + 8524d43 onto bos-v1.3.12; audited CLEAN 2027-01-02). This fork (v1.3.13)
keeps Busuu + Google Photos and cuts CIB Pay whole (source dir and the
`-PincludeCibPay` opt-in). Earlier BOS trim (v1.3.2) was Busuu only;
Google Photos was re-added 2027-01-01 at the owner's request after audit.

## Patches (7)

- Busuu `com.busuu.android.enc` 32.44.1(1717099): Enable Premium (ON).
- Google Photos `com.google.android.apps.photos`
  8.3.0.1032258758 / 8.4.0.1038368332:
  Unlimited backup (ON, Pixel spoof, 0-quota backup),
  GmsCore support (ON, renames package to
  `app.morphe.android.apps.photos`, separate app beside stock, sign-in
  via MicroG-RE), Storage toolkit (ON), AMOLED dark theme (ON),
  Timeline folder filter (OFF), Custom branding (OFF).

## Audit

- No trackers/analytics SDK added; tracker greps = 0.
- Extension network is Google-bound only: fonts.gstatic.com,
  googleusercontent/photos.googleapis.com media (OAuth Bearer only to
  the exact initial host, redirects re-validated),
  googleapis.com userinfo/auth scopes, Google CDN AI models
  (host allowlist + SHA-1 verify).
- **AI model auto-download is ON by upstream default** and kept ON at
  the owner's explicit request: on launch, on-device AI models download
  from Google CDN.
- Permissions added: MANAGE_EXTERNAL_STORAGE,
  FOREGROUND_SERVICE(_DATA_SYNC).
- Unlimited backup is a Pixel device spoof; account/ToS risk is
  Google's call, accepted knowingly by the owner.
- Built via GitHub Actions; **not device-tested** by BOS.
- Unsigned by the upstream key; Morphe Manager may show a different signer.
