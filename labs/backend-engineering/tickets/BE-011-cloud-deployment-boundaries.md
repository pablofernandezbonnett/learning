# BE-011 · Sketch a first cloud deployment for inventory

System design · Cloud networking and identity · Learn · 25–35 minutes

## Request

We need a small staging endpoint for testers and a managed database. Specify the minimum network and identity boundary.

## Starting point

The service exposes an HTTPS API. Testers use a public internet endpoint. Only the app needs to connect to PostgreSQL. The app reads one database credential from a managed secret store. Estimate qualitative cost drivers from one always-on app instance, a managed database and backups. Assume one environment and one region.

## Learning and work steps

1. **Recall.** Which components need inbound access from outside the environment?
2. **Read · 5 min.** [Regions, zones, and network boundaries](../../../topics/cloud/01-cloud-basics.md#regions-zones-and-network-boundaries) — Where would you place compute, the database and the public entry point?
3. **Work.** Draw connections and principals, then replay deployment with a second app instance. If interrupted, draw only the path from tester to database.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit a diagram, a three-row access table for tester, application and deployment identity, and two checks for access to the endpoint and database. Flag two cost drivers.

## Hints and feedback

<details>
<summary>Hint</summary>

Separate where a connection can go from what the running application can read.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Expose the HTTPS entry point and keep database access restricted to the app runtime. Give the runtime identity read access to the one required secret. Use a separate deployment identity for provisioning. A second instance can share the app role and network rule, with increased compute and pool usage. Managed database capacity and retained backups can also drive cost.

</details>
