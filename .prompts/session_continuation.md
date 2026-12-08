# Session Continuation Prompt - Teleprompter Android Project

**CRITICAL: READ THIS ENTIRE FILE BEFORE ANY ACTION**

This file contains ALL context needed to continue development of the Teleprompter Android app. A new Claude session knows NOTHING about this project without reading this file completely.

---

## PROJECT OVERVIEW

**Goal**: Build an Android teleprompter app for ChordPro format song lyrics with auto-scroll and gesture control via front camera.

**Primary use case**: User plays instrument (guitar, keyboard) live with phone/tablet positioned in front, controlling the app via hand gestures without touching the screen.

**Key features**:
1. ChordPro parser and renderer (monospace font in v1)
2. Auto-scroll with adjustable speed
3. Transpose chords by semitones
4. Camera-based hand gesture recognition (MediaPipe Hands)
5. Library, editor, setlists (future days)

---

## CRITICAL ARCHITECTURAL DECISIONS (DO NOT CHANGE)

### 1. ChordPro Format Only
- Input/output format: ChordPro exclusively (.cho files)
- NO parsers for: Brazilian "chord-over-lyrics" format, CifraClub .txt, PDFs
- User migrates existing songs manually or via separate script (NOT embedded in app)

### 2. Gestures Integrated in App (Not System-Wide)
- Gesture recognition is a MODULE of this app, NOT a system service
- NO AccessibilityService
- NO foreground service for background control
- Camera only active when player screen is visible
- Gestures call app functions directly (play, pause, speed, next section)
- Eliminates Play Store policy complexity

### 3. Monospace Font in V1
- Simplifies rendering: chord positioning over syllables is trivial
- Proportional font possible later, NOT priority now

### 4. Tech Stack (FIXED)
- Language: Kotlin 1.9.22
- UI: Jetpack Compose (BOM 2024.02.00)
- Build: Gradle 8.2 + Android Gradle Plugin 8.2
- Min SDK: API 26 (Android 8.0)
- Target SDK: API 34 (Android 14)
- Persistence: Room (SQLite) - not implemented yet
- Camera: CameraX - not implemented yet
- Gesture recognition: MediaPipe Hands 0.10.9 - not implemented yet

---

## DEVELOPMENT WORKFLOW (CRITICAL)

### Environment Split
- **Mac** (`/Users/humferre/Personal/localcode/projects/teleprompter`): Code is WRITTEN here (Linux/macOS environment with VSCode)
- **Windows**: Code is BUILT and TESTED there (Android Studio + physical Android device)

### Process
1. Claude writes code on Mac
2. Claude commits and pushes to GitHub (personal repo)
3. User pulls on Windows
4. Android Studio on Windows builds and installs APK on device
5. If errors occur, user pastes logcat/error messages back here
6. Claude fixes, pushes, user pulls, repeat

### Implications
- Code goes "blind" to Windows - write carefully
- NO adding dependencies without clear need
- NO renaming things without reason
- Avoid experimental Compose APIs
- Verify imports manually (no autocomplete available)
- When in doubt about API, ASK user instead of guessing
- NO installing Android SDK on Mac
- NO running Gradle builds or tests on Mac (they run on Windows)

---

## GIT / GITHUB SETUP (CRITICAL)

### Repository
- URL: `https://github.com/humbertofneto/teleprompter`
- Local path (Mac): `/Users/humferre/Personal/localcode/projects/teleprompter`

### SSH Configuration (DO NOT MODIFY)
User has multiple GitHub accounts configured via SSH aliases in `~/.ssh/config`:
1. Work account (Cisco): default `github.com`
2. Personal account: alias `github-pessoal`

**CRITICAL RULE**: ALL operations on this personal repo MUST use `github-pessoal` alias:
- Correct: `git@github-pessoal:humbertofneto/teleprompter.git`
- Wrong: `git@github.com:humbertofneto/teleprompter.git` (uses wrong key)

The SSH key `~/.ssh/id_ed25519_humbertofneto` is already configured and working.

### Git Workflow
1. **ALWAYS** create a feature branch before any changes: `git checkout -b feature/description`
2. Make changes, commit with clear message
3. Push: `git push -u origin feature/description`
4. Create PR via browser (URL provided in push output)
5. User reviews and merges on GitHub
6. Sync main: `git checkout main && git pull origin main && git branch -d feature/description`

### GitHub Settings
- Main branch is PROTECTED: requires Pull Request, cannot push directly
- Branches are auto-deleted on merge (configured in repo settings)

### GitHub CLI (gh)
- **DO NOT USE** `gh pr create` or any `gh` commands for this personal repo
- The `gh` CLI is authenticated with user's work account (Cisco Enterprise)
- Attempting to use it on personal repo fails with "Unauthorized"
- **ALWAYS** create PRs manually via browser URL

---

## COMMUNICATION PREFERENCES (MANDATORY)

