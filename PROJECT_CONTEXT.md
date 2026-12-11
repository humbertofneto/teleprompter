# GigScroll - Project Context & Development History

**Last Updated:** 2026-12-11  
**Current Version:** v0.3.0 (Day 3 Complete)  
**Platform:** Android (Kotlin + Jetpack Compose)  
**Min SDK:** 26 (Android 8.0)  
**Target SDK:** 34

---

## 📋 Executive Summary

GigScroll is an Android teleprompter app for musicians performing live. It displays song lyrics with chords, allows real-time transposition, auto-scroll, and playlist management. Built with Jetpack Compose, Material3, Room Database, and MVVM architecture.

**Current State:** Fully functional with playlist management, responsive UI, and zero compilation warnings.

---

## 🎯 Current Status (v0.3.0)

### ✅ Completed Features
- ✅ Import songs from ChordPro (.cho) files
- ✅ Display lyrics with chord notation above lines
- ✅ Real-time chord transposition (♭ Flat / ♯ Sharp buttons)
- ✅ Auto-scroll with adjustable speed (0.5x - 3.0x)
- ✅ Adjustable font size (16sp - 48sp)
- ✅ Playlist management (create, add songs, reorder, delete)
- ✅ Next/Previous navigation during playlist playback
- ✅ Recent songs tracking
- ✅ Fully responsive UI using BoxWithConstraints (small/large screen support)
- ✅ Visual feedback for speed/font changes (fade animations)
- ✅ Bottom navigation (Home, Songs, Gig)
- ✅ Material3 dark theme design

### 🏗️ Architecture
- **Pattern:** MVVM (Model-View-ViewModel)
- **Database:** Room with many-to-many relationships
- **Navigation:** Navigation Compose with query parameters
- **State Management:** StateFlow + collectAsState()
- **Reactive:** Coroutines + viewModelScope
- **UI:** Jetpack Compose + Material3

---

## 📂 Project Structure

```
app/src/main/java/com/humbertofneto/teleprompter/
├── MainActivity.kt                    # Entry point, navigation setup
├── database/
│   ├── AppDatabase.kt                # Room database (version 3)
│   ├── Song.kt                       # Song entity
│   ├── SongDao.kt                    # Song data access
│   ├── Playlist.kt                   # Playlist entity
│   ├── PlaylistDao.kt                # Playlist data access
│   └── PlaylistSong.kt               # Many-to-many junction table
├── repository/
│   ├── SongRepository.kt             # Song business logic
│   └── PlaylistRepository.kt         # Playlist business logic
├── viewmodel/
│   ├── LibraryViewModel.kt           # Songs + file import
│   └── PlaylistViewModel.kt          # Playlist management
├── ui/
│   ├── HomeScreen.kt                 # Welcome screen + recent songs
│   ├── LibraryScreen.kt              # Song library list
│   ├── PlayerScreen.kt               # Main playback screen (630+ lines)
│   ├── SetlistScreen.kt              # Playlist list (aka GigScreen)
│   └── PlaylistDetailScreen.kt       # Playlist song management
└── util/
    ├── ChordProParser.kt             # ChordPro format parser
    └── ChordTransposer.kt            # Transpose logic

app/src/main/res/drawable/
├── ic_home_pixel.xml                 # Bottom nav icons (custom pixel art)
├── ic_library_pixel.xml
├── ic_gig_pixel.xml
├── ic_config_pixel.xml
└── ic_delete_pixel.xml
```

---

## 🔑 Key Components

### **MainActivity.kt**
- Sets up `NavHost` with 5 routes: `home`, `library`, `player/{songId}?playlistId={playlistId}`, `gig`, `playlist/{playlistId}`
- Instantiates ViewModels: `LibraryViewModel`, `PlaylistViewModel`
- Handles bottom navigation visibility (hidden on PlayerScreen)
- **Navigation pattern:** Uses `launchSingleTop = true` for playlist navigation to fix back stack issues

### **PlayerScreen.kt** (Critical - 698 lines)
**State Management:**
- `scrollSpeed: Float` (0.5f - 3.0f)
- `fontSize: Int` (16 - 48)
- `transposeSteps: Int` (-11 to +11)
- `isPlaying: Boolean` (auto-scroll state)
- `showSpeedIndicator/showFontIndicator: Boolean` (fade overlays)

