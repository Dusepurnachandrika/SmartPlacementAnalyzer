# Top 200 Coding Problems Specification

This document is a specification catalog, not an implementation or seed-data change.

## Canonical batch contract

- Input and output use whitespace-separated tokens unless a problem explicitly says otherwise.
- Integer and boolean output must use one line unless an array or matrix format explicitly requires otherwise.
- Arrays are encoded as `n`, followed by `n` elements.
- Matrices are encoded as `r c`, followed by `r*c` row-major elements.
- Intervals are encoded as `n`, followed by `n` pairs `start end`.
- Signed 32-bit and 64-bit results must use at least the stated Java integer type.
- Multiple-valid-output rules must be stated explicitly; where output is not unique, the canonical order is given.

## Existing inventory: Problems 1-25

**Summary only.** This section is not a complete or canonical transcription of the repository migration data. The table below summarizes titles, slugs, difficulties, repository topic mappings, and short statement summaries derived from `V7__coding_problem_catalog.sql`; it does not reproduce every migrated field.

| ID | Title | Slug | Difficulty | Primary repository topic(s) | Statement |
|---:|---|---|---|---|---|
| 1 | Find a Pair with a Target Sum | `find-pair-target-sum` | EASY | Arrays, Hashing | Given a list of integers and a target, return the indices of two different values whose sum equals the target. Return an empty list when no such pair exists. If several pairs work, return the pair with the smallest second index, then the smallest first index. |
| 2 | Rotate a List to the Right | `rotate-list-right` | MEDIUM | Arrays | Rotate the values in a list right by k positions. Values that pass the final position continue from the beginning. An empty list remains empty. |
| 3 | Range Sum Queries | `range-sum-queries` | EASY | Arrays | For each inclusive range [left, right], return the sum of the values in that range. The input contains multiple queries over one fixed list. |
| 4 | Reverse a Character Sequence | `reverse-character-sequence` | EASY | Strings | Return the characters of a supplied sequence in reverse order. Preserve spaces and punctuation exactly. |
| 5 | Check a Normalized Palindrome | `check-normalized-palindrome` | EASY | Strings | Determine whether a text reads the same forward and backward after ignoring letter case and all characters that are not letters or digits. |
| 6 | First Matching Index | `first-matching-index` | EASY | Searching | Given a non-decreasing integer list and a target, return the index of its first occurrence. Return -1 if the target is absent. |
| 7 | Search a Rotated Sorted List | `search-rotated-sorted-list` | MEDIUM | Searching | A strictly increasing list has been rotated at an unknown pivot. Return the index of target, or -1 if it is absent. |
| 8 | Merge Two Sorted Sequences | `merge-two-sorted-sequences` | EASY | Sorting | Combine two integer sequences that are already sorted in non-decreasing order into one sorted sequence. Keep every input value. |
| 9 | Sort by Value and Original Position | `sort-by-value-and-position` | MEDIUM | Sorting | Sort records by their integer key in ascending order. Records with equal keys must remain in their original relative order. |
| 10 | Most Frequent Value | `most-frequent-value` | EASY | Hashing | Return the value that occurs most often in an integer list. When counts tie, return the numerically smallest tied value. |
| 11 | Reverse a Linked Chain | `reverse-linked-chain` | MEDIUM | Linked Lists | Reverse a singly linked list and return its new head. The list may be empty. |
| 12 | Detect a Cycle in a Linked Chain | `detect-linked-chain-cycle` | MEDIUM | Linked Lists | A singly linked list may contain a link from its final node back to an earlier node. Determine whether following next links can revisit a node. |
| 13 | Validate Nested Delimiters | `validate-nested-delimiters` | EASY | Stacks and Queues | Determine whether a string containing only (), [], and {} is properly nested and closed. Every opener must match the most recent unmatched opener. |
| 14 | Build a Queue from Two Stacks | `queue-from-two-stacks` | MEDIUM | Stacks and Queues | Process enqueue, dequeue, and front-value operations using two stacks. A dequeue or front operation is guaranteed to have an available value. |
| 15 | Height of a Binary Tree | `height-of-binary-tree` | EASY | Trees | Compute the height of a binary tree, measured as the number of edges on the longest root-to-leaf path. An empty tree has height -1. |
| 16 | Level Order Traversal | `level-order-traversal` | MEDIUM | Trees | Visit a binary tree one level at a time, left to right. Return one list of values for each level. |
| 17 | Count Connected Land Regions | `count-connected-land-regions` | MEDIUM | Graphs | A grid contains land 1 and water 0. Count land regions connected horizontally or vertically; diagonal contact does not connect regions. |
| 18 | Shortest Route in an Unweighted Graph | `shortest-route-unweighted-graph` | MEDIUM | Graphs | In an undirected graph, find the minimum number of edges from start to destination, or -1 when disconnected. |
| 19 | List All Subsets | `list-all-subsets` | MEDIUM | Recursion and Backtracking | Return every subset of a list of distinct integers. The result order does not matter. |
| 20 | Count Paths Through a Maze | `count-maze-paths` | MEDIUM | Recursion and Backtracking | Count right/down paths from top-left to bottom-right through 1 cells, or 0 if none exists. |
| 21 | Check an Even Partition | `check-even-partition` | EASY | Greedy Algorithms | Decide whether a positive total can be split into two positive even integers. |
| 22 | Select the Most Non-Overlapping Meetings | `select-non-overlapping-meetings` | MEDIUM | Greedy Algorithms | Choose the largest number of non-overlapping meetings; a meeting ending at t may be followed by one starting at t. |
| 23 | Count Ways to Climb | `count-ways-to-climb` | EASY | Dynamic Programming | Count sequences using steps of one or two to reach exactly n. |
| 24 | Minimum Coins for a Total | `minimum-coins-for-total` | MEDIUM | Dynamic Programming | Return the minimum coin count for a target, allowing unlimited coins, or -1 if impossible. |
| 25 | Longest Increasing Subsequence Length | `longest-increasing-subsequence-length` | HARD | Dynamic Programming | Find the length of the longest strictly increasing subsequence. |

### Problems 1-25 migration-derived data summary

Migration statements and constraints are available in `V7__coding_problem_catalog.sql`; examples and hints are also seeded there, and repository hidden test cases are seeded in `V9__coding_test_cases_and_submissions.sql`. The following are representative migration examples and test inputs, not a complete 1-25 specification:

