"""Report release-to-register drift without changing documentation or media."""

import json
import re
from pathlib import Path


ROOT = Path(__file__).resolve().parents[2]
DOCS = ROOT / 'docs' / 'illustrated'


def read_json(path):
    return json.loads(path.read_text(encoding='utf-8'))


def registry():
    path = ROOT / 'app/src/main/java/com/roshanravan/mineralatlas/UniversalSearchEngine.kt'
    source = path.read_text(encoding='utf-8')
    result = {}
    for block in re.split(r'RegisteredFeature\(\s*id = "', source)[1:]:
        feature_id = block.split('"', 1)[0]
        name = re.search(r'displayName = "([^"]+)"', block)
        description = re.search(r'description = "([^"]+)"', block)
        category = re.search(r'category = FeatureCategory\.(\w+)', block)
        if not (name and description and category):
            raise ValueError(f'Cannot parse registry entry {feature_id}')
        if feature_id in result:
            raise ValueError(f'Duplicate registry ID {feature_id}')
        result[feature_id] = (name[1], description[1], category[1])
    return result


def main():
    current = registry()
    register = read_json(DOCS / 'MASTER_TUTORIAL_REGISTER.json')
    coverage = read_json(DOCS / 'feature-coverage.json')
    gradle = (ROOT / 'app/build.gradle.kts').read_text(encoding='utf-8')
    version = re.search(r'versionName\s*=\s*"([^"]+)"', gradle)
    build = re.search(r'versionCode\s*=\s*(\d+)', gradle)
    if not version or not build:
        raise SystemExit('Unable to identify the current release version')
    print(f'Application: {version[1]} Build {build[1]}; register baseline: '
          f'{register["baseline"]["version"]} Build {register["baseline"]["build"]}')
    release_changed = (version[1], int(build[1])) != (
        register['baseline']['version'], register['baseline']['build'])
    previous = {item['id']: (item['name'], item['description'], item['category'])
                for item in register['features']}
    added = sorted(current.keys() - previous.keys())
    removed = sorted(previous.keys() - current.keys())
    modified = sorted(key for key in current.keys() & previous.keys()
                      if current[key] != previous[key])
    print(f'Features: {len(current)}; catalog: {len(coverage["features"])}')
    print(f'Added: {added}\nRemoved: {removed}\nModified: {modified}')
    if set(current) != {item['id'] for item in coverage['features']}:
        raise SystemExit('Feature catalog does not match the current registry')

    sources = [
        ('calculator_modes', coverage['calculation_modes']),
        ('tutorials', read_json(DOCS / 'videos/VIDEO_MANIFEST.json')),
        ('screenshots', read_json(DOCS / 'screenshots/manifest.json')),
    ]
    for key, items in sources:
        expected = {item['id'] for item in items}
        actual = {item['id'] for item in register[key]}
        print(f'{key}: {len(expected)}; missing {sorted(expected - actual)}; '
              f'extra {sorted(actual - expected)}')
        if expected != actual or len(items) != len(expected):
            raise SystemExit(f'Register drift: {key}')
    if release_changed or added or removed or modified:
        raise SystemExit('Review changed feature records before updating the release checkpoint')


if __name__ == '__main__':
    main()
