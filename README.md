# Tractor Road Builder

A landscape pixel-art construction platformer for Android. Dig through earth and rock with your
tractor, lay pipes across rivers, then send cars and heavy trucks along the road you built.

## Build

The project has no third-party game libraries — it uses the Android 2D Canvas directly and is
built with the standard Gradle wrapper:

```bash
./gradlew assembleRelease
```

The signed APK is produced at `app/build/outputs/apk/release/app-release.apk`.

A GitHub Actions workflow (`.github/workflows/build.yml`) builds the same APK in the cloud on
every push and uploads it as the `tractor-road-builder-apk` artifact.

## Controls (landscape touch screen)

| Button | Action |
| --- | --- |
| `<<` / `>>` | Drive the tractor |
| `DIG` (hold) | Drill the tile column in front of the tractor |
| `UP` / `DOWN` | Move the pipe placement cursor |
| `PIPE` | Place a pipe segment at the cursor (costs 10) |
| `GO` | Dispatch a vehicle from the depot |

Hardware keyboard: A/D or arrows to drive, Space to dig, E/Enter to place, W/S to move the
cursor, Shift to send a vehicle.

## Gameplay

* Dirt and grass are quick to drill; rock takes much longer and throws sparks and chips.
* Digging into a river releases water: the fluid grid flows into every hole you make.
* Pipe segments displace water and become solid road. A car needs one solid layer underneath;
  a heavy truck needs two, so reinforce bridges with a second row of pipes.
* Each delivered car pays 25 and each truck pays 45. Losing a vehicle in water costs 15.
* Deliver 6 vehicles to finish the job. Press `GO` on the results screen to start over.

## Particle system

`ParticleSystem.java` implements a fixed 1600-particle pool with per-particle gravity, drag,
bounce, friction, rotation, alpha fade and sub-stepped collision against the tile grid. Emitters
cover drilling, rock fracture, water splashes and ripples, exhaust smoke, wheel dust, pipe
impact, crashes and delivery confetti. Dirt clods can settle into new heaps and water droplets
refill the fluid simulation on landing. Back-layer particles (smoke and dust) render behind the
vehicles, front-layer particles render above them.
