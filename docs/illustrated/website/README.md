# Website maintenance

Build from the repository root with Python 3 and Pillow.

```powershell
python docs/illustrated/website/build.py . .local/pages-output
python -m http.server 8765 --directory .local/pages-output
```

The builder reads the feature, screenshot and video manifests and produces a static, self-contained bundle for a GitHub Pages project URL. Rendered artifacts belong in the Pages deployment or a local output directory. Keep full recordings, Android packages, keys, restricted scientific records and Private Scientific media outside the deployment. The build accepts approved Standard Build 45 and Full Build 57 gallery records. New releases require explicit public-safe screenshot review and a corresponding builder policy update. Add actual YouTube IDs to the video manifest only when supplied by the owner.

For GitHub Pages, open repository **Settings → Pages**, select **GitHub Actions** as the source, then run **Documentation website** from the Actions tab. The manual workflow packages the site only. Its deployment environment must permit the main branch.

The Build 64 video catalog includes [Gemstone Weight Estimator](https://youtu.be/oiRjgmMEUA8) and [Diamond Price Calculator](https://youtu.be/BA7krvznsk8).

Expanded tutorials cover [Diamond Recut and Yield](https://youtu.be/vvp2RZ2K8Gk), [Dealer Workbench](https://youtu.be/QGcJyEQbsmk) and [Advanced Spectroscopy](https://youtu.be/u_HfbhIWGEI).
