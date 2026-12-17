# Covers

`fetch_covers.py` downloads one cover per system listed in `sources.csv` into
`src/main/resources/images/covers/<system_id>.jpg` (height ≤ 480 px, JPEG, ≤ 300 KB).

```
pip install Pillow
python3 tools/covers/fetch_covers.py                 # only missing covers
python3 tools/covers/fetch_covers.py --only gurps --force
```

For each row it takes the page image of `wikipedia_title` (en.wikipedia.org API, `pageimages`),
or `direct_url` when the title is empty or has no image. Systems it could not fetch are printed
and the exit code is 1. Wikipedia rate-limits the API: on HTTP 429 the script waits and retries.

`fantasy_craft`, `icons` and `risus` have no image on Wikipedia, so both columns are empty and
their covers are plain title cards committed by hand; `--force` on them reports them as missing.
`web_search` is not a book, so its cover is a hand-made magnifier icon in the style of `_placeholder.png`
(not in `sources.csv`).