- P1: `[3,5,2,8], 11` → `[0,3]`; hidden `2 / 2 7 / 9` → `[0,1]`.
- P2: `[4,9,1,7], k=1` → `[7,4,9,1]`.
- P3: `[2,4,6,8], ranges [[1,3],[0,0]]` → `[18,2]`.
- P4: `orbit` → `tibro`.
- P5: normalized `"A man, a plan, a canal: Panama!"` → `true`.
- P6: `[-3,1,1,1,9], 1` → `1`.
- P7: `[12,15,2,5,8], 5` → `3`.
- P8: `[1,4,9]`, `[2,4,7]` → `[1,2,4,4,7,9]`.
- P9: stable key sort example → `[(1,d),(2,b),(5,a),(5,c)]`.
- P10: `[8,3,8,3,8,3]` → `3`.
- P11-P25 repository examples and hints are in the V7 migration; hidden test cases are in V9.

PENDING SOURCE RECOVERY:
- Complete canonical statements for Problems 1-25: migration statements are available, but no complete standalone statement set is reproduced here.
- Complete canonical constraints for Problems 1-25: migration constraints are available, but no complete standalone constraints set is reproduced here.
- Complete canonical input/output formats for Problems 1-25: PENDING.
- Complete canonical examples for Problems 1-25: PENDING as a standalone set; representative migrated examples are listed above and in V7.
- Complete 1-25 hint set: PENDING as a standalone set; the V7 migration contains the seeded hints.
- Complete canonical hidden-test set for Problems 1-25: PENDING; V9 contains repository test cases, but not a complete five-case canonical set for every problem.
- Java reference solutions for Problems 1-25: PENDING.

## Reviewed inventory: Problems 26-35

### 26. Maximum-Sum Contiguous Segment

- Slug: `maximum-sum-contiguous-segment`
- Primary category: Arrays
- Difficulty: Easy

Statement: Given an integer array, return the maximum sum of any nonempty contiguous segment.

Input: `n`, followed by `n` whitespace-separated values. Output: one integer.

Constraints: `1 <= n <= 200000`, values within `[-1000000000,1000000000]`, and result fits signed 64-bit.

Examples:

1. `9 / -2 1 -3 4 -1 2 1 -5 4` → `6`
2. `3 / 5 -5 5` → `5`

Approach: Kadane's recurrence. Complexity: `O(n)` time, `O(1)` space.

Hidden tests: `1 / 7` → `7`; `5 / -1 -2 -3 -4 -5` → `-1`; `6 / 1 -2 1 -2 1 -2` → `1`; `3 / 5 -1 5` → `9`; `5 / -5 1 2 -1 3` → `5`.

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        long current = 0, best = Long.MIN_VALUE;
        for (int i = 0; i < n; i++) {
            long value = in.nextLong();
            current = Math.max(value, current + value);
            best = Math.max(best, current);
        }
        System.out.println(best);
    }
}
```

### 27. Product Except at the Current Index

- Slug: `product-except-current-index`
- Primary category: Arrays
- Difficulty: Medium

Statement: Construct the products of all values except the value at each index without division.

Input: `n`, followed by `n` whitespace-separated values. Output: `n` whitespace-separated products.

Constraints: `2 <= n <= 18`, `|ai| <= 10`. Prefix products and required output products have absolute value at most `10^17`. The suffix accumulator, including the final update after processing the first element, has absolute value at most `10^18`. All prefix, suffix, output, and intermediate values fit signed 64-bit. This guarantee matches the reference algorithm.

Examples:

1. `4 / 1 2 3 4` → `24 12 8 6`
2. `3 / 0 2 3` → `6 0 0`

Approach: left prefix products, then right-to-left suffix multiplication. Complexity: `O(n)` time, `O(n)` output.

Hidden tests: `3 / 0 2 3` → `6 0 0`; `2 / 1 1` → `1 1`; `3 / -2 3 4` → `12 -8 -6`; `4 / 2 -3 0 5` → `0 0 -30 0`; `4 / 1 2 3 4` → `24 12 8 6`.

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        long[] values = new long[n];
        long[] answer = new long[n];
        for (int i = 0; i < n; i++) values[i] = in.nextLong();
        answer[0] = 1;
        for (int i = 1; i < n; i++) answer[i] = answer[i - 1] * values[i - 1];
        long suffix = 1;
        for (int i = n - 1; i >= 0; i--) {
            answer[i] *= suffix;
            suffix *= values[i];
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) out.append(' ');
            out.append(answer[i]);
        }
        System.out.println(out);
    }
}
```

### 28. Shortest Positive-Value Window Reaching a Target

- Slug: `shortest-positive-window-target`
- Primary category: Arrays
- Difficulty: Medium

Statement: Given positive integers and a positive target, return the minimum length of a contiguous segment whose sum is at least target, or 0 if none exists.

Constraints: `1 <= n <= 200000`, `1 <= ai`, target positive, sums fit signed 64-bit.

Examples: `6 7 / 2 3 1 2 4 3` → `2`; `3 5 / 1 1 1` → `0`.

Approach: sliding window; positive values ensure shrinking after a qualifying sum is valid.

Hidden tests: `3 5 / 1 1 1` → `0`; `1 5 / 5` → `1`; `5 6 / 2 4 1 1 2` → `2`; `4 7 / 1 2 3 4` → `2`; `5 4 / 4 1 1 1 1` → `1`.

PENDING SOURCE RECOVERY: Complete Java reference solution and full numeric upper bounds were not recoverable from repository sources. Previously approved solution used a whitespace-token reader and sliding window.

### 29. Longest Segment with a Given Sum

- Slug: `longest-segment-given-sum`
- Primary category: Arrays
- Difficulty: Medium

Statement: Return the maximum length of a contiguous segment with exactly the target sum, or 0.

Input: `n target`, followed by `n` values. Constraints: `1 <= n <= 200000`, values and target fit signed 64-bit.

Examples: `5 3 / 1 -1 5 -2 3` → `4`; `3 7 / 1 2 3` → `0`.

Approach: earliest prefix-sum index map.

Hidden tests: `3 0 / 0 0 0` → `3`; `3 7 / 1 2 3` → `0`; `5 3 / 1 -1 5 -2 3` → `4`; `5 3 / 1 2 -1 2 1` → `3`; `3 2 / 1 1 1` → `2`.

PENDING SOURCE RECOVERY: Complete Java reference solution was not recoverable from repository sources.

### 30. Water Held Between Bars

- Slug: `water-held-between-bars`
- Primary category: Arrays
- Difficulty: Medium

Statement: Compute trapped rain water between nonnegative bar heights.

Input: `n`, followed by `n` heights. Output: trapped water.

Constraints: `0 <= n <= 200000`, `0 <= height <= 1000000000`, answer fits signed 64-bit.

Examples: `12 / 0 1 0 2 1 0 1 3 2 1 2 1` → `6`; `7 / 3 0 1 3 0 1 3` → `10`.

Approach: two pointers and left/right maximum boundaries.

