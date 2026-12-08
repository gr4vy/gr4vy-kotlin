---
status: accepted
date: 2026-11-27
---

# A second 3DS `tokenize` for the same checkout session fails fast

A merchant app called the 3DS `tokenize` twice at the same moment for one checkout session, probably from a double tap. Both calls stored the card and both called the version endpoint, and Core API's per-session 3DS lock rejected the second version call with a 400. The SDK now rejects the second call before it sends anything. While a 3DS `tokenize` is running for a checkout session, another 3DS `tokenize` for that session throws `Gr4vyError.TokenizeInProgress`. The call already running carries on and returns its result as normal.

The check is keyed by checkout session ID and shared by every `Gr4vy` instance in the app, so it also catches an app that builds a new `Gr4vy` for each tap. It covers every 3DS `tokenize` overload, whether or not `authenticate` is set. Plain `tokenize`, without 3DS, isn't checked.

We didn't queue the second call behind the first, or hand it the first call's result. Either would hide the double submission from the merchant, and a queued call would store the card and start 3DS again once the first had finished. A distinct error lets the merchant ignore the second call on purpose.

## Consequences

- `TokenizeInProgress` is a new `Gr4vyError` subclass. Apps with an exhaustive `when` on `Gr4vyError` and no `else` need a new branch when they upgrade.
- Calls for different checkout sessions still run side by side and can still overlap on the shared 3DS state. Only a second call for the same session is blocked.
- A session stays blocked until the call holding it returns. The HTTP timeouts limit each request, and the 3DS SDK ends a challenge when the challenge timeout runs out.
- gr4vy-swift makes the same check and throws `Gr4vyError.tokenizeInProgress`.
