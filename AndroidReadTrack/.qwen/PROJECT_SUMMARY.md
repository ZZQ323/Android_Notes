# Project Summary

## Overall Goal
Prepare CityU grad student Zhanquan Zhuang (60209978) for the **EE5415 Mobile App Design & Development programming exam** (Saturday 2026-11-28, 09:00–12:10, lab B7701) by completing Stage A of a practice project (`AndroidReadTrack`) and equipping him to independently implement Stage B (persistence) before the exam.

## Key Knowledge

### Exam Rules (Critical — Do Not Violate)
- **Open-book**: course slides + own Canvas submissions as code reference + Google for API docs only.
- **All AI code generation banned** during the exam (including via search engines). "至今所有挂科都源于机考作弊."
- No USB, no phones after start, must use lab computers, must create new empty project.
- Allowed materials in exam: own Canvas-submitted assignments (`ZhanQuanZhuang_Assignment04`, `Assignment07`), `AndroidDemo`, course PDFs in `cityU/EE5415.../Crouse/` and `labs/`. The `AndroidReadTrack` practice project is **NOT** allowed (not a Canvas submission).
- I declined to author a GitHub snippet bank for exam-day use (academic integrity). User accepted this.

### Project: AndroidReadTrack
- **Location**: `D:\ProjectStore\AndroidReadTrack`
- **Package**: `com.example.readtrack`, Java, Empty Views Activity template
- **Build**: AGP with version catalog (`libs.*`), compileSdk 37, minSdk 24, targetSdk 37, Material3 theme (`Theme.Material3.DayNight.NoActionBar`)
- **Dependencies**: appcompat, constraintlayout, material (Snackbar), activity-ktx
- **Data model** (for B段): SQLite `readtrack.db`, table `books`: id INTEGER PK autoincrement, title TEXT, totalPages INTEGER >0, readPages INTEGER ≥0, rating 1–5, category ∈ {TECH,NOVEL,ART,PROGRAMMING}, finished 0/1, note TEXT nullable, createdAt INTEGER
- **AGP 8+ trap**: `android.nonFinalResIds=true` → `switch(R.id.x)` / `switch(item.getItemId())` will NOT compile; must use if/else. Switch on enums IS fine.
- **API compatibility**: `String.isBlank()` requires API 30; with minSdk 24, use `TextUtils.isEmpty(str.trim())` instead.
- **Acceptance checker**: `python D:\ProjectStore\one2oneTutorial\AndroidExam\check_acceptance.py "<project_root>" [--stage A|B|C|G|all]`
- **Exam doc**: `D:\ProjectStore\one2oneTutorial\cityU\EE5415_MobileApnsDesignAndDevemt\exam\机考模拟题_ReadTrack.md` (562 lines, 16 scenarios A1-A5/B1-B5/C1-C6, 76 acceptance criteria, zero implementation code)

### User Profile & Preferences
- Frontend background (Vue/小程序/H5), weak hands-on Android, anxious about writing from scratch.
- Prefers explanations via frontend analogies. Communicates in Chinese.
- Standing rule: when stuck, give direction only (which class/method to look up), never paste implementation code. Only provide code when explicitly asked.
- For this session, user explicitly asked me to write Stage A code so he could learn by reading/modifying it.
- Self-assessed: knows database concepts, won't attempt threads or Fragment, can't remember custom View drawing ("比后端难写一亿倍").
- All session artifacts must stay inside project directories (never `%TEMP%` or C drive).

### Critical Android Bugs Discovered in User's Original Code
1. **`onSaveInstanceState(Bundle, PersistableBundle)` two-arg overload**: Never called during normal rotation. Must override the one-arg `onSaveInstanceState(Bundle)`. This was the root cause of A4 not working.
2. **`RatingBar.getNumStars()` vs `getRating()`**: `getNumStars()` returns total star count (always 5), not user's rating. Use `getRating()` (float).
3. **`Snackbar.make(view, R.id.some_view_id, ...)`**: Second param must be a String or string resource ID, not a view ID. Causes garbage text or crash.
4. **`setAction("text", null)`**: Null listener causes NPE on click.
5. **Validation in `onSaveInstanceState`**: Never do validation/show dialogs during Activity teardown (window token invalid → crash). Only put values into Bundle.
6. **Button `android:hint` vs `android:text`**: Buttons need `android:text` for labels.
7. **RatingBar clipping in GridLayout**: When parent forces EXACTLY width smaller than star strip intrinsic width, last star(s) get clipped. Fix: give RatingBar its own row with `wrap_content` width, no weight/grid constraints.
8. **ConstraintLayout `0dp` (MATCH_CONSTRAINT)**: Only works when BOTH sides of the axis have constraints. One-sided = collapses to 0. For equal-width columns: horizontal chain + `layout_constraintHorizontal_weight="1"` on both + `chainStyle="spread"`.
9. **Custom XML tags in `values/`**: Only whitelisted tags (`string`, `dimen`, `color`, etc.) generate R fields. `<question>` is silently ignored or errors.
10. **`values/question.xml`**: Empty leftover file in project, harmless but noted.

