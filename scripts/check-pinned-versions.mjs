// Checks that every workspace accepts the versions pinned in the root package.json.
//
// The root `overrides` decide which version gets installed, and npm applies them silently.
// This script makes sure that the root stays the single place where the versions shared by the extension and the webview are chosen.
//
// Usage (from the repository root): npm run check:deps

import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import semver from 'semver';

const DEPENDENCY_FIELDS = ['dependencies', 'devDependencies', 'peerDependencies'];

/**
 * Reads and parses a package.json.
 *
 * @param {string} directory the directory that holds the package.json
 * @returns {Record<string, any>} the parsed manifest
 */
function readManifest(directory) {
    return JSON.parse(readFileSync(join(directory, 'package.json'), 'utf8'));
}

/**
 * Lists the overrides that pin an exact version; ranges such as `^8.0.4` are not pins.
 *
 * @param {Record<string, any>} rootManifest the root package.json
 * @returns {[string, string][]} pairs of package name and pinned version
 */
function exactPins(rootManifest) {
    return Object.entries(rootManifest.overrides ?? {})
        .filter(([, version]) => typeof version === 'string' && semver.valid(version));
}

/**
 * Finds the declarations in one workspace whose range does not include the pinned version.
 *
 * @param {string} workspace the workspace directory, as listed in the root `workspaces`
 * @param {[string, string][]} pins pairs of package name and pinned version
 * @returns {string[]} one message per mismatch
 */
function mismatchesIn(workspace, pins) {
    const manifest = readManifest(workspace);
    return DEPENDENCY_FIELDS.flatMap(field => pins
        .filter(([name]) => manifest[field]?.[name] !== undefined)
        .filter(([name, version]) => !semver.satisfies(version, manifest[field][name]))
        .map(([name, version]) =>
            `${workspace}/package.json: ${field}.${name} is "${manifest[field][name]}", root pins ${version}`));
}

const root = readManifest('.');
const pins = exactPins(root);
const mismatches = root.workspaces.flatMap(workspace => mismatchesIn(workspace, pins));

if (mismatches.length > 0) {
    console.error('Workspace ranges disagree with the versions pinned in the root package.json:');
    mismatches.forEach(message => console.error(`  ${message}`));
    process.exit(1);
}
console.log(`All workspaces accept the ${pins.length} pinned versions.`);
