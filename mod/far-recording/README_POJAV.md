# Far Recording — Minecraft 26.2 Fabric Mod (PojavLauncher)

Record your world with up to **32 chunks** of distant terrain while keeping active gameplay at a smooth **2 chunks** — specifically engineered for **Minecraft Java Edition 26.2** on **Fabric** and **PojavLauncher (Android)**.

## Verified Minecraft 26.2 Toolchain
- **Minecraft:** `26.2` (*Chaos Cubed*, unobfuscated release)
- **Java:** `25` (Temurin / OpenJDK 25)
- **Fabric Loader:** `0.19.3` (or newer)
- **Fabric API:** `0.161.2+26.2`
- **Fabric Loom:** `1.17` (`net.fabricmc.fabric-loom`, no mappings block)
- **Gradle:** `9.5.1`
- **Optional Shader Compatibility:** Sodium `mc26.2-0.9.1-fabric` + Iris `1.11.2+26.2-fabric`

## Building the `.jar`

### Option A — Local Build (PC / Termux)
1. Install **JDK 25** and **Gradle 9.5.1**.
2. Extract this project folder and run:
   ```bash
   gradle build --no-daemon
   ```
3. Your compiled mod JAR will be output to:
   ```
   build/libs/far-recording-26.2-1.0.0.jar
   ```

### Option B — Automatic GitHub Actions Cloud Build (No PC needed)
1. Push this extracted folder to a GitHub repository.
2. Open the **Actions** tab → run **Build Far Recording (MC 26.2 Fabric)**.
3. Download the compiled `far-recording-26.2-fabric-jar` artifact directly onto your Android phone.

## PojavLauncher (Android) Installation
1. Open **PojavLauncher** and ensure **Java 25** runtime is selected for your 26.2 profile.
2. Create or launch a **Fabric Loader 0.19.3+** profile targeting **Minecraft 26.2**.
3. Copy these JAR files into your Android folder (`Android/data/net.kdt.pojavlaunch/files/.minecraft/mods/`):
   - `far-recording-26.2-1.0.0.jar`
   - `fabric-api-0.161.2+26.2.jar`
   - *(Optional)* `sodium-fabric-0.9.1+mc26.2.jar`
   - *(Optional)* `iris-fabric-1.11.2+mc26.2.jar`
4. Launch Minecraft 26.2 and press **`F`** (rebindable under **Controls → Far Recording**) to open the menu.

## Low-End Android Tuning
- Keep **Gameplay Render Distance** at **`2`** chunks during recording.
- Set **Recording Distance** up to **`32`** chunks (automatically respects server view-distance limits).
- Recommended PojavLauncher JVM flags:
  ```
  -XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=20 -XX:MaxGCPauseMillis=50
  ```
- Recommended PojavLauncher renderer for Iris shaders: **ANGLE** or **Vulkan** (Adreno GPUs) with lightweight/lite shader packs during replay.
