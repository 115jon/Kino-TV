# Kino TV on a real TV

Record the TV model, Android version, build, remote and display modes. Mark each step pass, fail or unavailable.
Use a test profile and media you own. Keep the existing installation and its data.

1. **Upgrade in place.** On the installed 0.1.1 release, note the active profile, language, subtitle style and a resume point. Once a newer approved build with the same production ID and signing key is available, update through Kino. Verify the settings and resume point survived. The current debug APK installs separately and cannot prove an upgrade.
2. **Cold start.** Restart the TV and open Kino from the launcher. Check the icon, splash, profile selector and initial focus. Repeat after force-stopping the app without clearing storage.
3. **Remote and screen edges.** From the couch, open the rail, move between destinations and return to content. Check that the selected route stays marked and focus stays visible, including at the edges with overscan enabled.
4. **Details and playback.** Open a title, move through its actions, play it, open More and press Back followed immediately by Left. Check that focus moves once and stays put. Test the remote’s play, pause, rewind, fast-forward and long-press controls.
5. **Panels and subtitles.** Visit audio, subtitles, delay, chapters and episodes where available. Confirm each opens on the expected row and Back returns to its opener. Try media keys with delay open. Play a known forced-subtitle scene and an ASS sample, seek, and check cue timing, clearance and disappearance.
6. **Resume and recovery.** Pause mid-title, leave playback and let progress save. Force-stop Kino, reopen it and resume from Continue Watching. Check Back exits overlays before leaving the player.
7. **Account sync.** With a dedicated test account on TV and phone, add a title and change its watch status on TV. Verify both on the phone, then change progress on the phone and confirm it returns to the correct TV profile.
8. **HDR and audio.** Play known SDR and supported HDR or Dolby Vision samples. Confirm the TV reports the expected mode, colors and black levels look right, audio stays in sync and SDR returns on exit.
9. **Frame-rate switching.** Enable matching and play supported 23.976, 25 and 50 or 60 fps clips. Read the actual refresh rate from the TV’s signal information. Check for judder, persistent blanking and audio drift. Verify the original display mode returns after Back.
