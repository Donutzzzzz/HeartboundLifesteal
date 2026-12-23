# Heartbound Lifesteal (Paper 1.21.11)

A classic Lifesteal plugin project for Paper 1.21.11.

## Features
- Players start with 10 hearts.
- A player kill gives the killer 1 heart (up to 20 hearts) and heals them by 1 heart.
- Every death removes 1 heart.
- At 0 hearts, the player is eliminated and placed in Adventure mode.
- Eliminated players cannot fight, take damage, build, break blocks, interact, drop/pick up items, or use inventories.
- Adventure mode keeps eliminated players on the ground; unlike Spectator mode, it does not allow noclip.
- Revive Beacon recipe:

  `Diamond Block | Netherite Scrap | Diamond Block`

  `Gold Block    | Totem of Undying | Gold Block`

  `Diamond Block | Netherite Scrap | Diamond Block`

- Hold a Revive Beacon in your main hand and run `/revive <player>`.
- Revived players return with 10 hearts. Hearts and elimination status persist across restarts.

## Build
Requires JDK 21+ and Gradle 8. The project is configured for Paper API 1.21.11.

Run:

```bash
gradle build
```

The plugin JAR will be created at `build/libs/HeartboundLifesteal-1.0.0.jar`.

A GitHub Actions workflow is included at `.github/workflows/build.yml`; after the project is pushed to a GitHub repository, the workflow can build the JAR and attach it as an Actions artifact.

## Install
1. Build the JAR.
2. Stop the Paper server.
3. Remove/disable the old Civilization SMP datapack so its commands do not conflict with this plugin.
4. Upload `HeartboundLifesteal-1.0.0.jar` to the server's `plugins` folder.
5. Start the server.

Do not install the source ZIP itself into the plugins folder; the server needs the built `.jar`.
