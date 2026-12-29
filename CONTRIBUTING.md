# Contributing

Fork the repository and adapt the notes and examples for your own study
under the terms in [LICENSE](./LICENSE).

## Direct Contributions

Focused corrections, broken-link fixes, and improvements to existing
examples are welcome as pull requests. For a new topic, lab, or major
reorganization, open an issue first to discuss scope.

## Code Examples

Pair implementation examples in modern Java and Kotlin. Use the same inputs,
business rules, and observable behavior in both versions. Use JDK 25 LTS
for both versions and label any preview features.

Teach language-specific APIs with their native syntax and show the closest
equivalent when it helps explain the behavior. Protocol, query, shell, and
configuration examples use their own formats.

## Documentation Verification

Before proposing documentation changes, run:

```bash
node scripts/verify-markdown.mjs
```

It checks repository-local Markdown links and heading anchors. It deliberately
does not request external URLs, because external documentation can be
temporarily unavailable even when the repository link is correct.
