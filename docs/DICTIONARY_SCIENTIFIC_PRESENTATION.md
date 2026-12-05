# Offline dictionary scientific presentation

## Build 13

The dictionary shows exact terms and alternative names ahead of related terms and definition or property matches. Names from the legacy catalog remain searchable as related terminology. Bort is a trade term for low-grade diamond material. Carbonado is a natural polycrystalline form, with a separate meaning and its own source page. Both link to the Diamond mineral profile. Emerald and diamond retain their direct profile links. Oiling, step cutting and chemical vapor deposition have local bibliographic references and related entries.

Expandable references identify the author or institution, publication, known edition and PDF locations when available. The presentation uses locally stored bibliographic metadata. Copy and Share include the visible scientific fields and citation text. Bookmark identity remains tied to the existing entry ID.

Scientific fields are read on demand from the existing catalog and private GIA chart table. Historical density retains its unit qualification. Specific gravity is dimensionless. Legacy optical fields A, B and C retain their original slot labels. GIA reference values are presented independently under their own chart heading. A chart row is eligible only if one material matches the entry title exactly. A variety can link to its parent profile without inheriting its scientific values.

## Processing and limitations

The local pipeline reprocessed 33,258 extracted source records across 24,129 normalized headwords and indexed the factual projection of 4,144 private mineral profiles and 949 historical name rows. It inventoried 12,483 records from the separate scientific resource package. Of the 24,129 headwords, 728 matched local mineral search, 3 matched multiple local profiles, 3,287 require scientific evidence review and 20,109 require terminology or sense review. Two are extraction artifacts. These are processing outcomes. Publishing broader original definitions still requires evidence, editorial and redistribution review. Property-only entries show available catalog fields with their source. Some historical fields lack verified units, optical notation or edition metadata. Private texts and the research staging database are excluded from both APKs.

## Verified build and coverage

The private on-device SQLite index contains 4,401 entries and occupies 4,648,960 bytes. It includes 309 independently worded definitions, including 24 entries in the Gemstone varieties category, and 4,092 property-only entries. There are 4,177 links across the 4,144 existing mineral catalog profiles. The catalog profile total includes historical and other material records and should not be read as a count of accepted mineral species. SQLite integrity passed and all 4,397 existing IDs remained unchanged in the schema upgrade.

Both APKs retain the v0.5.0 application ID and existing signing certificate. The offline API 36 emulator preserved three populated preference stores across in-place installation, verified both directions of profile navigation and confirmed that the standard build hides private terms. The offline Android definition suite passed all 44 fundamental terms and five alternative spellings, acronyms, fragments or variations. Local Android lint, 44 JVM tests, 15 Python tests and GitHub Actions run 29 passed on the APK source commit.

## Physical-device acceptance

- Install the signed private APK as an update. Open the dictionary from Gemology and Tools in airplane mode.
- Search Diamond, Bort and Carbonado. Check the distinct definitions, match labels, related links and Diamond profile link.
- Expand Diamond and Beryl properties. Check that chart specific gravity and historical density have separate rows, and that historical refractive-index fields retain their source labels.
- Open Emerald and check that the dictionary links to Beryl without assigning Beryl's values to Emerald. Open Sources & References and check the local Danai publication and PDF page.
- Try CVD, chemical vapour deposition, step cut and oiling. Compare direct matches with related and definition matches.
- Check Copy, Share and Bookmark. Open an existing bookmark from Tools and make sure favorites, identification history and app settings remain accessible after the update.
