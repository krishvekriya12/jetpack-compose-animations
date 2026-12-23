# Project context

Everything needed to pick this project up again, for a person or an AI assistant.
Last updated: 23 December 2026.

## 1. What this project is

An Android app that holds a collection of Jetpack Compose animations and small games. Each one lives in its own package.

- Repository: https://github.com/krishvekriya12/jetpack-compose-animations (public, branch `master`)
- Package: `com.setubandhtech.jetpack_compose_animations`
- There is no menu. `MainActivity.kt` opens one animation at a time. To see another one, change the import and the call inside `Surface { ... }`.
- Right now the app opens **Don't Melt**.

| Tool | Version |
|---|---|
| Kotlin | 2.2.10 |
| Compose BOM | 2026.02.01 |
| Android Gradle Plugin | 9.2.1 |
| Gradle | 9.7.1 |
| minSdk / targetSdk | 26 / 37 |

## 2. All animations

Paths are inside `app/src/main/java/com/setubandhtech/jetpack_compose_animations/`. Some file names do not match what is inside, so use this table.

| Animation | Call | File |
|---|---|---|
| Ant colony | `AntColony()` | `antcolony/NUM_ANTS.kt` |
| Black hole | `BlackHole()` | `blackhole/Star.kt` |
| Button click | `ButtonClickAnimation()` | `buttonclick/ButtonClickAnimation.kt` |
| Captain America shield | `CaptainAmericaShield()` | `captainshield/CaptainAmericaShield.kt` |
| Diwali fireworks | `DiwaliFireworks()` | `diwalifireworks/DiwaliFireworks.kt` |
| DNA helix | `DNAHelixAnimation()` | `dnahelix/DNAHelixAnimation.kt` |
| Don't Melt (game) | `DontMelt()` | `dontmelt/DontMelt.kt` |
| Flappy Bird (game) | `FlappyBird()` | `flappybird/GRAVITY.kt` |
| Fourier epicycles | `FourierEpicycles()` | `fourierepicycles/FourierTerm.kt` |
| Genetic algorithm | `GeneticAlgorithm()` | `geneticalgorithm/TARGET.kt` |
| Growing plant | `GrowingPlant()` | `growingplant/Branch.kt` |
| Ink bleed | `InkBleed()` | `liquidmetal/NUM_BLOBS.kt` |
| Kintsugi plate | `Kintsugi()` | `kintsugi/Kintsugi.kt` |
| Lottie demo | `LottieAnimationDemo()` | `lottie/LottieAnimationDemo.kt` |
| Magnetic field | `MagneticField()` | `magneticfield/MagneticPole.kt` |
| Mandelbrot zoom | `MandelbrotZoom()` | `mandelbrot/MandelbrotZoom.kt` |
| New Year countdown | `NewYearCountdown()` | `newyearcountdown/NewYearCountdown.kt` |
| Particle explosion | `ParticleExplosion()` | `particleexplosion/Particle.kt` |
| Shared element | `SharedElementTransition()` | `sharedelement/SharedElementTransition.kt` |
| Shimmer | `ShimmerEffect()` | `shimmer/ShimmerEffect.kt` |
| Snake (game) | `SnakeGame()` | `snakegame/COLS.kt` |
| Spider-Man web | `SpiderManWebShooter()` | `spidermanweb/SpiderManWebShooter.kt` |
| Thor lightning | `ThorLightningEffect()` | `thorlightning/ThorLightningEffect.kt` |

## 3. What was done on 23 December 2026

1. **Checked the whole project.** It builds. The Ink Bleed crash and the other bugs in section 5 were found.
2. **Fixed the Ink Bleed crash** (`96a4a9e`).
3. **Added Kintsugi** (`847c8f0`), Day 1 of the daily series.
4. **Added Don't Melt** (`6bdd031`), Day 2 of the daily series. It was built and played in the real app.

### Ink Bleed crash

- **Cause:** each cell gave its neighbours more ink than it lost, so the amount kept growing until it became `NaN` and `roundToInt()` threw. In a simulation this took about 3 seconds of painting.
- **Fix:** ink now flows only from a darker cell to a lighter one, by the difference between them, and each cell has a maximum amount.
- **Checked:** in a simulation, where the ink stays bounded and fades.

### Kintsugi

Touch the plate and it breaks. The pieces come back together and gold fills the cracks. Break it again and the old gold breaks too.