Hidden tests: `0` → `0`; `3 / 1 2 3` → `0`; `7 / 3 0 1 3 0 1 3` → `10`; `2 / 5 5` → `0`; `6 / 4 2 0 3 2 5` → `9`.

PENDING SOURCE RECOVERY: Complete Java reference solution was not recoverable from repository sources.

### 31. Rotate a Square Grid Clockwise

- Slug: `rotate-square-grid-clockwise`
- Primary category: Arrays
- Difficulty: Medium

Statement: Rotate an `n x n` matrix 90 degrees clockwise.

Input: `n`, followed by `n*n` row-major values. Output: resulting matrix.

Constraints: `1 <= n <= 500`, values fit signed 32-bit.

Examples: 3x3 `[1 2 3;4 5 6;7 8 9]` → `[7 4 1;8 5 2;9 6 3]`; 2x2 `[1 2;3 4]` → `[3 1;4 2]`.

Approach: transpose the square matrix, then reverse each row.

Hidden tests: 1x1 42 → 42; 2x2 `[1 2;3 4]` → `[3 1;4 2]`; 3x3 example; all ones; negative values.

PENDING SOURCE RECOVERY: Complete Java reference solution and exact all-negative/all-ones hidden vectors were not recoverable from repository sources.

### 32. Zero Rows and Columns

- Slug: `zero-rows-and-columns`
- Primary category: Arrays
- Difficulty: Medium

Statement: If a matrix contains zero in a cell, set that cell's entire row and column to zero.

Input: `r c`, followed by `r*c` row-major values. Output: transformed matrix.

Constraints: `1 <= r,c <= 1000` and preferably `r*c <= 1000000`; zero dimensions are invalid.

Approach: first-row/first-column markers with separate boundary flags.

PENDING SOURCE RECOVERY: Complete approved examples, hidden tests, and Java reference solution were not recoverable from repository sources.

### 33. Combine Overlapping Intervals

- Slug: `combine-overlapping-intervals`
- Primary category: Arrays
- Difficulty: Easy

Statement: Sort closed intervals and merge those that overlap or touch. A later interval is merged only when `next.start <= current.end`.

Input: `n`, followed by `n` `start end` pairs. Output: merged intervals, one per line. Empty input (`n=0`) produces no output. Require `start <= end`.

Constraints: `0 <= n <= 200000`; endpoints fit signed 32-bit.

Sort by ascending start, then ascending end.

Examples: `[1,3],[2,6],[8,10]` → `[1,6],[8,10]`; `[1,4],[4,7],[9,10]` → `[1,7],[9,10]`.

Hidden tests: empty input → no output; duplicates; nested intervals; equal starts; negative endpoints; `[1,2],[3,4],[5,6]` → three separate intervals.

PENDING SOURCE RECOVERY: Complete Java reference solution was not recoverable from repository sources.

### 34. Next Lexicographic Arrangement

- Slug: `next-lexicographic-arrangement`
- Primary category: Arrays
- Difficulty: Hard

PENDING SOURCE RECOVERY: Full approved statement, constraints, examples, hidden tests, and Java reference solution were not recoverable from repository sources.

### 35. Largest Product Contiguous Segment

- Slug: `largest-product-contiguous-segment`
- Primary category: Arrays
- Difficulty: Medium

Statement: Return the maximum product of a nonempty contiguous segment.

Constraints: `n <= 18`, `|ai| <= 10`; every maintained maximum/minimum ending product, candidate product, and final answer fits signed 64-bit.

PENDING SOURCE RECOVERY: Full approved statement, examples, hidden tests, and Java reference solution were not recoverable from repository sources.

## Reviewed inventory: Problems 36-45

### 36. Find the Majority Element

- Slug: `find-majority-element`
- Primary category: Arrays
- Difficulty: Easy

Statement: Given an array, return the unique value that occurs more than `n/2` times. If no majority value exists, return the literal `NONE`. Candidate selection must be followed by verification. Negative values are allowed, and `-1` can be an array value.

Input format: `n`, followed by exactly `n` whitespace-separated integer values.

Output format: A majority integer, or the literal `NONE` if no majority exists. `NONE` is distinct from integer output, so `-1` remains a valid majority value.

Constraints: `1 <= n <= 200000`; values are signed 32-bit integers.

Edge cases: no majority; one element; negative majority; `-1` as a real majority.

Examples:

1. `7 / 2 2 1 2 2 -1 2` → `2`
2. `5 / 1 2 3 2 1` → `NONE`

Explanation: Boyer-Moore candidate selection finds a possible majority, then a counting pass verifies it occurs more than `n/2` times.

Hidden tests:

| Input | Expected |
|---|---|
| `1 / -1` | `-1` |
| `5 / -1 -1 -1 2 3` | `-1` |
| `5 / -1 -1 -1 -1 2` | `-1` |
| `6 / 7 7 7 7 1 1` | `7` |
| `4 / 0 0 1 2` | `NONE` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        int[] values = new int[n];
        for (int i = 0; i < n; i++) values[i] = in.nextInt();

        int candidate = 0;
        int count = 0;
        for (int value : values) {
            if (count == 0) candidate = value;
            count += value == candidate ? 1 : -1;
        }

        count = 0;
        for (int value : values) if (value == candidate) count++;
        System.out.println(count > n / 2 ? Integer.toString(candidate) : "NONE");
    }
}
```

Complexity: `O(n)` time and `O(1)` auxiliary space.

### 37. Move All Zeroes to the End

- Slug: `move-zeroes-to-end`
- Primary category: Arrays
- Difficulty: Easy

Statement: Move every zero to the end of the array while preserving the relative left-to-right order of nonzero values. Modify the array in place using constant auxiliary space.

Input format: `n`, followed by exactly `n` whitespace-separated integers.

Output format: Exactly `n` integers separated by one space.

Constraints: `0 <= n <= 200000`; values are signed 32-bit integers.

Edge cases: empty array, no zeroes, all zeroes, negative values, singleton.

Examples:

1. `5 / 0 1 0 3 12` → `1 3 12 0 0`
2. `6 / -2 0 0 5 1 0` → `-2 5 1 0 0 0`

Hidden tests:

| Input | Expected |
|---|---|
| `0` | *(empty output)* |
| `1 / 0` | `0` |
| `5 / 1 2 3 4 5` | `1 2 3 4 5` |
| `4 / 0 0 0 0` | `0 0 0 0` |
| `5 / 3 -1 0 2 0` | `3 -1 2 0 0` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        int[] values = new int[n];
        for (int i = 0; i < n; i++) values[i] = in.nextInt();

        int write = 0;
        for (int value : values) if (value != 0) values[write++] = value;
        while (write < n) values[write++] = 0;

        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) out.append(' ');
            out.append(values[i]);
        }
        if (n > 0) System.out.println(out);
    }
}
```