**Key Features:**
- Auto-scroll implementation using `LaunchedEffect` with 60ms frame delay
- Manual scroll detection (stops auto-scroll when user touches)
- Transpose buttons now use `Button` with text labels ("♭ Flat", "♯ Sharp") not just icons
- Menu hamburger wrapped in `Box` for proper `DropdownMenu` alignment
- Speed/font indicators only triggered manually via button clicks (not on state changes)
- `LaunchedEffect(songId)` resets scroll position and stops auto-scroll when song changes

**Playlist Navigation:**
- Next/Previous buttons appear when `playlistSongs.isNotEmpty()`
- Buttons fetch songs directly from database via `playlistViewModel.getPlaylistSongsFlow(playlistId)`
- Uses `navController.navigate()` with `launchSingleTop = true` for proper back stack

**Responsive Design:**
- Uses `BoxWithConstraints` to detect `maxWidth < 400.dp` (small screen)
- Adjusts button sizes, font sizes, padding dynamically

### **PlaylistViewModel.kt**
**StateFlow Pattern (CRITICAL):**
```kotlin
// CORRECT - Direct assignment, not get()
val currentPlaylistId: StateFlow<Int?> = _currentPlaylistId
val playlistSongs: StateFlow<List<Song>> = _playlistSongs
val currentSongIndex: StateFlow<Int> = _currentSongIndex
```

**Key Methods:**
- `getPlaylistSongsFlow(playlistId): Flow<List<Song>>` - Direct database access for PlayerScreen
- `startPlaylistPlayback(playlistId, songId)` - Sets state for playlist mode
- `addSongsToPlaylist(playlistId, songs)` - Bulk insert with max position calculation
- `reorderPlaylistSongs(playlistId, songIds)` - Updates positions

### **Room Database (Version 3)**
**Entities:**
- `Song`: id, title, artist, key, lyrics, chordProContent, lastPlayed, createdAt
- `Playlist`: id, name, createdAt
- `PlaylistSong`: playlistId, songId, position (many-to-many junction)

**Migration 2→3:**
- Added `Playlist` and `PlaylistSong` tables
- Schema exported to `app/schemas/`

---

## 🐛 Critical Bugs Fixed & Lessons Learned

### **Bug 1: Next/Previous Buttons Not Appearing**
**Problem:** StateFlow observation timing issues - buttons wouldn't appear even after delays.

**Root Cause:** Using `get()` in StateFlow declarations created new references, breaking `collectAsState()` referential equality checks.

**Solution:** 
1. Changed from `val field: StateFlow<T> get() = _field` to `val field: StateFlow<T> = _field`
2. Pass `playlistId` as navigation query parameter
3. Fetch songs directly from database in `PlayerScreen` using `playlistViewModel.getPlaylistSongsFlow(playlistId)`

**Commits:** Multiple attempts, final fix in feature/day3-playlists branch

### **Bug 2: Back Navigation Requiring Multiple Clicks**
**Problem:** Pressing back button multiple times to return from PlayerScreen to playlist.

**Root Cause:** `popUpTo(Screen.Player.route)` didn't match routes with query parameters (`player/{songId}?playlistId={playlistId}`), causing back stack to grow.

**Solution:** Use `launchSingleTop = true` instead of `popUpTo` for playlist navigation.

**Commit:** 8b6dbe8

### **Bug 3: Speed/Font Indicators Appearing When Changing Songs**
**Problem:** Fade overlays triggered on any state change, including when navigating between songs.

**Root Cause:** `LaunchedEffect(scrollSpeed)` and `LaunchedEffect(fontSize)` observed ALL changes.

**Solution:** Removed `LaunchedEffect` observers, created manual `showSpeedChange()` and `showFontChange()` functions called only on button clicks.

**Commit:** 1eefc52

### **Bug 4: Autoscroll Continuing When Navigating to Next Song**
**Problem:** Auto-scroll persisted across song changes in playlist.

**Root Cause:** `isPlaying` state not reset when `songId` changed.

**Solution:** Added `LaunchedEffect(songId)` to reset `isPlaying = false` and scroll position.

**Commit:** f15feb2

### **Bug 5: Menu Hamburger Opening on Wrong Side**
**Problem:** Button on right, menu opened on left.

**Root Cause:** `DropdownMenu` aligned relative to parent `Row`, not the button itself.

**Solution:** Wrapped button and `DropdownMenu` together in a `Box` so menu aligns relative to button.

