"""Builds the README banners (light and dark theme) and the GitHub social preview from the logo.

Both show the ostrich from branding/mark.svg with the name and a tagline on the chalk background.
The text is turned into outlines (paths), so the images look the same wherever no font is installed.
Run it after a change to the logo, the name or the tagline. How to run it: branding/README.md.
"""

import argparse
import pathlib
import re
import subprocess
import tempfile

from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

REPOSITORY = pathlib.Path(__file__).resolve().parent.parent
MARK = REPOSITORY / "branding" / "mark.svg"
BANNER_LIGHT = REPOSITORY / "branding" / "banner-light.svg"
BANNER_DARK = REPOSITORY / "branding" / "banner-dark.svg"
SOCIAL_PREVIEW_SVG = REPOSITORY / "branding" / "social-preview.svg"
SOCIAL_PREVIEW_PNG = REPOSITORY / "branding" / "social-preview.png"

NAME = "Skip the Fluff"
TAGLINE = "The lessons, without the noise."

MARK_HEAD_COLOUR = "#77716A"

# Colours for GitHub's light and dark theme. On dark, the grey head is lightened to stay visible.
LIGHT = {"background": "#ECE7DD", "name": "#2A211B", "tagline": "#6B6259", "head": MARK_HEAD_COLOUR}
DARK = {"background": "#1F1C19", "name": "#F0ECE5", "tagline": "#B3AAA0", "head": "#A39C93"}

# Each image: its size and corners (GitHub rounds the social preview itself), where the 108 x 108 logo canvas goes and how large, where the text starts.
BANNER_LAYOUT = {
    "width": 1280, "height": 320,
    "mark_x": 0, "mark_y": -60, "mark_scale": 4.6, "corner_radius": 24,
    "text_x": 520, "name_baseline": 168, "name_size": 92, "tagline_baseline": 230, "tagline_size": 36,
}
SOCIAL_PREVIEW_LAYOUT = {
    "width": 1280, "height": 640,
    "mark_x": -40, "mark_y": 40, "mark_scale": 6.4, "corner_radius": 0,
    "text_x": 480, "name_baseline": 320, "name_size": 96, "tagline_baseline": 392, "tagline_size": 40,
}


def mark_drawing(theme: dict) -> str:
    """The logo's drawing in the theme's colours, without the surrounding <svg> element."""
    text = MARK.read_text(encoding="utf-8")
    return re.search(r"<g .*</g>", text, re.DOTALL).group(0).replace(MARK_HEAD_COLOUR, theme["head"])


def text_outline(text: str, font: TTFont, size: float, x: float, baseline: float) -> str:
    """The text as one SVG path, laid out from the font's advance widths."""
    glyph_set = font.getGlyphSet()
    character_map = font.getBestCmap()
    scale = size / font["head"].unitsPerEm
    pen = SVGPathPen(glyph_set)
    cursor = 0.0
    for character in text:
        glyph_name = character_map[ord(character)]
        # Font units point up; SVG points down. The transform flips and places each glyph.
        glyph_pen = TransformPen(pen, (scale, 0, 0, -scale, x + cursor * scale, baseline))
        glyph_set[glyph_name].draw(glyph_pen)
        cursor += font["hmtx"][glyph_name][0]
    return pen.getCommands()


def image(layout: dict, theme: dict, name_font: TTFont, tagline_font: TTFont) -> str:
    """One image as a complete SVG document."""
    width, height = layout["width"], layout["height"]
    name = text_outline(NAME, name_font, layout["name_size"], layout["text_x"], layout["name_baseline"])
    tagline = text_outline(TAGLINE, tagline_font, layout["tagline_size"], layout["text_x"], layout["tagline_baseline"])
    return f"""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {width} {height}" width="{width}" height="{height}">
  <title>{NAME}: {TAGLINE}</title>
  <!-- Made by tools/make_banner.py from branding/mark.svg. Do not edit by hand. -->
  <clipPath id="card"><rect width="{width}" height="{height}" rx="{layout["corner_radius"]}"/></clipPath>
  <g clip-path="url(#card)">
    <rect width="{width}" height="{height}" fill="{theme["background"]}"/>
    <g transform="translate({layout["mark_x"]} {layout["mark_y"]}) scale({layout["mark_scale"]})">
      {mark_drawing(theme)}
    </g>
    <path fill="{theme["name"]}" d="{name}"/>
    <path fill="{theme["tagline"]}" d="{tagline}"/>
  </g>
</svg>
"""


def render_png(svg: pathlib.Path, png: pathlib.Path, width: int, height: int, chrome: pathlib.Path) -> None:
    """Renders the SVG to a PNG of its own size with headless Chrome."""
    with tempfile.TemporaryDirectory() as folder:
        page = pathlib.Path(folder) / "page.html"
        page.write_text(f'<html><body style="margin:0">{svg.read_text(encoding="utf-8")}</body></html>', encoding="utf-8")
        subprocess.run(
            [str(chrome), "--headless", "--hide-scrollbars", f"--screenshot={png}",
             f"--window-size={width},{height}", page.as_uri()],
            check=True, capture_output=True)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--name-font", required=True, type=pathlib.Path, help="Montserrat Bold (.ttf)")
    parser.add_argument("--tagline-font", required=True, type=pathlib.Path, help="Lato Regular (.ttf)")
    parser.add_argument("--chrome", type=pathlib.Path, help="Chrome's executable; renders the social preview PNG")
    arguments = parser.parse_args()

    name_font, tagline_font = TTFont(arguments.name_font), TTFont(arguments.tagline_font)
    BANNER_LIGHT.write_text(image(BANNER_LAYOUT, LIGHT, name_font, tagline_font), encoding="utf-8")
    BANNER_DARK.write_text(image(BANNER_LAYOUT, DARK, name_font, tagline_font), encoding="utf-8")
    SOCIAL_PREVIEW_SVG.write_text(image(SOCIAL_PREVIEW_LAYOUT, LIGHT, name_font, tagline_font), encoding="utf-8")
    if arguments.chrome:
        render_png(SOCIAL_PREVIEW_SVG, SOCIAL_PREVIEW_PNG,
                   SOCIAL_PREVIEW_LAYOUT["width"], SOCIAL_PREVIEW_LAYOUT["height"], arguments.chrome)


if __name__ == "__main__":
    main()
