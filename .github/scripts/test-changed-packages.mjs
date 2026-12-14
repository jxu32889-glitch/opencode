#!/usr/bin/env bun

import { $ } from "bun"
import path from "node:path"

const base = process.env.OPENCODE_SOURCE_SHA
if (!base) throw new Error("OPENCODE_SOURCE_SHA is required.")

const diff = await $`git diff --name-only -z ${base}`.quiet()
const changed = diff.stdout.toString().split("\0").filter(Boolean)
const manifests = await Array.fromAsync(new Bun.Glob("packages/**/package.json").scan())
const packages = await Promise.all(
  manifests.map(async (manifest) => {
    const directory = path.dirname(manifest)
    const metadata = await Bun.file(manifest).json()
    return {
      directory,
      test: metadata.scripts?.test,
      changed: changed.some((file) => file.startsWith(`${directory}/`)),
    }
  }),
)
const targets = packages
  .filter((item) => item.changed && item.test)
  .sort((a, b) => a.directory.localeCompare(b.directory))

if (targets.length === 0) {
  console.log("No changed packages have a package-level test script.")
  process.exit(0)
}

for (const item of targets) {
  console.log(`Running tests in ${item.directory}`)
  await $`bun run test`.cwd(item.directory)
}
