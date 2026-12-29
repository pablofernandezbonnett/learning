# Spring Cloud and Service Integration

This is not a "learn all of Spring Cloud" document.

The useful part is understanding how Spring-based
services talk to each other, externalize configuration, and stay resilient in
cloud or microservice environments.

In modern platforms, Kubernetes, managed cloud services, and plain Spring Boot
often replace parts of the classic Spring Cloud stack. You should still know
the concepts because many enterprise Java teams use them, and the design
problems remain the same.

---

## Why This Matters

Spring Cloud topics matter less because of the brand itself and more because
they gather recurring distributed-systems concerns in one place: service
communication, resilience, config, gateway boundaries, and contract safety.

This matters because many enterprise JVM teams still use this ecosystem
directly, and even when they do not, the same design decisions still exist in
Kubernetes or managed-platform form.

## Bad Mental Model vs Better Mental Model

Bad mental model:

- Spring Cloud is a checklist of libraries to memorize
- if the platform is Kubernetes, Spring Cloud concepts are mostly obsolete
- learning the client library is the same as understanding service integration

Better mental model:

- Spring Cloud is one expression of distributed-systems problems that still
  exist elsewhere
- the durable knowledge is gateway boundaries, remote-call discipline,
  configuration strategy, and resilience
- platform tooling may replace some components, but not the underlying tradeoffs

Small concrete example:

- weak approach: "we use Feign, so service integration is solved"
- better approach: "the HTTP client choice is secondary; the real decisions are
  timeout policy, retry safety, auth between services, and whether the concern
  belongs at the gateway or in the service"

Strong default:

- learn the concerns first, then map them to Spring Cloud, Kubernetes, or
  managed platform tools depending on the environment

Reusable takeaway:

> I do not optimize for memorizing Spring Cloud components. I optimize for the
> distributed-systems concerns underneath them: gateway boundaries, remote-call
> discipline, resilience, config, and contract safety.

---

## What Spring Cloud Is

Spring Cloud is a group of projects for distributed systems and service-based
applications.

Smallest mental model:

- one service is easy
- many services create networking, config, and resilience problems
- Spring Cloud is one ecosystem of tools for those problems

Typical concerns:

- service-to-service communication
- API gateways
- centralized configuration
- service discovery
- resilience and retries
- contract testing

Think of it as "Spring support for running many services together."

---

## What To Learn First

### 1. Gateway Patterns

Decide which edge responsibility is needed before choosing framework
configuration. Use [the edge-layer guide](../architecture/17-gateway-vs-bff-vs-edge-patterns.md)
for routing, shared policy, BFF composition, and service boundaries. In a
Spring implementation, then inspect how routes, shared filters, and identity
or trace context are configured and tested.

### 2. Service-to-Service Clients

In Java/Spring shops, you will see several styles:

- `RestClient`
- `WebClient`
- `OpenFeign`

Smallest distinction:

- `RestClient`: synchronous HTTP client in modern Spring
- `WebClient`: reactive/non-blocking HTTP client
- `OpenFeign`: interface-driven HTTP client where you declare the remote API as a Java interface

The real topic is not the client library. It is:

- timeout discipline
- retries only when safe
- fallback behavior
- auth between services
- clear API boundaries

`OpenFeign` is common in Spring Cloud ecosystems because it gives a clean
interface-driven client style.

That said, a modern Spring Boot team may use `RestClient` or `WebClient`
without full Spring Cloud adoption.

### 3. Resilience Around Remote Calls

This matters more than the Spring Cloud brand itself.

When one service calls another over the network, you need:

- connection and read timeouts
- retries for transient failures only
- circuit breakers
- bulkheads or concurrency limits in higher-load cases
- idempotency when retries can repeat effects

In the Java/Spring world, `Resilience4j` is one of the most important tools to
know.

Smallest meanings:

- circuit breaker: stop hammering a dependency that is already failing
- bulkhead: cap how much failing remote work can consume your own threads or connections
- retry: try again only when the failure is transient and the operation is safe to repeat

