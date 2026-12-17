# BOS audit — Busuu patches (2026-12-17)

Upstream: kasimeka/morphe-patches, stable **v1.3.1**, main
`553d023e2dd73905234cec0427a984c05840b26f` (2026-12-15). Upstream bundle:
7 patches — 6 for Google Photos, 1 for Busuu — plus an opt-in CIB Pay patch
excluded from upstream releases (`-PincludeCibPay=true`). This fork is
trimmed to Busuu only: **1 patch**.

## Kept patch

**Enable Premium** for Busuu `com.busuu.android.enc`, target
`32.44.1(1717099)`, option `premiumTier` (`PREMIUM` default, `PREMIUM_PLUS`).
Kept verbatim from upstream (`EnablePremiumPatch.kt`, `Fingerprints.kt`);
the only supporting code kept is the `BUSUU` compatibility entry and the two
`returnEarly` overloads it calls (see below). **No extension** is bundled —
nothing runs inside Busuu beyond the patched methods themselves.

What it does at patch time (bytecode only, in Morphe):

- Both tiers: `isPremium` (in the `ApiUser` and `PremiumUser` classes,
  anchored by their `toString`/constructor strings) and
  `getHasActiveSubscription` are forced to return `true`; `getTier`
  (`ApiUserAccess`) and `UserEntity.getAccessTier` are forced to return
  `"standard"` (Premium) or `"plus"` (Premium Plus).
- Premium Plus only: `isPremiumAccount` forced `true`; course-banner state
  forced to the "hide banner" singleton `Lihj$b;->a`; lesson-state returns
  `Lnkj$c`/`Lnkj$g` (locked) rewritten to `Lnkj$f;->a` (unlocked);
  subscription state forced to `SubscriptionStateEnum.PREMIUM_PLUS`.
  These use **hardcoded obfuscated class names** (`ihj`, `nkj`) from exactly
  Busuu `32.44.1(1717099)` — expect Premium Plus to fail to patch or crash
  on any other Busuu build. The default Premium tier uses only
  name/string fingerprints, so it may survive minor updates, but that is
  not guaranteed.

## Audit of what remains

- **Network:** none. No HttpURLConnection/OkHttp/Socket/URL loading, no
  update checker, no analytics, no remote config in the kept patch, the
  compatibility entry, `PatchListGenerator` (build-time only, reads the
  built .mpp from disk) or the trimmed `BytecodeUtils`.
- **Credentials/tokens:** none read, stored or sent. No account access.
- **Spoofing:** no device, signature or identity spoofing remains. The only
  faked values are Busuu's own subscription-tier getters above.
- **Native payloads / code loading:** none — no .so/.jar/.aar/.dex in the
  kept tree (only the Gradle wrapper jar, checksum-pinned in
  `gradle-wrapper.properties`); no `loadLibrary`, no DexClassLoader, no
  reflection-based loading in kept code.
- **Injected smali:** constant returns (`const/4`, `const-string`) and, for
  Premium Plus, `sget-object` of Busuu's own enum/state singletons plus
  `instance-of` checks. No calls out to any third-party code.
- **Build:** Morphe Gradle plugin 2.0.0 / patcher 2.0.1 resolve from the
  MorpheApp GitHub Packages registry with the Actions `GITHUB_TOKEN`
  (packages: read); other dependencies (gson, guava, animalsniffer,
  gummy-bears signature) are compile-time only. The release workflow
  asserts `patches-list.json` contains exactly `Enable Premium` for
  `com.busuu.android.enc` before publishing.

## Cut

1. **Google Photos** (6 patches: Unlimited backup, GmsCore support, Storage
   toolkit, AMOLED dark theme, Timeline folder filter, Custom branding) —
   including Pixel device/feature/build-info spoofing
   (`SpoofFeaturesPatch`, `SpoofBuildInfoPatch`, `BaseSpoofBuildInfoPatch`),
   GmsCore/MicroG support, and the whole `extensions/` tree (219 files):
   the shared extension that runs inside Photos, incl.
   `creations/AuthTokens.kt` (fetches Google OAuth tokens via
   AccountManager for `photos` / `photos.image.readonly` / `photos.native`
   scopes), network downloaders (`CdnAssetDownloader`, `RemoteDownload`,
   `AvatarDownload`, `MediaStreams`, `DynamicLinkRedirectResolver`,
   `TrustedGoogleMedia`), phenotype flag seeding, diagnostics/log capture
   and the storage toolkit. None of it is needed by, or reachable from,
   the Busuu patch.
2. **CIB Pay** (`patches/src/cibpay/`, Bypass security checks) — banking-app
   security-check bypass (USB-debugging/developer-mode checks, DexGuard
   RASP no-op). Cut whole, including the `-PincludeCibPay` opt-in in
   `patches/build.gradle.kts`.
3. **Shared/universal helpers** only Photos/CIB used: `all/misc/*`
   (build-info spoofing, resource transformation), `shared/misc/*`
   (GmsCore support, settings, resource mapping), shared fingerprints,
   branding/phenotype resources, the Photos unit tests, upstream
   workflows (build/renovate), `scripts/`, `flake.nix`, FUNDING.
   `AppCompatibilities` reduced to the `BUSUU` entry (values verbatim).
4. **`BytecodeUtils.kt` trimmed** from ~1340 lines to the two `returnEarly`
   overloads Busuu calls (Boolean, String) plus their private helper, logic
   verbatim, original GPL header retained. `DevPatchRunner`,
   `ResourceUtils` and `util/resource/*` cut with their Gradle tasks;
   `kotlinx-coroutines` and `junit` dependencies dropped (unused by kept
   code), so they are no longer bundled.

## Caveats

- Target is Busuu **32.44.1(1717099)**. Current Play Busuu is newer
  (32.52.2): the Premium tier may still patch (name/string fingerprints)
  or may fail; Premium Plus is expected to break (obfuscated names).
  Even when patching succeeds, Busuu server-side entitlement checks can
  still gate content — this only flips client-side gates.
- Built via GitHub Actions; **not device-tested** by BOS.
- Unsigned by the upstream key; Morphe Manager may show a different signer.
- Version bumped 1.3.1 → 1.3.2 for the BOS trimmed release; patch code
  itself is unchanged from upstream v1.3.1.
