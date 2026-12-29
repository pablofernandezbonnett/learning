# Heap Solutions in Java and Kotlin

A [heap](./01-core-patterns.md#heaps-and-dynamic-programming) keeps the smallest
or largest value at its root so you can read it immediately. These solutions
use that property to find the smallest of the best `k` values, the next node
in a merge, or the values on either side of the median.

## Kth Largest Element in a Stream

After each addition, return the `k`th largest value seen so far. Repeated
values occupy separate ranks. Require `k > 0` and return `null` while fewer
than `k` values have arrived.

The min-heap keeps at most the `k` largest values. When it is full, its root
is the answer. A value at or below that root cannot raise the boundary.
Each addition costs `O(log(k + 1))` in the worst case and storage is `O(k)`.

### Java

```java
import java.util.PriorityQueue;

final class KthLargest {
    private final int k;
    private final PriorityQueue<Integer> largest = new PriorityQueue<>();

    KthLargest(int k) {
        if (k <= 0) throw new IllegalArgumentException("k must be positive");
        this.k = k;
    }

    Integer add(int value) {
        if (largest.size() < k) {
            largest.add(value);
        } else if (value > largest.element()) {
            // The root is the smallest of the retained values. Replace that one.
            largest.remove();
            largest.add(value);
        }
        return largest.size() == k ? largest.element() : null;
    }
}
```

### Kotlin

```kotlin
import java.util.PriorityQueue

class KthLargest(private val k: Int) {
    init {
        require(k > 0) { "k must be positive" }
    }

    private val largest = PriorityQueue<Int>()

    fun add(value: Int): Int? {
        if (largest.size < k) {
            largest.add(value)
        } else if (value > largest.element()) {
            // Replacing the root is enough to keep the best k values.
            largest.remove()
            largest.add(value)
        }
        return if (largest.size == k) largest.element() else null
    }
}
```

For `k = 3`, adding `4, 1, 4, 9, 2` returns `null, null, 1, 4, 4`.
With `k = 1`, the root is the running maximum.

## Merge K Sorted Lists

Merge `k` ascending, acyclic, disjoint singly linked lists. A list can be
empty. The result reuses and relinks the input nodes, so the original lists
are consumed. Equal values are retained.

Keep one entry per nonempty list: its smallest remaining node. After removing
the minimum, only the list it came from can expose a new candidate. With `n`
total nodes and `m` nonempty lists, time is `O(k + n log(m + 1))` and extra
space is `O(m)`.

### Java

```java
import java.util.Comparator;
import java.util.PriorityQueue;

final class MergeLists {
    static final class Node {
        final int value;
        Node next;

        Node(int value, Node next) {
            this.value = value;
            this.next = next;
        }
    }

    static Node merge(Node[] lists) {
        PriorityQueue<Node> heads = new PriorityQueue<>(
                Comparator.comparingInt(node -> node.value));
        for (Node head : lists) {
            if (head != null) heads.add(head);
        }

        Node dummy = new Node(0, null);
        Node tail = dummy;
        while (!heads.isEmpty()) {
            Node smallest = heads.remove();
            // Refill only the list whose head was just removed.
            if (smallest.next != null) heads.add(smallest.next);
            tail.next = smallest;
            tail = smallest;
        }
        return dummy.next;
    }
}
```

### Kotlin

```kotlin
import java.util.PriorityQueue

class ListNode(val value: Int, var next: ListNode? = null)

fun mergeLists(lists: List<ListNode?>): ListNode? {
    val heads = PriorityQueue<ListNode>(compareBy { it.value })
    for (head in lists) {
        if (head != null) heads.add(head)
    }

    val dummy = ListNode(0)
    var tail = dummy
    while (heads.isNotEmpty()) {
        val smallest = heads.remove()
        // Keep the next candidate before later iterations relink this node.
        val next = smallest.next
        if (next != null) heads.add(next)
        tail.next = smallest
        tail = smallest
    }
    return dummy.next
}
```

Merging `[1, 4]`, `[]` and `[1, 3]` gives `[1, 1, 3, 4]`. When every
input list is empty, the result is `null`.

## Find Median from a Data Stream

Insert integers one at a time and return the current median on demand.
Return `null` for an empty stream.

The max-heap `lower` contains the lower half and the min-heap `upper` contains
the upper half. Every value in `lower` is at most every value in `upper`.
Keep their sizes equal or give `lower` one extra value. Move a root after
insertion when that size rule is broken. The roots then give the middle value
for an odd count or both middle values for an even count.

Insertion costs `O(log(n + 1))`, reading the median costs `O(1)`, and storage
is `O(n)` for `n` values seen.

### Java

```java
import java.util.Comparator;
import java.util.PriorityQueue;

final class RunningMedian {
    private final PriorityQueue<Integer> lower =
            new PriorityQueue<>(Comparator.reverseOrder());
    private final PriorityQueue<Integer> upper = new PriorityQueue<>();

    void add(int value) {
        if (lower.isEmpty() || value <= lower.element()) {
            lower.add(value);
        } else {
            upper.add(value);
        }

        // Moving a boundary value preserves the order between the halves.
        if (lower.size() - upper.size() > 1) {
            upper.add(lower.remove());
        } else if (upper.size() > lower.size()) {
            lower.add(upper.remove());
        }
    }

    Double median() {
        if (lower.isEmpty()) return null;
        if (lower.size() != upper.size()) return lower.element().doubleValue();
        // Widen before adding, including when both values are Integer.MAX_VALUE.
        return ((long) lower.element() + upper.element()) / 2.0;
    }
}
```

### Kotlin

```kotlin
import java.util.PriorityQueue

class RunningMedian {
    private val lower = PriorityQueue<Int>(reverseOrder())
    private val upper = PriorityQueue<Int>()

    fun add(value: Int) {
        if (lower.isEmpty() || value <= lower.element()) {
            lower.add(value)
        } else {
            upper.add(value)
        }

        // Leave lower with the same size as upper or one extra value.
        if (lower.size - upper.size > 1) {
            upper.add(lower.remove())
        } else if (upper.size > lower.size) {
            lower.add(upper.remove())
        }
    }

    fun median(): Double? {
        if (lower.isEmpty()) return null
        if (lower.size != upper.size) return lower.element().toDouble()
        // Convert first so the sum cannot overflow an Int.
        return (lower.element().toLong() + upper.element()) / 2.0
    }
}
```

After adding `5, -1, 5, 0`, the successive medians are `5.0, 2.0, 5.0, 2.5`.
`Int.MIN_VALUE` and `Int.MAX_VALUE` together give `-0.5`.
