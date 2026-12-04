# Professional gemstone weight estimator v0.4.1

## Evidence registry

The bundled v1 catalog lists 138 materials and trade labels. Forty-three entries have an individually checked SG point or interval. The other entries support manual measurements. The catalog keeps species, trade variety, material category, SG bounds, source title, organization, date when available, URL and scope. It ships separately from the historical Pocket Minerals database. No reference illustrations or private scientific files were copied into this catalog.

| Reference | Date | Use and verification | Scope |
| --- | --- | --- | --- |
| Charles I. Carmona, *Estimating Weights of Mounted Colored Stones*, Gems & Gemology | Fall 1998 | Verified empirical outline factors and the combined weight-correction workflow, including Box A | Measured calibrated colored stones and working appraisal experience. Profile estimates require judgment. The paper explicitly excludes diamond weight formulas. |
| Charles I. Carmona, *The Complete Handbook for Gemstone Weight Estimation*, Gemania Publishing | 1998 | Bibliography and methodology lead | Individual formulas absent from the available primary excerpts remain unverified in the app. |
| GIA Gem Encyclopedia | Undated | Individually checked gem material SG points, ranges and published variation | Nominal or reported values. Sample composition and treatments may change SG. |
| Gems & Gemology specimen studies | Individual dates in registry | Individually checked measurements for Winza corundum, rare gems, selected garnets and synthetic moissanite | Study samples or scope as displayed. A published sample value can help with an estimate without representing a universal species constant. |
| Gem-A, *Journal of Gemmology* | 1970 and 2014 | Checked reported synthetic SGs and comparative heliodor range | Material and study scope shown in the entry. |
| CIBJO Gemstone and Coral Blue Books | 2020 and 2024 editions reviewed | Terminology and the approximate SG for precious Corallidae coral | General coral and shell remain manual. |
| Handbook of Mineralogy, Beryl | 2001, v1.2 | Cross-check of mineral identity and compositional variation | Density entries were reviewed as density and kept outside the SG defaults. |
| OpenStax, *Calculus Volume 3*, §§5.5 and 5.7 | 2016 | Sphere volume and coordinate transformation for the ellipsoid | Mathematically derived solid-body approximation. Real beads and pearls may have holes, cavities, irregular outlines or density gradients. |

