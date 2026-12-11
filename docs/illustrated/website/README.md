# Website maintenance

Build from the repository root with Python 3 and Pillow.

```powershell
python docs/illustrated/website/build.py . .local/pages-output
python -m http.server 8765 --directory .local/pages-output
```

The builder reads the feature, screenshot and video manifests and produces a static, self-contained bundle for a GitHub Pages project URL. Rendered artifacts belong in the Pages deployment or a local output directory. Keep full recordings, Android packages, keys, restricted scientific records and Private Scientific media outside the deployment. The build rejects gallery entries outside Standard Build 45. Add actual YouTube IDs to the video manifest only when supplied by the owner.

For GitHub Pages, open repository **Settings → Pages**, select **GitHub Actions** as the source, then run **Documentation website** from the Actions tab. The manual workflow packages the site only. Its deployment environment must permit the main branch.
