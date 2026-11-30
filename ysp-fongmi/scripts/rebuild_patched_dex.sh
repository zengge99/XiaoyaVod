#!/usr/bin/env bash
# 从 smali/ 重建 prebuilt/classes3.dex（当修改 BssIdentity.smali 后用）
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

echo "需要完整反编译 smali 树（本仓库只跟踪了 patch 过的 BssIdentity.smali）"
echo "步骤："
echo "  1) 从央视频 armeabi-v7a APK 提取 classes3.dex"
echo "  2) baksmali d classes3.dex -o smali_full/"
echo "  3) 用 smali/com/ysp/tv/ckey/BssIdentity.smali 覆盖 smali_full 同名文件"
echo "  4) apktool b 或 smali a 重建 dex → prebuilt/classes3.dex"
echo "  5) ./build.sh 重建 jar"

if [ $# -eq 2 ]; then
  SRC_DEX="$1"; OUT_DEX="$2"
  BAKSMALI="${BAKSMALI:-/root/work/XiaoyaVod/jar/3rd/baksmali-2.5.2.jar}"
  SMALI="${SMALI:-/root/work/XiaoyaVod/jar/3rd/smali-2.5.2.jar}"
  TMP=$(mktemp -d)
  java -jar "$BAKSMALI" d "$SRC_DEX" -o "$TMP/smali"
  cp -r "$ROOT/smali/"* "$TMP/smali/"
  java -jar "$SMALI" a "$TMP/smali" -o "$OUT_DEX"
  echo "rebuilt: $OUT_DEX"
  rm -rf "$TMP"
fi
