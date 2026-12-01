# Imperial Asset Importer

This optional offline build-time workflow extends the 293 built-in cues and 12 permanent table designs. No external game code, credentials, network access, or proprietary source archive is committed. Use only artwork you have permission to reproduce and distribute.

1. Install Python 3.11+ and Pillow: `python3 -m pip install Pillow`.
2. Inventory an accessible APK, APKS or resource ZIP: `python3 tools/imperial_import.py scan /private/source.apks /private/inventory.json`.
3. Review the candidates visually. A filename containing cue/table can be UI artwork, not a playable item. Obtain documented redistribution rights, confirm non-seasonal status, upright cue tip and full dimensions, and documented gameplay ratings. The scanner does not recover missing splits, remotely downloaded resources, encrypted assets or unsupported compressed formats. It supports PNG/WebP and known PNG-backed Cocos plist atlas layouts only.
4. Prepare a private JSON approval manifest. Example schema (replace placeholders with actual values from verified sources):

```json
{
  "schema": 1,
  "license_reference": "documented authorization reference",
  "items": [
    {
      "id": "example_cue",
      "name": "Example Cue",
      "kind": "cue",
      "collection": "imported",
      "permanent": true,
      "image": {"file": "base.apk!assets/cue.png", "sha256": "actual SHA256", "rotate": 0},
      "power": 80, "aim": 80, "spin": 80, "time": 30
    },
    {
      "id": "example_table",
      "name": "Example Table",
      "kind": "table",
      "collection": "imported",
      "permanent": true,
      "felt": "#336633",
      "rail": "#997744",
      "metal": "#CCAA88",
      "cloth_texture": {"file": "base.apk!assets/cloth.png", "sha256": "actual SHA256"},
      "rail_texture": {"file": "base.apk!assets/rail.png", "sha256": "actual SHA256"}
    }
  ]
}
```

For atlas frames specify `file` as the atlas PNG, `sha256` for that PNG, plus `atlas`, `atlas_sha256` and `frame` for its verified plist metadata and frame name. A right-angle rotation can orient a complete cue. Review all crops before distribution. Tables use separate approved repeatable cloth and rail textures on the existing game geometry; they do not copy another game's physical geometry or full-table artwork automatically.

5. Create a private normalized bundle: `python3 tools/imperial_import.py pack /private/source.apks /private/approval.json /private/equipment.zip`.
6. Build locally with a configured Android SDK and an authorized source for the existing classic assets: `IMPERIAL_IMPORT_PACK=/private/equipment.zip bash tools/build.sh`. Supplemental content is embedded before signing. GitHub Actions intentionally does not accept a real supplemental bundle. The existing build signing requirements apply; temporary certificates are not production update keys.

The approval manifest must contain verified values; the example is illustrative, not competitor statistics. Do not reorder or remove previously released imported IDs: append new items at the end to preserve numeric save references. Duplicate normalized cue images and duplicate table texture/color combinations are removed within the new pack; existing catalog equivalence and event status must still be reviewed manually. Use a fresh output ZIP path for every pack. No external files are required to run the default game.

Tests: `python3 tests/test_imperial_import.py` (synthetic fixtures).

## Collection tagging
Set `collection` to `miniclip` only when documented provenance and authorization confirm Miniclip origin. Otherwise use `imported`. The dedicated Miniclip tab intentionally remains empty until an approved pack includes equipment from that source. Classic, Imperial, Miniclip and other imports remain separately filterable. The source tag is supplied by the pack preparer; it is not independent verification of provenance or rights.

## Local installation from 5.6.0
On a normal build, open Worlds → Imperial Modes → Creative Studio → Table Designer → Import ZIP and select the normalized private pack. The pack is validated and copied into app-private storage, with no internet permission. Existing imported IDs must remain in the same order when extending a pack. Built-in items are unchanged. The supplied source's original artwork can be used when authorized; missing artwork and ratings are not recovered automatically. `rating_source` can identify local balancing instead of verified source values.