### Checker False Positive Class
- Acceptance script reads Manifest raw text without stripping XML comments. If a comment mentions `configChanges`, A4-3 triggers false FAIL. Fixed by rewording the comment (did NOT modify the checker — integrity principle: don't weaken the test that judges your own work). Same class as previously-fixed B3-5 Java comment false positive.

## Recent Actions

### Completed
- [DONE] Diagnosed 10 bugs/gaps in user's existing A段 code (MainActivity.java + activity_main.xml)
- [DONE] Rewrote `res/values/strings.xml` — 44 strings covering all UI text, 8 advice combos with `%1$s`/`%2$d` placeholders, feedback messages, button labels
- [DONE] Rewrote `res/values/dimens.xml` — 5 sizes (3 sp for text, 2 dp for spacing), with teaching comments explaining sp vs dp
- [DONE] Updated `res/values/colors.xml` — added `header_background` replacing hardcoded `#3f3f`
- [DONE] Rewrote `res/layout/activity_main.xml` — ScrollView→LinearLayout(vertical) outer; ConstraintLayout chain for equal-width page-number columns (labels above inputs); TableLayout for notes; RatingBar freed from GridLayout clipping; buttons use `android:text`; added session counter TextView and last-advice TextView; extensive teaching comments on 0dp/chains/container selection
- [DONE] Created `res/layout/activity_advice.xml` — simple LinearLayout vertical with meta text, body text, done button
- [DONE] Created `AdviceActivity.java` — explicit Intent constants, getIntent/getStringExtra/getIntExtra/getBooleanExtra, switch-on-enum for 8 advice variants (safe because enum ≠ R.id), finish() on done button, defensive null handling
- [DONE] Rewrote `MainActivity.java` — complete A1-A5 implementation including: extracted validateForm() returning FormError (message + asDialog flag), showFeedback(), clearForm(); ordered 6-rule validation (Toast→AlertDialog→AlertDialog→AlertDialog+auto-check→Toast→Snackbar); onSaveInstanceState(Bundle) one-arg with String saves for pages; restoreState with null check; parseIntOr with try/catch; selectedCategory/checkCategory using if/else (no switch on R.id); Snackbar with real undo action; advice navigation with title guard; SharedPreferences code removed from save handler (premature/wrong layer)
- [DONE] Updated `AndroidManifest.xml` — registered AdviceActivity with exported=false, explanatory comment avoiding literal `configChanges` token
- [DONE] Left `BookTypeEnum.java` unchanged (user's NOVEL/ART/PROGRAMMING kept despite spec saying LITERATURE/HISTORY/OTHER)
- [DONE] Build verification: `gradlew.bat assembleDebug` → BUILD SUCCESSFUL in 23s, exit 0
- [DONE] Acceptance verification: `--stage A` → SUMMARY PASS=20 FAIL=1 MISS=0 WARN=0; sole FAIL is A5-1 (needs ≥3 activities, BookListActivity is B段 user's task)
- [DONE] Declined to write exam-day snippet bank for GitHub (integrity boundary explained with exact course rule citations)
- [DONE] Provided B段 handoff instructions (3 integration points in MainActivity, schema reference, 3 SQL rules)
- [DONE] Provided exam-day triage strategy (60min form/validation → 60min SQLite+RecyclerView → 30min rotation → 20min menu/i18n/landscape → skip threads/Fragment/custom View)

### Identified But Deferred
- `res/values/question.xml` — empty leftover, not deleted (preserve existing work principle)
- Checker XML-comment false positive — flagged to user, offered to fix separately if requested
- A5-1 FAIL — expected, resolves when user creates BookListActivity in B段

## Current Plan

1. [DONE] Write A段 (A1-A5) of AndroidReadTrack practice project
2. [DONE] Verify build + acceptance checker (PASS=20, FAIL=1 expected)
3. [TODO] **User must manually verify 5 runtime behaviors on emulator**: rotation preserves state (Ctrl+F11), validation order (Toast first then Dialog), rule 4 auto-checks finished CheckBox, Snackbar undo clears form + decrements counter, advice page shows 8 distinct texts + returns correctly
4. [TODO] **User implements B段 independently**: create BookDbHelper (SQLiteOpenHelper), BookListActivity, RecyclerView adapter/viewHolder/item layout, wire shelf button, hook DB insert in onSaveClicked, implement onResume re-query
5. [TODO] Run `--stage B` acceptance after B段 complete
6. [IN PROGRESS] Exam tomorrow 09:00 — user following the triage priority: form+validation → SQLite+list → rotation → menu/i18n → SharedPreferences. Threads/Fragment/custom View explicitly dropped.

---

## Summary Metadata
**Update time**: 2026-11-27T13:11:48.381Z