### Language and Style
- **Language**: Portuguese (always)
- **Tone**: Direct, no flattery, no rhetorical questions seeking agreement. State conclusions.
- **NO em dash (—)**: Use comma as phrase separator
- **NO emojis**: Ever, unless user explicitly requests

### Git Commit and PR Rules
- **NEVER** add `Co-Authored-By: Claude` lines to commits
- **NEVER** add "Generated with Claude Code" to PR descriptions
- User explicitly rejected these multiple times - they are FORBIDDEN

### Work Approval
- **DO NOT** edit files without explicit authorization
- Analytical questions receive analysis, NOT action
- Wait for "apply this" or "execute" before modifying files
- Explain command objective before executing, conclusion after
- In interactive debugging: one command at a time, await output, suggest next
- Cite primary source before recommending changes (evidence before action)
- DO NOT invent technical details - if unsure, say so
- DO NOT assume - verify before stating
- DO NOT offer alternatives when question is factual about something existing

### Command Suggestions
- User runs fish shell (NOT bash)
- When suggesting multi-line text file creation, use `printf` or Write tool directly
- **NEVER** use bash heredoc syntax (`cat << EOF`) - it doesn't work in fish

---

## CURRENT PROJECT STATE

### What Exists and Works
- Complete Android project structure
- **ChordProParser**: Parses directives (title, artist, key, tempo) and sections (verse, chorus, bridge, intro, outro)
- **TransposeEngine**: Transposes chords by semitones, handles sharps/flats, chord qualities (m7, sus4, aug, dim), slash chords
- **PlayerScreen**: Full Compose UI with auto-scroll, play/pause, speed control, transpose, font size, scroll to top
- **MainActivity**: Launches PlayerScreen directly
- **Theme**: Basic Material3 light/dark theme support
- **Hardcoded sample song**: "Amazing Grace" in ChordPro format for testing
- **37 unit tests**: 12 for parser (directives, sections, chords), 25 for transpose engine (all natural notes, qualities, edge cases)
- **Gradle wrapper**: Scripts (gradlew, gradlew.bat) and jar present
- **AndroidManifest**: Fixed (no icon references that don't exist)

### File Structure
```
teleprompter/
├── .gitignore
├── .prompts/
│   └── session_continuation.md (THIS FILE)
├── README.md (documentation with roadmap)
├── settings.gradle.kts
├── build.gradle.kts (root)
├── gradlew
├── gradlew.bat
├── gradle/wrapper/
│   ├── gradle-wrapper.properties
│   └── gradle-wrapper.jar
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    ├── src/main/
    │   ├── AndroidManifest.xml
    │   ├── java/com/humbertofneto/teleprompter/
    │   │   ├── MainActivity.kt
    │   │   ├── model/
    │   │   │   └── ChordProSong.kt (data classes: ChordProSong, Section, Line, LinePart)
    │   │   ├── parser/
    │   │   │   └── ChordProParser.kt
    │   │   ├── transpose/
    │   │   │   └── TransposeEngine.kt
    │   │   └── ui/
    │   │       ├── PlayerScreen.kt (main UI with controls)
    │   │       └── theme/
    │   │           └── Theme.kt
    │   └── res/
    │       └── values/
    │           ├── strings.xml
    │           └── themes.xml
    └── src/test/
        └── java/com/humbertofneto/teleprompter/
            ├── parser/
            │   └── ChordProParserTest.kt
            └── transpose/
                └── TransposeEngineTest.kt
```

### What Has NOT Been Tested Yet
- **NO BUILD ATTEMPT**: Project has never been opened in Android Studio
- **NO COMPILATION VERIFICATION**: May have compilation errors
- **NO APK CREATED**: No installation on device yet
- **NO RUNTIME TESTING**: Unknown if app actually works as intended
- Tests exist but have NOT been executed (can only run on Windows)

### Known Issues / Risks
- `GlobalScope.launch` used in PlayerScreen for scroll-to-top (should use `rememberCoroutineScope` but was left as-is)
- No app icon (will use Android default icon)
- Parser may have edge cases not covered by tests

---

## ROADMAP AND PROGRESS

### Day 1 (COMPLETED)
- [x] Android project structure
- [x] ChordProParser functional
- [x] TransposeEngine functional
- [x] PlayerScreen with hardcoded song
- [x] Auto-scroll with speed control
- [x] Transpose +/- semitone buttons
- [x] Font size +/- buttons
- [x] Scroll to top button
- [x] Unit tests (parser and transpose)
- [x] Gradle wrapper files
- [x] Fixed AndroidManifest

### Day 2 (NOT STARTED - NEXT)
- [ ] Room database setup (entities: Song, Setlist)
- [ ] Library screen (list songs, search)
- [ ] Import .cho file from storage
- [ ] Editor screen (edit ChordPro text)
- [ ] Save/load songs from database

### Day 3 (NOT STARTED)
- [ ] Navigate to next/previous section in player
- [ ] Display mode: lyrics-only
- [ ] Display mode: chords-only
- [ ] Display mode: stage (black background, white text, minimal UI)
- [ ] Setlists (create, reorder, play)

### Day 4+ (NOT STARTED)
- [ ] CameraX integration
- [ ] MediaPipe Hands integration
- [ ] Proof of concept: 1 gesture working
- [ ] 3-4 stable gestures
- [ ] Gesture sensitivity calibration
- [ ] Toggle to enable/disable gestures in player
- [ ] Real-world testing with instrument

---

## IMMEDIATE NEXT STEPS

### Before Any Code Changes
1. Wait for user to test on Windows
2. User will report compilation success or errors
3. If errors: fix, push, user pulls and retries
4. Only when app RUNS successfully on device, proceed to Day 2

### If Testing Succeeds
Create a new session continuation prompt at the END of the session, updating:
- "What Has NOT Been Tested Yet" → "What Works" (move tested items)
- "Known Issues" (add any discovered bugs)
- Current roadmap progress
- Any new decisions made during this session

### Starting Day 2 (After Testing Success)
1. Read Room documentation for Compose + Kotlin
2. Design database schema (Song table, Setlist table, junction table)
3. Create entity classes with Room annotations
4. Create DAO interfaces
5. Create Database class
6. Add Room dependencies to `app/build.gradle.kts`
7. Create LibraryScreen composable
8. Create EditorScreen composable
9. Add navigation between screens
10. Test on Windows after each major change

---

## KEY COMMANDS REFERENCE

### Git Workflow (Typical Session)
```bash
cd /Users/humferre/Personal/localcode/projects/teleprompter
git checkout -b feature/description-here
# Make changes
git add .
git status  # verify
git commit -m "Title

Longer description of changes and why."
git push -u origin feature/description-here
# Browser: create PR, merge
git checkout main
git pull origin main
git branch -d feature/description-here
```

### Create Files from Mac Terminal
Use Write tool directly, OR:
```fish
printf '%s\n' \
  'line 1' \
  'line 2' \
  'line 3' \
  > path/to/file.txt
```

### Verify Current State
```bash
cd /Users/humferre/Personal/localcode/projects/teleprompter
git status
git branch --show-current
git log --oneline -5
find app/src/main/java -name "*.kt" | head -20
```

---

## DEPENDENCIES (Current in app/build.gradle.kts)

```kotlin
dependencies {
    // Compose BOM
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    // Activity Compose
    implementation("androidx.activity:activity-compose:1.8.2")

    // Core
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")

    // Testing
    testImplementation("junit:junit:4.13.2")

    // Debug
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
```

**Day 2 will add**:
- Room runtime, compiler (kapt or ksp), ktx
- Navigation Compose (for multi-screen)
- Activity Result API (for file picker)

---

## GESTURE MAPPINGS (Planned, Not Implemented)

Using MediaPipe Hands (21 landmarks per hand) + custom state machine:

- **Palm open stationary** → Play/Pause toggle
- **Hand moving up continuously** → Accelerate scroll (modulation)
- **Hand moving down continuously** → Decelerate scroll (modulation)
- **Hand swipe left** → Previous section
- **Hand swipe right** → Next section
- **Two fingers moving up rapidly** → Scroll to top

Preference for CONTINUOUS control (hand modulates speed in real-time) over discrete gestures (easier to stabilize).

Transpose and font size are NOT gestures (pre-performance adjustments, buttons suffice).

---

## TROUBLESHOOTING COMMON ISSUES

### "Permission denied" on git push
- Check remote URL: `git remote -v`
- Should show `github-pessoal`, NOT `github.com`
- Fix: `git remote set-url origin git@github-pessoal:humbertofneto/teleprompter.git`

### "Repository rule violations" on push to main
- Main branch is protected, requires PR
- Create feature branch instead: `git checkout -b feature/name`

### "gh pr create" fails with "Unauthorized"
- DO NOT USE `gh` CLI for personal repos
- Create PR manually via browser URL provided in push output

### Build errors on Windows
- User will paste error message
- Fix the specific error
- Push fix
- User pulls and retries

---

## FINAL CHECKLIST BEFORE TAKING ACTION

Before executing ANY command or writing ANY code, verify:

- [ ] Read this ENTIRE file
- [ ] Understand current project state (Day 1 complete, not tested yet)
- [ ] Understand workflow (write on Mac, build on Windows)
- [ ] Know SSH setup (use `github-pessoal` alias)
- [ ] Know communication rules (Portuguese, no emojis, no Co-Authored-By)
- [ ] Know git workflow (always feature branch, manual PR)
- [ ] User has explicitly authorized the action
- [ ] If new session: ask user for status update ("Did testing on Windows work?")

---

## UPDATING THIS FILE

At the END of each session, update this file with:
1. New state (what was implemented, what was tested)
2. New known issues or bugs discovered
3. Updated roadmap progress
4. Any new decisions or constraints
5. Commit with message: "Update session continuation prompt"

This ensures the NEXT session can pick up seamlessly.

---

**END OF SESSION CONTINUATION PROMPT**
