# WhiteVR

WhiteVR is an Android-based mobile VR prototype. The phone is the display and tracking device, with a split stereoscopic interface designed for a compatible phone headset.

## Project status
**Stage 0 — Android foundation.** First milestone: a runnable Android app that reads device motion sensors and presents a basic side-by-side VR preview.

## Planned modules
- **VR Core:** stereoscopic rendering, head orientation and recentering.
- **Controller Hub:** Bluetooth gamepad discovery and input mapping.
- **Hand Tracking:** camera-based hand tracking, planned as a later experimental module.
- **TV Mirror:** optional 2D preview/casting where supported.
- **Safety Layer:** comfort reminders, recentering and clear exit controls.

## Compatibility notes
- Head tracking depends on suitable motion sensors.
- Camera hand tracking is device- and lighting-dependent and is not part of the first prototype.
- A normal Android game will not automatically become a VR game. The experience must support stereoscopic rendering and VR-style input.
- TV mirroring is a companion 2D view, not a replacement for the headset display.

## Build
Open this repository in Android Studio, allow Gradle sync, then run the **app** configuration on an Android device. Android SDK 35 is targeted; minimum supported Android version is API 26.

## Safety
Use seated for early testing, keep sessions short, take breaks, and stop if you feel dizzy, strained or uncomfortable. Do not use the headset while walking, near stairs, or while operating a vehicle.

## Roadmap
1. Android app foundation and sensor diagnostics.
2. Stable head-orientation tracking and recenter button.
3. Stereo scene renderer and lens/distortion calibration.
4. Bluetooth controller input.
5. Experimental camera hand tracking.
6. Optional TV preview/casting.
