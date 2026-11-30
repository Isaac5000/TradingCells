"""Shared static 216x180 cyberpunk background for the two FE machines."""
import io
from PIL import Image, ImageDraw

PALETTE = {
    "black": (12, 17, 25, 255), "panel": (16, 25, 36, 255),
    "graphite": (34, 42, 56, 255), "metal": (46, 55, 72, 255),
    "edge": (83, 97, 119, 255), "shade": (23, 30, 43, 255),
    "cyan": (43, 217, 232, 255), "cyan_low": (20, 115, 137, 255),
    "cyan_dim": (21, 69, 88, 255),
}


def paint_energy_console() -> bytes:
    """All static trim and 37 slot wells are baked once, not per frame."""
    c = PALETTE
    im = Image.new("RGBA", (216, 180), c["black"])
    d = ImageDraw.Draw(im)
    # Quiet graphite shell; avoid bolts in the title band.
    d.rectangle((0, 0, 215, 179), outline=c["metal"], width=2)
    d.rectangle((3, 3, 212, 176), outline=c["graphite"])
    # Restrained cyan header divider and short symmetric end markers.
    d.line((8, 21, 207, 21), fill=c["cyan_dim"])
    for x0, x1 in ((8, 16), (199, 207)):
        d.line((x0, 21, x1, 21), fill=c["cyan_low"])
    # Working panel; no decorative pixels in text or gauge bands.
    d.rectangle((42, 23, 173, 80), fill=c["shade"], outline=c["metal"])
    d.rectangle((44, 25, 171, 79), fill=c["black"])
    # Thin traces terminate in small contacts beside the real input.
    for x0, x1 in ((48, 82), (133, 167)):
        d.line((x0, 52, x1, 52), fill=c["cyan_dim"])
    for x0, x1 in ((84, 91), (125, 132)):
        d.rectangle((x0, 46, x1, 59), fill=c["graphite"], outline=c["metal"])
        d.line((x0 + 2, 49, x1 - 2, 49), fill=c["cyan_low"])
        d.line((x0 + 2, 56, x1 - 2, 56), fill=c["cyan_dim"])
    # Slot (100,45) with unobstructed 16x16 content.
    d.rectangle((99, 44, 116, 61), fill=c["panel"], outline=c["cyan_low"])
    d.line((100, 45, 115, 45), fill=c["edge"])
    d.line((8, 81, 207, 81), fill=c["metal"])
    # More bottom breathing room; the slots remain at their exact positions.
    d.rectangle((23, 94, 192, 174), fill=c["shade"], outline=c["metal"])
    for y in (96, 114, 132, 154):
        for column in range(9):
            x = 28 + 18 * column
            d.rectangle((x-1, y-1, x+16, y+16),
                        fill=c["panel"], outline=c["edge"])
            d.line((x-1, y+16, x+16, y+16), fill=c["black"])
            d.line((x+16, y, x+16, y+16), fill=c["black"])
    for x0, x1 in ((26, 39), (176, 189)):
        d.line((x0, 173, x1, 173), fill=c["cyan_dim"])
    out = io.BytesIO()
    im.save(out, format="PNG")
    return out.getvalue()
