# Cloud: Choose the Responsibility Boundary

Cloud computing gives you computing resources on demand over a network.
For example, a team can request a virtual machine and a disk through an
API. The platform assigns capacity from a pool, connects the machine to
the network, and tracks usage. When the team releases the machine, that
capacity can go back into the pool.

## What Makes It Cloud

Servers, disks, and networks provide the physical capacity. The platform
offers that capacity as services you can request yourself. A hypervisor,
for example, lets several virtual machines share one physical server with
separate operating systems and assigned resources. The platform can also
allocate dedicated hardware from a pool. A server you reach over the
network gives you remote access. A private cloud also lets teams request and
release resources from a shared pool and tracks how much they use, even on
the organization's own hardware.

In a small order service, **compute** runs the Spring Boot application,
**networking** connects it to users and PostgreSQL, and **storage** keeps the
database's data on disk. A **load balancer** sends each request to an
available application instance. **Identity and access management** determines
who can deploy the application and what the application can access.

**Elasticity** means adding capacity as demand rises and releasing it when
it falls. Autoscaling automates that decision, but new instances take time
to become ready and still need available capacity and quota. Usage can be
measured in instance-hours, stored bytes, or requests, depending on the
service. See the [NIST definition of cloud computing](https://nvlpubs.nist.gov/nistpubs/Legacy/SP/nistspecialpublication800-145.pdf).

## Choose What You Operate

With **infrastructure as a service (IaaS)** you provision resources such as
virtual machines and manage the software on them. With **platform as a
service (PaaS)** you deploy your application to a runtime the provider
operates. With **software as a service (SaaS)** you use a finished
application and manage how your organization uses it, including users and
data. For a backend team, the choice shows up in concrete work.

| Runtime shape | Team still owns | Provider takes on |
| --- | --- | --- |
| Virtual machine | OS updates, runtime, application, scaling design | Physical infrastructure |
| Managed container runtime | Image, application, configuration, workload sizing | Much of host and orchestration operation |
| Managed function | Handler, trigger, limits, retry and state design | Runtime fleet and instance provisioning |
| Managed database | Schema, queries, access, backup and recovery requirements | Database host operation and service-specific maintenance |

More management can reduce routine operations but may limit control and
change cost or portability. The team still owns application access, data
handling, and the configuration it controls. Check the boundary for the
service you choose.

## Follow a Request and a Configuration Change

The **data plane** does the work users request. Here it routes checkout
traffic and writes orders. The **control plane** creates or configures the
resources that handle that work, such as application instances and load
balancer settings. The division depends on which system you are looking at.

```mermaid
flowchart LR
    subgraph Live["Data plane"]
        Buyer[Customer] -->|Place order| LB[Load balancer]
        LB --> API[Spring Boot API]
        API --> DB[(PostgreSQL)]
    end
    subgraph Management["Control plane"]
        Team[Team or autoscaler] --> Manage[Management API]
    end
    Manage -->|Configure routing| LB
    Manage -->|Provision instances| API
```

If the management API goes down, the load balancer may still use its
existing configuration and the running API instances may still serve
orders. Adding new instances or editing routes can be blocked. This depends
on the live request path being able to operate with the resources and
configuration it already has.

For traffic that must survive a zone loss, plan what the surviving zones
can serve before any new resources are ready. Pre-provisioning spare
capacity costs more during normal operation and can keep recovery from
depending on the provisioning API. Try the
[checkout exercise with provisioning unavailable](../system-design/checkout-to-fulfillment-end-to-end.md#variant-with-provisioning-unavailable)
and see [AWS's explanation of static stability](https://docs.aws.amazon.com/whitepapers/latest/aws-fault-isolation-boundaries/static-stability.html).

## Start From the Workload

1. **Work:** Is this a long-lived API, a bursty job, an event handler, or a
   stateful service? How long does one unit of work run?
2. **State:** Which data is authoritative? What must survive a process or
   zone failure? What may be cached or rebuilt?
3. **Traffic:** What are the normal and peak rates, latency targets, and
   connection needs?
4. **Failure:** Which dependency can fail, what can degrade, and how will
   the team restore data and service?
5. **Ownership:** Which layers can the team operate well, and which managed
   service would remove meaningful work?
6. **Cost and change:** What is paid for when idle or under peak load, and
   how hard would it be to change the service later?

Pick the simplest runtime that meets these needs. Do not choose a cluster
only because the application has several services, or a function only
because traffic is variable.

## Regions, Zones, and Network Boundaries

A region is a geographic deployment area; zones are separate locations
within it. Placement affects latency, availability, data rules, and cost.
Decide whether one zone failure must leave the service available and whether
cross-region recovery is actually required. Replicas do not protect data
unless storage and failover are designed too.

Keep databases and internal services off public entry paths unless exposure
is intentional. Define who may reach each component, and use workload
identity and short-lived credentials where the platform supports them.

## Example: Order Service

An order API runs continuously, uses a relational database for durable
orders, and sends noncritical notifications later. A managed container
runtime and managed relational database may fit if the team wants less
host operation. The team still owns schema changes, access rules, request
limits, backup verification, and recovery from a failed release.

## Go Deeper by Decision

- [Serverless runtime choice](./03-serverless-runtime-choice.md): functions and managed compute for triggered work.
- [Container sizing](./04-container-sizing.md): memory, CPU, and workload measurements.
- [Infrastructure as code](./02-infrastructure-as-code-and-platform-boundaries.md): repeatable resource changes and state ownership.
- [AWS service map](./08-aws-service-map.md): one provider's names for common capabilities.
- [Delivery and runtime](../devops/README.md): packaging, rollout, and observability.
