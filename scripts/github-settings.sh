#!/usr/bin/env bash
set -euo pipefail

if ! command -v gh >/dev/null 2>&1; then
  echo "ERROR: GitHub CLI not found. Install it with 'winget install GitHub.cli', reopen Git Bash and run 'gh auth login'." >&2
  exit 1
fi

repo=$(gh repo view --json nameWithOwner -q .nameWithOwner)
echo "Repository: $repo"

# Squash merge only, PR title becomes the commit title (so the Jira key reaches main), branch deleted after merge.
gh api -X PATCH "repos/$repo" \
  -F allow_squash_merge=true \
  -F allow_merge_commit=false \
  -F allow_rebase_merge=false \
  -F delete_branch_on_merge=true \
  -f squash_merge_commit_title=PR_TITLE \
  -f squash_merge_commit_message=BLANK >/dev/null
echo "OK: squash merge only, PR title as commit title, branch deleted after merge."

if [[ "${1:-}" == "--protect" ]]; then
  if gh api -X PUT "repos/$repo/branches/main/protection" --input - >/dev/null <<'JSON'
{
  "required_status_checks": {
    "strict": false,
    "contexts": ["backend", "simulator", "frontend", "docker images", "pr-conventions"]
  },
  "enforce_admins": true,
  "required_pull_request_reviews": {
    "required_approving_review_count": 1,
    "dismiss_stale_reviews": true
  },
  "required_conversation_resolution": true,
  "required_linear_history": true,
  "restrictions": null,
  "allow_force_pushes": false,
  "allow_deletions": false
}
JSON
  then
    echo "OK: main protected (PR + 1 approval + required checks, no force push)."
  else
    echo "ERROR: GitHub refused. Branch protection on a private repo needs GitHub Pro on the owner account (free with the Student Developer Pack) or a public repo." >&2
    exit 1
  fi
fi