Complexity: `O(n)` time and `O(1)` auxiliary space.

### 38. Find the Missing Number

- Slug: `find-missing-number`
- Primary category: Arrays
- Difficulty: Easy

Statement: The input contains `n` distinct values drawn from `[0,n]`, with exactly one value missing. Return the missing value.

Input format: `n`, followed by exactly `n` whitespace-separated integers.

Output format: One integer.

Constraints: `0 <= n <= 200000`; values fit signed 32-bit and are exactly the range `[0,n]` minus one. `n(n+1)/2` must fit signed 64-bit.

Edge cases: empty input list means n=0 and the missing value is 0; missing 0; missing n; reversed input.

Examples:

1. `3 / 3 0 1` → `2`
2. `4 / 0 1 2 4` → `3`

Explanation: XOR all values and all indices `0..n`, or use the 64-bit range sum minus the input sum. XOR avoids overflow and is used below.

Hidden tests:

| Input | Expected |
|---|---|
| `0` | `0` |
| `1 / 1` | `0` |
| `1 / 0` | `1` |
| `5 / 5 3 1 0 2` | `4` |
| `5 / 0 1 2 3 4` | `5` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        int missing = n;
        for (int i = 0; i < n; i++) missing ^= i ^ in.nextInt();
        System.out.println(missing);
    }
}
```

Complexity: `O(n)` time and `O(1)` auxiliary space.

### 39. Find the Duplicate Number

- Slug: `find-duplicate-number`
- Primary category: Arrays
- Difficulty: Medium

Statement: The input contains `n+1` values, each in `[1,n]`, exactly one distinct value is duplicated, and that value may occur more than twice. Return the duplicated value.

Input format: `n+1`, followed by exactly `n+1` whitespace-separated integers. Here `n` is inferred as the largest allowed value and must equal the number of values minus one.

Output format: One integer.

Constraints: `1 <= n <= 200000`; values are in `[1,n]`.

Assumptions for Floyd: treat each value as a direct 1-based next-node index in the length `n+1` array. The array’s functional graph has a tail and cycle, and repeated values lead to the cycle entry, which is the duplicate. Index 0 is the graph entry and is reached through `values[0]`; the reference implementation below uses the standard reset to `values[0]`.

Edge cases: duplicate 1, duplicate n, repeated three or more times, permuted input.

Examples:

1. `5 / 3 1 3 4 2` → `3`
2. `5 / 1 3 4 2 2` → `2`

Hidden tests:

| Input | Expected |
|---|---|
| `2 / 1 1` | `1` |
| `4 / 3 1 3 3` | `3` |
| `5 / 2 2 2 3 1` | `2` |
| `6 / 5 4 3 2 1 1` | `1` |
| `6 / 1 2 3 4 5 3` | `3` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int size = in.nextInt();
        int[] values = new int[size];
        for (int i = 0; i < size; i++) values[i] = in.nextInt();

        int slow = values[0];
        int fast = values[0];
        do {
            slow = values[slow];
            fast = values[values[fast]];
        } while (slow != fast);

        slow = values[0];
        while (slow != fast) {
            slow = values[slow];
            fast = values[fast];
        }
        System.out.println(slow);
    }
}
```

Complexity: `O(n)` time and `O(1)` auxiliary space.

### 40. Sort an Array of Three Values

- Slug: `sort-array-three-values`
- Primary category: Arrays
- Difficulty: Easy

Statement: Sort an array containing only 0, 1, and 2 in ascending order in place using the Dutch National Flag algorithm.

Input format: `n`, followed by exactly `n` whitespace-separated values.

Output format: Exactly `n` values separated by spaces.

Constraints: `0 <= n <= 200000`; every value is 0, 1, or 2.

Edge cases: empty; already sorted; reverse; all one value; only 0 and 2.

Examples:

1. `6 / 2 0 2 1 1 0` → `0 0 1 1 2 2`
2. `5 / 1 0 1 2 0` → `0 0 1 1 2`

Hidden tests:

| Input | Expected |
|---|---|
| `0` | *(empty output)* |
| `1 / 1` | `1` |
| `6 / 0 0 0 0 0 0` | `0 0 0 0 0 0` |
| `6 / 2 2 2 1 1 0` | `0 1 1 2 2 2` |
| `7 / 2 1 0 2 1 0 2` | `0 0 1 1 2 2 2` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        int[] values = new int[n];
        for (int i = 0; i < n; i++) values[i] = in.nextInt();

        int low = 0, middle = 0, high = n;
        while (middle < high) {
            if (values[middle] == 0) {
                int temp = values[low];
                values[low++] = values[middle];
                values[middle++] = temp;
            } else if (values[middle] == 2) {
                int temp = values[middle];
                values[middle] = values[--high];
                values[high] = temp;
            } else {
                middle++;
            }
        }

        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) out.append(' ');
            out.append(values[i]);
        }
        if (n > 0) System.out.println(out);
    }
}
```

Complexity: `O(n)` time and `O(1)` auxiliary space.

### 41. Maximum Circular Subarray Sum

- Slug: `maximum-circular-subarray-sum`
- Primary category: Arrays
- Difficulty: Hard

Statement: Find the maximum sum of a nonempty circular contiguous segment. The segment may wrap from the end to the beginning. All-negative arrays are handled specially by maximum Kadane and must not produce an empty segment.

Input format: `n`, followed by exactly `n` whitespace-separated integers.

Output format: One integer.

Constraints: `1 <= n <= 200000`; values are in `[-2147483648, 2147483647]`. The maximum absolute accumulated sum is at most `n * 2147483647`, approximately `4.295e14`, so all Kadane/current sums, the total, and `total - minSum` fit signed 64-bit. This assumes the problem's stated Java `long` implementation.

Edge cases: all negative, mixed signs, wrap, no wrap, zero values.

Examples:

1. `4 / 1 -2 3 -2` → `3`
2. `5 / 5 -3 5 -3 5` → `12`

Approach: maximum Kadane gives the non-wrapping answer; minimum Kadane and total minus minimum segment gives the wrapping answer. If every value is negative, return maximum Kadane.

Hidden tests:

| Input | Expected |
|---|---|
| `3 / -3 -2 -3` | `-2` |
| `1 / -5` | `-5` |
| `4 / 1 2 3 4` | `10` |
| `5 / 8 -1 3 4 -2` | `14` |
| `5 / -1 -2 -3 -4 5` | `5` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        long[] values = new long[n];
        long total = 0;
        for (int i = 0; i < n; i++) {
            values[i] = in.nextLong();
            total += values[i];
        }

        long maxEnding = values[0], maxSum = values[0];
        long minEnding = values[0], minSum = values[0];
        boolean allNegative = values[0] < 0;
        for (int i = 1; i < n; i++) {
            allNegative &= values[i] < 0;
            maxEnding = Math.max(values[i], maxEnding + values[i]);
            maxSum = Math.max(maxSum, maxEnding);
            minEnding = Math.min(values[i], minEnding + values[i]);
            minSum = Math.min(minSum, minEnding);
        }
        if (allNegative) {
            System.out.println(maxSum);
        } else {
            System.out.println(Math.max(maxSum, total - minSum));
        }
    }
}
```

