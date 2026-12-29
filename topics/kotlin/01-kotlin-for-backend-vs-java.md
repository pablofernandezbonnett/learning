# Kotlin Compared With Java

Kotlin builds on familiar JVM and service design decisions.

The useful question is:

> what changes in the way I express backend code, and which changes actually improve it?

---

## 1. What Carries Over From Java

Most backend judgment does not change:

- API design
- transaction boundaries
- concurrency tradeoffs
- source of truth decisions
- debugging and production reasoning

Kotlin mostly changes:

- how nullability is expressed
- how much ceremony DTO and state modeling requires
- how async code can be written

---

## 2. The Smallest Useful Kotlin Example

This is a good minimal contrast with Java DTO and null handling:

```java
record ProductDto(String id, String name, int priceYen) {}

Optional<ProductDto> findProduct(String id) {
    return repository.findById(id);
}

// Inside the caller:
var product = findProduct("sku-1")
    .orElseThrow(() -> new ProductNotFoundException("sku-1"));
```

```kotlin
data class ProductDto(
    val id: String,
    val name: String,
    val priceYen: Int,
)

fun findProduct(id: String): ProductDto? = repository.findById(id)

val product = findProduct("sku-1") ?: throw ProductNotFoundException("sku-1")
```

What this shows immediately:

- `data class` removes DTO ceremony
- `ProductDto?` makes nullability explicit
- Elvis operator makes the not-found path compact and clear

That is the core of why Kotlin often feels better for backend code before you even touch
coroutines.

---

## 3. The Biggest Improvements Over Java

If you only want the shortest useful Kotlin backend baseline, start here:

- explicit nullability in method signatures
- `data class` for DTOs and simple responses
- sealed classes plus `when` for closed states such as payment or validation results
- straightforward collection and mapping code
- Spring-aware interop details, especially validation, Jackson, and proxy-related setup

That set is enough to write normal Kotlin service code productively without
reaching for advanced language features.

### Null safety

This is the highest-value difference.

- `String` means non-null
- `String?` means nullable

That improves:

- repository return types
- DTO contracts
- service branching

### Data classes

Great for:

- request and response objects
- projections
- simple state holders

### Sealed classes

Very strong for:

- payment results
- validation outcomes
- workflow states

### Extension functions

Useful when restrained.
Dangerous when overused.

Short rule:

> extension functions should improve readability, not hide important behavior

---

## 4. Spring + Kotlin Reality

Kotlin plus Spring is productive, but there are a few rules you must remember:

- class-based Spring proxies need open classes; `plugin.spring` commonly supplies that
- JPA entities need a suitable no-argument constructor; `plugin.jpa` commonly supplies that
- validation annotations on data classes often need `@field:`
- Jackson needs `jackson-module-kotlin` to handle common Kotlin DTO
  constructor and nullability metadata

That means the language is cleaner, but the framework still has runtime rules.

Practical consequence:

- Kotlin is excellent for request and response models
- Kotlin is excellent for service-layer branching and workflow modeling
- JPA entities still deserve care because the persistence model has framework constraints, not just language syntax

---

## 5. What To Use First In A Real Service

Strong default:

- use Kotlin data classes for request and response models
- make nullability explicit instead of relying on convention
- use sealed results when the set of outcomes is genuinely closed
- keep controller and service code straightforward before reaching for advanced idioms
- adapt Java or Spring boundaries into explicit Kotlin types early

Weak approach:

- trying to use every interesting Kotlin feature immediately

Better approach:

- use the two or three language features that remove the most Java ceremony and reduce the most ambiguity

---

## 6. Coroutines: Useful, Not Mandatory Everywhere

Coroutines are one of Kotlin's strongest features, but they are not a reason to rewrite
every backend in async style.

Good use cases:

- coordinating multiple independent I/O calls
- replacing awkward callback or future orchestration
- writing clearer async flows than a heavy reactive chain

Be careful with:

- blocking libraries
- transaction boundaries
- thread-local assumptions

Short rule:

> use coroutines where they simplify concurrency, not where they only add novelty

Use [03-kotlin-coroutines-for-backend.md](./03-kotlin-coroutines-for-backend.md)
when you want the backend-specific coroutine mental model, defaults, and
tradeoffs in one place.

---

## 7. Where Java Is Still A Good Choice

A strong answer is not "Kotlin good, Java bad."

Better framing:

- Java is more verbose but still very strong
- Kotlin improves correctness and readability in many service layers
- the choice depends on team habits, platform conservatism, and existing codebase shape

That is both more accurate and more useful in practice.

---

## 8. Further Reading

- Kotlin null safety:
  https://kotlinlang.org/docs/null-safety.html
- Kotlin coroutines guide:
  https://kotlinlang.org/docs/coroutines-guide.html
- Spring Boot Kotlin support:
  https://docs.spring.io/spring-boot/reference/features/kotlin.html
