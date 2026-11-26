# Server memory per component

Two small Spring Boot apps with the same page, one in webforJ and one in Product X, and a script that measures how
much server memory one browser session holds for that page.

- `webforj/` is the hello-world app from the webforJ archetype (Spring) on `26.10-SNAPSHOT`, with the page added in
  `src/main/java/com/example/views/ComponentsView.java`.
- `product-x/` is the same page in Product X.
- The page is the start page, `/`. It creates 5,000 components: 2,500 text fields and 2,500 buttons, nothing else.
- A second page, `/empty`, has no components and is the starting point of the measurement.

webforJ runs on http://localhost:8080/ and Product X on http://localhost:8081/.

## Run

You need a JDK (21 or newer, with `jcmd`), Maven and a browser. Ports 8080 and 8081 must be free.

```
./measure.sh webforj
./measure.sh product-x
```

The script builds the app, starts it with a 1 GB heap, and asks you to open two pages in the browser:

1. `/empty`, so a session exists and everything is loaded. It then records the live objects on the server.
2. `/` in a new tab. It records the live objects again.

It prints the difference: the memory held by the page, the bytes per component, and the classes that grew. For
webforJ they are split into BBj classes, webforJ classes and plain Java objects.
Both recordings are made with `jcmd <pid> GC.class_histogram`, which runs a full garbage collection first, so only
objects that are still in use are counted. The files are written to `out/`.

The app keeps running until you press Enter, so you can take a heap dump of the page with the `jcmd` line the
script prints.

Other sizes and versions:

```
./measure.sh webforj 1000            (opens /?n=1000)
WEBFORJ_VERSION=26.03 ./measure.sh webforj
```

## Results

Hyyan, 26 November 2026. MacBook Pro, Apple M2 Pro, 16 GB, macOS 27.0.1, OpenJDK 21.0.11.
5,000 components, one browser session. The output is in `results/hyyan-mac/`.

| | Memory held by the page | Per component |
|---|---|---|
| webforJ 26.10-SNAPSHOT (main of 26 November 2026) | 29.8 MB | 6,243 bytes |
| webforJ 26.03 | 38.7 MB | 8,122 bytes |
| Product X | 13.2 MB | 2,762 bytes |

webforJ holds about 2.2 times the memory of Product X for the same page.

## Who holds the memory

Most of the memory is plain Java maps, and the class list alone does not say who owns them. A heap dump does. For
the webforJ page I took one and assigned every object to the class that holds it:

| Held by | Bytes per component |
|---|---|
| BBj objects kept for each control, with the maps they own | 4,543 |
| BBj registries that keep one entry per control | 738 |
| webforJ objects, with what they own | 439 |
| Generated proxy objects | 142 |
| Not assigned | about 370 |

To check this yourself, run `./measure.sh webforj`, take the heap dump with the `jcmd` line it prints, and open the
dump in a heap analyser such as Eclipse Memory Analyzer.

## Why the snapshot

The app uses `26.10-SNAPSHOT` on purpose. The released 26.03 holds 38.7 MB for the same page. For 26.10 I went
through everything webforJ itself keeps for a component and removed what was not needed, which brought the page
down to about 30 MB. That is as far as webforJ can go on its own: what it still holds is about 0.4 KB per component.
The rest, more than 5 KB per component, belongs to BBj.
