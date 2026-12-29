# BE-002 · Extract an order discount policy

Refactoring · Domain rules · Deepen · 25–35 minutes

## Request

Support needs to explain how order discounts are chosen. Move the rule to one place while preserving what customers pay.

## Starting point

The current checkout method reads the customer tier, decides the discount, then saves the order and returns its totals. Its decision is:
```text
if subtotalCents >= 10000: discount = 1000
else if tier == GOLD: discount = 500
else: discount = 0
total = subtotalCents - discount
```
Orders below 500 cents are out of scope. Prices use integer cents. The order save still belongs to checkout. All inputs to the rule are shown.

## Learning and work steps

1. **Recall.** Which part decides what a customer pays, and which part performs an effect?
2. **Read · 4 min.** [Protect rules that must hold together](../../../topics/architecture/09-domain-driven-design.md#protect-rules-that-must-hold-together) — Where would you put the rule so it stays consistent when checkout changes?
3. **Work.** Write the replacement as pseudocode and compare a pure calculator with putting the calculation on the Order model. Choose one for this case. If interrupted, record the current precedence rule and one expected output.
4. **Compare.** Open the feedback after your first attempt and revise one decision or check.

## What to deliver

Submit the refactored excerpt and expected discount and total for GOLD orders at 9,999 and 10,000 cents and a STANDARD order at 9,999 cents. State who saves the order.

## Hints and feedback

<details>
<summary>Hint</summary>

Start with the GOLD customer who qualifies for both discounts.

</details>

<details>
<summary>Feedback · Open after the attempt</summary>

A separate policy can take the subtotal and tier and return 500, 1,000 and 0 cents respectively. The totals are 9,499, 9,000 and 9,999. Checkout still saves the order once. Putting the calculation on Order can also fit if Order owns the inputs and the behaviour has no other caller. Trace the effect of adding a promotion preview that has no persisted order.

</details>
