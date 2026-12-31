# Practice engine

[Developer docs](README.md) / Practice

Smart Mix, Revisit and verification support both Codeforces and AtCoder.

Three lists use overlapping data but answer different questions. **Problemset** browses the synced catalog. **Smart Mix** assigns problems to a local day. **Revisit** keeps bookmarks across days. A browsing filter should not silently change tomorrow's queue.

## From preferences to assignments

```mermaid
flowchart TD
    Start[ensureTodayQueueGenerated] --> Plan[Compare today's rows with target]
    Plan -->|too many| Trim[Remove unverified rows from the end]
    Plan -->|too few| Load[Load selected catalogs and verdicts]
    Plan -->|same size| Keep[Keep existing rows]
    Load --> Select[selectQueueProblems]
    Select --> Assign[Persist dated assignments]
    Assign --> Verify[Check judge submissions]
    Verify -->|accepted| History[Verify row and record history]
```

[PracticeTrainingViewModel](../app/src/main/java/com/savagetomato/ice/ui/practice/training/PracticeTrainingViewModel.kt) owns the lifecycle. `syncCurrentDate()` determines the day. `computeQueueResizePlan` clamps the target to 1–10 and trims unverified items by descending `orderIndex`. If four items are verified and the new target is two, all four stay. `rerollUnsolved()` requests replacement of unverified items. `applyPracticeFilters` persists the new settings and passes them directly to generation.

## Explain a missing problem

Follow [PracticeQueueSelector.selectQueueProblems](../app/src/main/java/com/savagetomato/ice/ui/practice/training/PracticeQueueSelector.kt) in order:

1. Select the configured platforms. Remove solved IDs and IDs already retained in the queue. With `skipAttempted`, also remove attempted IDs.
2. Require a non-null problem rating. `effectiveDifficultyBounds` uses the ordered manual bounds when auto-scale is off or the selected judge’s rating is missing.
3. With auto-scale, use **rating − 200 through rating + 300**, inclusive. Clamp the range to 800–3500 for Codeforces and 0–3200 for AtCoder. At a Codeforces rating of 900, the effective range is 800–1200.
4. Split and trim the comma-separated tags. At least one included tag must match if the set is nonempty. Any excluded tag vetoes the candidate. Untagged problems cannot satisfy a required tag.
5. Shuffle eligible candidates with the supplied random source and take at most the requested count. A short queue is valid. Don't silently relax the filters.

For a reproducible test, pass `random = Random(42)` and assert eligibility, exclusions and size rather than relying on an arbitrary order.

## Verification and review

`refreshPractice()` refreshes profiles and the required catalogs, checks the queue and Revisit against stored and recent submissions, then ensures today’s queue exists. The per-item check goes through `verifyQueueProblem` and `verifyProblemAgainstJudge`. `evaluateJudgeProblemStatus` prefers solved evidence from either live or stored data over attempted evidence, then falls back to untried.

| Record | Meaning | Common regression |
| --- | --- | --- |
| `practice_queue` | A dated assignment and verification state | Shuffling deletes a verified item. |
| `practice_history` | Recorded completion with source and date | Rechecking the same solve increases the daily count twice. |
| `revisit_problems` | A bookmark and reversible mastery state | Marking a solved item for review immediately gets undone by refresh. |

[RevisitGrouping](../app/src/main/java/com/savagetomato/ice/ui/practice/revisit/RevisitGrouping.kt) handles status, topics and grouping. Check the stored bookmark before debugging filtered sections. [PracticeReminderWorker](../app/src/main/java/com/savagetomato/ice/notification/PracticeReminderWorker.kt) checks both history and verified queue rows, so a counting change also affects alerts.

## Problemset is a separate path

[PracticeViewModel](../app/src/main/java/com/savagetomato/ice/ui/practice/PracticeViewModel.kt) consumes catalog data. [ProblemsetFilterModels](../app/src/main/java/com/savagetomato/ice/ui/practice/problemset/ProblemsetFilterModels.kt) isolates platform categories and Codeforces tags. Preserve the draft/apply boundary and update the local `TextFieldValue` synchronously in [ProblemsetSearchBar](../app/src/main/java/com/savagetomato/ice/ui/practice/problemset/ProblemsetSearchBar.kt) so the IME cursor doesn't jump.

**Test changes:** Start with `PracticeQueueSelectorTest`, `RevisitJudgeAndGroupingTest`, `RevisitGroupingTest`, `DecoupledProblemsetFiltersTest` and `PracticeReminderLogicTest`. Include a midnight rollover, a missing platform rating and a queue with more verified rows than the new target. [Test commands](TESTING.md)