- Random points around the touch, with every spot joined to its nearest point (Voronoi), make the pieces.
- Noise bends the straight cuts so they look like real cracks.
- Dijkstra's shortest path decides when the gold reaches each crack.
- Positions are formulas of time, so the speed is the same at 60 Hz and 120 Hz.

### Don't Melt

You are a snowman and the sun is out. Drag a finger to walk. Stay in the shadows of the buildings, collect gifts for new snow, and reach Christmas night before you melt.

- A day lasts 34 seconds and a night 8 seconds. The sun climbs a little higher on each of the first four days.
- You melt fast in the sun and slowly in the shade, so standing still does not win.
- Shadows are shortest at noon. Santa flies over then, and his shadow is also shade.
- Shadow length = building height ÷ tan(sun height). Each corner slides along the light, and one loop around all the points (a convex hull) is the shadow.
- The same shape draws the shadow and decides whether the snowman is in the shade.

Structure of `DontMelt.kt`:

| Part | Job |
|---|---|
| Constants at the top | Speeds, melting, day length. Change the difficulty here |
| `Outline` | Convex hull and "is this point inside" |
| `Town` | All game rules: streets, sun, shadows, walking, melting, gifts, Santa |
| `Painter` | All drawing |
| `Stick` | Finger control |
| `DontMelt()`, `Score`, `Messages` | Compose screen, frame loop and text |

Checked outside the app, with the rules translated to JavaScript: more than 18,000 streets with none blocked and no gift out of reach. The drawn shadow and the shade check agreed at all 24,900 points tested.

## 4. How we work here

**Daily goal:** one new and unusual Compose animation every day, pushed to GitHub, with a morning and an evening LinkedIn post. Games you can play with a finger are preferred.

**Rules for an AI assistant**

- Say which animation or game you want to build and wait for a yes.
- Do not build or run the app unless asked. The owner runs it in Android Studio. Say clearly when code was not compiled.
- Commit or push only when asked. Commit only the files of that task, straight on `master`, with a message like `add new <Name> animation`.
- Fetch first, because commits may also come from another computer.
- Fix only what was asked. The bugs in section 5 need a yes first.
- Write few comments in animation files, and do not bring back deleted ones.
- `README.md` is empty on purpose. Do not fill it.
- LinkedIn posts are published by hand, never with a tool or script. Claims in a post must be true of the code.
- Answer in short, simple Hinglish.

**Code rules**

- Move things by time, not by frame count. Otherwise they run twice as fast on 120 Hz screens.
- Key `pointerInput` on the size it uses.
- In a class that has `fun DrawScope.x()` members, do not name a field `center`, `size` or `density`. The one from `DrawScope` wins and the code does not compile.
- Write the return type on functions that share a name with a function they call.

**If Android Studio says "Gradle sync needed" with two different AGP versions:** use File → Sync Project with Gradle Files, then Run.

## 5. Known bugs, not fixed yet

These were found by reading the code or by simulation. They were not confirmed on a phone.

| Animation | Problem |
|---|---|
| Mandelbrot | The picture does not update while the camera moves, two tour stops are blank, and a drag restarts the tour |
| Fourier | The heart goes off the screen, shapes other than the circle are traced wrong, and the circles do not line up with the trace |
| Growing plant | The second plant appears fully grown, and there is a jump when the loop restarts |
| New Year | The "Again!" button does nothing |
| Flappy Bird, Snake | Particles freeze after you die |
| Thor | Sparks stay on the screen after a strike |
| Shared element | The detail screen disappears at once on back, and the system back button is not handled |
| Captain shield | The change of spin speed is ignored |
| Genetic algorithm | The top candidates show 0%, and the speed also counts paused time |
| Magnetic field | A cancelled drag is not handled, and the strength shown is always near zero |
| Particle explosion | The particles fly back in |
| Several older ones | They run at double speed on 120 Hz screens |

Also: `GEMINI_API_KEY` in `app/build.gradle.kts` is not used anywhere. No key is stored in the repository.

## 6. Ideas for next time

**Games**
- A hungry black hole that you steer
- A bat in the dark that sees only by echo
- DNA repair: press the matching letter in a turning helix

**Animations**
- Tearable curtain cloth
- Growing snow crystal
- Chladni sand figures
- Pin art board
- Lorenz attractor you can turn
- A zip that opens the new year
- Warli tarpa dance spiral
- 600 double pendulums
- Bandhani tie-dye
- Slime mould network

## 7. Where things stand

- Kintsugi, Don't Melt and the Ink Bleed fix are on GitHub.
- No half-finished code is left.
- Next: choose the Day 3 animation or game.
