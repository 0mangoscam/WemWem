#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

REPO_NAME="WemWem"
VISIBILITY="${1:---public}"

command -v git >/dev/null || { echo "Falta git: pkg install git -y"; exit 1; }
command -v gh >/dev/null || { echo "Falta GitHub CLI: pkg install gh -y"; exit 1; }

gh auth status >/dev/null 2>&1 || {
  echo "Conecta GitHub primero con: gh auth login"
  exit 1
}

OWNER="$(gh api user --jq .login)"
REPO_FULL="$OWNER/$REPO_NAME"
REMOTE_URL="https://github.com/$REPO_FULL.git"

gh auth setup-git >/dev/null 2>&1 || true

if [ ! -d .git ]; then
  git init
  git branch -M main
fi

git config user.name "${OWNER}"
git config user.email "$(gh api user --jq '.email // empty')"
if [ -z "$(git config user.email)" ]; then
  git config user.email "cryptonovillox@gmail.com"
fi

git add .
if ! git diff --cached --quiet; then
  git commit -m "Fix GitHub redirect and Compose permission screen"
fi

if gh repo view "$REPO_FULL" >/dev/null 2>&1; then
  if git remote get-url origin >/dev/null 2>&1; then
    git remote set-url origin "$REMOTE_URL"
  else
    git remote add origin "$REMOTE_URL"
  fi
  git push -u origin main
else
  git remote remove origin >/dev/null 2>&1 || true
  gh repo create "$REPO_FULL" "$VISIBILITY" --source=. --remote=origin --push
fi

echo
echo "WemWem publicado en: https://github.com/$REPO_FULL"
echo "Ve a Actions > Build WemWem APK."
