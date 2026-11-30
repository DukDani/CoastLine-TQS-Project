#!/usr/bin/env bash
# Every team member runs this once after cloning: bash scripts/setup-hooks.sh
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
git config core.hooksPath .githooks
chmod +x .githooks/* 2>/dev/null || true
echo "Git hooks enabled (core.hooksPath = .githooks)."
echo "Emergency bypass, only when really needed: add --no-verify to commit or push."
