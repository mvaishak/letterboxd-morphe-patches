package app.template.extension.settings;

final class FeatureGuide {
    private FeatureGuide() {}

    static void populate(ModSettingsView view) {
        view.header("Getting started");
        view.guideEntry("Open Letterboxd Mods",
                "Open your Profile tab, then press and hold the settings gear at the top. "
                + "You can also press and hold the app icon and choose Letterboxd Mods.");
        view.guideEntry("Included with Letterboxd Mods",
                "Copy lists from More → Clone, choose an App icon in Letterboxd settings, and switch between credits without reloading. "
                + "Brighter Watched-by stars is under Appearance; Rating slider haptics is under Ratings & Spoilers.");
        view.header("Appearance");
        view.guideEntry("Custom artwork",
                "With Custom artwork installed, open a film’s More menu and tap Change poster and backdrop. "
                + "Pick from TMDB with a v3 API key, or paste a direct HTTPS image URL. On your own profile, use "
                + "Change backdrop. In Artwork & appearance, choose Automatic to use Letterboxd’s picker when "
                + "available, Always use local artwork to use the Mods picker, or Off to turn off local overrides.");
        view.guideEntry("Profile backdrops",
                "With Custom artwork installed, open Artwork & appearance → Change backdrop and choose Single image or Rotate images. "
                + "Rotations can change Daily or On profile open and are saved for your signed-in profile.");
        view.guideEntry("Profile badge",
                "With Profile badge installed, open Appearance → Profile badge to choose a badge or custom text. "
                + "The change is only visible on this device.");
        view.guideEntry("Adult posters",
                "With Adult posters installed, turn on Show adult posters under Appearance to use unblurred posters when available.");
        view.guideEntry("Title logos",
                "In Artwork & appearance, choose Title logo language for automatic logos. In the local artwork "
                + "picker, open Logos to choose one for a film. Clear custom logo from More options to use the default again.");
        view.guideEntry("Appearance and Material You",
                "With Appearance installed on Android 12+, pick Pure black (OLED) or change the Accent colour in Mods. "
                + "The separate Material You theme patch follows your wallpaper and disables OLED and the nav bar match.");
        view.guideEntry("Denser poster grid",
                "Choose the density in Morphe when you apply Denser poster grid. Tighter spacing makes the posters larger.");

        view.header("Navigation");
        view.guideEntry("Bottom navigation",
                "Under Navigation, pick Shown items, add Watchlist, arrange the tabs, and choose a Launch tab. "
                + "Use Bottom nav selected style to change the pill or icon. Match bottom nav to top bar to use the same surface.");

        view.header("Home Screen");
        view.guideEntry("Home tabs and Video Store",
                "Use Home tabs to choose and reorder the sections on Home. Turn on Hide Video Store to remove its promo row.");
        view.guideEntry("Sponsored Spotlight and ads",
                "Apply Hide sponsored content to hide the sponsored trailer on Films. The Spotlight switch lets you show it again. "
                + "Apply Hide ads in Morphe to stop AdMob banners in the app.");

        view.header("Film Pages");
        view.guideEntry("IMDb film details",
                "With IMDb film details installed, swipe the film tabs past Releases. "
                + "Open Trivia for film facts, Parents Guide for scene warnings, Technical Specs for format details, or Soundtrack for song credits and music searches. "
                + "Filter by category in Trivia or Parents Guide. In Parents Guide, tap Show more scenes under a category to expand it. Tap a covered spoiler to reveal it. "
                + "The film needs an IMDb link and a connection. The first entries can load while you browse the film page.");
        view.guideEntry("Soundtrack searches",
                "In Soundtrack, use Search on to choose a music service. Tap a song to search on that service. "
                + "The choice applies to other films. Song credits load when you open the tab.");
        view.guideEntry("Runtime and film page sections",
                "Use Runtime as 1h 47m to show hours and minutes. In Film page sections, preview your layout on The Matrix, "
                + "show or hide sections and detail tabs, and reorder them with the arrows. "
                + "Where to Watch and External ratings have separate controls. Tap Done to save.");
        view.guideEntry("Where to Watch",
                "With Where to Watch installed, open that section on a film page to see streaming offers. "
                + "Tap Settings, choose a Region and your streaming services, then Apply.");
        view.guideEntry("External ratings",
                "With Where to Watch installed, open Mods → Film Pages → External ratings and connect your MDBList API key. "
                + "Choose which rating sources to show. You can hide Where to Watch separately.");
        view.guideEntry("Open in player",
                "Enable Open in player and choose Stremio or Nuvio. Install that player, then tap the icon next to Trailer on a film page.");
        view.guideEntry("Smoother credits",
                "Included with Letterboxd Mods. Cast and Crew show immediately once Letterboxd has loaded the credits.");

        view.header("Alerts & notifications");
        view.guideEntry("Film release alerts",
                "With Film release alerts installed, open a film’s More → Alert, choose upcoming release dates, and Save. "
                + "Manage reminders in Mods → Film Pages → Release alerts. Allow notifications when prompted.");
        view.guideEntry("Streaming alerts",
                "In a film’s Where to Watch screen, choose your regions and services, wait for availability to load, then tap Set alert. "
                + "Allow notifications for reminders. Remove alert turns it off.");
        view.guideEntry("Notification history",
                "Tap the Notifications bell on your Profile tab to see saved notifications and reminders. "
                + "This is included with Where to Watch or Film release alerts.");

        view.header("Ratings & Spoilers");
        view.guideEntry("Detailed reviews",
                "With Detailed reviews installed, open a film or member’s full Reviews list → Filter → Detailed reviews, "
                + "or Mods → Ratings & Spoilers → Detailed reviews. "
                + "Enable it and choose word count, sentence count, or Both. Save applies changes; Back discards them. "
                + "Shortened or unavailable review text stays visible.");
        view.guideEntry("Rating slider haptics",
                "Turn on Rating slider haptics under Ratings & Spoilers for a light vibration at each half-star as you drag.");
        view.guideEntry("Hide ratings until watched",
                "Cover the community rating on unwatched film pages. Tap the cover to reveal it for that visit. "
                + "Choose the cover, animation, confetti colour, and vibration in Ratings & Spoilers.");
        view.guideEntry("Brighter Watched-by stars",
                "Use Brighter Watched-by stars under Appearance to make ratings in the film page’s Watched by row easier to read.");

        view.header("Translation");
        view.guideEntry("Automatic translation",
                "With Automatic translation installed, choose your language under Mods → Translation. "
                + "Use Translate all and Show originals on supported review and comment lists, or enable automatic translation as you scroll. "
                + "Language models may need to download first.");

        view.header("Backup & Reset");
        view.guideEntry("Export and import",
                "Choose which settings, artwork, streaming services, and pending alerts to export or import. "
                + "Artwork imports fill empty slots. Reconnect TMDB and MDBList on another device; API keys are not included.");
        view.guideEntry("Reset",
                "Reset settings restores your Mods preferences and keeps your artwork and API keys. "
                + "Reset all Morphe data also removes local artwork, TMDB and MDBList keys, and temporary Mods caches.");

        view.header("Help & About");
        view.guideEntry("What's new",
                "Open Help & About → What's new for the latest 5 patch versions. "
                + "Scroll to View all releases (Stable & Dev) for the full archive on GitHub.");

        view.header("FAQ");
        view.guideEntry("Why is a setting missing?",
                "Some controls need a separate patch or a specific Android version. Check your Morphe patch selection.");
        view.guideEntry("Can other people see my artwork?",
                "Local overrides show on your patched app. The native artwork picker uses your Letterboxd account.");
        view.guideEntry("Why didn’t my change show up?",
                "Follow the restart prompt when it appears. For artwork, check Artwork mode and confirm the image URL still loads.");
    }
}
