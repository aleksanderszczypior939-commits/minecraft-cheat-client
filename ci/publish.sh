#!/usr/bin/env bash
# Pushes ci-out/ to the throwaway branch "ci-results" (single commit, overwritten each run).
set -eu
cd ci-out
git init -q -b ci-results
git config user.name "github-actions"
git config user.email "github-actions@users.noreply.github.com"
git add -A
git commit -q -m "results for ${GITHUB_SHA}"
git push -q -f "https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}.git" ci-results
