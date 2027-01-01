# Production Engineering Reads

Use these engineering blogs to practise reading a production design. For
each article, write down the workload, the limit the team hit, the change
they made, and one condition under which you would choose differently.

1. **Stripe Engineering.** Follow how connection sharing and the proxy's
   concurrency model affected resource use. Which traffic measurements
   would you require before replacing a proxy?
   [Blog](https://stripe.dev/blog) ·
   [Building a data plane from scratch](https://stripe.dev/blog/building-a-data-plane-from-scratch-stripes-own-high-performance-distributed-proxy)
2. **Netflix TechBlog.** Follow how indexing symbol references makes it
   possible to find downstream users before changing a library. How would
   you account for stale indexes and indirect callers?
   [Blog](https://netflixtechblog.com/) ·
   [Measuring the blast radius of library changes](https://netflixtechblog.com/beyond-api-compatibility-building-a-tool-to-measure-the-blast-radius-of-library-changes-9474f2fd4f90)
3. **Uber Engineering.** See how local disk and a small in-memory cache
   changed translation lookup. What should you measure during a cold start
   before trusting tail latency?
   [Blog](https://www.uber.com/us/en/blog/engineering/) ·
   [Translations at scale](https://www.uber.com/us/en/blog/translations-at-scale/)
4. **Airbnb Tech Blog.** Follow how replaying database traffic surfaced
   migration regressions and capacity limits. What must you preserve from
   the original workload for the replay to be representative?
   [Blog](https://airbnb.tech/blog/) ·
   [Capturing and replaying real database workloads](https://airbnb.tech/infrastructure/beyond-synthetic-testing-capturing-and-replaying-real-database-workloads-at-airbnb/)
5. **LinkedIn Engineering.** Follow the boundaries between machine lifecycle,
   cluster management, and workload APIs on bare metal. Who can approve
   draining a host, and what information do they need?
   [Blog](https://www.linkedin.com/blog/engineering) ·
   [How LinkedIn runs compute](https://www.linkedin.com/blog/engineering/infrastructure/how-linkedin-runs-compute-self-managed-kubernetes-on-500000-bare-metal-servers)
6. **The GitHub Blog.** See how aggregating star history by time buckets
   changed the API and the amount of work per query. Which consumers
   still need individual events?
   [Blog](https://blog.github.com/engineering/) ·
   [Rebuilding star history](https://blog.github.com/engineering/architecture-optimization/from-2500-requests-to-24-rebuilding-star-history-without-the-stargazers/)
7. **The Cloudflare Blog.** See how probing DNS from many locations tests
   the experience of a distributed rollout. How would you tell a local
   regression from a global one?
   [Blog](https://blog.cloudflare.com/) ·
   [Probing DNS at Cloudflare](https://blog.cloudflare.com/probing-dns-at-cloudflare/)
8. **Datadog Engineering.** Trace how moving durable state into storage
   changed stream recovery. After workers resume processing current
   traffic, which component reconciles late or deferred data?
   [Blog](https://www.datadoghq.com/blog/engineering/) ·
   [Scaling metrics aggregation](https://www.datadoghq.com/blog/engineering/how-we-scaled-metrics-aggregation/)
9. **Shopify Engineering.** Study how moving inventory reservations from
   Redis to MySQL changed the data model and contention. Where would you
   enforce correctness for a heavily contested SKU?
   [Blog](https://shopify.engineering/latest) ·
   [Replacing Redis with MySQL for inventory reservations](https://shopify.engineering/scaling-inventory-reservations)
10. **AWS Architecture Blog.** Trace database changes into Iceberg in the
    United Airlines case. Which part of the pipeline needs updates to the
    same row to arrive in order?
    [Blog](https://aws.amazon.com/blogs/architecture/) ·
    [Streaming database changes to Apache Iceberg](https://aws.amazon.com/blogs/architecture/how-united-airlines-streams-database-changes-to-apache-iceberg-with-amazon-data-firehose/)
