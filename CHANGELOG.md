# Changelog

What changed in each RideCtrl release. Every release on the [Releases page](https://github.com/VoidedKN0X/RideCtrl/releases) also lists the exact changes in that build.

To publish a new version: bump `versionCode` and `versionName` in `app/build.gradle.kts`, add a section here, and push to `main`. Pushes without a version bump only build; they don't make a release.

## v0.15.7 (2027-01-01)

Checked before this release was published, with made-up vehicles and test builds shrunk like the released one, without a crash of RideCtrl.

**On a Samsung Galaxy S9:** the update from 0.15.6 with the app lock on, where the PIN and the vehicle were kept, also after a restart; a wrong PIN, the PIN page on its side, Cancel and Back while the lock is saved, and the lock off and on again. In English and German, 1.5 in stock and 1.2.3 as a price were marked and not saved, 12,75 was saved as typed, and changing only a name left every number as it was. The premix calculator without a ratio had no Save, and the vehicle kept the one it had. A word typed in the lowest field of a page could be read with the phone upright and on its side. A panel with many choices took taps and closed in five of five tries with the phone on its side.

**On an Android emulator:** 0.15.6 deleted a vehicle's premix ratio there, and its panel "Warn this far ahead" took no tap at one size of the text; this version did neither. Adding a checklist item and typing a backup password with the phone on its side. In a test build that isn't shrunk, with two vehicles and their entries: on every page for adding and editing, each field was changed and saved and was there again after a new start; and the pages and their questions in German and French with the largest text, upright and on its side. Some long words still break in the middle there.

**Not tried:** a screen reader, a real fingerprint, and a phone that is really full.

### Fixed
- **A number is kept as you type it.** A field for a whole number left out every sign that isn't a digit, so 1.5 became 15; and a price that can't be read, such as 1.2.3, was saved as nothing. Now the field is marked, says why, and Save waits until it's right. A premix ratio outside 10 to 200 is no longer dropped without a word either.
- **The premix calculator can't delete a vehicle's ratio any more.** With an empty ratio, "Save as … ratio and oil" removed the ratio the vehicle had. The button is only there now when the ratio can be used. **Look at the ratio of your vehicles once:** one that was deleted this way has to be typed in again.
- With the phone on its side and the keyboard open, you see the field you type in when you add or edit something. The title and Save took all the room; now the title goes away meanwhile, and Save comes after the last field.
- With the phone on its side and the keyboard open, a question with a field to type in shows the field, and its buttons can be scrolled to.
- A panel from the bottom that is almost as tall as the screen could stick, with the phone on its side and large text: no tap and no Back closed it. It keeps a fixed distance from the top now.
- With large text, a setting's choice stands under its name, and more of names, vehicles, refuels, the tyre buttons, the two photo buttons and the notes on the costs is shown before it's cut off. The heading of the spending chart has the whole width; it was a strip of two or three letters. The tag of a service item, a document or a part ("Overdue", "3 left") stands below its words, which were squeezed into a narrow strip beside it. A question's buttons that don't fit beside each other go below each other.

## v0.15.6 (2026-12-29)

Checked before this release was published, with a made-up vehicle, without a crash of RideCtrl. The rows on the phone ran on test builds shrunk like the released one.

On a Samsung Galaxy S9: the update from 0.15.5 with the app lock on, where the PIN and the vehicle were kept, also after a restart; a wrong PIN, the PIN page on its side, Cancel and Back while the lock is saved, and the lock off and on again. A backup, the fuel log and the yearly report while Android ended RideCtrl behind its file page: written whole. When a made-up storage app refused, RideCtrl said so, no file was left, and an earlier file stayed as it was.

On an Android emulator, partly with a test build that isn't shrunk and has a stand-in for the finger: turning on the fingerprint, only after the PIN; a setting that couldn't be saved; the pages in English, German, French and Dutch, light and dark, also with the largest text; settings that can't be read, with "Try again" and "Start over"; long questions in German and French with the largest text and the phone on its side, readable to the end by scrolling; a password typed into a question, still there after turning the phone; and with the phone on its side the calendar up to its last week, and a time typed in the two fields. The keyboard covers "OK" there until you close it.

**Not tried:** a real fingerprint, and a phone that is really full.

### Fixed
- **Turning on fingerprint unlock asks for your app PIN first.** Before, somebody who got hold of the unlocked phone and could add a fingerprint to it could keep a way into RideCtrl.
- A setting that can't be saved, for example on a full phone, says so. The switch only jumped back.
- In Settings, the rows with a switch have the same icon tile as the other rows.
- **The PIN page fits a phone on its side**, with the digits next to the dots. The keys no longer lose their background after a wrong PIN, and a long message that goes away doesn't move them. While a PIN is being saved the page says so, and Cancel and Back wait for it.
- A long name of a setting isn't cut off after two lines any more with large text.
- The yearly report is saved also when Android ends RideCtrl behind its file page. That left an empty file. A report or fuel log that fails halfway no longer leaves half a file behind.
- A question whose words don't fit on the screen, with large text or the phone on its side, scrolls. The end of it was cut off. With the phone on its side its title scrolls along with the words, and the question is wider. Long buttons stand under each other.
- With the phone on its side, a time is typed in two fields. The clock didn't fit there with large text.
- With the phone on its side, the calendar for a date scrolls. Its last weeks were behind the buttons.

## v0.15.5 (2026-12-25)

Checked before this release was published, on a Samsung Galaxy S9 with test builds shrunk like the released ones, a made-up vehicle and photos, without internet and without a crash. **The backup with a password:** Android ended RideCtrl while the page to choose a file was open. 0.15.4 then wrote a file without encryption and said "Backup saved". This version wrote nothing, removed the empty file and said that the password was lost, with the app lock on and off. When nothing came in between, the file was encrypted. Such an old file without encryption was restored with this version. **The export for spreadsheets,** ended in the same way: 0.15.4 wrote the fuel log into the file for the parts inventory, this version the parts inventory. **A photo that was gone:** a backup made by hand and an automatic one both said so, and the complete automatic one stayed. **The app lock and settings:** updating from 0.15.4 with the lock on; turning the lock off and on again; damaged settings, which 0.15.4 silently replaced by the standard ones and this version says and keeps, with "Try again" and "Start over"; a damaged lock file, where the PIN still worked; and "Forgot PIN?" to the end. **Only in automatic tests:** a full storage, a lock that can't be turned off or reset because nothing can be saved, both lock files damaged, and removing old automatic backups. **Not tried:** choosing another backup folder, an automatic backup during the night, a photo that is there but can't be opened, and a real fingerprint.

### Security
- **A backup with a password is never written without encryption any more.** With 0.15.4 that could happen when Android closed RideCtrl while you picked the file: the password was gone, the file was written as an ordinary one that anyone who has it can open, and RideCtrl still said "Backup saved". Now nothing is written then, and RideCtrl asks you to start again.
- **If you have a backup with a password from an earlier version,** make a new one with this version, check that restoring it asks for your password, and only then delete the old one. An old file that restores without asking for a password isn't encrypted. RideCtrl can still restore it.

### Fixed
- **Settings that can't be read are no longer taken for the standard ones.** RideCtrl says so and lets you try again or start over. Until then RideCtrl hides itself in screenshots and recent apps, and makes and removes no automatic backups, and nothing is written over the damaged file.
- **A damaged lock file no longer turns the app lock off.** RideCtrl keeps a second copy, and your PIN is checked with that. If both can't be read, the app stays locked.
- **A backup says when photos aren't in it.** A photo whose file was gone was left out without a word, and one that couldn't be opened stopped every backup without saying why. RideCtrl now makes the backup, says how many photos are missing, and an automatic one gets "incomplete" in its name. No complete backup is removed for it.
- **A CSV export always holds the log you chose.** When Android closed RideCtrl while you picked the file, it could hold another one, under the name of the one you chose. RideCtrl now remembers which one it was.
- Choosing another backup folder only lets go of the old one once the new one is saved.
- Turning the app lock off only counts once that is saved. When it can't be, the lock stays on, your PIN keeps working and RideCtrl says so.

## v0.15.4 (2026-12-24)

Checked on a test phone (Galaxy S9) with test builds of 0.15.3 and this version, a made-up vehicle with a photo, and a test folder, without a crash. With the password's file missing and only a copy still being saved there, 0.15.3 wrote an automatic backup without encryption. After the update the vehicle, the photo and the password were still there; in the same situation the backup was encrypted, and with no usable password no backup was made and the page said so. A new password, and switching encryption off, worked as before. A photo of which only the copy being saved was left came back by itself. The missing files were made by hand: a phone that really can't finish a save was only imitated in the automatic tests.

### Fixed
- **Encrypted automatic backups can't become unencrypted any more.** RideCtrl saw from the file with the password whether to encrypt. If that file was lost, for example because the phone couldn't finish saving it, the next automatic backup was written without encryption. RideCtrl now remembers your choice apart from the password. When the password is missing it makes no backup, and says so in "Backup and export".
- **A save the phone couldn't finish no longer costs what was there:** the log, a photo or the backup password. What was already written is picked up at the next start.

## v0.15.3 (2026-12-24)

Some phones no longer give apps the keys they keep in the phone's separate security chip after a system update. 0.15.2 made sure that nothing is deleted then; this version also keeps RideCtrl working on such a phone.

Checked on a test phone (Galaxy S9) with test builds of 0.15.2 and this version and made-up vehicles, without a crash: the update kept the vehicle, its photo and the PIN, also when the app was stopped at each step of the change of keys. What 0.15.2 had saved unencrypted after Start empty, log and photos, was encrypted after the update. While the secure storage was busy nothing changed, and Start empty only came after trying again; when it answered, the log was back. With a key that doesn't work, Start empty (also cut off halfway), a new vehicle, a restart and a restored backup left the old log, its photo and its key as they were, and when that key worked again the old vehicle and its photo joined the new ones. With the PIN's key gone, the lock page said so and no try was counted; a new PIN could be chosen after the fingerprint and after the phone's screen lock, and the vehicles and photos stayed. That phone has no separate security chip, so the faults themselves, the fingerprint and the screen lock were imitated. Not tried on a phone: that automatic backups stay, the message that a change isn't saved yet, and the notice about reminders.

### Fixed
- **Nothing is saved unencrypted any more.** After Start empty without a working key, RideCtrl went on with ordinary files. It now makes itself a new key, and encrypts what an earlier version left unencrypted. When the phone gives no key at all, RideCtrl says that a change isn't saved yet, keeps it in memory and keeps trying while it is open.
- **A log that was kept aside comes back by itself if its key ever works again,** together with everything you logged since, and with its photos.
- **Start empty is only offered when it makes sense:** not while the phone's secure storage is only busy, unless trying again didn't help.
- **Your PIN is no longer called wrong when the phone's key is the problem.** The lock page says what is going on, such a try doesn't count, and you can choose a new PIN after your fingerprint or the phone's screen lock. Your vehicles and logs stay.
- **Automatic backups no longer push out your older ones while an old log is kept aside.** After Start empty, the backups of the new, still small garage would in time have replaced the good ones.
- **RideCtrl tells you when reminders don't work** because the logs can't be opened.

### Changed
- Keys that still work move by themselves to new ones that aren't in the separate security chip, one step per start, and your PIN's the next time you enter it, so another system update can't lock them the same way.

### Good to know
- What was encrypted with a key the phone really lost can't be opened by any version of RideCtrl. It is kept on the phone in case the key comes back.

## v0.15.2 (2026-12-24)

A safety release. After a system update, some phones no longer give apps the keys they keep in the phone's separate security chip, and RideCtrl's log can't be opened. RideCtrl could then delete the photos that belong to that log. If you see "can't be opened" in RideCtrl, install this version before you tap Start empty.

Checked on a test phone (Galaxy S9, Android 16) with test builds of 0.15.1 and this version and made-up vehicles: the update keeps the vehicle and its photo; with a key that doesn't work, the page says so and the log, the key and the photos stay exactly as they were, also when a backup is restored in that state, and after Start empty, a new vehicle, a restart and another restore; when the key failed for a while and then worked again, the log came back by itself; a value typed in Specs was still there after a shortcut opened Add fuel over it. That phone has no separate security chip, so the fault itself was imitated. That ticked checks, parts and photos stay under another page is checked by automatic tests only.

### Fixed
- **Photos of a log that can't be opened are no longer deleted.** Before, after Start empty, the photos of the old log were cleaned up at a later start, and restoring a backup deleted them too. Now they stay on the phone for as long as the old log is kept.
- **Starting empty twice no longer replaces the first key that was kept aside.**
- **Start empty only goes on when the old log is really kept.** If it can't be moved aside, nothing changes.
- **A log that is damaged shows the page that says so**, instead of an empty garage.
- **What you fill in stays when a shortcut or a reminder opens another page over it.** Specs, ticked checks and their note, photos, parts used and the vehicles a part fits were lost; now they are there when you go back.
- RideCtrl now tries a log that can't be opened again by itself for a while, so a short hiccup of the phone's secure storage passes without a restart.

### Good to know
- What was encrypted with a key the phone really lost can't be opened by any version of RideCtrl. It is kept in case the key comes back; if you have a backup, you can restore it.
- After Start empty, when the phone's secure storage gives RideCtrl no key at that moment, the new log and photos are saved without encryption until it does, as in earlier versions. The next version is meant to change that.

## v0.15.1 (2026-12-23)

Checked on a test phone (Galaxy S9, Android 16) with a test build of this version and made-up vehicles: the update over 0.15.0 keeps the vehicle and the PIN; a reset that was cut off right after confirming is finished at the next start, with the vehicle gone and the lock off; a normal reset; opening a vehicle with a tap and a long press. What happens when something can't be deleted is checked by automatic tests only.

### Security
- **"Forgot PIN?" can no longer be cut off halfway.** The app now first writes down that a reset was started, then starts again, deletes everything and takes the lock off as the very last step. If the app is closed, crashes or the phone goes off in between, the next start finishes the reset before anything is shown. Before, closing the app in the middle could leave part of your vehicles or photos on the phone. If something can not be deleted, the lock stays on and the app says so.

## v0.15.0 (2026-12-22)

Checked on a phone before this release was published: the Garage, a vehicle's page, the fuel log with its chart, Tools and Backup and export in dark and light, large text, landscape and four languages; the update from 0.14.3 with a vehicle; the password question after picking a backup folder; the import of a CSV file; and the new charge form.

### Changed
- **Backups are password-protected first.** "Back up with a password" is now the first choice on Backup and export, and "Back up without a password" says plainly that anyone with the file can open it. The first time you pick a folder for automatic backups, RideCtrl asks for a password at once (you can still say no). Existing backups, and automatic backups you already set up, stay as they are.
- A vehicle without a picture shows a garage instead of a motorbike, which was wrong for a car.
- The keyboard is asked not to learn from what you type in the app.

### Added
- **Charging log for electric vehicles.** An electric vehicle now logs charges in kWh instead of fuel in litres: consumption between full charges (kWh/100 km and km/kWh, or miles per kWh), cost per km, and what a kWh costs you at home and at public chargers. Amounts already logged for an electric vehicle are kept and read as kWh.
- **Import a fuel log from a CSV file** (You > Backup and export), from another app or a spreadsheet. RideCtrl recognises the columns by their names, shows what it would add before anything changes, and skips fills you already have.
- **Tapping the tab you're already on** takes its page back to the top (bottom bar and side rail).

### Fixed
- With very large text, the amount and the price of a fill stand below each other, so their names no longer break.
- **German and French:** the amount of fuel was labelled with a word for an amount of money.
- **A vehicle's page at larger text or in German, French and Dutch:** the quick-add names were cut ("Onderh…", "Carb…"), tile labels broke inside a word ("BETRIEBSKOSTE-N") and the line under Running cost was cut off even at the normal size. Names show whole, labels shrink until their longest word fits, and the line under a number may take two lines.
- **Fuel economy chart:** the "Average" label sat on top of the line and its last points. It now has a plate of its own behind it.
- **Turning the phone** (bar ↔ side rail) reset the page you were on. Pages now stay as they were.
- The selected tab's name shows whenever it fits (it could stay hidden after it once didn't fit).

