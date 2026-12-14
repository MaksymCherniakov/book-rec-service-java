# Clean code principles

General rules from "Clean Code" (Robert C. Martin). The Spring, naming, query and test rules are in
CENTRAL_RULES.md and are not repeated here.

## Names
- A name says what the thing is or does: `findBooksByAuthor`, not `process` or `getData`.
- A boolean reads as a question: `isExpired`, `hasRatings`.
- No noise words (`Manager`, `Helper`, `Info`) unless the domain uses them.
- A name has one meaning in the whole project: do not call the same thing `author` here and `writer` there.

## Methods
- A method does one thing, and all its lines are on one level of abstraction.
- A method is short. If you need a comment to explain a block, move the block into a method with a good name.
- At most 3 parameters. More: pass a DTO or a record.
- No boolean flag parameters: two methods with clear names are better than `save(book, true)`.
- A method either changes state or returns a value, not both (command-query separation).
- Return early on invalid input instead of nesting `if` blocks deeper.

```java
// bad: nested, flag parameter
Book save(Book book, boolean validate) { if (validate) { if (book != null) { ... } } }

// good: guard first, one purpose
Book save(Book book) {
    if (book == null) {
        throw new IllegalArgumentException("book is required");
    }
    ...
}
```

## Classes
- A class has one reason to change (single responsibility). A service that does mapping, validation and
  sending e-mails is three classes.
- Depend on interfaces and inject dependencies through the constructor; do not create them with `new` inside.
- Keep data and the behavior that uses it together; do not pull values out with getters just to calculate outside.

## Comments
- Code explains what it does; a comment explains why (a decision, a limit, a surprising rule).
- Delete commented-out code, git keeps the history.
- A comment that repeats the code (`// increment i`) is noise: delete it.

## Duplication and simplicity
- One decision lives in one place: a rule that is written twice will be changed once.
- No dead code, unused parameters or fields "for later".
- No magic numbers and strings: name them (`MAX_PAGE_SIZE`) or take them from configuration.

## Errors
- Throw an exception with a message that says what was wrong and for which value; do not return `null` or `-1`
  to signal an error.
- Do not catch an exception to ignore it. Catch it only where you can handle it, or add context and rethrow.

## Side effects and state
- Prefer immutable objects (`record`, `final` fields).
- Do not change a parameter that was passed in; return a new value.
- Keep business logic in methods that depend only on their arguments, so they are easy to test.

## Boy Scout rule
- Leave the code a little cleaner than you found it, but only in the lines you are changing anyway. A cleanup of
  other code is a separate change.
