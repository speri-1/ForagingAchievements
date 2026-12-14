# ForagingAchievements

Client-side Fabric mod for Hypixel SkyBlock on Minecraft Java 26.2 and 26.3.

Download the JAR for your Minecraft version from [GitHub Releases](https://github.com/speri-1/ForagingAchievments/releases) and put it in your Fabric instance's mods folder. Use Java 25 and Fabric API for that Minecraft version. Open the achievement screen in-game with `/fa` or `/foragingachievements`.

Use `/fa help` to see the achievement and reset commands in chat.

The screen has 32 achievements, with search, direct unlock tabs, a rarity menu, and one continuously scrolling grid. Hover a card for its full description and progress.

To erase all local progress, use `/fa reset`, wait five seconds, and choose **Yes, reset**. Cancel or press Escape to keep your progress.

- Tree Gift milestones count each Fig, Mangrove or Helix Tree Gift you obtain.
- Chameleon streaks count consecutive gifts that contain a Chameleon Shard. Timber streaks count consecutive gift trees matched to your own Timber announcements by tree type within 20 seconds.
- Active foraging time is estimated from intervals of up to 90 seconds between gifts in the same client world. Progress is stored locally per Minecraft account. New unlocks play a rarity-specific fanfare, slide in a banner, and post a local chat message. Previously earned achievements stay unlocked without replaying their notifications.

From the project root, build with Java 25 using `./gradlew.bat build "-PgameVersion=26.2"` or `./gradlew.bat build "-PgameVersion=26.3"`. The JARs are written to the project's build/libs directory.

## Automatic updates

Starting with version 1.0.1, the mod checks GitHub Releases in the background at launch. It verifies the newer JAR for your exact Minecraft version and replaces the installed JAR after Minecraft closes. The filename can stay the same after an update. Progress is stored separately from the JAR. To disable checks, create an empty file named `disable-auto-updates` in `config/ForagingAchievements`.

To publish an update, bump the version in build.gradle, build both targets, and create a normal GitHub release tagged with that version, such as `v1.0.2`. Attach both generated JARs before publishing. The asset names must match the generated filenames. Drafts, prereleases, and source-only releases do not install.
