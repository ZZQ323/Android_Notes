# Project Summary

## Overall Goal
Complete Stage B (SQLite persistence, RecyclerView shelf list, context menu interactions, aggregate queries, options menus, bilingual localization, and landscape layout) of the `AndroidReadTrack` practice project for EE5415 exam preparation, passing all 27 automated acceptance checks with FAIL=0 while preserving the previously completed Stage A (21 checks).

## Key Knowledge

### Exam Context (Hard Deadline: 2026-11-28 09:00–12:10)
- **Course**: EE5415 Mobile App Design & Development, CityU, lab B7701.
- **Open-book scope**: course slides + student's own Canvas submissions + Google for API docs only.
- **Banned**: all AI code generation (including Gemini in search results), USB, phone after start, remote help. Must use lab computers and create a new empty project.
- **Grading**: assignments 5% / individual project 8% / group project 12% / programming test 25% / final 50%. Pass = ≥30% coursework AND ≥30% exam.
- **Academic integrity line held**: refused to author an AI snippet bank for exam-day use. Offered legitimate alternatives instead.
- **User triage strategy**: fragment/threads/drawing abandoned; MVI/dynamic list/rotation/menu attempted; layout considered manageable ("like H5").

### Project Architecture
- **Root**: `D:\ProjectStore\Andriod-Notes\AndroidReadTrack` (moved from `D:\ProjectStore\AndroidReadTrack` into the Andriod-Notes git repo during this session).
- **Namespace**: `com.example.readtrack`, compileSdk 37, minSdk 24, targetSdk 37, Java 11.
- **AGP**: 9.4.1 → `android.nonFinalResIds=true` by default → `switch(R.id.x)` and `switch(item.getItemId())` do NOT compile; must use if/else everywhere.
- **Dependencies**: `libs.activity.ktx`, `libs.appcompat`, `libs.constraintlayout`, `libs.material`. No explicit `recyclerview` dependency — resolved transitively via `com.google.android.material:material:1.14.0`. If it fails to resolve, add to `libs.versions.toml` + `dependencies`.
- **Theme changed**: `Theme.Material3.DayNight.NoActionBar` → `Theme.Material3.DayNight` (both `values/themes.xml` and `values-night/themes.xml`). Without ActionBar, OptionsMenu silently never renders despite `onCreateOptionsMenu` being called. Consequence: removed `EdgeToEdge.enable(this)` and manual insets listener from MainActivity to avoid double status-bar padding.
- **BookTypeEnum values**: TECH, NOVEL, ART, PROGRAMMING (user's original choice, differs from spec's TECH/LITERATURE/HISTORY/OTHER). Preserved per Must-not constraint.

### Critical Android Pitfalls Discovered/Fixed This Session
1. **RadioGroup only registers direct children**: nesting RadioButtons inside a sub-LinearLayout breaks mutual exclusion silently. `getCheckedRadioButtonId()` returns -1. Fixed in `layout-land/activity_main.xml`.
2. **Placeholder strings used without args**: `Toast.makeText(ctx, R.string.msg_with_placeholder, ...)` displays literal `%1$s` on screen. Must use `getString(id, args...)`. Found and fixed `msg_restored`.
3. **SQLiteHelper constructor required**: `SQLiteOpenHelper` has no no-arg constructor. Subclass must explicitly call `super(context, name, null, version)`. User's original file was missing this entirely.
4. **Class name must match filename**: user had `public class SQLOperator` in `SQLiteHelper.java` → won't compile.
5. **SQL string concatenation check (B1-6 WARN)**: checker regex is per-line: `"SELECT|INSERT|UPDATE|DELETE` AND `"\s*\+\s*\w` on the SAME line. Multi-line SQL building with `+` of literal strings is safe if the keyword and the `+` are on different lines. Better practice: use `?` for everything including LIMIT.
6. **LIMIT with bound parameter in rawQuery**: SQLite integerifies TEXT-bound parameters for LIMIT via `OP_MustBeInt` → `sqlite3VdbeMemIntegerify`. `"LIMIT ?"` with `new String[]{"5"}` works correctly.
7. **Cursor lifecycle**: single-value queries (`COUNT(*)`, `AVG()`) use `moveToFirst()` + index 0; multi-row queries use `while(moveToNext())`. Both must close Cursor in `finally`.
8. **Undo-delete restoring original id**: `restoreBook(Book)` puts `COL_ID` into ContentValues before `db.insert()`, so the row comes back with its original primary key rather than getting a new auto-incremented one.
9. **Theme change cascading effects**: switching from NoActionBar to ActionBar theme requires removing EdgeToEdge + manual insets to prevent redundant top padding.
10. **`formatted="false"` on multi-placeholder strings**: prevents aapt warnings when strings have ≥2 `%n$x` placeholders. Applied to ~12 strings.

