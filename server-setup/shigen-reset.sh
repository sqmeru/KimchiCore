#!/bin/sh
# PRE_START_SCRIPT for itzg/minecraft-server.
# Not done by the plugin: Folia can neither unload nor create worlds at runtime.
set -eu

DATA="/data"
LEVEL_NAME="${LEVEL:-world}"
FLAG="$DATA/plugins/KimchiCore/shigen-reset-pending"
DIMENSIONS="$DATA/$LEVEL_NAME/dimensions/minecraft"

[ -f "$FLAG" ] || exit 0

for NAME in shigen shigen_nether shigen_end; do
  echo "[shigen-reset] Deleting $DIMENSIONS/$NAME"
  rm -rf "${DIMENSIONS:?}/$NAME"
done

# Removed last so that an interrupted reset is retried on the next start.
rm -f "$FLAG"
