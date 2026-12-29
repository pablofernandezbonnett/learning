# BE-012 · Make payment outcomes explicit in Java and Kotlin

Refactoring · Records, data classes and sealed types · Refresh · 25–40 minutes

## Request

Checkout currently treats a provider timeout like a decline. Model the three supported payment outcomes so callers must handle each one.

## Starting point

The provider adapter returns a nullable Boolean alongside attempt details.
`true` means approved with a provider reference, `false` means declined with
a reason code, and `null` means outcome unknown with an existing attempt ID.
The latter case must leave checkout pending.

With JDK 25, save the compact Java source file as `Main.java` and run
`java Main.java`. For Kotlin, save it as `Main.kt`, compile with
`kotlinc Main.kt -jvm-target 25 -include-runtime -d main.jar`, and run
`java -jar main.jar`.
Both checks fail for the unknown outcome.

```java
void main() {
    expect("PAID", checkoutState(true));
    expect("DECLINED", checkoutState(false));
    expect("PENDING", checkoutState(null));
}

String checkoutState(Boolean outcome) {
    if (Boolean.TRUE.equals(outcome)) return "PAID";
    return "DECLINED";
}

void expect(String expected, String actual) {
    if (!expected.equals(actual)) {
        throw new AssertionError("Expected " + expected + ", got " + actual);
    }
}
```

```kotlin
fun main() {
    expect("PAID", checkoutState(true))
    expect("DECLINED", checkoutState(false))
    expect("PENDING", checkoutState(null))
}

fun checkoutState(outcome: Boolean?): String =
    if (outcome == true) "PAID" else "DECLINED"

fun expect(expected: String, actual: String) {
    if (expected != actual) {
        throw AssertionError("Expected $expected, got $actual")
    }
}
```

## Learning and work steps

1. **Recall.** Which data and state transition belong to each outcome?
2. **Read · 5 min.** [Sealed types and pattern matching](../../../topics/java/03-modern-java-for-backend-engineers.md#3-sealed-types-and-pattern-matching) — How would a closed set of types make missing handling visible in a switch?
3. **Work.** Replace the nullable value with outcome types and an exhaustive
   Java `switch` or Kotlin `when`. Update the three fixture calls with synthetic values such as
   reference `P-500`, reason `INSUFFICIENT_FUNDS` and attempt `A-71`.
   Run the checks again. If interrupted, write the outcome types and their data.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit the types and state mapping, including expected results PAID, DECLINED and PENDING. Explain where the attempt ID remains available.

## Hints and feedback

<details>
<summary>Hint</summary>

A decline and an uncertain result have different next operations.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Use a sealed outcome interface with three records in Java or three data classes in Kotlin. Approval retains the provider reference, decline keeps the reason, and an unknown result carries the existing attempt ID for reconciliation. Add a case to see what the exhaustive `switch` or `when` detects.

</details>
