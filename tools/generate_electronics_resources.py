"""Deterministic pixel art for the electronics feature; --check never writes."""
from pathlib import Path
import argparse
from PIL import Image, ImageDraw
import electronics_machine_geometry as geometry

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/trading_cells/textures"
GRAPHITE = "#242c35"
EDGE = "#485966"
LIGHT = "#657985"
DARK = "#10171e"
CYAN = "#48d9e4"
GOLD = "#e2ad56"
PURPLE = "#b18cf5"

def canvas(size=(16, 16), color=(0, 0, 0, 0)):
    image = Image.new("RGBA", size, color)
    return image, ImageDraw.Draw(image)

def plate(color, highlight, shade):
    im, d = canvas()
    d.polygon([(2, 7), (10, 3), (14, 6), (14, 9), (6, 13), (2, 10)], fill=shade)
    d.polygon([(2, 7), (10, 3), (14, 6), (6, 10)], fill=color)
    d.line([(2, 7), (10, 3), (13, 5)], fill=highlight)
    d.line([(6, 10), (14, 6)], fill=highlight)
    d.line([(6, 11), (6, 12)], fill=shade)
    return im

def chip(accent, large=False):
    im, d = canvas()
    inset = 3 if large else 4
    far = 15-inset
    for n in range(inset+1, far, 2):
        d.line((n, inset-2, n, inset), fill=GOLD)
        d.line((n, far, n, far+2), fill=GOLD)
        d.line((inset-2, n, inset, n), fill=GOLD)
        d.line((far, n, far+2, n), fill=GOLD)
    d.rectangle((inset, inset, far, far), fill=GRAPHITE, outline=LIGHT)
    d.rectangle((inset+2, inset+2, far-2, far-2), fill=DARK, outline=accent)
    d.point((inset+1, inset+1), fill=GOLD)
    return im

def crystal(accent):
    im, d = canvas()
    d.polygon([(8,1),(12,5),(12,10),(7,14),(3,10),(3,5)], fill="#392853")
    d.polygon([(8,1),(12,5),(7,7),(3,5)], fill="#e8d5ff")
    d.polygon([(7,7),(12,5),(12,10),(7,14)], fill=accent)
    d.polygon([(3,5),(7,7),(7,14),(3,10)], fill="#7865ac")
    d.line((7,7,7,13), fill="#d6b8ff")
    return im

def board(mode):
    im,d=canvas()
    d.rectangle((1,3,14,12), fill="#235449", outline="#142c2c")
    d.line((2,4,13,4),fill="#45937e")
    for x in (3,5,7,9,11,13):
        d.line((x,12,x,13),fill=GOLD)
    if mode=="circuit_board":
        d.line([(3,6),(7,6),(7,9),(12,9)], fill=GOLD)
        d.line([(3,10),(5,10),(5,7),(11,7)], fill=GOLD)
        for p in [(3,6),(3,10),(12,9),(11,7)]:
            d.point(p,fill="#ffe8a0")
    elif mode=="memory_module":
        for x in (3,7,11):
            d.rectangle((x,6,x+2,10),fill=DARK,outline=EDGE)
            d.point((x+1,7),fill=PURPLE)
    else:
        d.rectangle((2,6,7,10),fill=GRAPHITE,outline=LIGHT)
        d.rectangle((9,6,13,10),fill="#182d36",outline=CYAN)
        d.line((10,8,12,8),fill=GOLD)
    return im

def coil():
    im,d=canvas()
    d.rectangle((2,6,13,9),fill=LIGHT)
    for x in (3,6,9,12):
        d.rectangle((x,4,x+1,11),fill="#a94e2f")
        d.line((x,4,x,10),fill="#ec9c56")
    d.line((2,8,1,12),fill=GOLD)
    d.line((13,8,14,12),fill=GOLD)
    return im

def capacitor():
    im,d=canvas()
    d.line((6,10,6,14),fill=GOLD)
    d.line((10,10,10,13),fill=GOLD)
    d.rounded_rectangle((3,2,12,11),radius=2,fill="#213949",outline=LIGHT)
    d.rectangle((5,3,6,10),fill=CYAN)
    d.line((8,5,10,5),fill="#d8e8ee")
    d.point((9,4),fill="#d8e8ee")
    d.point((9,6),fill="#d8e8ee")
    return im