### Security
- The reminder receiver only acts on the daily check RideCtrl set itself and on the system's restart, update and clock announcements.
- Releases are signed with APK Signature Scheme v2 and v3 (same key), and a release is only made when the unit tests pass, the app's permissions are exactly the documented ones, no library has a known vulnerability and the app doesn't log.

## v0.14.3 (2026-12-16)

Checked on a phone (Oppo, Android 17, English (Belgium)) with a debug build and a made-up garage of three vehicles and two years of logs: Garage, a vehicle's page, Costs, Fuel log, Fuel economy, Tools, You and Settings in dark and light, in Dutch, French and German, with large text and a larger display size, in landscape; adding a vehicle; Back tapped twice quickly; reopening after Android closed the app in the background; scrolling (no janky frames to speak of); turning reminders on (the daily check is scheduled); nothing running while the app is in the background.

### Fixed
- **Money in English (Belgium) and similar languages** was written the other way round from the numbers next to it ("€649.80" beside "3,09 L/100 km"): costs now use the same decimal comma and thousands point as everything else.
- **Cost per km** put the € sign in front in every language; it now goes where the language puts it ("0,160 € / km" in German and French).
- **Bar chart labels** were cut off mid-word ("Daily Vesp", "Docum"); a name that doesn't fit now ends in "…".

