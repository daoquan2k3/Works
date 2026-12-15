# ArcaneVFX (Minecraft Forge 1.21.1)

Custom pure-Java VFX Engine & Skill Framework for Minecraft Forge 1.21.1 (Java 21), built without external mod dependencies.

## Features

### VFX Core Engine (`com.arcanevfx.vfx`)
- **ParticleEmitterEffect**: GPU-batched billboard particle emitter with burst/continuous modes, emission shapes (`POINT`, `SPHERE`, `CONE`, `RING`), drag/gravity, spin, size curves, and procedural soft radial glow texture.
- **RibbonTrailEffect**: Camera-facing 3D ribbon/trail renderer with width tapering and color gradients for weapon swings, projectiles, and orbital streaks.
- **SlashArcEffect**: Procedural 3D crescent slash mesh with animated sweep, tapered ends, and dual-layer bright core + aura glow.
- **BeamEffect**: Multi-layered 3D energy beam cylinder (core + outer sheath) with endpoint flares.
- **ShockwaveEffect**: Expanding 3D shockwave `RING` and `DOME` meshes with arbitrary normal orientation and easing.
- **CameraShakeManager**: Distance-attenuated camera trauma/shake hooked into `ViewportEvent.ComputeCameraAngles`.
- **VfxMath / Easing / ColorGradient**: Orthonormal basis construction, Rodrigues rotation, Catmull-Rom splines, easing curves, and multi-stop RGBA gradients.

### Skill Framework (`com.arcanevfx.skill`)
- **Skill / SkillRegistry / SkillExecutor / SkillCooldownManager**: Server-authoritative skill execution with cooldown tracking and client-server sync via `ModNetwork`.
- **Built-in Demo Skills**:
  1. `arcanevfx:crimson_slash` (Nguyệt Trảm Đỏ) — Slash arcs + ribbon trail + cone sparks + camera shake + cone damage.
  2. `arcanevfx:solar_beam` (Quang Tuyến Mặt Trời) — Raycasted beam + muzzle/impact shockwaves + burst particles + line/impact damage.
  3. `arcanevfx:void_nova` (Bùng Nổ Hư Không) — Ground ring + expanding energy dome + orbital ribbons + radial burst + AoE knockback.

## Testing In-Game
- **Keybinds**: Press `V` to cycle skills, `R` to cast the selected skill.
- **Item**: Grab **Arcane Catalyst** (`arcanevfx:arcane_catalyst`) from the **ArcaneVFX** creative tab (Right-click to cast, Sneak + Right-click to switch skill).
- **Commands**:
  - `/arcanevfx cast <skillId>`
  - `/arcanevfx vfx <presetId> [scale]` (includes standalone primitive presets: `test_particles`, `test_ribbon`, `test_slash`, `test_beam`, `test_shockwave`)
  - `/arcanevfx list`

## Gradle Commands
```powershell
.\gradlew test
.\gradlew build
.\gradlew runClient
```
