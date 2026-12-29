# AppSec Cheatsheet for Developers

Use this reference while designing, implementing, and reviewing software. Application security (AppSec) means protecting the data and actions the software handles, including when inputs are unexpected or someone deliberately misuses a feature.

Start with the checks relevant to the change being made. Follow the linked resources when a concept needs explanation, then turn the relevant rule into a test or review check.

## Checks While Developing

| Area | What to keep in mind | A useful check |
| --- | --- | --- |
| Trust boundaries | External input includes files, messages, dependencies, and service responses. Validate type, size, format, and allowed values where data enters trusted code. | What happens with malformed, missing, oversized, or unexpected input? |
| Authentication | Establish identity using supported platform or framework mechanisms. Protect session and credential handling. | Are invalid, expired, or revoked credentials rejected where required? |
| Authorization | Check permission for the exact action and resource at the trusted boundary. A logged-in user may still lack access. | Can user A read or modify user B's resource by changing an identifier? |
| Injection | Keep data separate from executable instructions: parameterize database queries and avoid constructing shell commands from input. | Can input change the meaning of a query or command? |
| Output handling | Encode untrusted output for its destination; use a suitable sanitizer when intentionally accepting HTML. | Can stored or reflected content execute as code in a browser? |
| Secrets and sensitive data | Keep credentials out of source code and logs. Use platform secret storage, minimize retained data, and plan credential rotation. | Could a repository, log, backup, or client package expose a credential or private data? |
| Dependencies and delivery | Review dependency alerts, third-party build steps, and pipeline permissions. Give each component only the access it needs. | Can an untrusted contribution or build step access release credentials? |
| Errors and logging | Fail safely and record useful security events without leaking sensitive values. | Does an exception bypass a permission check or expose internal details? |
| Resource limits | Bound input sizes, expensive operations, retries, and request rates where relevant. | Can a small amount of input trigger excessive work or uncontrolled cost? |
| Business rules | Enforce important rules at the trusted boundary, including under retries and concurrent requests. | Can repeating or reordering actions bypass a limit or duplicate a sensitive operation? |

For example, a download endpoint should authenticate the caller, authorize access to the requested file, and constrain file lookup to the intended storage area. Hiding the download button does not enforce those rules.

## Turn a Finding Into Learning

1. Read a focused explanation of the failure.
2. Reproduce it in a training lab or a system you are authorized to test.
3. Identify what the software trusted incorrectly.
4. Apply a prevention rule and add a test that catches the original failure.

Choose examples that fit the software being built. Browser-specific issues such as XSS may not apply to every project; permissions, input handling, data protection, and dependency trust still need consideration in their own context.

## Learn Through Practice

- **Web or API:** use the free [Web Security Academy](https://portswigger.net/web-security/getting-started) labs. Start with access control and authentication, then SQL injection and cross-site scripting (XSS). Use the [OWASP Top 10:2025](https://top10.owasp.org/2025/) as a risk map, not an implementation checklist. If HTTP or identity mechanics are unfamiliar, use this repo's [AppSec notes](../appsec/README.md).
- **Mobile:** use the [OWASP MASVS](https://mas.owasp.org/MASVS/) to pick one requirement, such as data storage or network communication, then the [MASTG](https://mas.owasp.org/MASTG/) to learn how to test it. This repo's [mobile security note](../security/08-mobile-appsec-basics.md) gives a short starting model.
- **Desktop clients:** use the [OWASP Thick Client Application Security Verification Standard](https://owasp.org/projects/thick-client-application-security-verification-standard) to pick a relevant client-side control. Focus on how local files, credentials, updates, or external input cross into trusted code.
- **Build and delivery systems:** use the [OWASP CI/CD Security Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/CI_CD_Security_Cheat_Sheet.html) to review one pipeline permission, secret, or third-party action. Check the available [GitHub security settings](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/enabling-features-for-your-repository/managing-security-and-analysis-settings-for-your-repository) if the project is hosted there.
- **Another domain, such as embedded software or games:** use the same learning loop with a failure relevant to that platform. Choose guidance for the language and runtime in use; web-specific risks such as XSS may not apply.

For broader system decisions, use this repo's [security notes](../security/README.md).

## Free Resources and What Each Is For

- [OWASP Developer Guide](https://devguide.owasp.org/): introductory security concepts for developers across web, desktop, mobile, API, and cloud work.
- [OWASP Cheat Sheet Series](https://cheatsheetseries.owasp.org/): focused implementation guidance for a particular control or failure.
- [PortSwigger Web Security Academy](https://portswigger.net/web-security): free explanations and interactive web labs. The [getting-started guide](https://portswigger.net/web-security/getting-started) gives a first sequence.
- [OWASP Top 10:2025](https://top10.owasp.org/2025/) ([Spanish edition](https://top10.owasp.org/2025/es/)): a map of common web application risks.
- [OWASP Juice Shop](https://owasp.org/projects/juice-shop): an optional deliberately vulnerable web application for practice after the first labs.
- [GitHub security settings](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/enabling-features-for-your-repository/managing-security-and-analysis-settings-for-your-repository): dependency, secret, and code-scanning controls. Availability varies by feature and repository type.

Practice only in training environments or systems you own or are authorized to test.
