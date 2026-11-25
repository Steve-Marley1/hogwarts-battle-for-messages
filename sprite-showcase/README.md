# Sprite showcase

Open `index.html` in a browser (double-click works, no server needed).

After adding or changing a set in `sets/<slug>/`, rebuild the data file:

    python3 -I build.py

This writes `data.js`. Folders in `sets/` starting with `_` are skipped unless you pass `--include-test`.

Credits and licenses for every set are on the page itself, under "How to choose".
