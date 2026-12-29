# BE-019 · Keep payment failures diagnosable without sensitive fields

Security · Safe operational logging · Refresh · 20–30 minutes

## Request

Support needs to correlate provider failures across retries. Review the proposed logging fields and give the team a safer event.

## Starting point

The proposed event includes attempt ID, correlation ID, duration, timeout reason, full Authorization header, checkout email and raw provider response. The identifiers are opaque internal values. Simulate a timeout and a provider error that puts an echo of the email into its response text. Operators need to identify attempts and see timeout versus provider error.

## Learning and work steps

1. **Recall.** Which minimum fields would let an operator correlate retries and distinguish the fault?
2. **Read · 4 min.** [Security events](../../../topics/security/07-secrets-logging-and-secure-sdlc.md#security-events) — Which context can support incident triage while keeping personal or secret values out?
3. **Work.** Write the structured event for both cases and design an assertion against captured log fields. If interrupted, split the field list into required and omitted.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit both event examples and two assertions using synthetic markers. Include how to preserve enough detail to investigate repeat failures.

## Hints and feedback

<details>
<summary>Hint</summary>

Treat text received from the provider as data with an unknown shape.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Use the opaque IDs, duration and a controlled reason code. Exclude credentials, raw provider bodies and unnecessary email. An assertion can check that a known synthetic secret/email marker never appears while the event keeps the identifiers and reason code.

</details>
