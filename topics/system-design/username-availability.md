# Username Availability at Signup

A signup form can give quick feedback while someone types. The check answers
whether a name looks available at that moment. The signup write is what
actually claims it. The system must let only one account claim a given name,
even when two people submit at the same time.

This is a design example inspired by Gmail. For personal `@gmail.com`
addresses, Google treats dotted variants as the same name and also blocks
previously used names, reserved names, and names it considers too similar to
existing ones. [Gmail dot rules](https://support.google.com/mail/answer/7436150?hl=en),
[Google signup rules](https://support.google.com/accounts/answer/27441?hl=en)

## 1. Send fewer requests

The browser checks simple format rules locally and waits for a short pause,
say 300 milliseconds, before sending a request. Restart the timer on each
keystroke. This is called *debouncing*. If the person types a whole name without
pausing, the browser sends one request. Ignore any response for an earlier
input value so a slow reply cannot update the message for the current name.

## 2. Use the same key for every check and claim

The server validates the submitted name and converts it to a *canonical key*,
the form it uses for lookups and writes. For this design, lowercasing and
removing dots maps `Priya.Dev` and `priyadev` to `priyadev`. Both paths must use
the same conversion or the check can disagree with signup about which names
are equivalent. Availability also depends on the naming policy, such as whether
the name is reserved.

## 3. Start with an indexed lookup

Keep a registry of username keys. An indexed `SELECT` looks up one key without
scanning every account. The registry keeps retired keys too, so deleting an
account leaves its name blocked. Measure lookup traffic and response times
during signup peaks before adding more components.

If one database cannot keep up, the registry can be split into partitions
called *shards*. Hash the canonical key to choose the shard so checks and claims
for the same name go to the same place. A cache can save repeated reads for
popular names. Cached availability can go stale after someone claims a name,
so the final claim still goes to the registry.

## 4. Add a Bloom filter if reads become a bottleneck

A Bloom filter is a compact array of bits kept in memory. Adding a key sets
several positions chosen by hash functions. If any of those bits is unset, the
key is absent from the filter's set. If all are set, other keys may have set
the same bits, so the answer is “maybe present.”

- **Maybe present.** Run the indexed lookup for an exact answer.
- **Absent.** Skip the lookup when the filter covers all committed claims and
  the name passes the other signup rules. If the filter is catching up or its
  coverage is uncertain, use the registry. A lagging filter can miss a recent
  signup even though the database already has the name.

The filter saves the most reads when many requests are for names that are still
free. A standard Bloom filter cannot safely remove individual keys because
other keys may share their bits. Keeping retired names blocked means account
deletion requires no removal from the filter.

## 5. Claim the name in one operation

Priya types `priya.dev` and someone else types `priyadev`. Both checks can turn
green before either person submits. At signup, both requests try to insert
`priyadev`. A database unique constraint or an atomic insert-if-absent makes
the claim a single operation. One insert succeeds. The other gets a conflict,
and the form asks that person to choose another name.

The green tick means **“looks available.”** The successful write means
**“it's yours.”**
