An automatic in-game check, only compiled in with `-Pselftest` and never part of a normal build. The agent jar starts
it inside a running client: it makes a world, crafts, turns, reverts and drops a tome, uses it on a block, takes
screenshots and closes the game. The log lines start with `SELFTEST`.
