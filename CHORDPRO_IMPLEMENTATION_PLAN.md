# ChordPro Complete Implementation Plan

**Date:** 2026-12-14
**Current Version:** v0.3.1
**Goal:** Implement full ChordPro specification support

---

## 1. CURRENT STATE ANALYSIS

### 1.1 Currently Supported (BASELINE)

**Metadata Directives (4):**
- ✅ `{title: Song Title}`
- ✅ `{artist: Artist Name}`
- ✅ `{key: G}`
- ✅ `{tempo: 120}`

**Environment Directives (5):**
- ✅ `{start_of_verse}` / `{end_of_verse}` → `SectionType.VERSE`
- ✅ `{start_of_chorus}` / `{end_of_chorus}` → `SectionType.CHORUS`
- ✅ `{start_of_bridge}` / `{end_of_bridge}` → `SectionType.BRIDGE`
- ✅ `{start_of_intro}` / `{end_of_intro}` → `SectionType.INTRO`
- ✅ `{start_of_outro}` / `{end_of_outro}` → `SectionType.OUTRO`

**Chord Notation:**
- ✅ `[chord]text` - Basic chord placement
- ✅ Chord transposition (via TransposeEngine)

**Total:** 9 directives supported

---

## 2. CHORDPRO OFFICIAL SPECIFICATION

### 2.2 Metadata Directives (MISSING - 20+)

**Song Information:**
- ❌ `{subtitle:}` / `{st:}` - Subtitle
- ❌ `{album:}` - Album name
- ❌ `{year:}` - Release year
- ❌ `{composer:}` - Composer name
- ❌ `{lyricist:}` - Lyricist name
- ❌ `{arranger:}` - Arranger name
- ❌ `{copyright:}` - Copyright notice
- ❌ `{publisher:}` - Publisher
- ❌ `{ccli:}` - CCLI song number
- ❌ `{duration:}` - Song duration
- ❌ `{time:}` - Time signature (4/4, 3/4, etc.)
- ❌ `{capo:}` - Capo position ⭐ IMPORTANT

**Technical:**
- ❌ `{meta:}` - Custom metadata key:value
- ❌ `{sorttitle:}`, `{sortartist:}`, `{sortalbum:}` - Sorting variants

### 2.3 Environment Directives (MISSING - 5+)

**Sections:**
- ❌ `{start_of_tab}` / `{end_of_tab}` - Tablature section
- ❌ `{start_of_grid}` / `{end_of_grid}` - Chord grid
- ❌ `{start_of_abc}` / `{end_of_abc}` - ABC music notation

**All sections support labels:**
- ❌ `{start_of_verse: label}` - e.g., "Verse 1", "Verse 2"
- ❌ `{start_of_chorus: label}` - e.g., "Chorus (2x)"

### 2.4 Formatting Directives (MISSING - 10+)

**Text Formatting:**
- ❌ `{comment:}` / `{c:}` - Comments (shown in output)
- ❌ `{comment_italic:}` / `{ci:}` - Italic comments
- ❌ `{comment_box:}` / `{cb:}` - Boxed comments
- ❌ `{highlight:}` - Highlighted text

**Layout:**
- ❌ `{new_page}` / `{np}` - Page break
- ❌ `{new_physical_page}` / `{npp}` - Physical page break
- ❌ `{new_song}` / `{ns}` - New song marker
- ❌ `{column_break}` / `{colb}` - Column break

**Font/Style:**
- ❌ `{textfont:}`, `{textsize:}`, `{textcolour:}` - Text styling
- ❌ `{chordfont:}`, `{chordsize:}`, `{chordcolour:}` - Chord styling
- ❌ `{titlefont:}`, `{titlesize:}`, `{titlecolour:}` - Title styling

### 2.5 Control Directives (MISSING - 5+)

**Chord Definitions:**
- ❌ `{define:}` - Define chord diagram (e.g., `{define: Asus4 base-fret 1 frets 0 0 2 2 3 0}`)
- ❌ `{chord:}` - Standalone chord diagram

**Transposition:**
- ❌ `{transpose:}` - Transpose directive in file (e.g., `{transpose: +2}`)