### Build & Verification Commands
```bash
# Build (from project root)
cd D:\ProjectStore\Andriod-Notes\AndroidReadTrack
gradlew.bat assembleDebug --console=plain

# Acceptance checks
python D:\ProjectStore\Andriod-Notes\AndroidExam\check_acceptance.py D:\ProjectStore\Andriod-Notes\AndroidReadTrack --stage A
python D:\ProjectStore\Andriod-Notes\AndroidExam\check_acceptance.py D:\ProjectStore\Andriod-Notes\AndroidReadTrack --stage B
python D:\ProjectStore\Andriod-Notes\AndroidExam\check_acceptance.py D:\ProjectStore\Andriod-Notes\AndroidReadTrack --stage G
```
- Checker script: `D:\ProjectStore\Andriod-Notes\AndroidExam\check_acceptance.py` — **never modify** (it judges us). If a FAIL is a false positive from comments, reword the comment.
- Script uses `c.java_code` (comment-stripped) for B1-6 and B3-5; `c.java_text` (raw) for most others; `c.manifest_text` (raw, comments included!) for A4-3.
- RESULT counts only FAIL, not WARN.

### File Inventory (Post-B段)
- **Java (9)**: MainActivity, AdviceActivity, BookListActivity, BookAdapter, SQLiteHelper, Book, CategoryCount, BookTypeEnum, InputUtils
- **Layouts (8)**: activity_main (portrait), activity_main (layout-land), activity_advice, activity_book_list, item_book, item_continue_reading, dialog_update_progress, dialog_search
- **Menus (3)**: menu_main, menu_book_list, menu_book_context
- **Strings**: values/strings.xml = 90 entries, values-zh/strings.xml = 90 entries (exact match required by B5-2)

### Existing Reference Materials (Do Not Duplicate)
- `EE5415_MobileApnsDesignAndDevemt/exam/Android前端类比手册.md` (1859 lines) — comprehensive frontend→Android analogy handbook with mental model table, battle plan, pattern mappings. States explicitly: "考前背写+理解，不是带进考场现抄".
- `EE5415_MobileApnsDesignAndDevemt/exam/答疑_状态_数据库_MVI_文件路径.md` — Q&A companion doc.
- `EE5415_MobileApnsDesignAndDevemt/exam/机考模拟题_ReadTrack.md` — full spec (A/B/C stages, §1.1 schema, acceptance criteria).
- `AndroidDemo/` — compilable GradeCalc reference project paired with the handbook.
- `60209978_ZhanQuanZhuang_Assignment03/` — user's Canvas submission (BMI-MVI/MVP/MVVM). Allowed in exam.
- `Assignment07/` — user's Canvas submission (BMI-MVI). Allowed in exam.

## Recent Actions