## v0.14.2 (2026-12-15)

Checked on a phone with a debug build before this release was published: Back, the bottom bar, landscape, large text, Dutch and the empty garage. The fixes for opening the app from a notification or shortcut after Android closed it and for password managers are checked in code and unit tests only, as is the settings switch change.

### Fixed
- **Back tapped twice quickly** on a screen could also close the screen under it and leave an empty screen. Back is now ignored while a screen is still closing, and never closes the first screen.
- **Opening the app from a notification, link, share or shortcut after Android had closed it in the background** could do nothing; the app now takes it. Rotating the screen no longer takes the same one twice.
- **Large text and larger display size:** every tab of the bottom bar stays whole and tappable. The selected tab's name shows only when it fits; the tab keeps its name for TalkBack either way.
- **Landscape:** screens keep clear of the navigation buttons and the camera cutout at the side of the screen; the background still runs edge to edge.
- **Empty and error messages** stay clear of the bottom bar and scroll when large text doesn't fit them on screen, so their button is always reachable.
- **Settings switches** show their whole explanation instead of cutting it after three lines.
- **Password managers** no longer offer to save secrets that aren't your login (the password of a backup).

## v0.14.1 (2026-12-15)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **The floating tab bar sits lower.** It is now 12 dp above the navigation bar instead of 28 dp, so it sits closer to the bottom edge and covers less of the screen. Everything that floats above it (buttons and pop-up messages) and the room left at the end of lists move down with it, so the gaps stay the same.

### Documentation
- README: the Ctrl series table now lists DiagCtrl, the new offline phone test and report app. Docs only; the app itself is unchanged.
- README: the Ctrl series table now lists AuthCtrl, the new offline two-factor authenticator (TOTP, HOTP, Steam, Yandex and mOTP codes in an encrypted vault, with Aegis-compatible backups). Docs only; the app itself is unchanged.

## v0.14.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **A hidden easter egg.** Vehicles past 10,000 km get a 🏆 "10,000 km club" badge under the odometer, and two-stroke vehicles a 💨 "Two-stroke hero" badge.

### Changed
- **System fonts only.** The app no longer bundles its own fonts: numbers, IDs and other fixed-width text now use your phone's built-in monospace font, and everything else uses the system font as before. The app is a little smaller too.

## v0.13.0 (2026-12-04)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed
- **New look: Ctrl Tonal.** The background glows are gone. Every screen is built from deep, dark tones in one colour family (soft light ones in light mode), with cards as solid rounded blocks one tone above the background instead of glass.
- **Colours follow your wallpaper.** With "Colour from wallpaper" on (the default), the background, cards, text tones and accent all come from your wallpaper. Turn it off in Settings and the same tones are worked out from the app's own colour instead.
- **Buttons and the selected tab** use the accent: main buttons are filled with it, and the selected tab sits on a soft pill of a deeper accent tone instead of a white (or black) pill.
- **Stronger blur** on the floating tab bar: what scrolls under it is blurred more, and the bar is more see-through. "Reduce transparency" in Settings still makes it solid.
- **Switches** are one solid accent colour when on (no more two-colour gradient).

## v0.12.0 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New
- **New look: Ctrl Island.** Cards and settings lists now sit in frosted-glass islands with rounded corners and a thin edge, over a true-black (or light) background with soft glows in two colours. Text inside cards keeps clear of the edges.
- **New app icon.** A drawn wrench on a tile that follows your phone's theme: light in light mode, dark graphite in dark mode. With themed icons turned on, it takes your system colours like the other icons.
- **Reduce transparency** (Settings): turns the glass into solid panels and switches off the blur, if you find it easier to read or want to save a little battery.

### Changed
- **Colours from your wallpaper are now on by default.** The accent and the second glow colour come from your wallpaper (Material You). To keep the app's own indigo, turn off "Colour from wallpaper" in Settings; if you had turned it off before, it stays off.
- **Switches** run from the accent into the second colour when on, the knob is white and springs across, and the phone gives a light tick when you flip one.
- **Tab bar**: the floating tab bar is frosted glass that blurs whatever scrolls under it, and the selected tab is a soft tint of the accent instead of a solid white (or black) pill.

## v0.11.2 (2026-12-03)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **Text and icons are readable again.** The previous version made screen backgrounds see-through to show the glow, and on those screens text and icons without their own colour, such as screen titles, list names and top-bar icons, fell back to black on the dark background. They use the theme's text colour again.
- **No more bright blocks in lists.** Every row drew its glow past its own edges, so the rows stacked their glow on top of each other and the top of a list showed a bright, hard-edged block of colour. Each row now draws only its own part of the glow, so the glow looks the same as on the rest of the screen.
- **Labels above the big number are no longer cut off.** The first and last letters of the small labels at the top of the main card (for example the label on the left and the sort order on the right) were clipped by the card's rounded corners, left over from when the card had a box.

