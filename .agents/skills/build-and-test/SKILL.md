---
name: build-and-test
description: Build mcparty, run its tests and find the plugin jar. Use after any code or build change and before a commit.
metadata:
  tags: agents/skill area/build
  updated: "2026-12-26"
---

# Build and Test

1. Run `./gradlew build` with the bundled wrapper. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`), because the MCLibs libraries come from GitHub Packages.
2. For one module run `./gradlew :common:test`. The modules are `api`, `common` and `bukkit`.
3. After a change to a storage, run `./gradlew :common:test` against real servers too. Set the ones you have:

   | Variable | Value |
   | --- | --- |
   | `MCPARTY_TEST_MYSQL`, `MCPARTY_TEST_MARIADB`, `MCPARTY_TEST_POSTGRES` | `db://user:password@host:port/database` |
   | `MCPARTY_TEST_MONGO` | A connection string |
   | `MCPARTY_TEST_CENTRAL` | `http://key@host:port` |

## Verification

- The output ends with `BUILD SUCCESSFUL`. Reports are in `{module}/build/test-results/test/`.
- The jar is `build/libs/MCParty-{version}.jar`.

## Troubleshooting

> [!failure] 401 from maven.pkg.github.com
> `GITHUB_ACTOR` or `GITHUB_TOKEN` is missing or has no `read:packages`.