**Other:**
- ❌ `{x_...}` - Custom extensions (vendor-specific)

### 2.6 Advanced Features (MISSING)

**Chord Pro 6+ Features:**
- ❌ Inline formatting: `[*bold*]`, `[/italic/]`, `[_underline_]`
- ❌ Annotations: `{annotations: on/off}`
- ❌ Repeats: Proper repeat markers
- ❌ Diagrams: Guitar/ukulele chord diagrams
- ❌ Images: `{image: filename}`

---

## 3. ARCHITECTURE IMPACT ANALYSIS

### 3.1 Files That MUST Change

#### **model/ChordProSong.kt** ⭐ CRITICAL
**Current:**
```kotlin
data class ChordProSong(
    val title: String,
    val artist: String? = null,
    val key: String? = null,
    val tempo: Int? = null,
    val sections: List<Section>
)

enum class SectionType {
    VERSE, CHORUS, BRIDGE, INTRO, OUTRO, UNKNOWN
}

sealed class LinePart {
    data class Text(val text: String) : LinePart()
    data class ChordedText(val chord: String, val text: String) : LinePart()
}
```

**Changes Needed:**
1. ✅ Add metadata fields (20+ new fields)
2. ✅ Add `SectionType.TAB`, `GRID`, `ABC`
3. ✅ Add section labels support
4. ✅ Add `LinePart.Comment`, `LinePart.Tab`, etc.
5. ✅ Add chord diagram data structure
6. ✅ Add custom metadata map

**Impact:** 🔴 HIGH - Core data model

---

#### **parser/ChordProParser.kt** ⭐ CRITICAL
**Current:** 136 lines, 9 directives

**Changes Needed:**
1. ✅ Parse 30+ new directives
2. ✅ Handle section labels
3. ✅ Parse chord definitions
4. ✅ Parse comments (inline and block)
5. ✅ Parse tablature
6. ✅ Parse formatting directives
7. ✅ Handle unknown directives gracefully

**Impact:** 🔴 HIGH - Will grow to 500+ lines

---

#### **database/Song.kt** ⚠️ MODERATE
**Current:**
```kotlin
@Entity(tableName = "songs")
data class Song(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val artist: String? = null,
    val chordProContent: String, // Full ChordPro file content
    val key: String? = null,
    val tempo: Int? = null,
    val dateAdded: Long = System.currentTimeMillis(),
    val lastPlayed: Long? = null
)
```

**Changes Needed:**
1. ✅ Add new metadata columns (album, composer, copyright, capo, etc.)
2. ✅ Consider JSON column for custom metadata
3. ⚠️ **DATABASE MIGRATION REQUIRED** (version 3 → 4)

**Impact:** 🟡 MODERATE - Requires migration

---

#### **ui/PlayerScreen.kt** ⚠️ MODERATE
**Current:** Renders VERSE/CHORUS/BRIDGE/INTRO/OUTRO

**Changes Needed:**
1. ✅ Render TAB sections (monospace, no chords)
2. ✅ Render comments (different color/style)
3. ✅ Render section labels (e.g., "Verse 1")
4. ✅ Render chord diagrams (if defined)
5. ✅ Handle formatting directives
6. ✅ Support capo display

**Impact:** 🟡 MODERATE - UI rendering logic

---

#### **transpose/TransposeEngine.kt** ⚠️ LOW
**Current:** Transposes chords + song key

**Changes Needed:**
1. ✅ Handle `{capo:}` in key calculation
2. ✅ Respect `{transpose:}` directive if present
3. ✅ Update key display to show "Key: G (Capo 2)"

**Impact:** 🟢 LOW - Minor additions

---

### 3.2 Files That MAY Change

#### **repository/SongRepository.kt** 🟢 LOW
- Add methods to extract new metadata fields
- Handle custom metadata

#### **viewmodel/LibraryViewModel.kt** 🟢 LOW
- Display new metadata in song list

#### **ui/LibraryScreen.kt** 🟢 LOW  
- Show album, composer, etc. in UI

#### **ui/HomeScreen.kt** 🟢 NONE
- No changes needed

---

## 4. IMPLEMENTATION PHASES