## v0.11.1 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Fixed

- **The status bar is no longer black.** The app asked Android to paint the status bar (and the navigation bar) a solid colour, which your phone draws over the app. Both are now see-through, so the accent glow carries on behind the clock and icons, and the gesture bar sits over the app instead of a black strip.
- **The glow on every screen.** Screens, top bars, tab rows and the lock screen used to paint a plain background over the accent glow, so it only showed on some screens, or only behind the status bar. They now draw the same glow, lined up with the rest of the app, so it looks the same everywhere and nothing shows through when a list scrolls under a top bar.
- **A softer status bar over pictures.** The layer behind the clock is now slightly see-through (92%), so over a backdrop or artwork it reads as a soft shade rather than a solid band, while text that scrolls under it stays hidden.

## v0.11.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **The Pulse ring on the main screen.** The garage now shows the km left until your vehicle's next service inside a glowing ring, lit for the part of the interval you've already ridden (or the odometer when no km interval is set). Tap it to open the vehicle.
- **The status bar follows the theme.** The strip behind the clock and icons now shows the app's soft accent glow over its background instead of plain black (or white), and lists scroll softly under it instead of stopping at a hard edge.

## v0.10.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **Your phone's own font.** All text now uses your phone's system font (Roboto, or the font your phone maker uses) instead of the bundled Instrument Sans, so the app matches the rest of your phone. Numbers and code keep JetBrains Mono. The app is a little smaller because it no longer carries its own font.
- **A floating tab bar.** The tab bar at the bottom is now a rounded pill only as wide as its tabs, centred, slightly see-through with a soft shadow and no outline. The selected tab is a round white pill (black in light mode) with its name; the others show just their icon.
- **A smaller tab title.** Each tab's title is now 24-point semibold instead of the big bold heading, and sits right under "RideCtrl", so lists start higher on the screen.
- **Icons in small tiles.** Icons in lists and settings sit in small rounded grey tiles, and grey icons are drawn in the text colour so they're easier to see.

## v0.9.1 (2026-12-02)

Built and checked by CI only: not yet run on a phone when it was published.

### Fixed

- **"Colour from wallpaper" now reaches every control.** With the switch on, standard controls such as loading spinners, text cursors and selections, sliders and date or time pickers also take your wallpaper's colour instead of staying in RideCtrl's own colour.

## v0.9.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **Colour from wallpaper.** A new switch in Settings, "Colour from wallpaper", lets RideCtrl use your wallpaper's colour (Material You) as its accent instead of its own, for the glow, switches, highlights and anything else in the accent colour. It's off by default; black, white and the rest of the look stay the same.

### Changed

- **No more boxes.** Lists, settings groups, cards and stat tiles no longer sit in grey boxes: everything is straight on the background, separated by spacing and thin lines, like AdCtrl.
- **The big card at the top is no longer a coloured box.** Its big number and text now sit straight on the background in white (black in light mode), with the accent kept for highlights.
- **A simpler header.** The top of each tab shows "RideCtrl" small and grey instead of the capitalised wordmark.
- **Main buttons are white pills** (black in light mode), like in the other Ctrl apps.

## v0.8.0 (2026-12-02)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Changed

- **A new look: Pulse.** RideCtrl gets the calmer, more modern design that AdCtrl got first, replacing the violet "Signal" look. Dark mode is now pure black with deeper, borderless cards; light mode is a soft cool white. Dark or light still follows your phone.
- **A colour of its own.** RideCtrl's accent is now indigo instead of violet, so each Ctrl app is easy to tell apart while they all share the same look.
- **A soft glow.** A faint indigo glow sits behind the top of the screen.
- **The selected tab is a white pill** (black in light mode) in the tab bar, instead of a violet one.
- **Main buttons are white pills** (black in light mode) instead of violet rounded rectangles.
- **Rounder controls.** Switches, chips, small buttons and the profile picture are now fully round.
- **A new font.** Text uses Instrument Sans instead of Space Grotesk, and small labels use it too instead of a monospaced font, so the app reads more calmly.
- **Cards no longer have outlines**; they stand out from the background by their colour alone.

## v0.7.1 (2026-11-22)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Security

- **"Forgot PIN?" now asks for your phone's screen lock first.** Resetting the app lock deletes every vehicle, log, photo and setting on the phone and turns the lock off. It used to need only a tap on the confirmation, so anyone holding your unlocked phone could wipe RideCtrl (or get past its lock) that way. Now, after you confirm, the phone's own screen lock (PIN, pattern, password or a fingerprint) is asked for, and only then is everything reset. Cancelling it changes nothing. If your phone has no screen lock, it works as before (the confirmation alone). The warning that everything will be deleted stays.
- **Leftover camera photos are cleaned up.** A photo taken with the camera is briefly kept, unencrypted, in RideCtrl's cache until it's copied in (and sealed). If Android closed RideCtrl right in between, that original stayed until the next time you took a photo. At start RideCtrl now removes such leftovers that are more than a day old.

### Fixed

- **Automatic backups with many photos no longer get cut off.** The nightly backup ran inside the short window Android gives an alarm (seconds, not minutes): decrypting every photo, zipping them and, with a password, encrypting the whole file into your folder. With many photos or a slow (cloud) folder Android could stop RideCtrl half-way. The nightly alarm now hands the backup to an Android background job, which gets several minutes and waits until the battery isn't low; if Android stops it anyway, it's tried again later. The backup itself is the same file as before, made at about the same time.
- **A cut-off automatic backup can no longer push out a good one.** A backup is now written as `RideCtrl-auto-….zip.part` (or `.ridectrl.part`) and only gets its real name once it's complete. A file left half-written (the phone restarting, Android stopping RideCtrl) is never counted among the backups to keep, so it can't make RideCtrl delete an older complete backup, and it's removed at the next good backup. Folders that can't rename files (some cloud apps) are written under the final name straight away, as before.

## v0.7.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **RideCtrl in French and German, following the phone's language.** Every screen, message and setting now also comes in French (polite "vous" form) and German (informal "du"), next to English and Dutch. Android's per-app language setting (Settings > Apps > RideCtrl > Language) now offers all four. Translated by Claude and checked by script for missing strings and placeholders; not yet read through by a native speaker or run on a phone.

## v0.6.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### New

