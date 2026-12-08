package dev.ikna.data.export

import dev.ikna.data.prefs.IknaSettings
import dev.ikna.data.prefs.LANGUAGE_SYSTEM
import dev.ikna.data.prefs.SettingsStore
import dev.ikna.data.prefs.DEFAULT_PALETTE_ID
import dev.ikna.data.prefs.DEFAULT_HOTKEYS
import dev.ikna.data.prefs.ThemeMode
import dev.ikna.data.prefs.FontMode
import dev.ikna.data.prefs.IknaAppearanceVariant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * The other half of a backup.
 *
 * The review log is the part that cannot be recreated, and it was already being
 * exported. But restoring it onto a fresh install gave back every card and every
 * date and none of the look: theme, the four custom colours and the chosen font
 * all had to be typed in again from memory. Small, and exactly the kind of small
 * that makes a restore feel like it did not work.
 *
 * Kept in a separate file from the log on purpose. The log is one JSON object per
 * line and a restore reads it line by line; mixing a settings record into it
 * would make every version of the restore count that line as a damaged answer.
 *
 * The font file itself is not included — it is the user's own file, it can be
 * megabytes, and it lives wherever they picked it from. Its name is remembered so
 * a restore can say which font to pick again.
 */

const val SETTINGS_BACKUP_KIND = "ikna-settings"

@Serializable
data class SettingsSnapshot(
    /*
     * No default here, on purpose, and it is the only field without one.
     *
     * Every other field has a default so that a file written by a newer build
     * still opens in an older one. But a default on this field meant that any
     * JSON object at all decoded into a complete, valid-looking snapshot:
     * unknown keys were ignored, missing keys were filled in, and the marker the
     * check relies on was invented by the parser. A line of the review log
     * decoded into "settings" whose every value was a default — so restoring the
     * wrong file of the two would have quietly reset the theme, the four custom
     * colours and the font instead of refusing.
     *
     * A settings file has to say that it is one.
     */
    val kind: String,
    val version: Int = 1,
    /** Developer-sandbox settings are useful for bug reports but never restorable as real data. */
    val synthetic: Boolean = false,
    val theme: String = ThemeMode.DARK.name,
    // A file written before palettes existed has no id in it, and the default is
    // the right answer for it: that build had exactly one dark scheme, and the
    // palette that carries it forward is the default one.
    val paletteId: String = DEFAULT_PALETTE_ID,
    val appIconId: String? = null,
    val customBackground: Int = 0,
    val customInk: Int = 0,
    val customMuted: Int = 0,
    val customAccent: Int = 0,
    val manualLoad: Int = 40,
    val language: String = LANGUAGE_SYSTEM,
    val autoLoad: Boolean = true,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val haptics: Boolean = true,
    val animations: Boolean = true,
    val uiSounds: Boolean? = null,
    val autoExport: Boolean = true,
    // Off, matching the setting's own default. A file from an older build has no
    // such field, and a missing field must not be able to switch speech on for
    // someone who never asked for it.
    val speech: Boolean = false,
    // On, matching the setting's own default: a file written before the phone
    // voice could be switched off must not silence the install that reads it.
    //
    // A speed, a pitch and a voice per language written by an older build are
    // still in such a file. They are ignored rather than converted, which is
    // what ignoreUnknownKeys is for: dropping a field must never cost somebody
    // the rest of their settings.
    val phoneVoice: Boolean = true,
    val autoSpeakEvery: Boolean = false,
    val fontMode: String = "",
    val fontName: String = "",
    val appearanceVariant: String = "",
    // Navigation preferences use the defaults of a fresh install.
    val leftHanded: Boolean = false,
    val homeDockAtTop: Boolean? = null,
    val homeDockFullWidth: Boolean? = null,
    val desktopCompactSidebar: Boolean? = null,
    val deckBackground: String? = null,
    val deckBackgroundAnimation: Boolean? = null,
    val cardSurfaceStyle: String? = null,
    val cardTextAlign: String? = null,
    val cardFontScale: String? = null,
    val cardMinimalChrome: Boolean? = null,
    // Deck icons and colours. They name decks by id, so a restore onto an install
    // without those decks simply carries a line nothing reads -- which is right:
    // importing the deck again gives it its square back.
    val deckLooks: String = "",
    // Which transcription each deck shows. Named by deck id like the looks
    // above, so a restore onto an install without those decks carries a line
    // nothing reads -- which is right: installing the deck again gives it back.
    val deckPhonetics: String = "",
    // The learner's own corrections. Restoring a backup without them would
    // put every card they threw away back into circulation.
    val suppressed: String = "",
    // Desktop review keys are portable token names, not machine key codes.
    val hotkeys: String = DEFAULT_HOTKEYS,
    val profileName: String = "",
    val profileBio: String = "",
    val profileAvatar: String = "",
    val profileBanner: String = ""
)

