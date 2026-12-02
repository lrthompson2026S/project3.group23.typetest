# Individual Writeup: Krish

**Project 3, Group 23: TypeTest**

## What changed from the spec, and why?

Our spec described a typing test that loaded words from a file, shuffled them into a `Queue<String>`, scored each word by length, and used a different time limit per difficulty. I wrote the first version of `State` and `Queue` against that plan. The shipped game is smaller. Words come from hard-coded lists per difficulty, every round is a fixed 15 seconds, and the results screen shows correct and incorrect character counts instead of a score. A word now advances automatically when its last letter is typed, so `submit()` and backspace are no longer part of gameplay. We also added a separate `GO_SCREEN` state after the countdown. We cut scope because the prototype was not tested yet, and we wanted correct typing feedback and a solid test suite before adding features. Word loading, scoring and difficulty scaling are still unfinished, and none of our stretch goals were reached.

## What does "separation of concerns" mean to me now?

In Week 10 I thought of it as "game logic in one place, printing in another." Now I think of it as each class having one reason to change and one direction of knowledge. `Controller` writes to `State`, `Display` only reads `State` through getters, and `State` knows nothing about either of them. The generation counter is what lets the view find out about changes without the model holding a reference to it.

## Where did keeping the model and view apart pay off?

Testing. `State` and `Queue` have no terminal code, so I could write my original tests by calling their public methods directly. Our suite grew to 33 tests, and `ControllerTest` exercises the controller and model together without ever creating a `Display` or `Console`. It also meant new behavior such as the red wrong-letter feedback could be added by giving `State` a `lastIncorrect` field and `Display` a new getter, with no change to `Game` or `Console`.

## What did the D4 feature reveal, and what would I draw differently?

Our D4 change (correct/incorrect feedback and the countdown/GO transitions) showed that `State` is doing too much. It handles menus, word selection, typing, timers and results. It also showed that `type()` relies on the controller to check which screen is active. If I started over, I would split the `State` box into a word source (loading, shuffling, the word queue) and a scoring component, and keep `State` for screens, timers and typing. That would also make word loading and scoring much cheaper to add.

## Where did MVC feel like overhead, and how did we handle it?

The change-signal mechanism was the main cost. The view needs to know when to redraw, and we did not want an Observer pattern, so we added `dirty`, `generation` and `endGeneration()`. It is a bit of extra bookkeeping, and active timer screens still redraw very often. We handled it by only updating the timer in `COUNTDOWN`, `GO_SCREEN` and `TYPING`, so menus and results do not redraw for no reason.

## How did my approach to GenAI shift across the three projects?

[Add Project 1 and Project 2 here from your own GenAI notes: what you used it for and what you stopped or started doing.] In Project 3 the shift was gradual. Our Queues planning document used no GenAI. For the specification, GenAI helped assist the UML chart and draft the initial method table, which I then checked against the UML and rewrote where it did not match our reasoning. Since D4, the team used ChatGPT to suggest test cases, spot bugs and draft README sections. We reviewed and adapted everything, and ran it through Gradle and GitHub Actions. The lesson for me is to use it to speed up well-defined work, such as drafting test cases, and to verify its output against the code rather than trust it.
