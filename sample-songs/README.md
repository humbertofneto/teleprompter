# 🎵 Sample ChordPro Songs for GigScroll

## 📂 Available Songs

1. **amazing-grace.cho** - Amazing Grace (John Newton) - Key: G
2. **house-of-the-lord.cho** - House of the Lord (Phil Wickham) - Key: C
3. **cornerstone.cho** - Cornerstone (Hillsong) - Key: D
4. **how-great-is-our-god.cho** - How Great Is Our God (Chris Tomlin) - Key: A

## 📱 How to Use

### On Android Device:

1. **Download files** to your device
   - Copy .cho files to your phone (via USB, email, Drive, etc)

2. **Open GigScroll app**
   - Tap **Home** tab
   - Tap **Import Song** button

3. **Select file**
   - Navigate to where you saved the .cho files
   - Select any .cho file

4. **Done!**
   - Song appears in **Recents** (Home)
   - Song appears in **Songs** library
   - Tap to play!

### Test Features:

- **Transpose**: Use ♭/♯ buttons to change key
- **Font Size**: Use A−/A+ buttons
- **Scroll Speed**: Use −/+ buttons (0.1x to 5.0x)
- **Auto-scroll**: Tap Play button (60fps smooth scroll)
- **Color Sections**: Notice different colors:
  - 🟢 Verse (Green)
  - 🟠 Chorus (Orange)
  - 🟣 Bridge (Purple)
  - 🔵 Intro (Blue)
  - 🔴 Outro (Red)

## 📝 ChordPro Format Reference

### Basic Structure:
```
{title: Song Title}
{artist: Artist Name}
{key: G}

{start_of_verse}
[G]Line with [C]chords above lyrics
More lyrics here
{end_of_verse}

{start_of_chorus}
[D]Chorus [Em]lyrics
{end_of_chorus}
```

### Supported Tags:

**Metadata:**
- `{title: ...}` - Song title (required)
- `{artist: ...}` - Artist name
- `{key: ...}` - Musical key (G, C, D, etc)

**Sections:**
- `{start_of_verse}` / `{end_of_verse}` - Verse (numbered automatically)
- `{start_of_chorus}` / `{end_of_chorus}` - Chorus (orange highlight)
- `{start_of_bridge}` / `{end_of_bridge}` - Bridge (purple)
- `{start_of_intro}` / `{end_of_intro}` - Intro (blue)
- `{start_of_outro}` / `{end_of_outro}` - Outro (red)

**Chords:**
- `[G]` - Chord above next word/syllable
- `[Cmaj7]` - Complex chords supported
- `[G/B]` - Slash chords work too

### Creating Your Own:

1. Create text file with `.cho` extension
2. Add metadata at top
3. Add sections with chords
4. Import into GigScroll!

Example:
```
{title: My Song}
{artist: Me}
{key: C}

{start_of_verse}
[C]This is my [G]song
[Am]Singing [F]along
{end_of_verse}

{start_of_chorus}
[C]La la [G]la
[Am]La la [F]la
{end_of_chorus}
```

## 🎸 Tips for Live Performance:

1. **Import all songs before the gig** (WiFi/data not needed after)
2. **Test transpose** to match your voice
3. **Adjust font size** for visibility on stage
4. **Practice scroll speed** - find what works for your tempo
5. **Use Recents** on Home for quick access to current setlist

## 🔧 Troubleshooting:

**Song won't import?**
- Check file has `.cho` extension
- Check file has `{title: ...}` tag
- Try opening in text editor to verify format

**Chords not showing?**
- Chords must be in `[brackets]`
- Must be inside `{start_of_...}` section

**Colors wrong?**
- Sections need proper tags (start_of_verse, etc)
- Check spelling (lowercase, underscores)

## 📚 More Resources:

- ChordPro format: https://www.chordpro.org
- Ultimate Guitar (export as ChordPro): https://www.ultimate-guitar.com
- Worship Together: https://www.worshiptogether.com

---

**Enjoy using GigScroll!** 🎵
