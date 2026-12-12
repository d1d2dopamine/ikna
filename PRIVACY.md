# Privacy

ikna has no hosted account service and no analytics. Learning data is stored on
your device. Paired-device synchronization is off by default and runs while the
apps are active. It tries a direct local connection first; an optional internet
relay can be used if you configure one.

## What leaves your device

Public downloads use ordinary requests without your review history:

| Request | When | What is transferred |
| --- | --- | --- |
| Update check | When enabled, at most daily, or explicitly requested | Public release metadata |
| Update download | When requested | Release APK |
| Catalogue index/deck | When opened or selected | Public catalogue files |
| Direct paired-device sync | After explicit enablement and pairing, while apps are active | Encrypted installed-deck/card/context data and active review/undo history for preview; compatible content and learning changes after the applicable approval |
| Optional internet relay | When configured and the direct connection is unavailable, while apps are active | End-to-end encrypted pairing or sync messages, plus opaque routing IDs; the host or proxy can also see ordinary connection metadata such as IP addresses and request times |

No relay is configured by default. If you enter one, ikna encrypts the message
contents on the device before sending them to the relay over HTTPS. The bundled
relay implementations queue only ciphertext in memory, do not persist queued
messages, and do not deliver chunks after their 30-second expiry. A relay host
or proxy can keep its own logs; only use a relay you trust. See the
[relay setup and limits](tools/relay/README.md).

Pairing lets the devices exchange data for the preview. Learning data changes
only through the approval flow described in [sync scope and recovery](docs/contracts/SYNC-PROFILES-0.12.md).
Keep pairing invitations secret and out of bug reports. Disabling updates does
not disable sync. To stop sync, disable it or revoke the pairing in Settings.
See also [updates](docs/contracts/UPDATES.md) and [sources](docs/contracts/SOURCES.md).

## What is stored, and where

| Data | Where it lives |
| --- | --- |
| Your answers, card schedules, word-level state, daily counts | `ikna.db` or the selected UUID-named private profile database |
| Settings: theme, colours, font, language and platform options | ikna's data directory |
| A font you imported | copied into ikna's data directory |
| Android review/settings export | `Documents/ikna/`, on your own device |
| Desktop data | `%APPDATA%\Ikna` on Windows; `~/.ikna` on Linux |
| Android widget text | Android private storage |
| Pairing certificate/private key, peer credentials and local sync configuration | Private `device-sync` directory; excluded from ordinary exports and Android transfer rules |

On Android, the export in `Documents/ikna/` is deliberately outside the app
sandbox so it can survive an uninstall and a new phone. On desktop, cards and
settings live outside the program files and a complete portable backup can be
written to a location you choose. Ordinary exports are not automatically uploaded. If you separately enable paired
sync, profile content and the active review journal are exchanged with the paired device as described above.

Profile adoption retains the previous private database for explicit recovery. It does not create a backup of device settings or media. The explicit erase-everything action also clears retained and unfinished profile databases, with partial failures reported. Its automatic export covers only the current profile. Nonsecret slot origin metadata remains; it contains no learner content and grants no sync permission. This is application-level deletion, not a forensic secure-erasure guarantee. Database selection uses a separate nonsecret SQLite journal.

## Android cloud backup

Android can copy an app's data into your Google account automatically. Ikna turns
that off (`android:allowBackup="false"`), and `res/xml/data_extraction_rules.xml`
excludes `ikna.db` from cloud backup explicitly. These rules do not include the review log in cloud backup. Optional paired-device
sync is a separate explicit transfer of learning history.

Direct device-to-device transfer, the copy Android makes during setup when you
move to a new phone, is still allowed: it goes straight to the new device with no
server in between. The extraction rules list shared preferences for cloud backup; actual OS behavior
also depends on the manifest and platform. The transfer rules include the legacy database and the dedicated `sync-profiles` database directory, including retained recovery databases and SQLite sidecars. Pairing keys and consent configuration are not included; a new pairing and preview are required. Actual operating-system transfer has not been verified on physical devices.

You can also move history through an explicit export in `Documents/ikna/` or the
paired-device synchronization controls. Reset-generation recovery rules are
described in the sync documentation.

## Speech

On Android, reading a chunk aloud uses a speech engine installed on your phone, through the
platform's own text-to-speech interface. Ikna does not ship a voice, does not
download one, and does not send text to any online service. Which engine you have
installed, and what that engine does, is between you and its author; a fully
offline engine is the reason this feature is built the way it is.

The app asks the system which speech services are installed
(`<queries>` in the manifest) purely so it can tell whether the speak mark should
appear at all.

## Android permissions

- **Camera** — optional, requested only when you tap *Scan QR* inside local
  device sync. Used strictly on-device to read an Ikna pairing QR code without
  leaving the app; no camera frames are saved or sent anywhere. Refuse it and
  manual code entry or offline `.ikna-sync` files continue to work unchanged.
- **Notifications** — the daily reminder. Refuse it and the rest of the app works
  unchanged.
- **Internet** — public downloads and separately enabled device sync: direct
  local connections and, if configured, encrypted exchanges over the relay.
- **Requesting an install** — the right to hand a downloaded APK to the system
  installer, which then shows its own prompt and checks the signature itself. It
  installs nothing on its own, and Android makes you allow it per app.

That is the whole list, and each one is explained where it is declared, in
`app/src/main/AndroidManifest.xml`.

## Crash reports

There are none. If the app crashes, nobody is told, including us. Open an issue
with what you were doing and, if you can, the log from `adb logcat`.

## Local Anki import

Anki packages selected for import are copied only into ikna's private cache for parsing and are deleted after the attempt. The original document is not modified. Card text, deck names, review history and compatibility reports are not uploaded by the importer. Imported scripts and styles are discarded rather than executed. Android's document picker remains the only file-access boundary.
