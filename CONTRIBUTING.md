# Contributing

## Workflow

1. Pick a story in Jira and move it to *In Progress*.
2. Branch from `Dev`: `git switch -c CL-12-book-vehicle origin/Dev`. **The Jira key must be in the branch name.**
3. Commit with the key first: `CL-12: add booking endpoint`.
4. Push and open a pull request to `Dev` using the PR template. The title starts with the Jira key.
5. CI must be green (build, tests, SonarCloud quality gate). At least **one other member approves**.
6. Squash-merge. Delete the branch.

At the end of an iteration, a release pull request from `Dev` into `main`, titled `Release: <iteration>`, takes the
iteration's work to `main`, which is deployed. Merge it with **Create a merge commit**, not a squash, so `Dev` and
`main` keep the same history.

`main` is protected on GitHub: merges need a pull request, one approval and green `backend`, `simulator`, `frontend` and
`docker images` checks. `Dev` follows the same rules by team agreement: nobody pushes to it directly.

## Code style (summary)

- Java 21, Spring Boot conventions, 4-space indent, constructor injection, records for DTOs.
- Package per business module (`vehicle`, `telemetry`, `reservation`, ...), with adapters in `*.adapter.*`.
- Database changes only through new Flyway migrations.
- TypeScript strict mode; `npm run lint` must be clean.
- Full rules: [AGENTS.md](AGENTS.md) (shared by humans and agents).

## Tests

| Kind | Naming / location | Runs in |
|---|---|---|
| Unit | `*Test.java` | `./mvnw test` and CI |
| Integration (Testcontainers) | `*IT.java` | `./mvnw verify` and CI |
| BDD (Cucumber) | `src/test/resources/features/*.feature` | `./mvnw verify` and CI |
| E2E (Playwright) | `e2e/tests/*.spec.ts` | separate workflow (`e2e.yml`), not on every build |

## Review checklist

- [ ] The change does what the story's acceptance criteria say, and nothing unrelated.
- [ ] New logic has unit tests; new adapters/persistence have integration tests.
- [ ] Tests are meaningful (they would fail if the code were wrong).
- [ ] No secrets, credentials or personal data.
- [ ] Errors are handled; inputs are validated at the API boundary.
- [ ] Names are clear; no dead code or commented-out code.
- [ ] AI-generated parts are understood by the author, who can explain them at the checkpoint.
- [ ] AI review findings are recorded as accepted or rejected in the PR.

## References

- [Spring Boot reference](https://docs.spring.io/spring-boot/reference/)
- [Conventional review guide (Google eng-practices)](https://google.github.io/eng-practices/review/)
- [Testcontainers for Java](https://java.testcontainers.org/)
- [Cucumber JVM](https://cucumber.io/docs/installation/java/)