Complexity: `O(n)` time and `O(n)` auxiliary array space.

### 42. Equilibrium Index

- Slug: `find-equilibrium-index`
- Primary category: Arrays
- Difficulty: Easy

Statement: Return the smallest zero-based index whose sum strictly to the left equals the sum strictly to the right. Return `-1` if no index exists. Negative values are supported.

Input format: `n`, followed by exactly `n` whitespace-separated integers.

Output format: One integer.

Constraints: `1 <= n <= 200000`; values fit signed 32-bit; sums fit signed 64-bit.

Edge cases: one element; negative values; zeros; multiple equilibria.

Examples:

1. `3 / 1 -1 1` → `0`
2. `4 / 1 0 -1 2` → `1`

Hidden tests:

| Input | Expected |
|---|---|
| `1 / 0` | `0` |
| `3 / 1 2 3` | `-1` |
| `5 / 1 -1 0 -1 1` | `2` |
| `4 / 1 -1 1 -1` | `-1` |
| `6 / 0 0 0 0 0 0` | `0` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        long[] values = new long[n];
        long total = 0;
        for (int i = 0; i < n; i++) {
            values[i] = in.nextLong();
            total += values[i];
        }

        long left = 0;
        for (int i = 0; i < n; i++) {
            long right = total - left - values[i];
            if (left == right) {
                System.out.println(i);
                return;
            }
            left += values[i];
        }
        System.out.println(-1);
    }
}
```

Complexity: `O(n)` time and `O(n)` auxiliary storage for the input (or `O(1)` if the input is processed a second time).

### 43. Array Leaders

- Slug: `find-array-leaders`
- Primary category: Arrays
- Difficulty: Easy

Statement: An element is a leader if it is greater than or equal to every element to its right. The rightmost element is always a leader. Output leaders in original left-to-right order. Equal values are leaders when they have no greater value to their right.

Input format: `n`, followed by exactly `n` whitespace-separated integers.

Output format: Leader values separated by spaces in left-to-right order.

Constraints: `1 <= n <= 200000`; values are signed 32-bit.

Examples:

1. `6 / 16 17 4 3 5 2` → `17 5 2`
2. `5 / 1 2 3 2 1` → `3 2 1`

Hidden tests:

| Input | Expected |
|---|---|
| `1 / 7` | `7` |
| `5 / 1 2 3 4 5` | `5` |
| `5 / 5 4 3 2 1` | `5 4 3 2 1` |
| `6 / 4 4 4 2 2 1` | `4 4 4 2 2 1` |
| `7 / 9 -1 9 0 0 5 -2` | `9 9 5 -2` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        int[] values = new int[n];
        for (int i = 0; i < n; i++) values[i] = in.nextInt();

        int[] leaders = new int[n];
        int count = 0;
        int rightMaximum = values[n - 1];
        for (int i = n - 1; i >= 0; i--) {
            if (values[i] >= rightMaximum) {
                leaders[count++] = values[i];
                rightMaximum = values[i];
            }
        }

        StringBuilder out = new StringBuilder();
        for (int i = count - 1; i >= 0; i--) {
            if (i != count - 1) out.append(' ');
            out.append(leaders[i]);
        }
        System.out.println(out);
    }
}
```

Complexity: `O(n)` time and `O(n)` auxiliary storage.

### 44. Merge Two Sorted Arrays In Place

- Slug: `merge-sorted-arrays-in-place`
- Primary category: Arrays
- Difficulty: Medium

Statement: The first array has capacity `m+n`: its first `m` entries are populated and its remaining `n` slots are unused. Merge the second sorted array into it in ascending order. The capacity slots are represented in input as ignored zero placeholders. Merge from the end.

Input format: `m n`, then exactly `m+n` first-array capacity values (the last `n` are placeholders), then exactly `n` second-array values.

Output format: Exactly `m+n` resulting values separated by spaces.

Constraints: `0 <= m,n <= 100000`; `m+n <= 200000`; values fit signed 32-bit.

Edge cases: first empty, second empty, duplicate values, reverse interleaving.

Examples:

1. `3 3 / 1 2 3 0 0 0 / 2 5 6` → `1 2 2 3 5 6`
2. `2 3 / 1 4 0 0 0 / 1 2 3` → `1 1 2 3 4`

Hidden tests:

| Input | Expected |
|---|---|
| `0 2 / 0 0 / 1 2` | `1 2` |
| `3 0 / 1 2 3 /` | `1 2 3` |
| `3 3 / 1 2 3 0 0 0 / 1 2 3` | `1 1 2 2 3 3` |
| `3 3 / 1 4 7 0 0 0 / 2 3 8` | `1 2 3 4 7 8` |
| `4 2 / -3 -1 2 5 0 0 / -2 4` | `-3 -2 -1 2 4 5` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int m = in.nextInt();
        int n = in.nextInt();
        int[] first = new int[m + n];
        for (int i = 0; i < m + n; i++) first[i] = in.nextInt();
        int[] second = new int[n];
        for (int i = 0; i < n; i++) second[i] = in.nextInt();

        int i = m - 1;
        int j = n - 1;
        int write = m + n - 1;
        while (i >= 0 && j >= 0) {
            if (first[i] >= second[j]) first[write--] = first[i--];
            else first[write--] = second[j--];
        }
        while (j >= 0) first[write--] = second[j--];

        StringBuilder out = new StringBuilder();
        for (int k = 0; k < m + n; k++) {
            if (k > 0) out.append(' ');
            out.append(first[k]);
        }
        if (m + n > 0) System.out.println(out);
    }
}
```

Complexity: `O(m+n)` time and `O(1)` auxiliary space.

### 45. Longest Consecutive Sequence

- Slug: `longest-consecutive-sequence`
- Primary category: Hashing
- Difficulty: Medium

Statement: Return the length of the longest set of consecutive integer values. Input order is irrelevant and duplicates do not increase the length. Use a hash set and expected `O(n)` time. Check neighbors without overflowing: only compare `value == Integer.MAX_VALUE` before `value + 1`, and similarly for `Integer.MIN_VALUE`.

Input format: `n`, followed by exactly `n` whitespace-separated integers.

Output format: One integer.

Constraints: `0 <= n <= 200000`; values are signed 32-bit.

Examples:

1. `6 / 100 4 200 1 3 2` → `4`
2. `7 / 0 3 7 2 5 8 6` → `4`

Hidden tests:

| Input | Expected |
|---|---|
| `0` | `0` |
| `1 / 5` | `1` |
| `6 / 1 2 2 3 100 101` | `3` |
| `5 / 2147483647 2147483646 2147483645 -2147483648 -2147483647` | `3` |
| `6 / 9 1 4 7 3 2` | `4` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        Set<Integer> values = new HashSet<>();
        for (int i = 0; i < n; i++) values.add(in.nextInt());

        int answer = 0;
        for (int value : values) {
            boolean hasPrevious;
            if (value == Integer.MIN_VALUE) hasPrevious = false;
            else hasPrevious = values.contains(value - 1);
            if (!hasPrevious) {
                int length = 1;
                int next = value;
                while (next != Integer.MAX_VALUE && values.contains(next + 1)) {
                    next++;
                    length++;
                }
                answer = Math.max(answer, length);
            }
        }
        System.out.println(answer);
    }
}
```

