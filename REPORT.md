# The Phone — CS1012 L3 Final Project Report

**Project idea:** Text Based Game (branching interactive fiction)
**Language:** Java 17+ · no external libraries
**Group:** _[group name]_ · **Members:** _[names]_

---

## 1. What It Is

A branching text game. You end a bad date, find her phone in your car, and choose
what to do with it. Three acts branch from that one choice:

| Act | Choice | How it plays |
|---|---|---|
| **Act 1** | Return the phone now | Dialogue tree + a 30-second timed challenge + a 5-question quiz |
| **Act 2** | Put it off until later | Hidden point system; your score and one plan choice decide the ending |
| **Act 3** | Throw it out | Her father, a truck, and a basebat — pure dialogue tree |

50+ scenes, 14 distinct endings (win / lose / survive).

---

## 2. Requirement Mapping

### Data structures — 4 implemented (minimum was 2)

| Structure | Code | Job in the game |
|---|---|---|
| **HashMap** | `Main.STORY` (`HashMap<String, Scene>`), `QuestionPool.byTopic` | Scene graph keyed by script id (`1.X.A`, `3.1.B.4`). O(1) lookup each turn. Questions grouped by topic. |
| **Stack** | `Main.HISTORY` (`Deque<String>`) | Pushed on every scene entry. `BACK` pops twice to replay the previous scene — this implements the script's "return to A1" nodes. `STACKS` prints the stack (the script's own easter egg). |
| **HashSet** | `Main.VISITED`, `QuestionPool.alreadyAsked` | Tracks scenes seen and questions already asked, so no question repeats in a run. |
| **Queue** | `LinkedBlockingQueue<InputLine>` | A daemon thread reads stdin into the queue so the 30-second countdown can keep ticking while waiting for input — a plain `Scanner` would block and freeze the timer. |

### Sorting algorithm — 1 implemented (minimum was 1)

**Merge sort**, hand written in `QuestionPool.mergeSort` — `Collections.sort` is never called.
Sorts the drawn questions by **difficulty (1–5)** so every challenge ramps easy → hard.

- Split the list at the midpoint, recurse on both halves, `merge()` them back in order.
- Stable and O(n log n) in every case, so equal-difficulty questions keep their pool order.

### Other requirements

| Requirement | Status |
|---|---|
| Group of 2–3 | _[fill in]_ |
| Project proposal (template) | _[submitted / attach]_ |
| 5-min slides + 2-min code demo | Outline in §4 |
| Every member presents | Split in §4 |
| Submission: slides, `.txt` of contributions, `.zip` of project | _[fill in]_ |

---

## 3. Design in One Slide

```
          HashMap<String, Scene> STORY        <- the whole story
                     |
   main loop  ->  print scene  ->  print choices  ->  read input
                     |                                    |
         Deque HISTORY.push(id)              LinkedBlockingQueue
         HashSet VISITED.add(id)             (so the timer can tick)
                     |
     special nodes handled in code: QUIZ, FIVE_QUESTIONS, ACT2, GUESS5/GUESS10
                     |
          QuestionPool: HashMap by topic
                      + HashSet of asked
                      + mergeSort by difficulty
```

A `Scene` is a record: `text`, `choices`, `next`. Adding story content means adding
one `STORY.put(...)` — no code changes. Scenes with no choices are endings.

---

## 4. Presentation Plan

**Slides (5 min)**

1. Title + the premise (15s)
2. The three acts and the branching diagram (45s)
3. Data structure 1 & 2 — HashMap scene graph + Stack history (1 min)
4. Data structure 3 & 4 — HashSet + Queue, and why the Queue is needed for the timer (1 min)
5. Merge sort — the split/merge diagram and why sort by difficulty (1 min)
6. Creativity: the scored Act 2, the `STACKS` easter egg, 14 endings (45s)
7. What we'd add next (15s)

**Code demo (2 min)**

1. Run it, pick Act 1, let the quicksort timer visibly count down — points at the Queue.
2. Answer right, walk into the apartment, type `STACKS` — shows the Stack live.
3. Type `BACK` to undo a choice — shows `pop()` driving gameplay.
4. Start the 5-question challenge — the printed `difficulty 1, 1, 1, 2, 2` order is merge sort's output.
5. Scroll `QuestionPool.mergeSort` for 10 seconds.

**Speaking split:** _member A_ → slides 1–3 · _member B_ → slides 4–5 · _member C_ → slide 6–7 + demo.

---

## 5. Rubric Self-Check

| Criterion | Pts | Where we stand |
|---|---|---|
| Presentation | 20 | Outline above; every member speaks |
| Code Demo | 20 | 5 beats, each tied to one required feature |
| Features | 40 | 4 data structures + 1 hand-written sort, all load-bearing |
| Creativity | 10 | Scored act, timed challenge, 14 endings, in-game easter egg |
| Submission | 10 | _[slides + contributions .txt + .zip]_ |

---

## 6. Files

| File | Lines | Contents |
|---|---|---|
| `src/main/java/org/example/Main.java` | ~850 | Scene graph, game loop, Stack/HashSet/Queue, Act 2 scoring, timed challenge |
| `src/main/java/org/example/QuestionPool.java` | ~180 | HashMap pool, HashSet of asked questions, merge sort |
| `src/main/java/org/example/Question.java` | ~45 | Question data class |
| `TheScript.md` | ~1840 | The full narrative script the game implements |

**Build and run**

```
javac -d out src/main/java/org/example/*.java
java -cp out org.example.Main
```

**Commands in game:** a number to choose · `BACK` to undo · `STACKS` to see your path · `QUIT`
