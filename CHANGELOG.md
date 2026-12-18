# Changelog

What changed in each release of the Gr4vy Native SDK for Kotlin. The Release workflow publishes a version's section as its GitHub release notes, and the [docs](https://docs.gr4vy.com/updates/kotlin) show them. Add the section in the PR that bumps the version: see [RELEASE.md](RELEASE.md).

Each section uses some of these headings, in this order: `Breaking changes`, `Added`, `Changed`, `Fixed`. Every entry is a list item, written for a merchant's developer. Links may only go to `github.com/gr4vy` or `docs.gr4vy.com`.

## 2.0.2 - 2026-12-18

### Fixed

- With `debugMode` off, the SDK no longer writes to logcat. Before, it logged each request's method and URL, the 3DS steps, and its errors and warnings even with debug mode off. Debug mode on any `Gr4vy` instance turns logging on for every instance in the app. See [Debug Mode](https://github.com/gr4vy/gr4vy-kotlin#debug-mode).

## 2.0.1 - 2026-12-09

### Fixed

- A call whose coroutine scope is cancelled, for example when the user leaves the screen during `tokenize`, now ends with a `CancellationException`. Before, it ended with `Gr4vyError.NetworkError`, a `ThreeDSError` or an unattempted 3DS result. If your code catches `Exception` around an SDK call, rethrow `CancellationException` first, or a cancellation shows up as a failure. See [Cancellation](https://github.com/gr4vy/gr4vy-kotlin#cancellation).

## 2.0.0 - 2026-12-09

### Breaking changes

- `Gr4vyError` has a new case, `TokenizeInProgress`. If your app has an exhaustive `when` over `Gr4vyError` without an `else`, add a branch for it, or the app won't compile. It means a 3DS `tokenize` is already running for this checkout session; the call already running still returns its result, so you can ignore this one.

### Fixed

- In debug mode, an error response that isn't JSON now logs a fixed message instead of the response body.

## 1.3.0 - 2026-11-30

### Added

- Both 3DS `tokenize` overloads take an optional `preferredScheme`, such as `carte-bancaire`, so 3DS runs on the brand the cardholder picked on a co-badged card. The 1.2 signatures still work. If that scheme isn't set up for 3DS, `tokenize` returns `attempted = false` with no error.
- In sandbox, screenshots, screen recording and screen mirroring now show the 3DS loading and challenge screens, so you can record and demo test payments. Production is unchanged.

### Changed

- Debug mode no longer logs request or response bodies or headers. It logs each response's status and, for an error, one line with Gr4vy's error code and message.

## 1.2.0 - 2026-09-09

### Fixed

- The SDK now ships the ProGuard rules for the 3DS SDK, so a minified release build (`isMinifyEnabled = true`) no longer strips its classes and crashes during 3DS.

## 1.1.0 - 2026-04-29

### Changed

- The 3DS SDK is now Netcetera 2.6.0.0, which doesn't need BouncyCastle. Apps that also use `bcprov-jdk15to18` 1.80 or later no longer get a version conflict.

## 1.0.1 - 2026-01-19

### Breaking changes

- Fields that the API may leave out are now nullable, such as `type` and `id` on `Gr4vyResponse`, so a response without them no longer fails to parse. Code that reads them may need a null check.

## 1.0.0 - 2026-01-13

### Changed

- First stable release, supported for production. It has no functional changes from 1.0.0-beta.8.