- **A 4-stroke starting list for maintenance, next to the 2-stroke one.** When you add a vehicle with the engine set to 4-stroke, you can now start with **the 4-stroke scooter service list**: engine oil change, oil strainer screen clean, valve clearance check / adjust, spark plug, drive belt, variator rollers and sliders, clutch, gear oil, air and fuel filter, front and rear brakes, brake fluid, both tyres, carburettor and cables, and battery. It fits GY6-type scooters. Like the 2-stroke list, every interval starts blank so nothing is presented as a manufacturer figure; you fill in your own. A 4-stroke vehicle with no service items yet also offers **Add the 4-stroke list** on its Maintenance page (other vehicles keep the 2-stroke list).
- **Jetting log.** A new **Jetting** page on every vehicle with an engine (Dashboard > Logs) keeps each carburettor setting you try: date, odometer, main jet, idle jet, needle clip position, the weather (air temperature, humidity and a few words such as "dry, cold morning") and the plug colour you read afterwards (white, light tan, tan / chocolate brown, dark brown, black and dry, black and wet, or not checked). Each setting shows the number of temperature readings you logged from its date until the next setting, with their min, average and max, so you can compare jettings by how hot the engine ran. The newest setting is shown on top as the one in use, and a new entry starts from the last jets so you only change what you changed on the carb. RideCtrl doesn't judge the mixture for you: the plug colour is your own read.
- **Tyre log.** A new **Tyres** page on every vehicle shows the tyre that's on at the front and at the rear: brand and model, size, when it was fitted, how many km it has done since (from your odometer readings) and how old it is from the DOT date code on the sidewall (for example 2423 is week 24 of 2023), plus your latest pressure (bar) and tread depth (mm) check on that tyre. Log a check or a new tyre straight from each card. The price of a fitted tyre counts in the vehicle's costs as a new **Tyres** category, and the odometer value of a tyre entry counts as an odometer reading, like the other logs.
- **Pre-ride checklists.** A new **Pre-ride checklist** page on every vehicle: make your own list of things to check before riding, or start from a basic list for the vehicle's engine type (tyres, brakes, lights, horn, mirrors, throttle, engine oil or 2-stroke oil tank where it applies, fuel or battery charge, leaks) and change it as you like (add, rename, reorder, remove). Tick the items that are OK and save the check; it's kept with the date and time, and the list of earlier checks shows what wasn't OK. Earlier checks keep the wording they were saved with even after you change the list. The dashboard shows when the last check was done.
- **Yearly report as a PDF.** On a vehicle's **Costs** page, tap the PDF button (or **Yearly report (PDF)** when there are no costs yet), pick a year and choose where to save it. The report is made on the phone with Android's own PDF maker (nothing goes online) and holds: km ridden that year (the rise of the odometer within the year; a stretch between two readings that spans New Year is shared out by days, and a gauge swap never counts as negative), the odometer at the end of the year, the number of fills, fuel bought, fuel and oil cost and the average consumption, costs per category with the total and cost per km, every service, mod and tyre fitted that year with date, odometer and cost, and how many temperature readings, pre-ride checks and jetting changes you logged. Units, currency and dates follow your settings; the texts follow the phone's language.
- **Scheduled local backups.** Under **Backup and export** there's a new **Automatic backups** group. Pick a folder with Android's folder picker (on the phone, an SD card or a synced folder of another app) and RideCtrl writes the same backup file as **Back up to a file** into it by itself, **every day** or **every week**, during the night. It keeps the newest 3, 5, 10 or 20 of its own automatic backups (named `RideCtrl-auto-<date>-<time>`) and removes older ones of those only; no other file in the folder is touched. Turn on **Encrypt with a password** to make them encrypted backups instead (restored with the same password through **Restore from a file**); that password is kept on the phone encrypted with the app's data key, like your logs, never in the settings. **Back up now** makes one straight away to check it works. The group shows when the last automatic backup was made and, if the last try failed, why (folder no longer reachable, logs that can't be opened, password that can't be read, or a write error). If your logs can't be opened, nothing is written, so an empty backup never replaces a good one. Offline like the rest of the app: an inexact nightly alarm (no new permission) checks whether a backup is due, and it is set up again after a restart. "Forgot PIN?" also deletes the saved backup password and turns automatic backups off.
- **RideCtrl in Dutch.** Every screen, message, notification, the starting lists and the yearly report now also come in Dutch (Belgian Dutch, informal "je"). RideCtrl follows your phone's language: with the phone in Dutch you get Dutch, in any other language English. There's no language setting in the app. Units, the app name and technical names stay as they are. Starting lists and checklists you add are written in the language the phone had at that moment and are yours to edit afterwards.
- **Backups include the new logs.** Backup files now also hold the jetting log, tyre log, checklists and checks. Because of that, a backup made with this version can only be restored by this version or newer; an older RideCtrl says the backup was made by a newer version instead of restoring it without the new logs. Backups from older versions restore as before. All new logs are stored in the same encrypted file as the rest of your logs.

## v0.5.0 (2026-11-21)

Built and checked by CI only: nothing in this release had been run on a phone when it was published. It is the first release built with the new build tools (Android Gradle Plugin 9, stricter code shrinking), so update over your installed version and check that your data and settings are still there.

### Security

- **CSV exports can't run as formulas in a spreadsheet.** A spreadsheet reads a cell that starts with `=`, `+`, `-` or `@` as a formula, so a note, station, shop, part name or vehicle name that happens to start like that could be calculated (or worse, run) instead of shown when you open an export. Text cells that start with `=`, `@`, a tab or a carriage return now get an apostrophe in front, which a spreadsheet shows as plain text. Text that starts with `+` or `-` gets one too, unless the whole cell is just a number (`-5`, `+3.2`), so numbers stay numbers. Number columns (odometer, litres, prices, temperatures, including negative ones) are written exactly as before. What you'll notice: a note like `- replaced the filter` is `'- replaced the filter` in the CSV file. Backups are not affected.

### Changed

- **Log pages and their edit screens do less work while you type and scroll.** The lists of fills, services, parts, mods, odometer readings, trips, temperature readings, documents and notes were filtered and sorted again every time the page was redrawn, and the add/edit screens for fills, odometer readings, temperatures, services and mods looked up the current odometer or the matching parts again at every key press. That's now worked out once and only again when your logs change. Nothing looks different.
- **Newer build tools and libraries; nothing changes in how RideCtrl looks or works.** RideCtrl is now built with the current stable toolchain: Android Gradle Plugin 8.11.1 → 9.5.1, Gradle 8.14.3 → 9.9.2, Kotlin 2.2.0 → 2.4.21 (with its Compose and serialization compiler plugins) and Compose BOM 2025.07.00 → 2026.09.00 (Compose 1.12.1, Material 3 1.4.0). The libraries move to the versions the newest Ctrl apps use: activity-compose 1.10.1 → 1.13.0, core-ktx 1.16.0 → 1.18.0, lifecycle 2.9.1 → 2.10.0, navigation-compose 2.9.1 → 2.9.8, datastore-preferences 1.1.7 → 1.3.0, kotlinx-serialization-json 1.9.0 → 1.13.0 and kotlinx-coroutines-android 1.10.2 → 1.11.0. No library was added, and the app is still Google-free (CI checks it).
- **Compiled against the Android 17 SDK.** Compose 1.12 needs `compileSdk` 37, so that goes from 36 to 37. The Android versions RideCtrl runs on and targets are unchanged (`minSdk` 35, `targetSdk` 36), so Android treats the app exactly as before.
- **The app is shrunk by a newer R8.** Android Gradle Plugin 9 compiles Kotlin itself (the separate Kotlin Android plugin is gone from the build files) and brings the R8 version that understands Kotlin 2.4. RideCtrl's own keep rules are unchanged. The newer R8 shrinks more strictly than the old one, so the release build needs a check on a phone before the next release.
- The checksums Gradle verifies every download against (`gradle/verification-metadata.xml`) were regenerated on CI for the new versions. Built and checked by CI only; not yet run on a phone.

### Project

These three change how RideCtrl is built on GitHub, not the app itself.

