# Tractor Road Builder

A landscape pixel-art construction platformer for Android. Dig through earth and rock with your
tractor, build pipe bridges and sloped ramps across rivers, then send cars and heavy trucks along
the road you built — but only after you confirm you are ready.

## Build

The project has no third-party game libraries — it uses the Android 2D Canvas directly and is
built with the standard Gradle wrapper:

```bash
./gradlew assembleRelease
```

The signed APK is produced at `app/build/outputs/apk/release/app-release.apk`.

A GitHub Actions workflow (`.github/workflows/build.yml`) builds the same APK in the cloud on
every push and uploads it as the `tractor-road-builder-apk` artifact.

## Levels and shop

* The title screen offers four construction sites: **Green Valley**, **Rocky Pass**,
  **Two Rivers** and **Mega Build**. Each has its own width, terrain, rivers, budget and goal.
* Every level begins in a **supply shop**: sell the soil you start with (and any you dug earlier)
  for 6 per unit, buy a pack of 5 platforms for 40, then press **START LEVEL**.
* Money carries into the level. Extra platforms bought in the shop are consumed before money is
  spent on new ones.

## Controls (landscape touch screen)

| Button | Action |
| --- | --- |
| `<<` / `>>` | Drive the tractor |
| `DIG` (hold) | Drill the tile column in front of the tractor's loader bucket |
| `UP` / `DOWN` | Move the platform placement cursor |
| `PIPE` | Open the platform picker (pipe, ramp up, ramp down) |
| `GO` | Ask for permission to dispatch a vehicle — confirm **YES** to send it |

Hardware keyboard: A/D or arrows to drive, Space to dig, E/Enter to open the platform picker,
W/S to move the cursor, Shift to request a vehicle. Menus and popups respond to number keys
`1`–`5`, matching the on-screen option buttons.

## Platforms

Press `PIPE` to open a popup and choose one of three platforms:

* **Pipe** (10 money) — a flat solid segment that displaces water and carries vehicles.
* **Ramp up** (15 money) — a slope rising to the right.
* **Ramp down** (15 money) — a slope descending to the right.

Slopes use a per-pixel surface height: tractors and vehicles climb them smoothly, and the surface
is solid below the slope and open above it. Pick a type with the cursor position before placing.

## Gameplay

* Dirt and grass are quick to drill; rock takes much longer and throws sparks and chips.
* The loader bucket at the front collects soil as it digs; that soil can be sold in the shop.
* Digging into a river releases water: the fluid grid flows into every hole you make.
* Pipe segments displace water and become solid road. A car needs one solid layer underneath;
  a heavy truck needs two, so reinforce bridges with a second row of pipes.
* Vehicles **do not drive automatically**. Press `GO`, then confirm **READY TO DRIVE?** with
  `YES` to dispatch one. A confirmation popup also lets you cancel.
* Each delivered car pays 25 and each truck pays 45. Losing a vehicle in water costs 15.
* Complete the level's delivery goal to win, then retry the level or return to the level list.

## Particle system

`ParticleSystem.java` implements a fixed 1600-particle pool with per-particle gravity, drag,
bounce, friction, rotation, alpha fade and sub-stepped collision against the tile grid. Emitters
cover drilling, rock fracture, water splashes and ripples, exhaust smoke, wheel dust, pipe
impact, crashes and delivery confetti. Dirt clods can settle into new heaps and water droplets
refill the fluid simulation on landing. Back-layer particles (smoke and dust) render behind the
vehicles, front-layer particles render above them.
