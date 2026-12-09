# Baduk Lens - logo and colours

The idea: a black Go stone that is also a camera lens, sitting on a crossing of a kaya-wood board,
framed by the corners of a camera viewfinder. Stone + lens + frame = "point the camera at the board".

## Files

| File | What it is |
|---|---|
| `icon.svg` | The complete app icon with rounded corners. Use it on web pages and in documents. |
| `icon-square.svg` | The same without rounded corners, for app stores that cut the shape themselves. |
| `icon-background.svg` | Launcher icon, back layer: wood and board lines. |
| `icon-foreground.svg` | Launcher icon, front layer: stone, lens and viewfinder corners. |
| `icon-monochrome.svg` | Launcher icon in one colour (Android 13+ "themed icons"). |
| `logo-horizontal.svg` | Icon and the name side by side. |
| `png/` | Ready-made pictures: `icon-192.png`, `icon-512.png`, `icon-1024.png`, `icon-square-512.png` (store listing), `logo-horizontal.png`. |

## Colours

| Name | Value | Used for |
|---|---|---|
| Kaya wood | `#F1CB89` to `#D7A257` | board, icon background |
| Board line | `#3B2A14` | grid lines |
| Ink | `#14201F` | black stone, viewfinder corners, dark surfaces |
| Jade | `#0FA78A` (light `#7BEFD6`, deep `#0A8A72`) | lens ring, best move, buttons |
| Vermilion | `#D9512C` | warnings, clearly worse moves |
| Paper | `#FBF8F2` | light background |

The same colours are defined for the app in `app/src/main/kotlin/com/baduklens/app/ui/theme/Color.kt`.

## Where the app uses the logo

The launcher icon is made of three vector drawables that use **the same coordinates** as the three layer files here
(a 108 x 108 canvas; only the middle 72 x 72 is always visible, and important parts stay inside the middle 66 x 66):

| Layer file | Android drawable |
|---|---|
| `icon-background.svg` | `app/src/main/res/drawable/ic_launcher_background.xml` |
| `icon-foreground.svg` | `app/src/main/res/drawable/ic_launcher_foreground.xml` |
| `icon-monochrome.svg` | `app/src/main/res/drawable/ic_launcher_monochrome.xml` |

They are combined in `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`.

## Changing the logo

1. Edit the layer SVG files (any vector editor, or by hand - they are short).
2. Copy the same change into the matching drawable XML, or re-import the SVG in Android Studio:
   *File > New > Vector Asset > Local file*, then keep the file name of the drawable.
3. Apply the change to `icon.svg`, `icon-square.svg` and `logo-horizontal.svg` (they contain a copy of both layers).
4. Export new PNG files, for example by opening the SVG in a browser at the size you need.
