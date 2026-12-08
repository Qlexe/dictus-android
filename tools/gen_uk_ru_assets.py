"""One-off generator for uk/ru spellcheck tries and legacy dictionary files.

Reuses the serializer from tools/build_spellcheck_assets.py and word lists from
HermitDave FrequencyWords (content/2018, OpenSubtitles 2018, CC BY-SA 4.0).
"""

import hashlib
import importlib.util
import io
import sys
import unicodedata
import urllib.request
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
ASSETS = REPO / "trie" / "src" / "main" / "assets"
IME_ASSETS = REPO / "ime" / "src" / "main" / "assets"

SOURCES = {
    "uk": "https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/uk/uk_50k.txt",
    "ru": "https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/ru/ru_50k.txt",
}

spec = importlib.util.spec_from_file_location(
    "bsa", REPO / "tools" / "build_spellcheck_assets.py"
)
bsa = importlib.util.module_from_spec(spec)
sys.modules["bsa"] = bsa
spec.loader.exec_module(bsa)


def fetch(url: str) -> tuple[str, str]:
    with urllib.request.urlopen(url, timeout=60) as resp:
        raw = resp.read()
    return raw.decode("utf-8"), hashlib.sha256(raw).hexdigest()


def parse_frequency_words(text: str) -> dict[str, int]:
    words: dict[str, int] = {}
    for line in text.splitlines():
        line = line.strip()
        if not line or " " not in line:
            continue
        word, _, freq_str = line.rpartition(" ")
        try:
            freq = int(freq_str)
        except ValueError:
            continue
        word = unicodedata.normalize("NFC", word).lower().replace("’", "'").replace("‘", "'")
        if not word:
            continue
        if any(ch.isspace() or ch == "-" for ch in word):
            continue
        if freq <= 0:
            continue
        units = bsa.utf16_units(word)
        if not units or len(units) > bsa.MAX_WORD_CODE_UNITS:
            continue
        if word in words:
            words[word] = max(words[word], freq)
        else:
            words[word] = freq
    return words


def main() -> None:
    for lang, url in SOURCES.items():
        text, source_sha = fetch(url)
        words = parse_frequency_words(text)
        print(f"{lang}: {len(words)} words, source sha256={source_sha}")
        binary = bsa.serialize(words)
        bsa.inspect(binary)
        out = ASSETS / f"{lang}_spellcheck.dict"
        out.write_bytes(binary)
        print(f"  wrote {out.name}: {len(binary)} bytes, sha256={hashlib.sha256(binary).hexdigest()}")

        legacy = IME_ASSETS / f"dict_{lang}.txt"
        with open(legacy, "w", encoding="utf-8", newline="\n") as fh:
            for word, freq in words.items():
                fh.write(f"word={word},f={freq},flags=,originalFreq={freq}\n")
        print(f"  wrote {legacy.name}: {len(words)} lines")


if __name__ == "__main__":
    main()
