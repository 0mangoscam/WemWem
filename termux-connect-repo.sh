#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

if [ $# -ne 1 ]; then
  echo "Uso: bash termux-connect-repo.sh https://github.com/USUARIO/WemWem.git"
  exit 1
fi

REPO_URL="$1"
command -v git >/dev/null || { echo "Falta git: pkg install git -y"; exit 1; }

if [ ! -d .git ]; then
  git init
  git branch -M main
  git add .
  git commit -m "WemWem 0.1 initial repository"
fi

git remote remove origin >/dev/null 2>&1 || true
git remote add origin "$REPO_URL"
git push -u origin main

echo
echo "Repositorio conectado y subido: $REPO_URL"
