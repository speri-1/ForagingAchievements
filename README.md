# ForagingAchievements

Track your Hypixel SkyBlock foraging milestones in Galatea, from your first Tree Gifts to rare Chameleon streaks.

**Fabric · Minecraft Java 26.2 and 26.3 · 32 achievements**

[Download the latest build](https://github.com/speri-1/ForagingAchievments/releases/latest)

## What it tracks

| Achievement category | What counts |
| --- | --- |
| **Tree Gifts** | Gifts from Fig, Mangrove, and Helix trees, plus milestones for cutting the entire tree yourself |
| **Rare drops** | Hummingbird and Chameleon Shards, including Chameleon drops from consecutive gifts |
| **Timber** | Your own Timber procs and streaks |
| **Foraging time** | Time between nearby Tree Gifts, up to 90 seconds per gap in the same world |

Open the achievement screen to search, filter by rarity, and see your progress from Common to Divine. New unlocks show a sliding banner, post a local chat message, and play a rarity-specific fanfare. Progress is saved locally per Minecraft account.

## Get started

1. Download the JAR for your Minecraft version from [Releases](https://github.com/speri-1/ForagingAchievments/releases/latest).
2. Put it in your Fabric instance's `mods` folder alongside the matching Fabric API. The mod uses Java 25.
3. Join Hypixel SkyBlock and type `/fa`.

| Command | What it does |
| --- | --- |
| `/fa` | Opens the achievement screen |
| `/fa help` | Lists the commands in chat |
| `/fa reset` | Opens a five-second confirmation to erase your local achievement progress |

## Updates

The mod checks GitHub at startup and verifies any newer release for your exact Minecraft version. It installs the update after Minecraft closes, then loads it the next time you launch. Your progress carries over.

<details>
<summary>Build or publish from source</summary>

Use Java 25 and run one of these from the project root:

```powershell
./gradlew.bat build "-PgameVersion=26.2"
./gradlew.bat build "-PgameVersion=26.3"
```

The JARs go to `build/libs`. To publish an update, bump the version in `build.gradle`, build both targets, and attach the generated JARs to a stable GitHub release tagged with the same version, such as `v1.0.3`.

</details>