### Completed
- **[DONE] Stage A (previous session)**: Diagnosed 11 bugs in user's code (wrong onSaveInstanceState overload being #1), rewrote MainActivity/AdviceActivity/layouts/resources. PASS=21 FAIL=0 (after adding BookListActivity in B段).
- **[DONE] Stage B implementation**: Wrote all B1–B5 files from scratch based on user's partial `SQLiteHelper.java` (which had 3 compilation errors: wrong class name, unterminated string, missing constructor).
  - **B1 SQLite**: `SQLiteHelper` with rawQuery throughout (documented rationale at class top), `?` placeholders + `String[]` for all conditional SQL, Cursor closed in finally, 5 query methods (countAll, averageRating, countByCategory, queryUnfinishedOrderByProgress, searchByTitle), insertBook/restoreBook/deleteBookById/updateProgress/deleteAll.
  - **B2 RecyclerView**: `BookAdapter` with ViewHolder pattern, `setData()` for external refresh, progress-based color tinting (<30 red, <80 amber, ≥80 green), `item_book.xml` with horizontal ProgressBar.
  - **B3 Interactions**: click→detail AlertDialog with mark-finished button; long-press→ContextMenu (registerForContextMenu + per-item setOnCreateContextMenuListener); update-progress dialog with setView(EditText) + validation; delete with confirm→Snackbar undo→restoreBook preserving original id.
  - **B4 Queries**: COUNT(*), AVG(rating), GROUP BY category (with EnumMap zero-fill for all 4 categories), ORDER BY derived expression + LIMIT ?, LIKE with wildcard on parameter not SQL. Stats area at top of BookListActivity; continue-reading section on MainActivity populated from DB.
  - **B5 Menus/i18n/landscape**: OptionsMenu on both activities (ifRoom + never mix), 3 menu XMLs, 90 strings in both values and values-zh with formatted="false" on multi-placeholder strings, landscape two-column layout with ScrollView left/right split.
- **[DONE] Theme fix**: Changed from NoActionBar to ActionBar theme so OptionsMenu renders. Removed EdgeToEdge + manual insets from MainActivity to prevent double-padding.
- **[DONE] Runtime bug fixes**: Fixed RadioGroup nesting bug in land layout, placeholder-string Toast bug, missing onSaveInstanceState in BookListActivity.
- **[DONE] Extraction**: Created `InputUtils.parsePages()` shared utility; added `BookTypeEnum.fromName()` and `labelRes()` to reduce duplication across 3 files.
- **[DONE] Verification**: BUILD SUCCESSFUL (exit 0); Stage B PASS=27 FAIL=0; Stage A PASS=21 FAIL=0; Stage G PASS=3 FAIL=0 WARN=1.
- **[DONE] Goal proposed and sent for verification**.

### Known Limitations (Not Verified)
- No emulator runtime testing performed. Six manual checks documented for user: save→shelf list, context menu validation, delete+undo, empty state, rotation+landscape radio behavior, Chinese language switch.
- `LIMIT ?` with text-bound parameter relies on SQLite's internal integerification — standard behavior but untested on-device.
- Two separate `SQLiteHelper` instances (MainActivity + BookListActivity) each open their own connection. Works for SQLite file-level locking but not singleton-pattern ideal.

## Current Plan

- [DONE] Stage A: form + validation + rotation + advice page (PASS=21 FAIL=0)
- [DONE] Stage B: SQLite + RecyclerView + context menu + queries + menus/i18n/landscape (PASS=27 FAIL=0)
- [TODO] **Manual emulator verification**: user must run the 6 runtime checks listed above (cannot be automated by static checker)
- [TODO] **Handbook audit** (agreed as follow-up goal): verify the 1859-line `Android前端类比手册.md` against the actual `AndroidDemo` project code, fixing stale/incorrect claims for AGP 9.4.1 compatibility
- [ABANDONED] Stage C: threads (C2), Fragment (C4), custom View drawing (C3) — user explicitly dropped these
- [OPTIONAL] C1 SharedPreferences — user mentioned willingness to attempt; simpler than threads
- [NOTE] `res/values/question.xml` is an empty leftover from user's custom-tag experiment; harmless, can be deleted by user

---

## Summary Metadata
**Update time**: 2026-11-27T16:20:06.500Z