object SettingsBackup {

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun snapshotOf(settings: IknaSettings, synthetic: Boolean = false): SettingsSnapshot = SettingsSnapshot(
        kind = SETTINGS_BACKUP_KIND,
        synthetic = synthetic,
        theme = settings.theme.name,
        paletteId = settings.paletteId,
        appIconId = settings.appIconId,
        customBackground = settings.customBackground,
        customInk = settings.customInk,
        customMuted = settings.customMuted,
        customAccent = settings.customAccent,
        manualLoad = settings.manualLoad,
        language = settings.language,
        autoLoad = settings.autoLoad,
        reminderEnabled = settings.reminderEnabled,
        reminderHour = settings.reminderHour,
        reminderMinute = settings.reminderMinute,
        haptics = settings.haptics,
        animations = settings.animations,
        uiSounds = settings.uiSounds,
        autoExport = settings.autoExport,
        speech = settings.speechEnabled,
        phoneVoice = settings.phoneVoice,
        autoSpeakEvery = settings.autoSpeakEvery,
        fontMode = settings.fontMode.name,
        fontName = settings.fontName,
        appearanceVariant = settings.appearanceVariant.name,
        leftHanded = settings.leftHanded,
        homeDockAtTop = settings.homeDockAtTop,
        homeDockFullWidth = settings.homeDockFullWidth,
        desktopCompactSidebar = settings.desktopCompactSidebar,
        deckBackground = settings.deckBackground.name,
        deckBackgroundAnimation = settings.deckBackgroundAnimation,
        cardSurfaceStyle = settings.cardSurfaceStyle.name,
        cardTextAlign = settings.cardTextAlign.name,
        cardFontScale = settings.cardFontScale.name,
        cardMinimalChrome = settings.cardMinimalChrome,
        deckLooks = settings.deckLooks,
        deckPhonetics = settings.deckPhonetics,
        suppressed = settings.suppressed,
        hotkeys = settings.hotkeys,
        profileName = settings.profileName,
        profileBio = settings.profileBio,
        profileAvatar = settings.profileAvatar,
        profileBanner = settings.profileBanner
    )

    fun encode(settings: IknaSettings, synthetic: Boolean = false): String = json.encodeToString(
        SettingsSnapshot.serializer(),
        snapshotOf(settings, synthetic)
    )

    /**
     * Returns null for anything that is not one of our settings files.
     *
     * Two guards, because they fail on different inputs: a missing `kind` makes
     * the parser throw, and a `kind` belonging to some other tool makes the
     * check below reject it.
     */
    fun decode(text: String): SettingsSnapshot? =
        runCatching { json.decodeFromString(SettingsSnapshot.serializer(), text) }
            .getOrNull()
            ?.takeIf { it.kind == SETTINGS_BACKUP_KIND && !it.synthetic }

    /**
     * Cheap check used to route a picked file to the right restore path, so the
     * user does not have to remember which of the two files is which.
     */
    fun looksLikeSettings(text: String): Boolean = text.take(400).contains(SETTINGS_BACKUP_KIND)

