# Contract: Backup JSON (format version 1, additive fields)

New optional top-level lists. Absent in older backups → treated as empty. Older app versions
ignore them (unknown JSON keys), so a new backup still imports there without the calendar.

```json
{
  "version": 1,
  "weeklyPlan": [
    { "dayOfWeek": 1, "routineName": "Lun 1 · Pecho", "routineCreatedAt": 1792000000000 }
  ],
  "dateChanges": [
    { "date": "2026-12-09", "routineName": "Mar 1 · Espalda", "routineCreatedAt": 1792000000000, "kind": "REMOVED" }
  ]
}
```

Validation (whole file refused before writing anything, like today):
- `dayOfWeek` in 1..7; `date` a valid ISO date; `kind` ADDED or REMOVED; `routineName` present.

Import (inside the existing all-or-nothing transaction, after routines):
- Routine resolved by (`routineName`, `routineCreatedAt`); unknown → `skippedReferences`.
- Weekly entry already present for (day, routine) → `alreadyPresent`, not duplicated.
- Date change already present for (date, routine) → kept as it is, counted in `alreadyPresent`.
- Never deletes or overwrites anything.
