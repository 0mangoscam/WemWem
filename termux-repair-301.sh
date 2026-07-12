#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

command -v git >/dev/null || { echo "Falta git: pkg install git -y"; exit 1; }
command -v gh >/dev/null || { echo "Falta GitHub CLI: pkg install gh -y"; exit 1; }

gh auth status >/dev/null 2>&1 || {
  echo "Conecta GitHub primero con: gh auth login"
  exit 1
}

OWNER="$(gh api user --jq .login)"
REMOTE_URL="https://github.com/${OWNER}/WemWem.git"

gh auth setup-git >/dev/null 2>&1 || true

git remote remove origin >/dev/null 2>&1 || true
git remote add origin "$REMOTE_URL"
git branch -M main

echo "Origin corregido: $REMOTE_URL"
git remote -v
