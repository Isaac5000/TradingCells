"""Portable comparison of generated resource content."""
from io import BytesIO
from PIL import Image


def resource_matches(relative: str, actual: bytes, expected: bytes) -> bool:
    if not relative.endswith(".png"):
        return actual == expected
    # PNG compression can vary between platforms without changing any pixels.
    try:
        with Image.open(BytesIO(actual)) as committed, Image.open(BytesIO(expected)) as generated:
            return (committed.format == "PNG"
                    and committed.size == generated.size
                    and committed.n_frames == generated.n_frames
                    and committed.convert("RGBA").tobytes() == generated.convert("RGBA").tobytes())
    except OSError:
        return False