[Carmona study](https://www.gia.edu/gems-gemology/fall-1998-estimating-weights-mounted-stones-carmona) · [Handbook bibliographic record](https://www.guildgemlab.com/publications/%E5%AE%9D%E7%9F%B3%E9%87%8D%E9%87%8F%E4%BC%B0%E7%AE%97%E5%AE%8C%E5%85%A8%E6%89%8B%E5%86%8C/) · [GIA encyclopedia](https://www.gia.edu/gem-encyclopedia) · [Gem-A synthetic material table](https://gem-a.com/wp-content/uploads/2023/11/JoG1970_12_4.pdf#page=45) · [Gem-A heliodor comparison](https://gem-a.com/wp-content/uploads/2023/11/JoG-34-1-LR.pdf#page=31) · [CIBJO blue books](https://cibjo.org/the-blue-books/) · [Handbook of Mineralogy beryl entry](https://www.handbookofmineralogy.org/pdfs/beryl.pdf) · [OpenStax sphere](https://openstax.org/books/calculus-volume-3/pages/5-5-triple-integrals-in-cylindrical-and-spherical-coordinates) · [OpenStax transformation](https://openstax.org/books/calculus-volume-3/pages/5-7-change-of-variables-in-multiple-integrals)

## Computation

Fourteen cut options use published empirical coefficients. Three options use two geometric method families. Twenty of the 37 listed options remain visual references with an unavailable calculation.

| Cut | Carmona coefficient |
| --- | ---: |
| Round brilliant | 0.00200 |
| Oval brilliant | 0.00210 |
| Cushion brilliant, square cushion and elongated rectangular cushion brilliant | 0.00235 |
| Rectangular emerald | 0.00270 |
| Rectangular radiant | 0.00260 |
| Rectangular princess with keel | 0.00290 |
| Pear | 0.00200 |
| Medium-cleft heart | 0.00195 |
| Square step | 0.00250 |
| Rectangular step with keel | 0.00300 |
| Round cabochon and oval cabochon | 0.00270 |

For the published models, base ct = length × width × depth in mm × SG × coefficient. A round outline uses average diameter for both face-up dimensions. Using two diameters takes their arithmetic mean. Formula coefficients apply to the named reference outlines. Transitional profiles that require an independently derived interpolation retain the closest named reference only when that reference is a defensible fit. Known diamond selections do not use the colored-stone coefficients.

Spherical bead and spherical pearl use volume πD³/6. Oval pearl uses ellipsoid volume πLWD/6. With SG used as an approximation of density relative to water at about 1 g/cm³, mass in ct is volume in mm³ × SG / 200. Grams equal 0.2 × ct. Results display three significant digits. A sourced interval fills its midpoint and scales the same geometry by the low and high SG. A manual SG edit removes the reference interval from the calculation. SG-only ranges are sensitivity bounds with all other inputs held fixed.

Carmona's paper shows example profiles whose weight corrections depend on the specimen and cutting style. It does not establish a universal numerical map from the app's descriptive selectors to volume. Girdle, bulge, crown, culet, dome and base choices animate the schematic only. For an empirical cut, Advanced mode applies a single explicitly entered combined adjustment between −25% and +40%. Basic mode uses zero. A single correction avoids adding overlapping visual effects to a fixed measured depth. Geometry models omit the correction field. Total depth stays fixed as profile illustrations change. [Carmona, figures 5–13 and Box A](https://www.gia.edu/dam/jcr%3Aef75f29e-e61d-4b31-9916-3f5564c182ed/FA98.pdf#page=48)

Asscher, marquise, trillion/trilliant, baguette cuts, specialty and historic cuts, sugarloaf, double cabochon and custom outlines need an appropriate verified model. Tapered baguette remains guidance only. Unverified two-end-width formulas are unavailable. Diagrams are original, illustrative and uncalibrated. They distinguish step and brilliant facet arrangements, outer geometry, reference pavilion and applicable profile features.

## Verification and physical acceptance

Automated tests cover all enabled cut coefficients, Carmona's published 4.18 ct cabochon example, SG bounds, spherical and ellipsoidal models, decimal inputs, invalid measurements, correction overlap, registry integrity, and history serialization with notes. The prior identification, migration, browsing and toolkit tests remain part of the build.

1. Install the private APK over v0.4.0. Check favorites, settings, recent minerals and saved identification sessions. Enable airplane mode.
2. Search Ruby by trade name and Corundum by species; verify gemstone favorites and recents after restart. Check one material with missing SG and enter a manual value.
3. Select Oval cabochon. Enter 10.02 × 7.59 × 5.65 mm, SG 4.00 and a −10% combined adjustment in Advanced mode. Expect approximately 4.18 ct and 0.835 g. Choose the sourced Ruby range separately, then manually override SG and confirm the reference range clears.
4. Select a round outline and enter the maximum and minimum diameters. Check reversed input, impossible dimensions, comma decimals, unavailable cuts and the distinction between empirical and geometric results.
5. Change girdle, bulge, crown and culet. Verify the side view updates with the dashed reference and the estimate only changes after a deliberate manual correction. Test cabochon dome and base profiles and the sphere and oval-pearl models.
6. Save with notes, restart, reopen, edit, duplicate, delete, copy and share a local estimate. Check the SG source, formula, base, adjustment and final result in the summary.
7. Check narrow and wide layouts, keyboard, rotation, and Light, Dark, AMOLED, dynamic color and screen-reader behavior. Repeat the accepted ruby and emerald identification cases and the earlier [toolkit acceptance checks](TOOLKIT.md).
