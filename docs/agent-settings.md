# Settings for AI agents

Every GrammarFix setting lives in one JSON file. The format is
[settings.schema.json](settings.schema.json); [settings.example.json](settings.example.json) is a
full example. GrammarFix is offline and has no account, so this file is the whole configuration.

## Android over adb

The app reads and writes the file in its own external files folder. Only the app and adb can write
there, so no permission or exported component is involved.

```sh
PKG=com.raghavsatyadev.grammarfix   # debug builds: com.raghavsatyadev.grammarfix.debug
DIR=/sdcard/Android/data/$PKG/files

# Read every current setting (rewritten each time the app opens or leaves the screen)
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1
adb pull $DIR/settings.current.json

# Change settings: send only the fields to change, or a whole exported file
adb push my-settings.json $DIR/settings-import.json
adb shell monkey -p $PKG -c android.intent.category.LAUNCHER 1   # applied when the app resumes

# Check what happened
adb pull $DIR/settings-import.result.json
```

`settings-import.result.json` looks like
`{"ok": true, "applied": ["..."], "ignored": [], "errors": []}`. A field that fails a check is
listed in `errors` and skipped; the other fields still apply. Unknown keys are listed in `ignored`.
After an import the dropped file is renamed to `settings-import.applied.json`.

The folder is created the first time the app starts, so open the app once before the first push. If
the app is already on screen, send it to the background and back to apply a new file.