A bulkhead caps active work. A rate limiter caps admissions per time
window. Use both when a slow partner can tie up requests and the partner also
enforces a quota. This example uses Resilience4j 2.4.0's optional Spring
Boot 4 starter with AspectJ support for Spring AOP. It builds the HTTP
client explicitly because the lab's starters do not supply a
`RestClient.Builder` bean. See the [Resilience4j Boot 4 module](https://github.com/resilience4j/resilience4j/tree/master/resilience4j-spring-boot4).

```java
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import java.net.URI;
import java.time.Duration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class PartnerFeedService {
    private final RestClient restClient;

    public PartnerFeedService() {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(1));
        requestFactory.setReadTimeout(Duration.ofSeconds(2));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    @Bulkhead(name = "partnerFeed", type = Bulkhead.Type.SEMAPHORE)
    @RateLimiter(name = "partnerFeed")
    public String fetchFeed(URI feed) {
        return restClient.get().uri(feed).retrieve().body(String.class);
    }
}
```

```kotlin
import io.github.resilience4j.bulkhead.annotation.Bulkhead
import io.github.resilience4j.ratelimiter.annotation.RateLimiter
import java.net.URI
import java.time.Duration
import org.springframework.http.client.SimpleClientHttpRequestFactory
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient

@Service
class PartnerFeedService {
    private val restClient = RestClient.builder()
        .requestFactory(SimpleClientHttpRequestFactory().apply {
            setConnectTimeout(Duration.ofSeconds(1))
            setReadTimeout(Duration.ofSeconds(2))
        })
        .build()

    @Bulkhead(name = "partnerFeed", type = Bulkhead.Type.SEMAPHORE)
    @RateLimiter(name = "partnerFeed")
    fun fetchFeed(feed: URI): String? =
        restClient.get().uri(feed).retrieve().body(String::class.java)
}
```

```yaml
resilience4j:
  bulkhead:
    instances:
      partnerFeed:
        max-concurrent-calls: 10
        max-wait-duration: 0ms
  ratelimiter:
    instances:
      partnerFeed:
        limit-for-period: 5
        limit-refresh-period: 1s
        timeout-duration: 0ms
```

Both limits reject immediately when capacity is unavailable. The HTTP client
sets separate connect and read timeouts. Invoke the bean through its Spring proxy
and verify aspect order in an integration test, especially when adding
retries. The aspect order determines whether a retry consumes another
admission. Across replicas, coordinate limits if the partner enforces a
shared quota.

### 4. Configuration Awareness

Classic enterprise setups often use Spring Cloud Config Server:

- config stored centrally
- services load config by environment or application
- operational teams update config without rebuilding apps

You should know what it is and why teams use it.

But you should also know that many modern cloud-native teams skip it and use:

- environment variables
- mounted config files
- Kubernetes ConfigMaps and Secrets
- cloud-native secret/config systems

So the important concept is centralized and externalized configuration, not
blind loyalty to Config Server.

Practical meaning:

- `ConfigMap`: non-secret config delivered by the platform
- `Secret`: sensitive config such as passwords, API keys, or tokens

### 5. Contract Testing Awareness

If services evolve independently, broken API assumptions become expensive.

`Spring Cloud Contract` matters because it gives a structured way to say:

- this provider guarantees this request/response shape
- consumers can validate against that contract early

Smallest mental model:

- provider says what request/response shape it guarantees
- consumer tests against that promise before production integration breaks

You do not need deep tooling expertise on day one, but you should understand
why contract testing helps when microservices replace a monolith.

If you want the deeper practical note on compatibility and additive evolution,
see [`../api/08-contract-testing-and-api-evolution.md`](../api/08-contract-testing-and-api-evolution.md).

---

## What To Treat As "Legacy but Still Worth Knowing"

### Eureka and Client-Side Discovery

Classic Spring Cloud stacks often used:

- Eureka for service registry
- Ribbon, then Spring Cloud LoadBalancer, for client-side load balancing

This still exists in enterprise Java environments.

But in Kubernetes-heavy environments, DNS-based discovery and platform load
balancing usually reduce the need for that classic model.

Here, service discovery just means: how does one service find the network address of another at runtime?
In Kubernetes, that is often handled through stable service names and DNS resolution instead of a separate registry like Eureka.

So the right takeaway is:

- know how service discovery works
- do not assume Eureka is the modern default everywhere

---

## Practical Minimums For You

If your goal is to strengthen your backend profile, this is enough:

1. Understand gateway responsibilities.
2. Be comfortable with `RestClient`, `WebClient`, or `OpenFeign`.
3. Know timeout, retry, and circuit-breaker basics.
4. Understand centralized config vs platform-native config.
5. Know what contract testing solves.
6. Know that Kubernetes often replaces part of the old Spring Cloud story.

That is already useful in real projects.

---

## Practical Framing

You can say something like:

> I do not think of Spring Cloud as a box-ticking exercise. The important part
> is understanding distributed service concerns: service-to-service
> communication, resilience, configuration, and gateway boundaries. In more
> traditional Spring environments, that often means Spring Cloud components like
> Gateway, OpenFeign, Config Server, or LoadBalancer. In more cloud-native
> setups, some of those concerns move to Kubernetes or managed platform
> tooling, but the design tradeoffs remain the same.

---

## Further Reading

- Spring Cloud overview:
  https://spring.io/projects/spring-cloud
- Spring Cloud Gateway:
  https://spring.io/projects/spring-cloud-gateway
- Spring Cloud OpenFeign:
  https://spring.io/projects/spring-cloud-openfeign
- Spring Cloud Config:
  https://spring.io/projects/spring-cloud-config
- Resilience4j:
  https://resilience4j.readme.io/