    /**
     * Writes the snapshot back into settings.
     *
     * The font comes back as a name only: the file was the user's and may be
     * gone, so the message says which one to pick again rather than pretending
     * it was restored.
     */
    suspend fun apply(store: SettingsStore, snapshot: SettingsSnapshot) {
        require(!snapshot.synthetic) { "Synthetic developer settings cannot be restored" }
        // Experiments require consent on this installation, never in a backup.
        store.setDerivedGrading(false)
        store.disableLocalOptimizer()
        val theme = runCatching { ThemeMode.valueOf(snapshot.theme) }.getOrDefault(ThemeMode.DARK)

        store.setCustomColors(
            background = snapshot.customBackground,
            ink = snapshot.customInk,
            muted = snapshot.customMuted,
            accent = snapshot.customAccent
        )
        store.setPalette(snapshot.paletteId)
        snapshot.appIconId?.takeIf { it.isNotBlank() }?.let { store.setAppIcon(it) }
        store.setTheme(theme)
        if (snapshot.autoLoad) store.setAutoLoad(true) else store.setManualLoad(snapshot.manualLoad)
        store.setLanguage(snapshot.language)
        store.setReminder(snapshot.reminderEnabled, snapshot.reminderHour, snapshot.reminderMinute)
        store.setHaptics(snapshot.haptics)
        store.setAnimations(snapshot.animations)
        snapshot.uiSounds?.let { store.setUiSounds(it) }
        store.setAutoExport(snapshot.autoExport)
        store.setSpeechEnabled(snapshot.speech)
        store.setPhoneVoice(snapshot.phoneVoice)
        store.setAutoSpeakEvery(snapshot.autoSpeakEvery)
        store.setFontName(snapshot.fontName)
        // "SYSTEM" was retired from FontMode; a backup made on the system face
        // restores onto Geologica rather than resurrecting the removed mode.
        val fontMode = snapshot.fontMode.takeIf { it.isNotBlank() }?.let { name ->
            if (name == "SYSTEM") FontMode.GEOLOGICA
            else runCatching { FontMode.valueOf(name) }.getOrNull()
        } ?: if (snapshot.fontName.isNotBlank()) FontMode.CUSTOM else FontMode.GEOLOGICA
        store.setFontMode(fontMode)
        // An unknown appearance variant reads as the shipped angular system.
        store.setAppearanceVariant(
            snapshot.appearanceVariant.takeIf { it.isNotBlank() }?.let { name ->
                runCatching { IknaAppearanceVariant.valueOf(name) }.getOrNull()
            } ?: IknaAppearanceVariant.ANGULAR
        )
        store.setLeftHanded(snapshot.leftHanded)
        snapshot.homeDockAtTop?.let { store.setHomeDockAtTop(it) }
        snapshot.homeDockFullWidth?.let { store.setHomeDockFullWidth(it) }
        snapshot.desktopCompactSidebar?.let { store.setDesktopCompactSidebar(it) }
        dev.ikna.data.prefs.DeckBackground.entries.firstOrNull { it.name == snapshot.deckBackground }
            ?.let { store.setDeckBackground(it) }
        snapshot.deckBackgroundAnimation?.let { store.setDeckBackgroundAnimation(it) }
        dev.ikna.data.prefs.CardSurfaceStyle.entries.firstOrNull { it.name == snapshot.cardSurfaceStyle }
            ?.let { store.setCardSurfaceStyle(it) }
        dev.ikna.data.prefs.CardTextAlign.entries.firstOrNull { it.name == snapshot.cardTextAlign }
            ?.let { store.setCardTextAlign(it) }
        dev.ikna.data.prefs.CardFontScale.entries.firstOrNull { it.name == snapshot.cardFontScale }
            ?.let { store.setCardFontScale(it) }
        snapshot.cardMinimalChrome?.let { store.setCardMinimalChrome(it) }
        store.setDeckLooks(snapshot.deckLooks)
        store.setDeckPhonetics(snapshot.deckPhonetics)
        store.setSuppressed(snapshot.suppressed)
        store.setHotkeys(snapshot.hotkeys)
        store.setProfileName(snapshot.profileName)
        store.setProfileBio(snapshot.profileBio)
        store.setProfileAvatar(snapshot.profileAvatar)
        store.setProfileBanner(snapshot.profileBanner)
    }
}