def matrix():
    im,d=canvas()
    d.rectangle((2,2,13,13),outline=LIGHT,width=2)
    d.rectangle((5,5,10,10),outline=PURPLE,width=2)
    for x,y in [(3,3),(12,3),(3,12),(12,12)]:
        d.point((x,y),fill=CYAN)
    d.rectangle((7,7,8,8),fill="#e8d5ff")
    return im

def core():
    im,d=canvas()
    d.polygon([(7,0),(13,3),(15,8),(11,14),(5,15),(0,9),(2,3)],fill=GRAPHITE,outline=LIGHT)
    d.polygon([(7,3),(11,5),(12,9),(9,12),(5,11),(3,7)],fill=PURPLE,outline="#6347a7")
    d.rectangle((6,6,9,9),fill="#f0dbff")
    for xy in [(7,1),(14,8),(6,13),(1,7)]:
        d.point(xy,fill=CYAN)
    return im

def wafer():
    im,d=canvas()
    d.ellipse((2,2,13,13),fill="#515c79",outline="#b6c6e2")
    for x in (5,8,11):
        d.line((x,4,x,11),fill="#758db2")
    for y in (5,8,11):
        d.line((4,y,11,y),fill="#758db2")
    d.point((8,8),fill="#cadbff")
    return im

def standard_sprites():
    """Distinct silhouettes and functional markings for the universal catalogue."""
    sprites = {}
    im,d=canvas()
    d.polygon([(2,6),(10,3),(14,5),(14,10),(6,13),(2,11)],fill="#394550",outline=DARK)
    d.polygon([(2,6),(10,3),(14,5),(6,9)],fill="#667986")
    d.line((3,7,6,9,13,6),fill="#96a5b2")
    d.line((6,10,6,12),fill="#202b35")
    sprites["insulating_material"]=im

    im,d=canvas()
    d.ellipse((2,3,13,12),outline="#693b28",width=3)
    d.ellipse((2,2,13,11),outline="#d28a50",width=2)
    d.arc((3,3,12,10),180,350,fill="#ffd3a0")
    d.line([(11,10),(14,12),(14,14)],fill="#dc9556",width=2)
    sprites["conductive_wire"]=im

    im=chip("#edb36e");d=ImageDraw.Draw(im)
    d.line([(6,8),(7,6),(8,9),(9,7)],fill="#ffcf88")
    sprites["analog_microchip"]=im
    im,d=canvas()
    d.rectangle((3,2,12,11),fill=GRAPHITE,outline=LIGHT)
    d.rectangle((5,3,10,6),fill="#a5b8c2",outline=EDGE)
    d.rectangle((6,4,9,5),fill="#586c78")
    d.line((5,11,5,14),fill=GOLD);d.line((8,11,8,14),fill=GOLD);d.line((11,11,11,14),fill=GOLD)
    d.line((5,8,10,8),fill="#f2ae61")
    sprites["power_semiconductor"]=im

    im,d=canvas()
    d.rounded_rectangle((3,2,12,11),radius=2,fill="#8496a4",outline="#40515e")
    d.rectangle((5,4,10,8),fill="#c7d8e1",outline=LIGHT)
    d.line([(6,6),(7,5),(8,7),(9,6)],fill="#5a9db2")
    d.line((5,11,5,14),fill=GOLD);d.line((10,11,10,14),fill=GOLD)
    sprites["oscillator_crystal"]=im

    im,d=canvas()
    d.ellipse((2,1,13,14),fill="#405864",outline="#263843")
    d.ellipse((3,2,12,12),fill="#72c7d3",outline="#a7e2ec")
    d.ellipse((5,3,10,10),fill="#356f99")
    d.line((5,4,7,3),fill="#e4ffff")
    d.arc((3,3,12,12),20,150,fill="#c0eafa")
    sprites["optical_lens"]=im

    im=board("io_interface");d=ImageDraw.Draw(im)
    d.rectangle((2,5,8,10),fill=DARK,outline=LIGHT)
    d.line([(4,8),(4,6),(6,6),(6,8),(7,8)],fill=CYAN)
    d.rectangle((10,6,12,10),fill="#8e9daa")
    sprites["control_unit"]=im

    im,d=canvas()
    d.rectangle((1,3,14,12),fill="#245449",outline="#142c2c")
    d.rectangle((2,5,7,10),fill="#3a4651",outline=LIGHT)
    for y in (5,7,9):d.line((3,y,6,y),fill="#a0b2bf")
    d.rectangle((9,5,12,10),fill="#263743",outline="#e2ad56")
    d.line((9,8,12,8),fill=CYAN)
    for x in (3,6,10,13):d.line((x,12,x,13),fill=GOLD)
    sprites["power_regulator"]=im

    im,d=canvas()
    d.rectangle((1,2,14,13),fill="#394953",outline=DARK)
    for x in (2,4,6,8):d.line((x,3,x,8),fill="#8b9daa")
    d.rectangle((10,3,13,8),fill="#202c36",outline="#627f8c")
    d.line((11,5,12,5),fill="#f0ad58")
    for x in (3,6,9,12):d.rectangle((x-1,11,x,12),fill=GOLD)
    sprites["power_controller"]=im

    im,d=canvas()
    d.rectangle((6,1,9,2),fill="#d7e3e9")
    d.rounded_rectangle((4,2,11,14),radius=2,fill="#30434d",outline=LIGHT)
    d.rectangle((5,4,10,12),fill="#3b9ba4")
    d.line((6,5,6,11),fill="#8be9e9")
    d.line((8,7,10,7),fill="#d4ffff");d.line((9,6,9,8),fill="#d4ffff")
    sprites["energy_cell"]=im

    im,d=canvas()
    d.rectangle((2,3,13,12),fill="#235449",outline="#142c2c")
    d.rectangle((4,4,10,10),fill="#26343f",outline=LIGHT)
    d.ellipse((6,6,8,8),fill="#84e8dc",outline="#c9fff1")
    d.rectangle((11,5,12,9),fill=GOLD)
    for x in (4,7,10):d.line((x,12,x,13),fill=GOLD)
    sprites["sensor_module"]=im

    im,d=canvas()
    d.rectangle((2,2,13,13),fill="#344754",outline="#132431")
    d.ellipse((3,3,12,12),fill="#19323d",outline="#83a2b0")
    d.line((8,4,8,11),fill="#668d9f");d.line((4,8,11,8),fill="#668d9f")
    d.polygon([(8,4),(10,9),(8,8),(6,9)],fill="#b9f8ff")
    d.point((8,8),fill="#e2ad56")
    sprites["navigation_module"]=im

    im,d=canvas()
    d.rectangle((2,4,13,13),fill="#235449",outline="#142c2c")
    d.rectangle((4,7,8,11),fill=DARK,outline=LIGHT)
    d.line([(10,11),(10,7),(12,7),(12,5),(9,5),(9,2),(13,2)],fill=GOLD,width=1)
    for x in (4,6,8,10):d.point((x,13),fill=GOLD)
    sprites["communication_module"]=im

    im,d=canvas()
    d.rectangle((1,7,3,9),fill="#c6d2d7")
    d.rounded_rectangle((3,4,12,12),radius=2,fill="#536775",outline="#26353f")
    d.rectangle((4,5,5,11),fill="#8198a3")
    for x in (7,9):d.line((x,5,x,11),fill="#28343e")
    d.rectangle((12,6,14,10),fill="#a16b40",outline="#d7a36c")
    sprites["electric_motor"]=im

    im,d=canvas()
    d.rectangle((1,7,4,9),fill="#bacbd2",outline="#8395a0")
    d.rectangle((4,5,11,11),fill="#536775",outline="#25343f")
    d.rectangle((5,6,10,7),fill="#92a9b5")
    d.rectangle((11,4,14,12),fill=GRAPHITE,outline=LIGHT)
    d.line((12,6,13,6),fill=CYAN)
    sprites["electromechanical_actuator"]=im

    im,d=canvas()
    d.rectangle((2,3,13,12),fill="#374956",outline="#152631")
    d.rectangle((3,4,5,11),fill="#607b88")
    d.ellipse((6,3,13,12),fill="#131f32",outline="#96b5c8")
    d.ellipse((7,5,11,10),fill="#4d87b8",outline="#72d3dc")
    d.point((8,6),fill="#d7f7ff")
    sprites["optoelectronic_module"]=im

    im,d=canvas()
    d.rectangle((1,3,14,12),fill=GRAPHITE,outline=LIGHT)
    d.rectangle((3,5,12,10),fill="#1a3e51")
    d.line([(4,8),(6,6),(8,9),(10,6),(11,7)],fill=CYAN)
    d.line((5,12,5,13),fill=GOLD);d.line((10,12,10,13),fill=GOLD)
    sprites["display_module"]=im

    im,d=canvas()
    d.ellipse((2,2,13,13),fill="#465764",outline="#1c2a35")
    d.ellipse((4,4,11,11),fill="#1e2e38",outline="#a5b5c2")
    d.ellipse((6,6,9,9),fill="#637c8b",outline="#9bafb8")
    d.line((6,13,6,14),fill=GOLD);d.line((10,13,10,14),fill=GOLD)
    sprites["acoustic_transducer"]=im

    im,d=canvas()
    d.ellipse((2,3,13,12),outline="#3d326e",width=3)
    d.ellipse((2,2,13,11),outline="#8878d4",width=2)
    d.arc((3,3,12,10),180,350,fill="#d9ceff")
    d.line([(11,10),(14,12),(14,14)],fill="#76e1f5",width=2)
    sprites["superconductor"]=im

    im,d=canvas()
    d.rectangle((2,10,13,13),fill=GRAPHITE,outline=LIGHT)
    d.rectangle((5,7,10,10),fill="#7860ae",outline="#bca4ec")
    d.ellipse((3,2,12,8),fill="#402c70",outline="#b99bea")
    d.ellipse((5,3,10,6),fill="#d9c5ff",outline="#f2e8ff")
    d.point((2,2),fill=CYAN);d.point((13,2),fill=CYAN)
    sprites["field_emitter"]=im

    im=core();d=ImageDraw.Draw(im)
    d.rectangle((5,5,10,10),fill="#201e3b",outline="#c8b6f9")
    for x,y in ((6,6),(9,6),(7,8),(9,9)):
        d.point((x,y),fill="#adf3ff")
    d.line((6,6,7,8,9,9),fill="#91c9ee")
    sprites["ai_core"]=im
    return sprites


