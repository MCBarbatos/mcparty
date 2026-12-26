---
name: add-provider-function
description: Add one public function to MCPartyProvider, the API file of MCParty, with its test and its user skill. Use when another plugin, the command or an AI tool needs something the provider does not offer.
metadata:
  tags: agents/skill area/api
  updated: "2026-12-26"
---

# Add a Provider Function

Sources are under `common/src/main/java/io/github/mcbarbatos/mcparty/common/`.

1. Put the work in its class: rules about parties in `PartyService`, items in `PartyItems`, storage in `PartyStore` (in `api`) and all three implementations in `storage/`.
2. Add the function to `MCPartyProvider.java`: one call, no rule, no state. Its Javadoc says what it does, each parameter, and the answer. It returns a `CompletableFuture`.
3. A refused change throws `PartyException` with a sentence the player can read.
4. Test the rule in `MCPartyProviderTest`, and a storage promise in `PartyStoreContractTest`, which runs for every storage.
5. Add the function to the file under `skills/` that covers its job, or add `skills/mcparty-{verb}-{noun}/SKILL.md` in the same shape and list it in `AGENTS.md` and `wiki/information/api.md`. Compile each Java example.
6. A changed or removed function breaks other plugins: say so in the changelog.

## Verification

- `./gradlew build` passes. It needs `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`), because the MCLibs libraries come from GitHub Packages.
