---
title: First File Date — Tasks
last_updated: 2026-12-31
status: Draft
---

# TASKS: First File Date (`tasks.md`)

## Tasks

### Group 1 — code

- [ ] **T001** `[app]` `LibraryDatabase.kt`: column, version 5, migration, `save`; first-scan rule in `ScanPlan.kt` and
      `LibraryScanner.kt`.
      *Done when:* `bin/build`, and `bin/test` passes `LibraryMigrationTest` and `ScanPlanTest`.
- [ ] **T002** `[app]` Carry `firstModified` to `Song` and `Album` and tie every order by date added by it. → T001
      *Done when:* `bin/test` passes `SortingTest`, `HomeRowsTest`, `SmartRulesTest` and `LibraryBuilderTest`.

### Group 2 — phone and docs

- [ ] **T003** `[phone]` AC-2: install over the previous build and compare Recently added. → T002
      *Done when:* the order is the same and the scan reads nothing again.
- [ ] **T004** `[phone]` AC-1: replace the files of an album in `music dev` and rescan. → T003
      *Done when:* it does not move.
- [ ] **T005** `[docs]` `CLAUDE.md` (versions, Article VIII note), `019` REQ-6, AC-12 and BUG-1, `021` REQ-7,
      `docs/bugs.md`.
- [ ] **T006** `[docs]` Tick the acceptance criteria and set the statuses. → T004, T005

## Blocked

| Task | What blocked it | Needs |
| :-- | :-- | :-- |
