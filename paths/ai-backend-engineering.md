# AI Backend Engineering Learning Path

Build on backend skills to design, integrate, and operate AI features and
agents in new or existing software. Learn through free readings and small
exercises covering models, document retrieval, tools, and evaluation.

## How to Use This Path

Follow the stages using one example: a support assistant with sample documents
and fake orders. Read the suggested lessons and try each exercise in your
preferred language. Readings require no login; course exercises may require
accounts or paid APIs. Reading access checked in November 2026.

## Main Learning Resources

| Resource | Use it for |
| --- | --- |
| [Microsoft: Generative AI for Beginners](https://github.com/microsoft/generative-ai-for-beginners) | Foundations, prompting, search, function calling, and application lifecycle |
| [Hugging Face: AI Agents Course](https://huggingface.co/learn/agents-course/en/unit0/introduction) | Agent fundamentals, tools, workflows, and framework examples |
| [Microsoft: AI Agents for Beginners](https://github.com/microsoft/ai-agents-for-beginners) | Design patterns, trustworthy agents, memory, and production concerns |

## 1. Model Calls and Output Contracts

A large language model (LLM) generates output from instructions and supplied
context. It can produce plausible but incorrect answers. Your service owns
input validation, permissions, output checks, and failure handling.

**Read:** Microsoft Generative AI lessons 01–02 for foundations, 04 for
prompting, and 06 for text generation. Learn what tokens and context limits
mean, how to request structured output, and why valid JSON can still be wrong.

**Try:** classify support tickets through one API endpoint. Validate the output
and handle ambiguous input and model timeouts. Start a small evaluation set:
saved inputs with expected outcomes that you rerun after changes.

Before implementing, write down who benefits, what the current workflow does,
and what a wrong answer would cost. Compare the model approach with a simple
rule or manual workflow. Choose whether the output can be used directly,
needs validation, or must remain a suggestion for a person to review.

## 2. Retrieval and Document Answers

Retrieval-augmented generation (RAG) finds relevant source material and passes
it to the model before answering. Embeddings represent text as vectors so you
can search by similarity. Similarity alone does not establish truth or access
permission.

**Read:** Microsoft Generative AI lessons 08 and 15 for search and RAG.
Study document splitting, retrieval quality, source references, and what to do
when no useful evidence is found.

**Try:** answer questions over a small document set with source references.
Include missing answers, conflicting documents, and restricted documents in
the evaluation set. Check retrieval results separately from the final answer.

## 3. Tools and Agents

A tool exposes a specific capability, such as reading an order summary. An
agent chooses tools and repeats steps until it reaches a result or a limit.
Application code must authorize every tool call and bound its execution.

**Read:** Microsoft Generative AI lesson 11 for function calling, then Hugging
Face Unit 1 for agent fundamentals. Use Microsoft AI Agents lessons on tool
use and trustworthy agents as follow-up reading. Explore one framework only
after you can explain the basic loop.

**Try:** add a read-only order lookup with typed inputs, permission checks,
timeouts, and a maximum number of calls. Test unavailable tools and requests
for another user's order.

## 4. MCP and External Integrations

The Model Context Protocol (MCP) defines how applications expose and consume
tools and context. It helps connect systems through a common interface;
authentication and authorization still need explicit design.

**Read:** the [official MCP introduction](https://modelcontextprotocol.io/docs/getting-started/intro),
then Microsoft AI Agents' lesson on agentic protocols.

**Try:** expose the order lookup through a local MCP server. Verify its inputs,
results, and permission checks independently of a model.

## 5. Integration, Evaluation, and Operation

Decide where the AI step belongs in the application: inside a request, in a
background job, or in a workflow with human review. Keep business rules and
authorization in application code. Define what happens when the AI step is
slow, unavailable, or uncertain, especially when extending an existing service.

Measure answer quality alongside latency, errors, and resource use. A prompt,
model, retrieval, or tool change can alter behavior even when the API contract
stays the same.

**Read:** Microsoft Generative AI lessons 13–14 for security and lifecycle;
Microsoft AI Agents' production lesson; and
[OWASP prompt injection](https://genai.owasp.org/llmrisk/llm01-prompt-injection/)
for risks from malicious instructions in user input or retrieved documents.

**Try:** rerun the evaluation set after changes. Add malicious document text,
invalid tool arguments, and dependency failures. Record useful diagnostics
without exposing private content, and define time and usage limits.
Sketch how an existing support application would call the service, introduce
it gradually, and disable it if quality drops.

## What You Should Be Able to Demonstrate

- Choose an AI use case and explain its benefit, limits, and simpler alternatives.
- Design a workflow across models, data, tools, business rules, and human review.
- Integrate that workflow through an API or background job in a new or existing application.
- Compare changes using saved evaluation cases, latency, and cost or resource use.
- Explain permissions, failure handling, rollout, and recovery decisions.

These are useful skills to demonstrate when moving toward AI engineering roles.
Keep a small working example and a short record of the decisions and measured
results; use them to identify what you need to learn next.

## Practice Setup and Further Study

Build a small service in a language you already know. Python with FastAPI is
one option that keeps practice close to many of the course examples.
[Ollama's local API](https://docs.ollama.com/api/introduction) allows practice
without a provider account; model choice depends on available hardware.
[pgvector](https://github.com/pgvector/pgvector) is an option for exploring
vector search in PostgreSQL. Course examples may need adaptation for local use.

Keep training models, fine-tuning, and complex multi-agent systems for later.
First aim to explain and demonstrate one complete flow, including its failure
cases. Use the repo's [AI notes](../topics/ai/README.md) to revisit the concepts
and [safe production change path](./safe-production-change-loop.md) when
planning delivery and recovery.