- **The signing key is no longer available to the build.** Until now the release key and its passwords were present in the same GitHub Actions job that runs Gradle, so any build plugin or library could in principle have read them. The build job now has no secrets at all and produces an unsigned APK. A separate job, which checks out no code and runs no Gradle, signs it with `apksigner`, and then refuses to hand it on unless it is signed by exactly the certificate published in SECURITY.md and README.md and its contents are identical to what the build job made. The key and the signature scheme (v2) are the same as before, so updates install as usual. The release step itself has not run with the new workflow yet; the next release is its first use in this repo (the same workflow already published a release of DateCtrl).
- **The build checks that the published fingerprint and the enforced one are the same.** If `build.yml`, SECURITY.md and README.md ever disagree about the signing certificate, the build fails.
- **Builds no longer use a saved Gradle cache, and the Gradle plugin portal is no longer a plugin source.** Other Ctrl apps had builds fail with "Dependency verification failed ... from repository Gradle Central Plugin Repository", and keep failing until the caches were deleted by hand. The cause was found on DateCtrl: when Maven Central can't be reached for a moment, Gradle takes the Kotlin plugin "marker" file from the plugin portal instead, the portal serves a different file under the same name, verification rightly refuses it, and the failed run then saved that state as the cache for every later run. Now every build and the weekly code scan start from a clean Gradle home, and `settings.gradle.kts` lists only Maven Central and Google's Maven for plugins; everything the build needs is there. Dependency verification itself is unchanged and as strict as before. Builds take a minute or two longer.

## v0.4.0 (2026-11-20)

**Make a backup (Backup and export) in your current version before you update.** This release encrypts your logs and photos on the phone, and an older version cannot read them afterwards. Built and checked by CI only: nothing in this release had been run on a phone when it was published.

### Security

