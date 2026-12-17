# BOS Busuu Patches

Busuu patches for use with [Morphe](https://morphe.software). BOS fork of
[kasimeka/morphe-patches](https://github.com/kasimeka/morphe-patches) v1.3.1,
trimmed to **Busuu only** — Google Photos and CIB Pay were cut (see
[BOS-AUDIT.md](BOS-AUDIT.md)).

## Install

Tap [this link](https://morphe.software/add-source?github=blazeaaa398-coder/BOS-busuu-patches)
with Morphe Manager installed, or add
`https://github.com/blazeaaa398-coder/BOS-busuu-patches` as a remote source manually.

## Patches

### Busuu (`com.busuu.android.enc` · `32.44.1(1717099)`)

- **Enable Premium** (option `premiumTier`: `PREMIUM` | `PREMIUM_PLUS`):
  unlocks client-side subscription gates. `PREMIUM` (default) uses
  name/string fingerprints and may survive minor Busuu updates.
  `PREMIUM_PLUS` additionally rewrites lesson/banner/subscription state via
  obfuscated class names from exactly `32.44.1(1717099)` and is expected to
  break on other versions. On newer Busuu (e.g. Play `32.52.2`) patching may
  fail or premium may not unlock; server-side checks can still gate features.

No extension is bundled: nothing is injected into Busuu beyond the bytecode
returns described in [BOS-AUDIT.md](BOS-AUDIT.md).

## Building

Requires JDK 21 and Android SDK `37.1` / build-tools `36.0.0`:

```sh
./gradlew :patches:buildAndroid generatePatchesList
```

## Credits & License

Fork of [kasimeka/morphe-patches](https://github.com/kasimeka/morphe-patches),
built on [MorpheApp](https://github.com/MorpheApp). Licensed under
[GPLv3](LICENSE) with Morphe Section 7 notices in [NOTICE](NOTICE).
Not device-tested by BOS; unsigned by the upstream key.
