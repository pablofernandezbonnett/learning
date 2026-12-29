# BE-022 · Validate model-generated catalog attributes

AI integration · Structured outputs and fallback · Learn · 25–35 minutes

## Request

Operations wants draft weight and material attributes from product descriptions. Specify what can be saved for human review.

## Starting point

Source text says “steel bracket, 250 g”. A simulated provider returns one of four results: `{"weightGrams":250,"material":"steel"}`, `{"weightGrams":-1,"material":"steel"}`, the text “probably steel”, or a timeout. The contract allows an integer weight between 1 and 25,000 and a material in {steel, aluminium, plastic}. The result can create only a draft.

## Learning and work steps

1. **Recall.** Which checks can the application perform deterministically after the model responds?
2. **Read · 5 min.** [Write an output contract](../../../topics/ai/02-prompting-and-evaluation.md#write-an-output-contract) — How do you turn model output into a decision the application can verify?
3. **Work.** Sketch parse, validation and persistence decisions, then step through the four responses. If interrupted, save expected outcomes for the valid and invalid numbers.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit pseudocode and a fixture table showing result and durable effect for all four responses. Include how a human handles an unavailable result.

## Hints and feedback

<details>
<summary>Hint</summary>

A valid JSON object can still violate business rules.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

Parse and validate before creating a draft. The valid fixture creates one draft for review. Invalid numeric or non-JSON responses create no draft and surface a controllable review result. Timeout allows manual entry or another explicit fallback. The schema permits a plausible but wrong answer, so downstream review still matters.

</details>