- **Your logs and photos are now encrypted on the phone (first Ctrl app to try this).** Until now `data.json` (every vehicle, log, document and note, including plate and frame number) and the photos were ordinary files in RideCtrl's private folder, protected by Android's own storage encryption and app sandbox only. They are now also encrypted with AES-256-GCM. The key is 32 random bytes kept in memory while the app runs and stored in `data.key`, itself encrypted by an AES-256-GCM key in the Android Keystore (the phone's secure hardware, StrongBox when the phone has it) that can't be copied off the phone. It needs no PIN or fingerprint, so reminders keep working in the background, and it works the same with the app lock on or off. Everything in the app works as before; nothing new to set up. **Make a backup (Backup and export) before installing this build**, as with any change to how data is stored.
- **What stays ordinary on purpose:** backup files (a normal zip, or password-encrypted if you choose that, exactly the same format as before, with normal JPEGs inside), CSV exports, and the settings (units, currency, reminder options).
- **How your existing data is moved over, without a moment where it could be lost:**
  - *The logs:* at the first start, `data.json` is read as before. An encrypted copy is written to a temporary file and flushed to storage, read back from storage, decrypted and compared byte for byte with the original. Only if it matches does it take the place of `data.json`, in one atomic rename. There is no separate "delete the old file" step, so at every instant there is exactly one complete, readable `data.json`: the old one or the new one.
  - *The photos:* right after that, in the background, each photo is moved over the same way, one file at a time (encrypted copy, flushed, read back, compared, renamed over the original). Old and new photos work side by side, so you can use the app while it runs.
  - *If anything fails* (no working Keystore, storage full, a copy that doesn't compare equal, a rename that fails), the temporary file is removed and the original file stays in use exactly as it was. RideCtrl then simply keeps working with ordinary files and tries again at the next start.
  - *If the app is killed or the phone loses power halfway,* every file is either still the original or already the checked encrypted copy; the next start carries on with whatever is left. A leftover temporary file is overwritten or cleaned up.
  - *Both kinds are always readable:* an encrypted file starts with the marker `RIDECTRL-REST1`; a file without it is read as an ordinary file.
- **If the key is ever gone** (it lives in this phone's secure hardware, so that could only happen if Android's Keystore loses it), RideCtrl does not start empty and does not overwrite anything. It shows "Can't open your logs" with **Try again**, and leaves every file untouched; nothing is saved while that screen shows. **Start empty** (after a confirmation) sets the unreadable `data.json` and `data.key` aside under the names `data.json.unreadable` and `data.key.unreadable` instead of deleting them, so you can restore a backup. Reminders skip their check while the logs can't be opened.
- **Going back to an older build:** RideCtrl 0.3.0 and older can't read the encrypted file; they set it aside as `data.json.unreadable` and show an empty garage. If that happens, don't add anything: install this build (or a newer one) again and it puts the file back by itself, as long as no new `data.json` was written in between. Otherwise restore your backup.
- **An interrupted save is picked up again.** If the app died after writing a new `data.json.tmp` and before it replaced `data.json` (only possible on a file system that can't replace a file in one step), the complete temporary copy is now used at the next start instead of being ignored. Saves are also flushed to storage before they replace the old file.

### Changed

- **Photos scroll more smoothly.** Decoded thumbnails are kept in memory (up to an eighth of the app's memory, 48 MB at most), so a photo you scroll back to shows at once instead of being read and decoded again. Decoding still happens off the main thread. Full-screen photos aren't kept.
- **Password-protected backups need less memory.** Making an encrypted backup kept several copies of the whole backup (every photo) in memory at once; two of those copies are gone. The backup file is exactly the same format as before and restores in every version. (The whole backup still has to fit in memory once while it's encrypted; that's how the encryption works.)
- **The Garage does less work while you scroll.** The order of your vehicles, each vehicle's current odometer and what's due next are now worked out once per change to your logs or warning settings, instead of every time the list is redrawn. Nothing looks different.

### Removed

- **The home-screen widget is gone.** The widget with the odometer, the next maintenance and the Add fuel button has been removed from RideCtrl, together with everything that kept it up to date in the background. A widget that's still on your home screen stops working after the update and can be removed. The launcher shortcuts (Add fuel, Premix calculator, Add temp reading) and the reminders stay as they are. RideCtrl never had a Quick Settings tile.

## v0.3.0 (2026-11-13)

Fuel economy charts, and mileage reminders that come as soon as you log the odometer.

### New

- **Fuel economy over time.** The consumption chart in each vehicle's fuel log now follows the calendar (a few quiet months look like a gap, not like the next fill), and a dashed line with its label shows the average. It uses your units: L/100 km, or mpg with miles (US or imperial gallons, as set).
- **Best and worst full-to-full** next to the average and last consumption in the fuel log, each with its date.
- **Fuel economy for every vehicle:** the chart button at the top of the Garage opens one page with each vehicle's average side by side, then each vehicle's consumption over time with its average, how many full-tank intervals it's based on and over what distance. Tap a vehicle to open its fuel log.

### Changed

- **Mileage reminders come right away.** When a fill, an odometer reading or anything else you log brings a service within its km limit (or past it), the reminder now arrives a few seconds later instead of at the next morning's daily check. Date reminders still come with the daily check, and each reminder still comes once per state (due soon, then overdue).

### Fixed

- **Fills logged without the odometer count towards consumption.** Consumption is still only measured from full tank to full tank, but a top-up you logged without the odometer reading between those two full tanks used to be left out, which made the consumption look better than it was. It now counts towards the interval it falls in (by date), once.

## v0.2.8 (2026-11-13)

A small privacy and security update. Your logs, photos and backups work as before.

### Privacy

- **Camera originals are cleaned up straight away.** When you take a photo with the camera app, RideCtrl copies a downscaled version into its private photo folder. The camera's full-size original (which can carry location data) was left in the app's cache until the next photo; it's now deleted as soon as the photo is copied in, or right away when you cancel the camera.
- **No debug logging in the app.** Release builds now strip debug, verbose and info log messages from the app and the libraries it uses, so nothing about your vehicles can end up in the phone's system log.

### Security

- **Checked build tools.** The build now checks the Gradle download against its published checksum, so a tampered build tool can't slip into a release.

## v0.2.7 (2026-11-12)

### Changed

- **Slightly smaller download.** The bundled JetBrains Mono font (numbers, readouts and labels) no longer carries the Cyrillic, Vietnamese and maths-alphabet letters RideCtrl never shows itself, which takes about 0.1 MB off the download and 0.2 MB off the installed app. Everything looks the same; if a name or a log line shown in that font uses one of those scripts, those letters are now drawn with your phone's own font.

## v0.2.6 (2026-11-05)

### Changed

- **Needs Android 15 or newer.** Android 13 no longer gets security updates and Android 14's updates end in early 2027, so RideCtrl now supports Android 15, 16 and 17 only. On older phones the version you have keeps working, but it won't get updates.

## v0.2.5 (2026-11-05)

### Fixed

- **Password managers can fill the backup password again.** Since 0.2.4 the backup password dialog, like the lock and PIN screens, was hidden from apps that use accessibility access without being an accessibility tool, which includes password managers that fill passwords that way. Now only the lock and PIN screens are hidden from them; the backup password dialog and the delete and restore confirmations work with those apps as before. Other apps' floating windows are still hidden over all of them, as in 0.2.4, and TalkBack works everywhere.

## v0.2.4 (2026-11-05)

### Security

- **No overlays over the lock screen and other sensitive screens.** While the lock screen, a PIN screen (turning the lock on or off, changing the PIN), "Forgot PIN?", the backup password dialog or a delete or restore confirmation is showing, other apps' floating windows (chat heads, screen overlays) are hidden over it, so no other app can cover it or put a fake screen on top. They come back as soon as that screen closes, and work as usual everywhere else. This uses a new install-time permission, "Hide other apps' floating windows"; there's no prompt.
- **PIN and password screens hidden from accessibility misuse.** On Android 14 and newer, those same screens and dialogs are marked as sensitive, so apps that misuse accessibility access can't read them. Real accessibility tools such as TalkBack keep working.
- **Stricter intents from other apps.** On Android 16 and newer, other apps can only open RideCtrl with an intent that really matches it. The Add fuel, Premix calculator and Add temp reading launcher shortcuts are now declared for this, so they, the widget and reminders work as before.

### Project

- **Checked dependencies:** every library and build plugin download is now checked against sha256 checksums in `gradle/verification-metadata.xml`, and the build fails on any mismatch.
- **Verifiable releases:** this is the first release with a signed build provenance attestation and the APK's SHA-256 in the release notes. The README explains how to check a download with `gh attestation verify`.

## Project updates (2026-11-05, workflows)

No new app version: these changes are to the repo's build workflows only.

### Project

- **Signed build provenance:** every release from now on gets a GitHub build attestation, signed through Sigstore, which proves the APK was built by this repo's workflow from the tagged commit. You can check it with `gh attestation verify`.
- **Checksum in the release notes:** the release notes end with the APK's SHA-256, so you can check a download before installing it.
- **Least privilege:** the workflows get no permissions by default; each job gets only what it needs, and only the release job can write to the repo.
- **Workflow security check:** a new zizmor check runs on every change to the workflows, offline, with zizmor pinned by its checksum.
- **Code scanning:** CodeQL analyses the app's code every week and on every app change; results go to the repo's Security tab.
- **Dependency checksums:** a new manually started workflow writes `gradle/verification-metadata.xml`, the list of sha256 checksums every library and build plugin download is checked against.

## v0.2.3 (2026-11-05)

### Security

- **Turning the app lock on now also hides reminders already in your notifications.** Reminders posted before you set a PIN kept showing what was due on which vehicle (for example "Oil change overdue" with the km and date) until you dismissed them. As soon as the lock is turned on they're replaced by the same "Something is due. Open RideCtrl to see what." text that reminders get while the lock is on, without the vehicle name. Tapping one still opens the same maintenance or documents screen, behind the lock.

## Project updates (2026-11-05)

No new app version: these changes are to the repo, its build checks and its documentation only.

### Project

- **README:** the permissions table also lists the app-internal permission AndroidX adds (it only lets RideCtrl talk to itself and isn't something you grant), and the Ctrl series list has all 28 apps, including CallCtrl, ClockCtrl, ContactCtrl, DateCtrl, LijnCtrl, MailCtrl, RecorderCtrl and TextCtrl.
- **Build:** every build now also checks that the Gradle wrapper in the repo hasn't been tampered with, before anything is compiled.
- **Repo:** `.gitignore` also keeps `google-services.json` out of the repo, next to the signing files it already covered.

## Project updates (2026-11-03)

### Project

- **README:** the Ctrl series list now links to ChatCtrl, the Matrix chat app in the series. No app changes, so no new version.
- **README:** the Ctrl series list now includes SumCtrl, the offline calculator, unit converter and work-tools app. No app changes, so no new version.

## v0.2.2 (2026-11-02)

A security and safety update for the widget and for restoring backups, plus a new security policy and issue forms on GitHub.

### Security

- **The widget hides your data while the app lock is on.** Before, the home-screen widget kept showing the main vehicle's name, odometer and next maintenance item even with the app lock on. Now it only says "Locked" until you turn the lock off, and its buttons open RideCtrl's lock screen first. It updates as soon as you turn the lock on or off.
- **Reminders don't say what's due while the app lock is on.** With the lock on, a reminder in the notification shade now only says "RideCtrl reminder" and "Something is due" (the lock screen already hid the details). Tap it and unlock to see which item or document it is.
- **Safer restore from a backup file.** RideCtrl now refuses a backup whose contents unpack to far more than the file itself (a file built to fill up your phone's memory), and a backup with duplicate entries or odd photo names that RideCtrl never writes. Nothing on the phone changes when a file is refused. Backups made by RideCtrl restore exactly as before.

### Fixed

- **A huge km interval no longer closes the app.** A service item with an enormous km interval (for example a typo with many extra zeros) made the expected due date run off the end of the calendar, which crashed the Garage, the vehicle dashboard, the widget and the reminder check. The expected date is now capped at 100 years ahead.

### Project

- New [SECURITY.md](SECURITY.md): how to report a security problem privately, and the release key's fingerprint.
- New issue forms on GitHub for bug reports and feature requests, with a private link for security problems.
- README: a beginner-friendly install step (which file to tap on the Releases page), a new "Is it safe to install?" section with the signing fingerprint and every permission explained, "How RideCtrl is made", the full Ctrl series list, and the "Coming soon" screenshots section removed.

## v0.2.1 (2026-11-02)

A fix for bottom sheets.

### Fixed

- **Bottom sheets no longer show a stray grey box/outline.** Every bottom sheet (the pickers and option sheets) drew its 1dp grey border in the wrong place: a grey rectangle partway down the open sheet, cutting across the rows, and a stray rounded outline near the top of the screen. Material's bottom sheet applies an outside border before it moves the sheet into place, so the border stayed behind. The border is now gone: sheets are the plain surface colour with 26dp rounded top corners and no outline, and the dimmed background already sets them apart. Their colour, shape, drag handle, dimmed background and behaviour are unchanged.

### Unchanged

- Dialogs keep their 1dp border; they don't slide, so theirs was always drawn in the right place.
- Checked everything else that slides or moves (the bottom tab bar's slide in/out and the app lock's PIN shake): their borders sit inside the moving content, so they were already correct.

## v0.2.0 (2026-10-31)

RideCtrl is complete: every log, the premix calculator, reminders, costs, backup, the widget and shortcuts. Everything still stays on your phone, with no internet permission.

### New

- **Garage:** add your vehicles with a photo, name, make, model, year, engine type (2-stroke premix, 2-stroke injection, 4-stroke or electric), plate, VIN/frame number, purchase date and price, odometer and notes. The main vehicle is the big card on top; the others are listed below with a warning when something is due.
- **Vehicle dashboard:** the odometer, the next three maintenance items with their state, consumption, running cost per km, total running cost and the last temperature reading, with quick-add buttons for **Fuel**, **Odometer**, **Service**, **Temp** and **Note**. The VIN stays hidden until you tap it.
- **Fuel log:** date, odometer, amount, price per litre *or* total paid (the other one is worked out), station, full tank or not, premix ratio and oil cost. Consumption (L/100 km and km/L, or mpg with miles) is only measured between two full tanks, so partial fills don't throw it off. Also cost per km, total spent, a consumption chart, and spend per month or per year (tap to switch).
- **Premix calculator** (Tools tab, the fuel log and a launcher shortcut): presets 25:1, 32:1, 40:1 and 50:1 or your own ratio, fuel to oil in ml, and **Reverse** (how much fuel the oil you have is good for). Big numbers for the pump. It starts from the vehicle's own ratio and oil, and can save a new one. When you log a fill on a premix vehicle, the oil to add is shown straight away.
- **Maintenance:** service items with your own interval in km and/or months or days, whichever comes first. New 2-stroke vehicles can start with the scooter list (spark plug, drive belt, variator rollers/sliders, clutch shoes and bell, gear oil, air filter, fuel filter, brakes front and rear, brake fluid, tyres front and rear, carburettor, exhaust decoke, cable lubrication, battery) with **every interval blank**: nothing is presented as a manufacturer figure. Each item shows OK, Soon or Overdue in colour, with km left and the due date.
- **Service records:** date, odometer, items done, parts from your inventory, other parts cost, labour, done by you or a shop, photos and notes. Logging a record resets the next due of every item in it.
- **Parts inventory** (Tools tab): name, brand, part number, where bought, price each, quantity, which vehicles it fits and an optional low-stock warning. Parts used in a service or mod come out of stock automatically, and go back in if you remove them again.
- **Mods log:** what changed, date, odometer, description, inventory parts, other cost, before and after photos, and tuning results.
- **Specs sheet** per vehicle: tyre sizes and pressures, plug type and gap, main and pilot jet, needle clip, roller weights, belt part number, bulbs, gear oil, 2-stroke oil, tank capacity, brake fluid, torque values (N·m) and other. Every field is yours to fill in, each with a "source / notes" box.
- **Temperature log** for your gauge: temperature, date and time, odometer, outside temperature, riding (city, highway, uphill, idling, mixed) and your setup (for example the jetting). A chart over time, and min/avg/max per setup to compare before and after a change. A new reading starts with the last setup.
- **Odometer and trips:** odometer readings (also taken from fuel, service, mod and temperature entries), your average km per day and per month, the distance ridden, and simple trips (date, distance, purpose) without any location tracking. A lower odometer is allowed with a warning, for gauge swaps; ridden distance only counts increases.
- **Documents:** insurance, registration/plate, inspection or anything else, with expiry date, how many days ahead to warn, cost and photos of the papers.
- **Notes** per vehicle.
- **Costs:** total cost of ownership (purchase, fuel, oil, maintenance, parts, mods and documents), running cost, cost per km ridden, and charts per category and per year.
- **Reminders:** a local notification when a service item or document becomes due soon or overdue. Km-based items are estimated from your average km per day (last 90 days). RideCtrl checks once a day with one inexact alarm, so it needs no exact-alarm permission, and it re-arms after a restart. Choose how far ahead to warn (days and km) under **Settings > Reminders**, where a row also opens the battery settings: on OPPO (ColorOS) and similar phones, allow RideCtrl to run in the background or the daily check may not run. On the lock screen a reminder only says "RideCtrl reminder".
- **Backup and export** (Tools tab or the You page): back up everything, including photos, to one file through Android's file picker, or as an **encrypted backup** with a password (AES-256-GCM, key from PBKDF2-HMAC-SHA256 with 600,000 rounds). Restore checks the whole file first and asks before replacing anything. **CSV export** of the fuel log, services, parts and temperature readings for spreadsheets.
- **Home-screen widget:** the main vehicle's odometer and next maintenance due, with an **Add fuel** button.
- **App shortcuts** (long-press the app icon): Add fuel, Premix calculator and Add temp reading.
- **Main vehicle:** choose it on a vehicle's dashboard or under Settings > Reminders; the widget and shortcuts use it.
- **Photos** come from Android's photo picker or your camera app, so RideCtrl needs no camera or storage permission. They're kept in RideCtrl's private storage.
- Every number field takes a comma or a period as the decimal separator.

### Changed

- The Garage and Tools tabs replace the placeholders from 0.1.0.
- Settings has a new **Reminders** section.
- The README describes the complete app, with getting started, reminders on OPPO (ColorOS) and backup sections, and the CtrlF-Droid install button.

### Security

- New permissions: **notifications** (Android asks before the first reminder) and **run at startup** (only to re-arm the daily reminder check after a restart). Still **no internet permission**, and no camera or storage permission.
- The backup never contains the app lock's PIN or fingerprint keys.

## v0.1.0 (2026-10-31)

The first RideCtrl release: the app's foundation. Vehicles and logs arrive in the next releases.

### New

- **Garage and Tools tabs**, with the shared Ctrl bottom bar (a side rail on tablets and unfolded foldables). Both show what's coming until vehicles and the premix calculator land.
- **Profile page and Settings**: tap the profile picture at the top right to open the You page, then **Settings**. There is no settings tab or gear icon, as in every Ctrl app.
- **Units and currency** under **Settings > Units**: distance in kilometres or miles, fuel in litres, US gallons or imperial gallons, temperature in °C or °F, and the currency used for every amount (euro by default). RideCtrl stores everything in metric, so switching units never changes your logs.
- **App lock**, the same as in every Ctrl app: its own app PIN of at least 6 digits, optional fingerprint unlock (strong biometrics only), a waiting time after 5 wrong PINs, and a choice of when it locks again. Forgetting the PIN deletes everything on the phone and turns the lock off.
- **Hide in screenshots** and **Hide in recent apps**: two separate switches under **Settings > Privacy and security**, both off by default.
- **Ctrl / Signal look**: dark and light, following your phone's dark theme setting, with the violet accent and bundled Space Grotesk and JetBrains Mono fonts. New gauge app icon, with a themed version for Android's themed icons.

### Security

- **Fully offline:** RideCtrl has no internet permission, and every build now checks the APK has no network permission and that no Google library is included.
- **No Google code at all:** the small Guava library that two AndroidX components bring along is left out, together with the baseline-profile installer that needed it (it only speeds up the first launches after an update and talks to app-store tooling).
- **Telemetry-free:** no analytics, crash reporting or tracking of any kind.
- RideCtrl is left out of Android's cloud backup and phone-to-phone transfer. Only 64-bit ARM phones (arm64-v8a) are supported.
