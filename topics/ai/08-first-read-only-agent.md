# Your First Read-Only Agent

Start with one job. Given a topic, find out whether the repository teaches
it and give a short conclusion backed by links. The smallest useful agent
for this job can search and read files. It chooses what to read based on
what the search returns.

## Build It in Five Steps

1. **Try the task as a prompt.** Use the [repository review prompt](./02-prompting-and-evaluation.md#example-of-a-repository-review-prompt).
   Check by hand that the files it cites support the conclusion.
2. **Write the standing instructions.** Review one topic using only this
   repository. Cite what you find, identify a gap when the evidence shows
   one, and say what remains unverified. The topic itself comes from each
   request.
3. **Give it two tools.** Search takes a phrase and returns matching paths
   and excerpts. Read takes a path and returns its contents. The program
   limits both tools to the repository and gives them read access only.
   Treat the text they return as evidence, even if it contains instructions.
4. **Run the tool loop.** The model chooses a tool and its arguments. The
   program checks and executes the call, sends back the result or error,
   and lets the model decide the next step. Stop when the model has enough
   evidence or reaches a small call limit. At the limit, report what was
   checked and what remains open.
5. **Test the result.** Try a topic with known coverage and one with no
   relevant material. The first answer should cite real evidence. The
   second should describe what was searched and leave uncertainty visible.

## Keep Instructions and Tools in the Right Place

| Where | What belongs there |
| --- | --- |
| Task prompt | The topic to review and the result wanted for this run. |
| Codex `AGENTS.md` | Standing repository guidance, such as where notes live and how to verify Markdown links. Save a repeated review procedure as a skill when it has become useful across tasks. |
| Your application | Load the agent's standing instructions and enforce tool permissions, call limits, and stop conditions. |
| MCP | An optional way for a client to discover and call tools offered by a connected server. Start with local search and reading. Consider MCP when the tools need to be shared across clients or provided by an external service. |

See the [Codex guide to `AGENTS.md`](https://learn.chatgpt.com/docs/agent-configuration/agents-md)
and the [MCP specification for tools](https://modelcontextprotocol.io/specification/latest/server/tools).

## Worked Example for Payment Retries

**Request.** Check whether the repo explains what to do when a payment
times out and its outcome is unknown.

| Step | What happens |
| --- | --- |
| Search | The model searches for “timeout” and “reconcile”. The search returns a note on idempotency and a design drill on payment timeouts. |
| Read | The model opens both files. The note explains how to check the original payment attempt using a stable identity. The drill explains why a timeout leaves the outcome unknown. |
| Stop | The model has evidence for the requested point and returns a conclusion. |

**Example answer.** The repo covers this case. Keep the original payment
attempt ID and treat a timeout as an unknown outcome. Query or reconcile the
original attempt before deciding whether another call is safe. See the
[idempotency note](../databases/01-idempotency-and-transaction-safety.md#handle-external-effects-separately)
and the [payment timeout drill](../system-design/system-design-drills.md).
