#!/bin/sh
# PRE_START_SCRIPT for itzg/minecraft-server.
# Not done by the plugin: Folia can neither unload nor create worlds at runtime.
set -eu

DATA="/data"
LEVEL_NAME="${LEVEL:-world}"
PLUGIN="$DATA/plugins/KimchiCore"
FLAG="$PLUGIN/shigen-reset-pending"
SEEDS="$PLUGIN/shigen-seeds"
DIMENSIONS="$DATA/$LEVEL_NAME/dimensions/minecraft"

[ -f "$FLAG" ] || exit 0

for NAME in shigen shigen_nether shigen_end; do
  WORLD="$DIMENSIONS/$NAME"
  METADATA="$WORLD/data/paper/metadata.dat"

  if [ -f "$SEEDS/$NAME/data/minecraft/world_gen_settings.dat" ] && [ -f "$METADATA" ]; then
    echo "[shigen-reset] Resetting $WORLD with a new seed"
    # Folia migrates a world without its metadata, which replaces the new seed's spawn and delays the startup.
    find "$WORLD" -type f ! -path "$METADATA" ! -path "$WORLD/paper-world.yml" -exec rm -f {} +
    cp -R "$SEEDS/$NAME/data" "$WORLD/"
  else
    echo "[shigen-reset] No new seed for $WORLD, deleting it to regenerate the same terrain"
    rm -rf "${DIMENSIONS:?}/$NAME"
  fi
done

# Removed last so that an interrupted reset is retried on the next start.
rm -f "$FLAG"
