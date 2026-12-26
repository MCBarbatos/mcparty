---
name: maintain-agent-docs
description: How the agent docs of mcparty are organized and how to keep them current after every task in this repository.
metadata:
  tags: agents/skill area/agent-docs
  updated: "2026-12-26"
---

# Maintain Agent Docs

`AGENTS.md` and `.agents/` are for AI agents and cover only mcparty. `README.md` and `wiki/` are for people. Say each fact in one place and link to it.

| Folder | Content |
| --- | --- |
| `.agents/architecture/`, `party/`, `gradle/`, `ci/` | One subject per file. |
| `.agents/skills/{name}/SKILL.md` | How to change this repository. Each stands alone. |
| `skills/{id}/SKILL.md` | For developers of other plugins. Published on the website, public contract only. |
| `.agents/state/` | `project-status.md`, `open-work.md`, `known-issues.md`. |
| `.agents/history/{YYYY}/{MM}/{YYYY-MM-DD}-{slug}.md` | One entry for each task, listed in `history-index.md`. |
| `.agents/decisions/{NNNN}-{slug}.md` | One decision, listed in `decisions-index.md`. |

1. Before a task read `AGENTS.md`, the state files and the docs whose `source-paths` cover what you change.
2. In the same commit as the change, fix every doc it makes wrong. When a function of `MCPartyProvider` changes, change its file under `skills/` too.
3. Write a history entry, and a decision when a later session would ask why. Update `project-status.md` and its Last Change.
4. Every file starts with frontmatter: `name`, `description`, one `agents/` type tag, and `updated` or `date`. File names are kebab-case and unique in `.agents/`. Link with wikilinks inside `.agents/`, with relative links in `AGENTS.md`.

## Verification

```bash
find .agents -name '*.md' ! -name SKILL.md -exec basename {} \; | sort | uniq -d
grep -rhoE '\[\[[^]|#]+' .agents | sort -u
```

The first prints nothing. Each name of the second is a file.
