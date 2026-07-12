#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

MESSAGE="${1:-WemWem update}"

git add .
if git diff --cached --quiet; then
  echo "No hay cambios nuevos."
  exit 0
fi

git commit -m "$MESSAGE"
git push

echo "Cambios enviados. GitHub Actions compilará una nueva APK."