def console(input_count=3):
    im,d=canvas((216,190),GRAPHITE)
    d.rectangle((0,0,215,189),outline=DARK,width=2)
    d.rectangle((2,2,213,187),outline=EDGE)
    d.rectangle((6,5,209,19),fill="#18232c")
    d.rectangle((28,33,187,37),fill=DARK,outline=EDGE)
    d.polygon([(105,48),(131,48),(131,44),(141,51),(131,58),(131,55),(105,55)],
              fill=DARK,outline=LIGHT)
    d.rectangle((148,43,180,61),outline="#345c66")
    inputs = [(54,44)] if input_count == 1 else [(28,44),(54,44),(80,44)]
    for x,y in inputs+[(156,44)]+[(28+x*18,106+y*18) for y in range(3) for x in range(9)]+[(28+x*18,164) for x in range(9)]:
        d.rectangle((x-1,y-1,x+16,y+16),fill=EDGE)
        d.rectangle((x,y,x+15,y+15),fill=DARK)
    return im

def resources():
    items={
        "copper_plate":plate("#bf7049","#f6b37e","#75402e"),
        "iron_plate":plate("#a4b0b5","#e2e9e7","#58656c"),
        "gold_plate":plate("#d7aa45","#ffe6a1","#967226"),
        "silicon_wafer":wafer(), "circuit_board":board("circuit_board"),
        "logic_microchip":chip(CYAN), "electromagnetic_coil":coil(),
        "microcapacitor":capacitor(), "memory_crystal":crystal(PURPLE),
        "processing_unit":chip(GOLD,True), "memory_module":board("memory_module"),
        "io_interface":board("io_interface"), "quantum_coprocessor":chip(PURPLE,True),
        "containment_matrix":matrix(), "virtualization_core":core(),
    }
    items.update(standard_sprites())
    for name,im in items.items():
        yield ROOT/"item/electronics"/(name+".png"), im
    yield from geometry.textures()
    yield ROOT/"gui/container/electronics/background.png",console()
    yield ROOT/"gui/container/electronics/background_compact.png",console(1)

def main():
    parser=argparse.ArgumentParser()
    parser.add_argument("--check",action="store_true")
    args=parser.parse_args()
    mismatches=[]
    count=0
    for path,image in resources():
        count+=1
        if args.check:
            if not path.exists():
                mismatches.append(str(path))
            else:
                with Image.open(path) as actual:
                    if actual.size!=image.size or actual.convert("RGBA").tobytes()!=image.tobytes():
                        mismatches.append(str(path))
        else:
            path.parent.mkdir(parents=True,exist_ok=True)
            image.save(path)
    for path, content in geometry.models():
        expected = content.encode("utf-8")
        if args.check:
            if not path.is_file() or path.read_bytes() != expected:
                mismatches.append(str(path))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(expected)
    if mismatches:
        raise SystemExit("Mismatched electronics assets: "+", ".join(mismatches))
    print(f"Electronics: {count} PNG assets, 13 models and generated selection/moving geometry, check={args.check}")

if __name__=="__main__":
    main()