Complexity: Expected `O(n)` time and `O(n)` auxiliary space.

## Reviewed inventory: Problems 46-55

### 46. Three Values with a Target Sum

- Slug: `three-values-with-a-target-sum`
- Primary category: Arrays
- Difficulty: Medium

Statement: Given `n` integers and a target, find every unique triplet whose sum equals the target. Sort the values inside each triplet ascending and output triplets in lexicographic order. Duplicate input values must not create duplicate triplets. If no triplet exists, produce no output.

Input format: `n target`, followed by exactly `n` whitespace-separated integers.

Output format: one triplet per line, with the three values separated by single spaces. No header or trailing text.

Constraints: `0 <= n <= 2000`; values fit signed 32-bit; target fits signed 64-bit. Three signed 32-bit values fit signed 64-bit.

Examples:

1. `6 0 / -1 0 1 2 -1 -4` → `-1 -1 2\n-1 0 1`
2. `4 6 / 1 2 3 4` → `1 2 3`

Edge cases: duplicates, negative values, no result, target zero, and all equal values.

Hidden tests:

| Input | Expected |
|---|---|
| `4 6 / 1 1 2 3` | `1 2 3` |
| `6 0 / -2 -1 0 1 2 3` | `-2 -1 3<br>-2 0 2<br>-1 0 1` |
| `5 5 / 1 1 1 2 2` | `1 2 2` |
| `3 10 / 1 2 7` | `1 2 7` |
| `4 1 / 1 1 1 1` | *(no output)* |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        long target = in.nextLong();
        long[] values = new long[n];
        for (int i = 0; i < n; i++) values[i] = in.nextLong();
        Arrays.sort(values);

        List<long[]> answer = new ArrayList<>();
        for (int i = 0; i < n - 2; i++) {
            if (i > 0 && values[i] == values[i - 1]) continue;
            int left = i + 1, right = n - 1;
            while (left < right) {
                long sum = values[i] + values[left] + values[right];
                if (sum == target) {
                    answer.add(new long[] { values[i], values[left], values[right] });
                    while (left < right && values[left] == values[left + 1]) left++;
                    while (left < right && values[right] == values[right - 1]) right--;
                    left++;
                    right--;
                } else if (sum < target) left++;
                else right--;
            }
        }
        answer.sort(Comparator.comparingLong((long[] a) -> a[0])
            .thenComparingLong(a -> a[1]).thenComparingLong(a -> a[2]));
        StringBuilder out = new StringBuilder();
        for (long[] triple : answer) out.append(triple[0]).append(' ').append(triple[1]).append(' ').append(triple[2]).append('\n');
        System.out.print(out);
    }
}
```

Complexity: `O(n^2 + r log r)` time and `O(r)` auxiliary storage for returned triplets.

### 47. Reach the Final Array Index

- Slug: `reach-the-final-array-index`
- Primary category: Greedy and Bit Manipulation
- Difficulty: Medium

Statement: Given maximum forward jump lengths, determine whether the last index is reachable. An index `i` may advance to any index in `[i+1, i+jumps[i]]` within the array.

Input format: `n`, followed by exactly `n` whitespace-separated non-negative integers.

Output format: `true` or `false`.

Constraints: `1 <= n <= 200000`; jump lengths are in `[0,1000000000]`.

Examples:

1. `5 / 2 3 1 1 4` → `true`
2. `5 / 3 2 1 0 4` → `false`

Hidden tests:

| Input | Expected |
|---|---|
| `1 / 0` | `true` |
| `5 / 0 0 0 0 0` | `false` |
| `6 / 2 0 2 0 1 1` | `true` |
| `4 / 1 0 1 0` | `false` |
| `5 / 1 1 1 1 0` | `true` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        int[] jumps = new int[n];
        for (int i = 0; i < n; i++) jumps[i] = in.nextInt();
        int farthest = 0;
        for (int i = 0; i < n; i++) {
            if (i > farthest) break;
            farthest = Math.max(farthest, i + jumps[i]);
            if (farthest >= n - 1) break;
        }
        System.out.println(farthest >= n - 1);
    }
}
```

Complexity: `O(n)` time and `O(32)` auxiliary storage, i.e. `O(1)` with respect to the input size.

Edge cases: a singleton is reachable; a zero at an unreachable position; the last jump value can be ignored.

### 48. Check Whether Strings Are Anagrams

- Slug: `check-string-anagrams`
- Primary category: Strings
- Difficulty: Easy

Statement: Determine whether two strings contain the same characters with identical frequencies. Strings are case-sensitive and contain only ASCII letters `A-Z` and `a-z`.

Input format: two whitespace-separated strings.

Output format: `true` or `false`.

Constraints: each length is in `[0,200000]`; supported characters are ASCII letters.

Examples:

1. `listen silent` → `true`
2. `Apple apple` → `false`

Hidden tests:

| Input | Expected |
|---|---|
| `a a` | `true` |
| `ab ba` | `true` |
| `ab ac` | `false` |
| `A a` | `false` |
| `abc bca` | `true` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        String a = in.hasNext() ? in.next() : "";
        String b = in.hasNext() ? in.next() : "";
        if (a.length() != b.length()) {
            System.out.println(false);
            return;
        }
        int[] count = new int[52];
        for (int i = 0; i < a.length(); i++) count[index(a.charAt(i))]++;
        for (int i = 0; i < b.length(); i++) count[index(b.charAt(i))]--;
        for (int value : count) if (value != 0) {
            System.out.println(false);
            return;
        }
        System.out.println(true);
    }
    static int index(char c) {
        return c >= 'a' ? c - 'a' + 26 : c - 'A';
    }
}
```

Complexity: `O(n)` time and `O(1)` auxiliary storage.

Edge cases: unequal lengths, empty strings, case differences, repeated characters.

### 49. Longest Shared Prefix

- Slug: `longest-shared-prefix`
- Primary category: Strings
- Difficulty: Easy

Statement: Given `k` strings, return their longest prefix shared by every string.

Input format: `k`, followed by exactly `k` whitespace-separated strings.

Output format: the prefix on one line, or an empty line for no shared prefix. For `k=0`, output an empty line.

Constraints: `0 <= k <= 10000`; total characters <= 200000; strings contain ASCII letters.

Examples:

1. `3 / flower flow flight` → `fl`
2. `3 / dog doghouse dogmatic` → `dog`

Hidden tests:

| Input | Expected |
|---|---|
| `0` | *(empty line)* |
| `1 / alone` | `alone` |
| `3 / same sample salmon` | `sa` |
| `3 / A Ab A` | `A` |
| `3 / abc abd abe` | `ab` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int k = in.nextInt();
        if (k == 0) {
            System.out.println();
            return;
        }
        String[] strings = new String[k];
        for (int i = 0; i < k; i++) strings[i] = in.next();
        int prefix = strings[0].length();
        for (int i = 1; i < k && prefix > 0; i++) {
            int j = 0;
            while (j < prefix && j < strings[i].length() && strings[0].charAt(j) == strings[i].charAt(j)) j++;
            prefix = j;
        }
        System.out.println(strings[0].substring(0, prefix));
    }
}
```

Complexity: `O(total characters)` time and `O(k)` string storage.

Edge cases: empty set, one string, no shared prefix, and one string being a prefix of another.

### 50. Find the Middle Linked List Node

- Slug: `find-middle-linked-list-node`
- Primary category: Linked Lists
- Difficulty: Easy

Statement: Given a singly linked list, return the value of the middle node. For odd length, return the unique middle. For even length, return the second middle node. For an empty list, return `EMPTY`.

Input format: `n`, followed by exactly `n` whitespace-separated integer values.

Output format: one integer or `EMPTY`.

Constraints: `0 <= n <= 200000`; values fit signed 32-bit.

Examples:

1. `5 / 1 2 3 4 5` → `3`
2. `4 / 1 2 3 4` → `3`

Hidden tests:

| Input | Expected |
|---|---|
| `0` | `EMPTY` |
| `1 / 7` | `7` |
| `2 / 1 2` | `2` |
| `6 / -1 0 1 2 3 4` | `2` |
| `5 / 5 4 3 2 1` | `3` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        if (n == 0) {
            System.out.println("EMPTY");
            return;
        }
        int[] values = new int[n];
        for (int i = 0; i < n; i++) values[i] = in.nextInt();
        System.out.println(values[n / 2]);
    }
}
```

Complexity: `O(n)` input processing time and `O(n)` storage.

Edge cases: empty, singleton, even and odd lengths, negative values.

### 51. Next Warmer Day

- Slug: `next-warmer-day`
- Primary category: Stacks and Queues
- Difficulty: Medium

Statement: For each temperature, return the distance to the next later temperature that is strictly greater, or `0` if none exists.

Input format: `n`, followed by exactly `n` whitespace-separated integers.

Output format: exactly `n` integers separated by spaces.

Constraints: `1 <= n <= 200000`; temperatures fit signed 32-bit.

Examples:

1. `4 / 73 74 75 71` → `1 1 0 0`
2. `5 / 30 40 50 40 30` → `1 1 0 0 0`

Hidden tests:

| Input | Expected |
|---|---|
| `1 / 5` | `0` |
| `5 / 5 4 3 2 1` | `0 0 0 0 0` |
| `5 / 1 2 3 4 5` | `1 1 1 1 0` |
| `6 / 2 2 2 2 3 1` | `4 3 2 1 0 0` |
| `6 / 1 3 2 4 2 5` | `1 2 1 2 1 0` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        int[] temperatures = new int[n];
        int[] answer = new int[n];
        for (int i = 0; i < n; i++) temperatures[i] = in.nextInt();
        Deque<Integer> stack = new ArrayDeque<>();
        for (int i = 0; i < n; i++) {
            while (!stack.isEmpty() && temperatures[i] > temperatures[stack.peek()]) {
                int index = stack.pop();
                answer[index] = i - index;
            }
            stack.push(i);
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) out.append(' ');
            out.append(answer[i]);
        }
        System.out.println(out);
    }
}
```

Complexity: `O(n)` time and `O(n)` auxiliary space.

Edge cases: decreasing list, increasing list, equal temperatures, singleton.

### 52. House Robbery Maximum

- Slug: `house-robbery-maximum`
- Primary category: Dynamic Programming
- Difficulty: Medium

Statement: Choose a set of non-adjacent houses to maximize the sum; return that maximum.

Input format: `n`, followed by exactly `n` whitespace-separated integers.

Output format: one integer.

Constraints: `0 <= n <= 200000`; values fit signed 32-bit; sums fit signed 64-bit.

Examples:

1. `4 / 1 2 3 1` → `4`
2. `5 / 2 7 9 3 1` → `12`

Hidden tests:

