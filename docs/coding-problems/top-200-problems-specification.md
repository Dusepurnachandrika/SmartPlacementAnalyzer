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

Problems 36-200 are pending specification. Names, statements, examples, hidden tests, and solutions must not be invented in this document.