### Phase 1: Core Metadata (Priority: HIGH) ⭐
**Goal:** Support most common metadata directives

**Add Support For:**
- `{subtitle:}`, `{album:}`, `{composer:}`, `{copyright:}`
- `{capo:}` ⭐ VERY IMPORTANT for musicians
- `{time:}` (time signature)
- Section labels: `{start_of_verse: Verse 1}`

**Files to Change:**
1. `model/ChordProSong.kt` - Add fields
2. `parser/ChordProParser.kt` - Parse new directives
3. `database/Song.kt` - Add columns + migration
4. `ui/PlayerScreen.kt` - Display capo info
5. `transpose/TransposeEngine.kt` - Handle capo

**Estimated Changes:** ~300 lines

---

### Phase 2: Comments & Formatting (Priority: MEDIUM)
**Goal:** Support comments and basic formatting

**Add Support For:**
- `{comment:}`, `{comment_italic:}`
- Inline comments during playback
- Text styling hints

**Files to Change:**
1. `model/ChordProSong.kt` - Add `LinePart.Comment`
2. `parser/ChordProParser.kt` - Parse comments
3. `ui/PlayerScreen.kt` - Render comments with different style

**Estimated Changes:** ~150 lines

---

### Phase 3: Tablature (Priority: LOW)
**Goal:** Support `{start_of_tab}` sections

**Add Support For:**
- Tab environment
- Monospace rendering without chord processing

**Files to Change:**
1. `model/ChordProSong.kt` - Add `SectionType.TAB`
2. `parser/ChordProParser.kt` - Parse tab sections
3. `ui/PlayerScreen.kt` - Render tab (raw monospace)

**Estimated Changes:** ~100 lines

---

### Phase 4: Advanced (Priority: VERY LOW)
**Goal:** Chord diagrams, grids, ABC notation

**Add Support For:**
- `{define:}` chord definitions
- `{start_of_grid}`
- Diagram rendering

**Files to Change:** Multiple, complex UI

**Estimated Changes:** ~500+ lines

---

## 5. BREAKING CHANGES & RISKS

### 5.1 Database Migration
- **Risk:** Migration from v3 to v4 could fail on existing installs
- **Mitigation:** Provide default values for new columns
- **Testing:** Test on fresh install + upgrade path

### 5.2 Parser Compatibility
- **Risk:** New parser might reject files that old parser accepted
- **Mitigation:** Keep lenient parsing, ignore unknown directives
- **Testing:** Test with ALL existing .cho files in repo

### 5.3 Performance
- **Risk:** More complex parsing = slower import
- **Mitigation:** Keep parsing optimized, consider caching
- **Testing:** Benchmark with large files (100+ lines)

---

## 6. RECOMMENDATION

### **PHASED APPROACH (RECOMMENDED):**

1. **NOW (Issue #19 related):** 
   - ✅ Implement Phase 1 (Core Metadata + Capo)
   - Most impactful for musicians
   - ~300 lines of code
   - Database migration required

2. **LATER (Separate Issues):**
   - Phase 2: When users request comment support
   - Phase 3: When users request tab support  
   - Phase 4: Only if specifically requested

### **ALL-AT-ONCE (NOT RECOMMENDED):**
- Too many changes at once (~1000+ lines)
- Higher risk of bugs
- Harder to test
- Longer before user can test

---

## 7. TESTING STRATEGY

### 7.1 Test Files Needed
Create comprehensive .cho files testing:
- All metadata directives
- All section types
- Section labels
- Capo + transposition
- Edge cases

### 7.2 Manual Testing
- Import test files
- Verify parsing
- Verify display
- Verify transposition with capo
- Verify database migration

### 7.3 Regression Testing
- Verify existing files still work
- Verify Amazing Grace still displays correctly

---

## 8. NEXT STEPS - AWAITING USER DECISION

**OPTION A: Phase 1 Only (Recommended)**
- Implement core metadata + capo support
- Safe, focused, testable
- ~2-3 hours work
- Create Issue #23 for future phases

**OPTION B: All Phases Now**
- Implement full ChordPro spec
- Complex, risky, time-consuming
- ~8-10 hours work
- Higher chance of bugs

**USER: Which option do you prefer?**