| Input | Expected |
|---|---|
| `0` | `0` |
| `1 / -5` | `0` |
| `5 / 1 2 3 4 5` | `9` |
| `4 / 5 1 1 5` | `10` |
| `6 / 3 2 5 10 7 2` | `15` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        long previous2 = 0, previous1 = 0;
        for (int i = 0; i < n; i++) {
            long current = Math.max(previous1, previous2 + in.nextLong());
            previous2 = previous1;
            previous1 = current;
        }
        System.out.println(previous1);
    }
}
```

Complexity: `O(n)` time and `O(1)` auxiliary space.

Edge cases: empty, negative values, one element, all adjacent choices, ties.

### 53. Count Provinces

- Slug: `count-provinces`
- Primary category: Graphs
- Difficulty: Medium

Statement: Given an undirected graph as an `n x n` adjacency matrix, count connected components.

Input format: `n`, followed by exactly `n*n` whitespace-separated 0/1 values.

Output format: one integer.

Constraints: `1 <= n <= 1000`; total cells <= 1000000; matrix is symmetric and diagonal is ignored.

Examples:

1. `3 / 1 1 0 / 1 1 0 / 0 0 1` → `2`
2. `4 / 1 1 0 0 / 1 1 1 0 / 0 1 1 0 / 0 0 0 1` → `2`

Hidden tests:

| Input | Expected |
|---|---|
| `1 / 1` | `1` |
| `3 / 1 0 0 / 0 1 0 / 0 0 1` | `3` |
| `4 / 1 1 1 1 / 1 1 1 1 / 1 1 1 1 / 1 1 1 1` | `1` |
| `5 / 1 1 0 0 0 / 1 1 0 0 0 / 0 0 1 1 0 / 0 0 1 1 1 / 0 0 0 1 1` | `2` |
| `6 / 1 0 0 0 0 0 / 0 1 1 0 0 0 / 0 1 1 0 0 0 / 0 0 0 1 0 0 / 0 0 0 0 1 1 / 0 0 0 0 1 1` | `4` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        int[][] matrix = new int[n][n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) matrix[i][j] = in.nextInt();
        boolean[] visited = new boolean[n];
        int provinces = 0;
        for (int start = 0; start < n; start++) if (!visited[start]) {
            provinces++;
            Deque<Integer> queue = new ArrayDeque<>();
            queue.add(start);
            visited[start] = true;
            while (!queue.isEmpty()) {
                int u = queue.remove();
                for (int v = 0; v < n; v++) if (matrix[u][v] == 1 && !visited[v]) {
                    visited[v] = true;
                    queue.add(v);
                }
            }
        }
        System.out.println(provinces);
    }
}
```

Complexity: `O(n^2)` time and `O(n)` auxiliary space.

Edge cases: no edges, complete graph, multiple components, disconnected pairs.

### 54. Group Strings by Character Pattern

- Slug: `group-strings-by-character-pattern`
- Primary category: Strings
- Difficulty: Medium

Statement: Partition strings into groups where a consistent one-to-one character mapping transforms one string into another. The mapping must be bidirectional: no source character maps to two target characters and no target character is used by two source characters. Matching is case-sensitive and supported characters are ASCII letters `A-Z` and `a-z`. Groups are emitted in increasing order of the earliest input index, and strings in a group retain input order.

Input format: `k`, followed by exactly `k` whitespace-separated strings.

Output format: one group per line, with original strings separated by single spaces.

Constraints: `0 <= k <= 10000`; total characters <= 200000; strings contain supported characters and may have different lengths.

Examples:

1. `4 / egg add foo bar` → `egg add foo\nbar`
2. `4 / abba baab xyz xyz` → `abba baab\nxyz xyz`

Hidden tests:

| Input | Expected |
|---|---|
| `0` | *(no output)* |
| `3 / abc abc abc` | `abc abc abc` |
| `4 / ab ac aa ad` | `ab ac ad<br>aa` |
| `4 / egg add egg add` | `egg add egg add` |
| `5 / abc cba xyz yzx aaa` | `abc cba xyz yzx<br>aaa` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int k = in.nextInt();
        if (k == 0) return;
        String[] words = new String[k];
        for (int i = 0; i < k; i++) words[i] = in.next();
        List<List<Integer>> groups = new ArrayList<>();
        for (int i = 0; i < k; i++) {
            int assigned = -1;
            for (int g = 0; g < groups.size(); g++) {
                if (isomorphic(words[i], words[groups.get(g).get(0)])) {
                    assigned = g;
                    break;
                }
            }
            if (assigned < 0) {
                groups.add(new ArrayList<>());
                assigned = groups.size() - 1;
            }
            groups.get(assigned).add(i);
        }
        StringBuilder out = new StringBuilder();
        for (List<Integer> group : groups) {
            for (int i = 0; i < group.size(); i++) {
                if (i > 0) out.append(' ');
                out.append(words[group.get(i)]);
            }
            out.append('\n');
        }
        System.out.print(out);
    }
    static boolean isomorphic(String a, String b) {
        if (a.length() != b.length()) return false;
        Map<Character, Character> forward = new HashMap<>();
        Map<Character, Character> reverse = new HashMap<>();
        for (int i = 0; i < a.length(); i++) {
            char x = a.charAt(i), y = b.charAt(i);
            if (forward.containsKey(x) && forward.get(x) != y) return false;
            if (reverse.containsKey(y) && reverse.get(y) != x) return false;
            forward.put(x, y);
            reverse.put(y, x);
        }
        return true;
    }
}
```

Complexity: worst-case `O(k^2 * L)` time for representative grouping and `O(k*L)` auxiliary storage.

Edge cases: empty set, equal strings, unequal lengths, both-direction collisions, case differences.

### 55. Single Number Appearing Once in Threes

- Slug: `single-number-in-threes`
- Primary category: Greedy and Bit Manipulation
- Difficulty: Medium

Statement: Every value occurs exactly three times except one value that occurs exactly once. Return the unique value.

Input format: `n`, followed by exactly `n` whitespace-separated integers.

Output format: one integer.

Constraints: `1 <= n <= 200001`; values fit signed 32-bit; exactly one value occurs once and all others occur three times.

Examples:

1. `7 / 2 2 2 9 9 9 5` → `5`
2. `4 / -1 -1 -1 7` → `7`

Hidden tests:

| Input | Expected |
|---|---|
| `1 / 42` | `42` |
| `4 / 0 1 1 1` | `0` |
| `7 / -2147483648 -2147483648 -2147483648 2147483647 2147483647 2147483647 8` | `8` |
| `10 / 3 3 3 -2 -2 -2 100 100 100 0` | `0` |
| `7 / 9 9 9 4 4 4 -7` | `-7` |

Java reference:

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);
        int n = in.nextInt();
        int unique = 0;
        int[] bitCounts = new int[32];
        for (int i = 0; i < n; i++) {
            int value = in.nextInt();
            for (int bit = 0; bit < 32; bit++) {
                bitCounts[bit] += (value >>> bit) & 1;
            }
        }
        for (int bit = 0; bit < 32; bit++) {
            if (bitCounts[bit] % 3 != 0) unique |= 1 << bit;
        }
        System.out.println(unique);
    }
}
```

Complexity: `O(n)` time and `O(32)` auxiliary storage, i.e. `O(1)` with respect to the input size.

Edge cases: singleton, negative unique value, signed 32-bit boundaries, unique zero.

## Approved category totals

| Category | Count |
|---|---:|
| Arrays | 25 |
| Strings | 20 |
| Searching and Sorting | 20 |
| Hashing | 15 |
| Linked Lists | 15 |
| Stacks and Queues | 15 |
| Recursion and Backtracking | 15 |
| Trees and BST | 20 |
| Graphs | 15 |
| Dynamic Programming | 25 |
| Greedy and Bit Manipulation | 15 |
| **Total** | **200** |

Problems 46-200 are pending specification. Names, statements, examples, hidden tests, and solutions must not be invented in this document.
