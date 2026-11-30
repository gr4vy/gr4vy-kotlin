# QA run: sandbox challenge capture in AppCompat hosts (2026-11-30)

- **Change under test:** [#43](https://github.com/gr4vy/gr4vy-kotlin/pull/43), which watches the AndroidX fragment manager too, so the sandbox challenge can be captured in an `AppCompatActivity`. Stacked on [#38](https://github.com/gr4vy/gr4vy-kotlin/pull/38). [ADR 0008](../adr/0008-sandbox-challenge-screen-can-be-captured.md).
- **Build:** #43's head `1d4db3b`, published to Maven Local as 1.3.0, in gr4vy-kotlin-client-app at [#4](https://github.com/gr4vy/gr4vy-kotlin-client-app/pull/4)'s head (`3eac250`), with the `qa_*` seeding hook applied locally in both host activities.
- **Where:** Android emulators: Galaxy_S26_Ultra AVD (Android 17) for the matrix, Intermission_TV AVD (Android 12) for the no-AndroidX check. Spider sandbox, merchant `default`, Visa challenge card, GBP.
- **Server probe:** skipped. This change sends nothing new to Core API.

## Verdict

**Passes.** The challenge was captured in both host activities, and an app with no AndroidX fragments runs the challenge without a class-loading error.

## Rows 3, 4 and 7 in both hosts, and row 8

"Captured" means the screenshot taken while the 3DS SDK's screen was up shows that screen (the challenge's blue Submit button, or the loading screen), not black.

| # | Case | Host | Result | Captured | Pass |
|---|---|---|---|---|---|
| 3 | Challenge, completed | component | `type: challenge`, `transaction_status: N` | ✅ | ✅ |
| 4 | Challenge, cancelled | component | `attempted: true`, `user_cancelled: true` | ✅ (loading screen) | ✅ |
| 7 | Challenge, timed out | component | `attempted: true`, `timed_out: true`, `transaction_status: null` (11:21:57 → 11:26:57 UTC) | ✅ | ✅ |
| 8 | Challenge, completed | appcompat | `type: challenge`, `transaction_status: N` | ✅ | ✅ |
| 4 | Challenge, cancelled | appcompat | `attempted: true`, `user_cancelled: true` | ✅ | ✅ |
| 7 | Challenge, timed out | appcompat | `attempted: true`, `timed_out: true`, `transaction_status: null` (11:27:47 → 11:32:49 UTC) | ✅ | ✅ |

## No AndroidX fragments

Copilot asked on #43 whether the `AndroidxHook` class breaks apps that don't have `androidx.fragment`, since the SDK only has it `compileOnly`. A minimal app answered it: a plain `android.app.Activity`, with only `gr4vy-kotlin` and `kotlinx-coroutines-android` on its runtime classpath (`Class.forName("androidx.fragment.app.FragmentActivity")` fails), built as an R8 release APK.

| Android | Result | Captured | Pass |
|---|---|---|---|
| 17 | `tokenized=true`, `challenge`, `N` | ✅ | ✅ |
| 12 | challenge shown; no `NoClassDefFoundError` or `VerifyError` | ✅ | ✅ |

ART resolves `AndroidxHook`'s superclass only when the class is first used, and the `FragmentActivity` check means it never is in such an app.

## Not covered

- Rows 1, 2, 5 and 6: this change doesn't touch them, and [the 1.3.0 run](2026-11-17-1.3.0-preferred-scheme.md) and [#38's run](2026-11-17-sandbox-challenge-screen-capture.md) cover them.
- Production: the hooks are only created for `Gr4vyServer.SANDBOX`, which the unit tests pin.
