---
name: Known Issues
description: Known bugs and limitations of MCParty.
tags:
  - agents/state
updated: 2026-12-26
---

# Known Issues

- An invite lives in the memory of the server where it was made. The invited player must accept there, and a restart forgets it. Evidence: `PartyInvites`.
- No test runs on a real server. The scheduler, the menus and the join event are covered only by the build and by mocked tests.
