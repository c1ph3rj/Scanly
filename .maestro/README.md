# Maestro UI tests

These flows drive the installed debug app the way a person does: taps, typing, the system photo
picker and the system file picker.

## Run

Needs [Maestro](https://maestro.mobile.dev), adb, PowerShell 7, Python with Pillow
(`python -m pip install pillow`), and one connected device or emulator with its language set to English.

```powershell
.maestro/run.ps1              # every flow, on the installed debug app
.maestro/run.ps1 -Build       # build and install the debug app first
.maestro/run.ps1 -Flow 04,06  # only the flows whose file name starts with 04 or 06
.maestro/run.ps1 -Tags smoke  # only flows with a tag
```

The whole suite takes 60 to 90 minutes on the emulator. The exit code is 0 only when every flow passed. Results are in `build/maestro/`: `report.xml` (JUnit)
and, per run, `runs/<time>/<flow>/` with logs, and a screenshot of the failed step.

Use the script rather than plain `maestro test`: the flows need the documents and values it prepares.

## What the script does to the device

Every flow starts Scanly with cleared data. The script first copies the app's data aside, on the
device and in `build/maestro/backups/` on this computer, and puts it back at the end. It then writes
everything to disk and compares every file with the original; the run fails if anything differs. The copy on
this computer is never deleted by the script, so remove old ones yourself. `gradlew clean` may remove them
too. Don't use the suite on a device whose documents exist nowhere else. The script refuses to run on a release build,
whose data can't be copied. It also turns animations off during the run, and afterwards resets
the screen size and airplane mode and removes every file the run created.

Don't leave out `sync` when restoring by hand: stopping the emulator soon after a restore without it
leaves the restored files empty.

If a run is killed and can't clean up, the next run stops and names the backup that is still there. To
put it back:

```powershell
adb shell pm clear in.c1ph3rj.scanly
adb shell "cat /data/local/tmp/scanly-maestro-backup.tar | run-as in.c1ph3rj.scanly tar -xf - && sync"
adb shell rm /data/local/tmp/scanly-maestro-backup.tar
```

## Flows

| Flow | Checks | Tags |
| --- | --- | --- |
| 01 Onboarding | Language search, pages, Back, camera declined, shown only once | smoke |
| 02 Navigation | Every tab, and search | smoke |
| 03 Import and rename | Photo to document, rename, still there after a restart | smoke, documents |
| 04 Page editor | Filter and crop are saved; unsaved changes ask first | documents |
| 05 Text and search | This run's words are read from the page and found by search | documents, ocr |
| 06 Export PDF | Two pages saved to Downloads/Scanly, and that file opens with two pages | smoke, documents, export |
| 07 Folders | Create, move a document in, delete only the folder | documents |
| 08 Recently deleted | Restore, delete forever | documents |
| 09 PDF tools | Read a PDF from the phone, merge two into one | tools |
| 10 QR code | Create a code with camera access declined | smoke, tools |
| 11 Settings | Theme survives a restart, language changes and changes back | settings |
| 12 Help | Hold a tool to open its help, search help | settings |
| 13 Camera scan | Open the camera, capture a page, open the document | camera |
| 14 Split PDF | Every page, save all parts, extract one page | tools |
| 15 Compress PDF | Smaller file, saved, still two pages | tools |
| 16 PDF password | Lock, wrong password refused, right one removes it | tools |
| 17 Watermark PDF | Preset text on every page | tools |
| 18 Sign PDF | Signature, date and checkbox on two pages | tools, sign |
| 19 PDF to JPG | Pages saved as images | tools |
| 20 Add PDF to library | PDF becomes a document whose text is read | tools, ocr |
| 21 QR from photo and history | Save a code, read it from the gallery, clear history | tools |
| 22 Image to text | Correct text, restore it, text on the page, copy and paste | tools, ocr |
| 23 My signatures | Signature and initials, kept after a restart, delete | tools, sign |
| 24 Page changes | Reorder, add, delete, undo, restore a page | documents |
| 25 Retake page | Replace a page from the camera | documents, camera |
| 26 Editor tools | Adjust and reset, AI Detect, one filter for all pages | documents |
| 27 Split document | One document becomes two, original kept | documents |
| 28 Sign document | Sign a page, open the marks again | documents, sign |
| 29 Tags | Create, filter by, rename, delete | documents |
| 30 Export options | Password, page numbers, A4, ZIP, share sheet | documents, export |
| 31 Folder actions | New folder from a document, rename, export, delete with documents | documents, export |
| 32 Library view | Sort, list view, undo a delete | documents |
| 33 Storage | Remove empty folders, clear all data | settings |
| 34 Naming templates | Add and delete | settings |
| 35 More settings | Pip, detection, recognition engine, widgets, feedback, legal | settings |
| 36 ID card and book scan | Front and back, book page | camera |
| 37 Files from other apps | Shared photo, opened PDF, launcher shortcuts | launch |
| 38 Screen sizes | Foldable, tablet and landscape, changed while running | layout |
| 39 Offline | Import, read and export in airplane mode | smoke, documents, ocr |
| 40 AI tools | On for new pages, Change from Filters, with a filter on top, all pages, off again | documents |

Needs a real phone, because the emulator's camera shows a made-up scene: finding page and card edges,
auto-capture, and scanning a QR code with the camera.

Not covered either: placing a widget on the home screen, choosing another save folder, uploading a
signature from a photo, the model benchmark, sending feedback or a rating, app updates, and languages
other than English and French.

## Write a flow

- Start with `subflows/start-clean.yaml`, so a flow never depends on another one.
- Select by test tag (`id:`), which `MainActivity` exposes. Use text where there is no tag.
- Call `hideKeyboard` before tapping `Back`: the keyboard has its own button with that name.
- Wait for what should appear with `extendedWaitUntil`, not for a fixed time.
- For something Maestro has no command for, such as sharing a file from another app, add an action to
  `support/device_bridge.py` and call it with `support/device.js`. Flow 37 shows how.
- Give a button its `index:` when a title has the same words, and check the result, not just the tap.
- Test documents come from `support/generate_fixtures.py`, with new words on every run. Their values
  reach the flows as `SHOP`, `CUSTOMER`, `SECOND_WORD` and `RUN_ID`.
