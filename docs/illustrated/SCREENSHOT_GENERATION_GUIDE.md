# Screenshot generation guide

> Demonstrated version: MineralAtlas v1.0.0-rc4 (Build 45). This is a Release Candidate. Features, scientific content, calculations and interface may change before official release.

1. Create a disposable emulator and record its serial, device profile, Android version, resolution and density. Check acceleration with the emulator’s acceleration check. Keep personal devices and other emulators outside the capture commands.
2. Verify the existing signed Build 45 APK hash against the [release record](https://github.com/roshanravan/MineralAtlas/blob/529d6f1c41c4d80a13b1902ae44592e7fb2e7568/docs/RELEASE_1.0.0_RC4.md). Install Standard using the exact disposable serial. Do not rebuild or re-sign. Use a separate state or reset only disposable data for private review.
3. Set portrait orientation and explicit theme. Use airplane mode for the offline pass. Enter fictional records. Wait for transitions and dismiss the keyboard before capture.
4. Capture original PNGs through ADB. Preserve originals and any diagnostics locally. Optimize approved Standard screenshots to lossless WebP for GitHub.
5. Inspect legibility, crop, edition, visible names, photo provenance, calculations and app screen identity. Record the entered values and displayed results separately from independently calculated expectations.
6. Validate links and manifest entries. Stage only approved images. Private APKs, private screenshots and source data remain local.

The capture helper accepts the ADB path, disposable emulator serial, local output folder, edition and phase. It uses UIAutomator labels and verifies that MineralAtlas contributes the accessibility tree before creating a screenshot. Successful capture verifies visibility of the page. A complete calculation or export needs additional assertions.


## Capture commands

Use the [capture helper](support/capture.py) with Python 3 and Pillow. Example from the documentation checkout. Replace the ADB path, serial and output folder with your disposable environment values. Use an output folder outside the repository for raw captures.

```powershell
python -m pip show Pillow
& $adb -s $serial shell cmd uimode night yes
& $adb -s $serial shell cmd connectivity airplane-mode enable
python -B docs/illustrated/support/capture.py $adb $serial $localOutput --phase workspaces
python -B docs/illustrated/support/capture.py $adb $serial $localOutput --phase targets
python -B docs/illustrated/support/capture.py $adb $serial $localOutput --phase light
```

For a mode-by-mode run, use `--phase jewelry-inventory --calculator-catalog app/src/main/assets/knowledge/precious_metals_lab.json`. A mode with a visible form and a mode with a visible calculated result are different observations. Make manual checks when accessibility labels, keyboard state, or window transitions prevent reliable automation. For the owner-only edition, use a dedicated local folder and `--edition "Private Scientific"`. Never add that folder to the documentation commit.
