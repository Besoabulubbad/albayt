# The stars around the moon

`stars.tsv` is the 2,715 stars the eye sees (to magnitude 5.5): right ascension and declination for the year 2000, to a hundredth of a degree; brightness to a tenth; and how warm the colour is, 0 to 9. The moon's page draws those around the moon ([moon.md](../../../../docs/specs/screens/moon.md)).

**Where it comes from.** NASA's Scientific Visualization Studio, [Deep Star Maps 2020](https://science.nasa.gov/svs/deep-star-maps-2020/) (visualizer Ernie Wright), the picture of the catalogue stars alone: `hiptyc_2020_8k.exr`, SHA-256 `b8ba8adb3ebe8a7d5331bc2aa2fbb930666c993d71da7d831a869c2b2074cd7f`, fetched on 1 January 2027. NASA made it from the Hipparcos-2 and Tycho-2 catalogues. A work of NASA, as the moon's surface is.

**How it is made again.** With that file, `ffmpeg` and Node:

```bash
ffmpeg -i hiptyc_2020_8k.exr -pix_fmt gbrpf32le -f rawvideo map.raw
node read-stars.mjs map.raw stars.tsv
```

**What it is good to.** `MoonStandReferenceTest` finds nine stars of the Yale catalogue in it within 0.02 of a degree. The map cuts the brightest stars off at white, so brightness is read from all the light around a star and set by forty known ones: to about a third of a magnitude, and the seven brightest in no sure order. Two stars that touch on the map, such as Mizar and Alcor, are one here.

**Why not a catalogue itself.** The Yale catalogue comes with no licence text, and NASA's archive says its authors keep their rights; the open copy of the catalogues (HYG) asks that what is made from it be given on its own terms.