**Commit:** 32c263b

### **Bug 6: Bottom Navigation Bar Showing During Playback**
**Problem:** Bottom nav visible in PlayerScreen.

**Root Cause:** Route matching `currentRoute?.destination?.route != Screen.Player.route` didn't match routes with query parameters.

**Solution:** Changed to `currentRoute?.destination?.route?.startsWith("player/") != true`

**Commit:** ae67ec9

### **Bug 7: HomeScreen Recents Section Not Scrollable**
**Problem:** Used `verticalScroll` on entire Column instead of making just the list scrollable.

**Solution:** Keep header fixed, use `LazyColumn` only for recents list.

**Commit:** 7d9fa77

### **Bug 8: Compilation Warnings**
**Fixed:**
1. Unused exception parameter: `catch (e: Exception)` → `catch (_: Exception)`
2. Missing period in comment: `"transpose, etc)"` → `"transpose, etc.)"`
3. Missing Locale: `String.format("Speed: %.1fx", ...)` → `String.format(Locale.US, "Speed: %.1fx", ...)`

**Commit:** 6f34128

---

## 🎨 UI/UX Patterns

### **Responsive Design Pattern**
Every screen uses `BoxWithConstraints`:
```kotlin
BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isSmallScreen = maxWidth < 400.dp
    val padding = if (isSmallScreen) 12.dp else 16.dp
    val fontSize = if (isSmallScreen) 14.sp else 16.sp
    // ... use responsive values
}
```

### **Color Palette (Material3 Dark Theme)**
- Background: `Color(0xFF121212)`
- Surface: `Color(0xFF1E1E1E)`
- Primary: `Color(0xFF43A047)` (Green)
- Text: `Color.White`
- Secondary Text: `Color(0xFF9E9E9E)`
- Error: `Color(0xFFE57373)` (Red for delete)
- Info: `Color(0xFF64B5F6)` (Blue for reorder)

### **Button Hierarchy**
- **Primary Action:** `Button` with green background - e.g., "Play All", "Create Playlist"
- **Secondary Action:** `OutlinedButton` with green border - e.g., "Add Songs"
- **Destructive Action:** Red color - e.g., Delete (✕)
- **Info Action:** Blue color - e.g., Reorder (↑↓)

### **Bottom Padding Convention**
- **Small screens:** 16dp bottom padding
- **Large screens:** 20dp bottom padding
- **Applied to:** SetlistScreen, PlaylistDetailScreen control bars

---

## 🔄 Git Workflow

### **SSH Alias (CRITICAL)**
**ALWAYS use:** `github-pessoal` SSH alias for personal repos.  
**NEVER use:** `github.com` directly.

**Remote URL:**
```
origin	git@github-pessoal:humbertofneto/teleprompter.git
```

### **Branch Protection**
Main branch is **protected** - all changes via Pull Request.

### **Workflow:**
1. Create feature branch: `git checkout -b feature/name`
2. Commit changes
3. Push: `git push origin feature/name`
4. Create PR on GitHub
5. Merge PR
6. Pull to main: `git pull origin main`

### **Tags Created:**
- `v1.0.0-alpha` - Initial version
- `v1.0-day1-complete` - Day 1 complete
- `day3-complete` - Before version bump
- `v0.3.0` - Current release ← **YOU ARE HERE**

---

## 📚 Development History

### **Day 1 - Basic Teleprompter**
- ChordPro parser
- Basic player screen with chords above lyrics
- Auto-scroll implementation
- Transpose functionality
- File import from storage

### **Day 2 - Library & UI Polish**
- Song library screen
- Recent songs tracking
- Bottom navigation
- Home screen design
- Material3 dark theme
- Custom pixel art icons

### **Day 3 - Playlist Management** (v0.3.0)
- Room database many-to-many relationships
- Playlist CRUD operations
- Playlist detail screen with reorder
- Next/Previous navigation in PlayerScreen
- Responsive UI with BoxWithConstraints
- Visual feedback for control changes
- Fixed 8 critical bugs
- Zero compilation warnings

**Stats:** 23 files changed, +2277 additions, -342 deletions

---

## 🛠️ Build & Release

### **Version Info (app/build.gradle.kts)**
- `versionCode = 3`
- `versionName = "0.3.0"`

### **Build Commands**
```bash
# Debug APK (unsigned)
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk

# Release APK (unsigned)
./gradlew assembleRelease  
# → app/build/outputs/apk/release/app-release-unsigned.apk
```

### **Windows Build (if Gradle wrapper corrupted):**
Android Studio → Build → Build Bundle(s) / APK(s) → Build APK(s)

### **Release Process**
1. Bump version in `app/build.gradle.kts`
2. Create release branch: `release/vX.Y.Z`
3. Commit version bump
4. Push and create PR
5. Merge PR to main
6. Generate APK (assembleRelease)
7. Create Git tag: `git tag -a vX.Y.Z -m "Message"`
8. Push tag: `git push origin vX.Y.Z`
9. Create GitHub Release with APK attached

---

## 🚀 Next Steps / Backlog

### **High Priority**
- [ ] Install APK on physical device and test all features
- [ ] Add app icon and splash screen
- [ ] Add tutorial/onboarding for first launch
- [ ] Search functionality within songs
- [ ] Export/import playlists (JSON format)

### **Medium Priority**
- [ ] Multiple theme support (light/dark/custom)
- [ ] Cloud sync (Firebase or similar)
- [ ] Song metadata editor (edit title/artist/key)
- [ ] Setlist mode with performance timer
- [ ] Performance notes per song
- [ ] Capo support in transpose logic

### **Low Priority**
- [ ] Chord diagram viewer
- [ ] Audio playback integration (backing tracks)
- [ ] Share songs/playlists
- [ ] Print/PDF export
- [ ] Metronome integration

---

## 📝 Important Notes for Future Sessions

### **Code Conventions**
1. **NO manual resizing** - always use `BoxWithConstraints` for responsive UI
2. **StateFlow exposure:** Direct assignment (`= _field`), never `get() = _field`
3. **Navigation with params:** Use query parameters, not state passing
4. **Bottom nav visibility:** Check route with `startsWith("player/")` not exact match
5. **LaunchedEffect:** Only observe what truly needs observation, avoid unintended triggers
6. **Menu alignment:** Wrap button + DropdownMenu in Box together

### **Testing Checklist**
- [ ] Import ChordPro file
- [ ] Create playlist and add songs
- [ ] Reorder songs in playlist
- [ ] Play playlist with Next/Previous
- [ ] Transpose chords (♭/♯)
- [ ] Auto-scroll at different speeds
- [ ] Manual scroll stops auto-scroll
- [ ] Font size changes
- [ ] Delete song from playlist
- [ ] Delete entire playlist
- [ ] Recent songs tracking
- [ ] Back navigation from all screens

### **Known Issues**
- None currently! All warnings and errors fixed in v0.3.0

### **Dependencies (Critical)**
```kotlin
// Compose BOM 2024.02.00
implementation(platform("androidx.compose:compose-bom:2024.02.00"))

// Navigation Compose 2.7.6
implementation("androidx.navigation:navigation-compose:2.7.6")

// Room Database 2.6.1
implementation("androidx.room:room-runtime:2.6.1")
implementation("androidx.room:room-ktx:2.6.1")
ksp("androidx.room:room-compiler:2.6.1")

// Kotlin 2.0.0
// Gradle 8.9
// JDK 17
```

---

## 🎯 Session Resumption Prompt

**Use this when starting a new session:**

```
I'm continuing development on GigScroll, an Android teleprompter app for musicians. 

Current version: v0.3.0 (Day 3 Complete)
Platform: Kotlin + Jetpack Compose + Material3 + Room
Architecture: MVVM with StateFlow

The app has:
- ChordPro song import and display
- Real-time chord transposition
- Auto-scroll with adjustable speed
- Playlist management with reorder
- Next/Previous navigation during playlist playback
- Fully responsive UI

CRITICAL PATTERNS:
- Git remote: use SSH alias "github-pessoal" (NEVER github.com)
- Main branch is protected - all changes via PR
- StateFlow: direct assignment (= _field), not get()
- Responsive UI: always use BoxWithConstraints
- Navigation: playlist ID passed as query parameter

All details in PROJECT_CONTEXT.md at repo root.

Ready to continue from v0.3.0!
```

---

## 📞 Contact & Repository

**GitHub:** https://github.com/humbertofneto/teleprompter  
**Latest Release:** https://github.com/humbertofneto/teleprompter/releases/tag/v0.3.0

---

**Last Updated:** 2026-12-11  
**Next Review:** When starting Day 4 development
