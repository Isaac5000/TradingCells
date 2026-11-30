"""Authoritative geometry and opaque surface materials for the five industrial machines.

Coordinates are north-facing, in Minecraft's 0..16 model units. Every part
has disjoint interior; full-block collision remains the gameplay contract.
"""
from pathlib import Path
import json
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/trading_cells"
JAVA = ROOT / "src/main/java/com/cosmocraft/trading_cells/feature/electronics/adapters/minecraft/IndustrialMachineGeometry.java"

# name, from, to, material (optionally different north face).
def part(name, lower, upper, material, front=None):
    return (name, lower, upper, material, front)

def base(height=3):
    return [part("load-bearing plinth", (0,0,0),(16,height,16),"chassis")]

MACHINES = {
    "industrial_press": ("PRESS", [
        part("load-bearing plinth",(0,0,0),(16,2,16),"press_graphite"),
        part("left column",(0,2,2),(3,13,14),"press_graphite"),
        part("right column",(13,2,2),(16,13,14),"press_graphite"),
        part("rear drive",(3,2,13),(13,13,16),"press_graphite"),
        part("crown",(0,13,1),(16,15,15),"press_graphite"),
        part("top cover",(2,15,3),(14,16,13),"press_steel"),
        part("left guide foot",(3,2,3),(4,4,6),"press_steel"),
        part("right guide foot",(12,2,3),(13,4,6),"press_steel"),
        part("left guide",(3,4,4),(4,12,5),"press_chrome"),
        part("right guide",(12,4,4),(13,12,5),"press_chrome"),
        part("left guide cap",(3,12,3),(4,13,6),"press_steel"),
        part("right guide cap",(12,12,3),(13,13,6),"press_steel"),
        part("hydraulic cylinder",(5,11,5),(11,13,11),"press_steel"),
        part("fixed sleeve",(6,10,6),(10,11,10),"press_chrome"),
        part("anvil",(4,2,3),(12,3,11),"press_steel"),
        part("workpiece",(5,3,4),(11,4,10),"press_iron"),
        part("left fastener",(0,12,1),(3,13,2),"press_steel"),
        part("right fastener",(13,12,1),(16,13,2),"press_steel"),
    ]),
    "material_refinery": ("REFINERY", [
        part("refinery plinth",(0,0,0),(16,2,16),"refinery_graphite"),
        part("left pump housing",(0,2,1),(3,7,14),"refinery_graphite"),
        part("right pump housing",(13,2,1),(16,7,14),"refinery_graphite"),
        part("vessel floor",(3,2,2),(13,4,13),"refinery_steel"),
        part("left vessel wall",(3,4,2),(4,12,13),"refinery_graphite"),
        part("right vessel wall",(12,4,2),(13,12,13),"refinery_graphite"),
        part("vessel back",(4,4,12),(12,12,13),"refinery_lining"),
        part("rear machinery",(3,2,13),(13,14,15),"refinery_graphite"),
        part("vessel crown",(3,12,2),(13,14,13),"refinery_steel"),
        part("motor collar",(5,14,5),(11,15,11),"refinery_cyan"),
        part("motor cap",(6,15,6),(10,16,10),"refinery_steel"),
        part("left pipe foot",(1,7,5),(3,8,7),"refinery_chrome"),
        part("left pipe coupling",(0,8,4),(3,10,8),"refinery_cyan"),
        part("left pipe riser",(1,10,5),(3,12,7),"refinery_chrome"),
        part("left pipe elbow",(1,12,5),(3,14,8),"refinery_steel"),
        part("right pipe foot",(13,7,5),(15,8,7),"refinery_chrome"),
        part("right pipe coupling",(13,8,4),(16,10,8),"refinery_cyan"),
        part("right pipe riser",(13,10,5),(15,12,7),"refinery_chrome"),
        part("right pipe elbow",(13,12,5),(15,14,8),"refinery_steel"),
        part("window sill",(4,3,1),(12,4,2),"refinery_steel"),
        part("window lintel",(4,12,1),(12,13,2),"refinery_steel"),
        part("left window rail",(3,4,1),(4,12,2),"refinery_chrome"),
        part("right window rail",(12,4,1),(13,12,2),"refinery_chrome"),
        part("temperature gauge",(5,13,1),(11,15,2),"refinery_graphite"),
        part("status bezel",(5,2,1),(11,3,2),"refinery_graphite"),
        part("rear radiator",(5,4,15),(11,12,16),"refinery_graphite"),
        part("crucible left",(4,4,5),(5,6,11),"refinery_refractory"),
        part("crucible right",(11,4,5),(12,6,11),"refinery_refractory"),
        part("crucible rear",(5,4,10),(11,6,11),"refinery_refractory"),
        part("crucible lip",(5,4,5),(11,5,6),"refinery_refractory"),
        part("crucible lining",(5,4,6),(11,5,10),"refinery_refractory"),
        part("left heater mount",(4,6,6),(5,10,7),"refinery_steel"),
        part("right heater mount",(11,6,6),(12,10,7),"refinery_steel"),
    ]),
    "lithography_machine": ("LITHOGRAPHY", [
        part("lithography plinth",(0,0,0),(16,2,16),"litho_graphite"),
        part("left optical tower",(0,2,2),(3,13,14),"litho_graphite"),
        part("right optical tower",(13,2,2),(16,13,14),"litho_graphite"),
        part("optical chamber back",(3,4,14),(13,13,15),"litho_lining"),
        part("precision bed",(3,2,2),(13,4,14),"litho_steel"),
        part("optical bridge",(0,13,1),(16,15,15),"litho_steel"),
        part("optical housing",(4,15,4),(12,16,12),"litho_graphite"),
        part("optical barrel",(5,12,5),(11,13,11),"litho_steel"),
        part("objective collar",(6,11,6),(10,12,10),"litho_steel"),
        part("objective lens",(7,10,7),(9,11,9),"litho_lens"),
        part("left chamber rail",(2,4,1),(3,12,2),"litho_cyan"),
        part("right chamber rail",(13,4,1),(14,12,2),"litho_cyan"),
        part("window sill",(3,3,1),(13,4,2),"litho_steel"),
        part("window lintel",(3,12,1),(13,13,2),"litho_steel"),
        part("left console",(0,5,1),(2,10,2),"litho_graphite"),
        part("right console",(14,5,1),(16,10,2),"litho_graphite"),
        part("left guard",(0,2,1),(3,4,2),"litho_steel"),
        part("right guard",(13,2,1),(16,4,2),"litho_steel"),
        part("rear cooling bank",(4,5,15),(12,12,16),"litho_graphite"),
        part("left upper trim",(0,15,5),(3,16,11),"litho_steel"),
        part("right upper trim",(13,15,5),(16,16,11),"litho_steel"),
        part("lithography bezel",(5,2,1),(11,3,2),"litho_graphite"),
    ]),
    "electronics_assembler": ("ASSEMBLER", [
        part("assembler plinth",(0,0,0),(16,2,16),"asm_graphite"),
        part("left tower",(0,2,2),(2,13,14),"asm_graphite"),
        part("right tower",(14,2,2),(16,13,14),"asm_graphite"),
        part("rear enclosure",(2,2,14),(14,13,15),"asm_graphite"),
        part("roof bridge",(0,14,1),(16,16,15),"asm_steel"),
        part("gantry rail",(2,13,7),(14,14,9),"asm_chrome"),
        part("left rail mount",(2,12,9),(3,13,10),"asm_steel"),
        part("right rail mount",(13,12,9),(14,13,10),"asm_steel"),
        part("assembly bed",(5,2,4),(11,5,12),"asm_steel"),
        part("left feeder",(2,2,5),(5,6,12),"asm_graphite"),
        part("right feeder",(11,2,5),(14,6,12),"asm_graphite"),
        part("left tape",(3,5,4),(5,6,5),"asm_steel"),
        part("right tape",(11,5,4),(13,6,5),"asm_steel"),
        part("left reel",(2,6,11),(5,10,13),"asm_steel"),
        part("right reel",(11,6,11),(14,10,13),"asm_steel"),
        part("assembler left console",(0,5,1),(2,11,2),"asm_graphite"),
        part("assembler right console",(14,5,1),(16,11,2),"asm_graphite"),
        part("assembler left window rail",(1,4,1),(2,5,2),"asm_cyan"),
        part("assembler right window rail",(14,4,1),(15,5,2),"asm_cyan"),
        part("window lintel",(2,13,1),(14,14,2),"asm_steel"),
        part("window sill",(2,3,1),(14,4,2),"asm_steel"),
        part("rear radiator",(4,5,15),(12,12,16),"asm_graphite"),
        part("left safety foot",(0,2,1),(2,4,2),"asm_graphite"),
        part("right safety foot",(14,2,1),(16,4,2),"asm_graphite"),
        part("reflow housing",(5,3,12),(11,6,14),"asm_graphite"),
    ]),
    "quantum_synthesizer": ("SYNTHESIZER", [
        part("quantum plinth",(0,0,0),(16,2,16),"q_graphite"),
        part("quantum left pillar",(0,2,4),(3,13,13),"q_graphite"),
        part("quantum right pillar",(13,2,4),(16,13,13),"q_graphite"),
        part("quantum crown",(0,13,3),(16,15,15),"q_steel"),
        part("quantum top cover",(3,15,5),(13,16,13),"q_graphite"),
        part("quantum rear wall",(3,2,13),(13,13,15),"q_graphite"),
        part("quantum lower housing",(5,2,4),(11,4,12),"q_steel"),
        part("quantum upper housing",(5,12,4),(11,13,12),"q_steel"),
        part("quantum left electrode",(3,7,6),(4,9,10),"q_steel"),
        part("quantum right electrode",(12,7,6),(13,9,10),"q_steel"),
        part("quantum left coil",(1,4,2),(3,11,4),"q_field"),
        part("quantum right coil",(13,4,2),(15,11,4),"q_field"),
        part("quantum left boot",(0,2,0),(3,4,4),"q_steel"),
        part("quantum right boot",(13,2,0),(16,4,4),"q_steel"),
        part("quantum left shoulder",(0,11,2),(3,13,4),"q_steel"),
        part("quantum right shoulder",(13,11,2),(16,13,4),"q_steel"),
        part("quantum control",(6,2,0),(10,4,3),"q_graphite"),
        part("quantum left front winding",(3,2,1),(6,4,3),"q_field"),
        part("quantum right front winding",(10,2,1),(13,4,3),"q_field"),
        part("quantum left conduit",(0,4,13),(1,12,15),"q_cyan"),
        part("quantum right conduit",(15,4,13),(16,12,15),"q_cyan"),
        part("quantum cooler",(5,5,15),(11,12,16),"q_graphite"),
    ]),
}

# Opaque luminous surfaces share one mesh, core uses one rotatable cube.
SYNTH_CORE = [part("quantum core",(6,5,6),(10,9,10),"q_core_face")]
SYNTH_FIELD = [
    part("lower field ring",(5,4,5),(11,5,11),"q_field"),
    part("upper field ring",(5,11,5),(11,12,11),"q_field"),
    part("left field contact",(4,7,7),(5,9,9),"q_field"),
    part("right field contact",(11,7,7),(12,9,9),"q_field"),
]
SYNTH_REST = SYNTH_CORE + SYNTH_FIELD

# Effects exist only in the native client meshes. A single axial beam is
# occluded by the opaque core, so both visible gaps track its lift for free.
SYNTH_BEAM = ((7.875,5,7.875),(8.125,11,8.125))
_SYNTH_LEFT_ARC = (
    ((5,7.9375,7.9375),(5.375,8.0625,8.0625)),
    ((5.375,7.9375,7.9375),(5.5,8.4375,8.0625)),
    ((5.5,8.3125,7.9375),(6.5,8.4375,8.0625)),
)
SYNTH_ARCS = _SYNTH_LEFT_ARC + tuple(
    ((16-hi[0],lo[1],lo[2]),(16-lo[0],hi[1],hi[2]))
    for lo,hi in _SYNTH_LEFT_ARC
)


# Coordinates also generate the client mesh. Only the rod is allowed to
# telescope inside the solid, opaque cylinder and sleeve.
PRESS_MOVING = [
    (part("pressing die",(4,7,3),(12,9,11),"press_graphite"),0,0),
    (part("moving collar",(6,9,6),(10,10,10),"press_chrome"),0,12),
    (part("piston",(7,10,7),(9,14,9),"press_chrome"),20,12),
]
PRESS_REST = [p for p,_,_ in PRESS_MOVING if p[0] != "piston"]
PRESS_STROKE = 3

# Visible chamber extends from y=6 (melt) to y=12 (extractor housing).
# Unit-height parts are transformed only along their plain vertical grain.
REFINERY_MOVING = [
    (part("extractor rod",(7,11,7),(9,12,9),"refinery_chrome"),0,0),
    (part("seed holder",(7,10,7),(9,11,9),"refinery_steel"),12,0),
    (part("molten silicon",(5,5,6),(11,6,10),"refinery_melt"),24,0),
]
REFINERY_INDICATOR = [
    (part("status lamp",(6,2,0),(10,3,1),"refinery_lamp"),0,16),
]
# Unit-height mesh, translated and extended between the melt and seed.
REFINERY_CRYSTAL = [
    (part("crystal center",(7,0,6),(9,1,10),"refinery_crystal"),12,16),
    (part("crystal left facet",(6,0,7),(7,1,9),"refinery_crystal"),28,16),
    (part("crystal right facet",(9,0,7),(10,1,9),"refinery_crystal"),36,16),
]
REFINERY_THERMAL = [
    (part("left heater",(4,6,7),(5,10,10),"refinery_heater"),48,0),
    (part("right heater",(11,6,7),(12,10,10),"refinery_heater"),48,8),
    (part("temperature display",(6,13,0),(10,14,1),"refinery_lamp"),48,16),
]
REFINERY_REST = [p for p,_,_ in REFINERY_MOVING + REFINERY_INDICATOR + REFINERY_THERMAL]
REFINERY_WINDOW = ((4,4,2),(12,12,3))

# Stage and wafer move as a rigid assembly within the chamber.
LITHO_STAGE = [(part("alignment stage",(4,4,4),(12,5,12),"litho_steel"),0,0)]
LITHO_WAFER = [
    (part("wafer center",(6,5,5),(10,6,11),"litho_wafer"),32,0),
    (part("wafer left",(5,5,6),(6,6,10),"litho_wafer"),52,0),
    (part("wafer right",(10,5,6),(11,6,10),"litho_wafer"),62,0),
]
LITHO_PATTERNS = [[(p,u,v+16*step) for p,u,v in LITHO_WAFER] for step in range(1,5)]
LITHO_INDICATOR = [(part("lithography status",(6,2,0),(10,3,1),"litho_cyan"),0,16)]
LITHO_BEAM = [(part("exposure beam",(7.5,6,7.5),(8.5,10,8.5),"litho_lens"),16,16)]
LITHO_REST = [p for p,_,_ in LITHO_STAGE+LITHO_WAFER+LITHO_INDICATOR]
LITHO_WINDOW = ((3,4,1),(13,12,2))

# All positions are model units; the nozzle ends at y=7 when extended.
ASSEMBLER_HEAD = [
    part("gantry carriage",(6,11,7),(10,13,9),"asm_graphite"),
    part("nozzle motor",(7,10,7),(9,11,9),"asm_cyan"),
]
ASSEMBLER_STEM = [part("nozzle stem",(7,9,7),(9,10,9),"asm_chrome")]
ASSEMBLER_TIP = [part("vacuum tip",(7,8,7),(9,9,9),"asm_steel")]
ASSEMBLER_BOARD = [part("assembly pcb",(5,5,5),(11,6,11),"asm_pcb")]
ASSEMBLER_CHIP = [part("sample chip",(6,6,7),(7,7,8),"asm_chip")]
ASSEMBLER_LAMP = [part("assembly status",(5,2,0),(11,3,1),"asm_cyan")]
ASSEMBLER_HEAT = [part("reflow strip",(6,6,12),(10,7,13),"asm_cyan")]
ASSEMBLER_REST = ASSEMBLER_HEAD+ASSEMBLER_STEM+ASSEMBLER_TIP+ASSEMBLER_BOARD+ASSEMBLER_LAMP+ASSEMBLER_HEAT+[
    part("left feed component",(4,6,7),(5,7,8),"asm_chip"),
    part("right feed component",(11,6,7),(12,7,8),"asm_chip"),
]
ASSEMBLER_WINDOW = ((2,4,1),(14,13,2))

# Quiet, mostly solid surfaces. Accent colours belong to working components.
MATERIALS = {
    "q_graphite": ("#39434f","#283540","#63717e","#1b2733"),
    "q_steel": ("#8895a3","#647482","#c0cbd2","#465463"),
    "q_field": ("#8764bf","#553e88","#c8a3ff","#392754"),
    "q_cyan": ("#369cae","#246675","#8ce9f1","#1a4355"),
    "q_core_face": ("#8361bc","#513a84","#d2b4ff","#30234d"),
    "asm_graphite": ("#37444f","#26343e","#627684","#19252e"),
    "asm_steel": ("#8598a5","#617582","#c0d0d7","#455865"),
    "asm_chrome": ("#b8ccd2","#859aa8","#e3edf0","#526a79"),
    "asm_cyan": ("#35b6c3","#286a79","#a0f4f1","#1b4854"),
    "asm_pcb": ("#27784f","#20543c","#62ae75","#173b2a"),
    "asm_chip": ("#35414d","#202a35","#8295a1","#141c25"),
    "litho_graphite": ("#394650","#293640","#627581","#202b34"),
    "litho_steel": ("#879aa6","#697e8b","#c2d0d7","#536773"),
    "litho_lining": ("#344f65","#293f55","#54758d","#202e40"),
    "litho_cyan": ("#3a9ca9","#236772","#9be6e7","#214653"),
    "litho_lens": ("#8d78cb","#604b9e","#d6c4ff","#423469"),
    "litho_wafer": ("#506c89","#3b506d","#829db6","#293e56"),
    "refinery_graphite": ("#394650","#29363e","#657883","#17232b"),
    "refinery_steel": ("#8397a2","#657c89","#c1d0d4","#485e6b"),
    "refinery_chrome": ("#b7cbd0","#8fa5af","#e4f5f3","#526b78"),
    "refinery_refractory": ("#62605d","#484644","#a19a8d","#383634"),
    "refinery_lining": ("#565c63","#424950","#77818a","#343b42"),
    "refinery_heater": ("#80513c","#59362d","#b87a4c","#32272a"),
    "refinery_melt": ("#ad633b","#754331","#f2b76b","#53322b"),
    "refinery_crystal": ("#a5c0d8","#6a88a5","#e2f0fa","#455d79"),
    "refinery_cyan": ("#298991","#20545e","#7ae2e4","#15373f"),
    "refinery_lamp": ("#bcd9dc","#79999d","#e6ffff","#526f75"),
    "press_graphite": ("#3b444e","#303842","#64717d","#222932"),
    "press_steel": ("#88939e","#687581","#bbc6ce","#515d69"),
    "press_chrome": ("#bac7ce","#8b9aa6","#e3edf1","#687884"),
    "press_iron": ("#a0aab3","#7e8b97","#d3dbe0","#5c6873"),
    "chassis": ("#3d4b56","#374550","#495966","#303c46"),
    "steel": ("#8597a1","#798b95","#96a7ad","#6a7a84"),
    "chrome": ("#c4d3d8","#aebfc7","#dce8eb","#8fa4af"),
    "copper": ("#b87d55","#a66c48","#cf976b","#925c3f"),
    "hydraulic": ("#30393e","#2a3339","#465359","#232b30"),
    "reactor": ("#397e87","#31727d","#58a6ac","#245864"),
    "wafer": ("#677b9e","#586d90","#9cafd0","#405473"),
    "lens": ("#a48ae0","#8d72c7","#e1caff","#624a9d"),
    "board": ("#37785f","#316c55","#58937a","#23503f"),
    "chip": ("#29343d","#242e36","#52616c","#1b252c"),
    "joint": ("#657781","#5c6e79","#8799a1","#465660"),
    "field": ("#665887","#574975","#9a83bf","#44395e"),
    "quantum": ("#9575d1","#8061be","#d8c5f8","#604695"),
    "cyan": ("#429fa8","#348994","#80d4d8","#286e78"),
}

def texture(name):
    body, shade, light, dark = MATERIALS[name]
    image = Image.new("RGBA", (16,16), body)
    draw = ImageDraw.Draw(image)
    # Native-scale, subdued highlights; no miniature panel repeated on every face.
    for y in (3, 11):
        for x in range((y * 3) % 5, 16, 7):
            draw.point((x,y), fill=shade)
    if name.startswith(("asm_", "q_")):
        draw.rectangle((0,0,15,15),fill=body)
        draw.line((0,0,15,0),fill=light)
        draw.line((0,15,15,15),fill=shade)
        for x in (1,14):
            draw.line((x,1,x,14),fill=shade)
        mirror_horizontal(image)
    elif name.startswith("litho_"):
        draw.rectangle((0,0,15,15),fill=body)
        draw.line((1,0,1,15),fill=shade)
        draw.line((4,0,4,15),fill=light)
        if name=="litho_cyan":
            draw.line((0,0,15,0),fill=light)
        mirror_horizontal(image)
    elif name.startswith("refinery_"):
        if name == "refinery_lamp":
            draw.rectangle((0,0,15,15),fill="#c6e2e4")
        elif name == "refinery_cyan":
            for y in (2,6,10,14):
                draw.line((0,y,15,y),fill=light)
        elif name in {"refinery_crystal", "refinery_chrome"}:
            # Longitudinal grain is invariant under vertical growth/extension.
            draw.rectangle((0,0,15,15),fill=body)
            draw.line((0,0,0,15),fill=light)
            draw.line((1,0,1,15),fill=shade)
            draw.line((3,0,3,15),fill=light)
        elif name == "refinery_melt":
            draw.rectangle((0,0,15,15),fill=body)
            for x,y in ((1,1),(4,2),(2,3),(7,5)):
                draw.point((x,y),fill=light)
        elif name == "refinery_heater":
            for y in (1,3,5,7,9,11,13,15):
                draw.line((0,y,15,y),fill=light)
        else:
            draw.line((2,0,2,15),fill=light)
            draw.line((13,0,13,15),fill=shade)
    elif name.startswith("press_"):
        for x in (2,9):
            draw.line((x,0,x,15),fill=light if name=="press_chrome" else shade)
        if name=="press_chrome":
            draw.line((3,0,3,15),fill=light)
    elif name in {"chrome", "copper", "steel"}:
        draw.line((0, 5, 15, 5), fill=light)
        draw.line((0, 13, 15, 13), fill=shade)
    elif name == "hydraulic":
        for y in (2,6,10,14):
            draw.line((0,y,15,y),fill=light)
    if name.startswith("refinery_"):
        mirror_horizontal(image)
    return image

def mirror_horizontal(image):
    """Reflect the authored left half without resampling or changing texel density."""
    width,height=image.size
    for y in range(height):
        for x in range(width//2):
            image.putpixel((width-1-x,y),image.getpixel((x,y)))

# Explicit hero surfaces. A panel is drawn at the real face dimensions rather
# than scaling a 16x16 icon onto a narrow strip. Other faces use plain materials.
PANELS = {
    ("quantum crown","north"): "q_header",
    ("quantum left front winding","north"): "q_coil",
    ("quantum right front winding","north"): "q_coil",
    ("quantum cooler","south"): "q_cooler",
    ("quantum left pillar","north"): "q_column",
    ("quantum right pillar","north"): "q_column",
    ("lower field ring","north"): "q_coil",
    ("upper field ring","north"): "q_coil",
    ("left field contact","north"): "q_coil",
    ("right field contact","north"): "q_coil",
    ("assembler plinth","north"): "asm_base",
    ("roof bridge","north"): "asm_header",
    ("assembler left console","north"): "asm_control",
    ("assembler right console","north"): "asm_control",
    ("left safety foot","north"): "asm_safety",
    ("right safety foot","north"): "asm_safety",
    ("left feeder","north"): "asm_feeder",
    ("right feeder","north"): "asm_feeder",
    ("gantry carriage","north"): "asm_head",
    ("gantry rail","north"): "asm_guide",
    ("assembly bed","up"): "asm_socket",
    ("lithography plinth","north"): "litho_base",
    ("optical bridge","north"): "litho_header",
    ("left console","north"): "litho_controls",
    ("right console","north"): "litho_controls",
    ("left guard","north"): "litho_safety",
    ("right guard","north"): "litho_safety",
    ("left optical tower","west"): "vent",
    ("right optical tower","east"): "vent",
    ("rear cooling bank","south"): "vent",
    ("objective lens","north"): "litho_optic",
    ("objective lens","down"): "litho_optic",
    ("alignment stage","north"): "litho_stage",
    ("alignment stage","up"): "litho_socket",
    ("refinery plinth","north"): "refinery_base",
    ("crucible lip","north"): "refinery_crucible",
    ("left pump housing","north"): "refinery_pump",
    ("right pump housing","north"): "refinery_pump",
    ("left pump housing","west"): "vent",
    ("right pump housing","east"): "vent",
    ("temperature gauge","north"): "refinery_screen",
    ("vessel crown","north"): "refinery_header",
    ("left window rail","north"): "refinery_rail",
    ("right window rail","north"): "refinery_rail",
    ("rear radiator","south"): "vent",
    ("motor cap","up"): "refinery_cap",
    ("status lamp","north"): "refinery_lamp",
    ("left column", "west"): "press_side",
    ("right column", "east"): "press_side",
    ("left column", "north"): "press_post",
    ("right column", "north"): "press_post",
    ("left fastener", "north"): "press_bolt",
    ("right fastener", "north"): "press_bolt",
    ("top cover", "up"): "press_top",
    ("hydraulic cylinder", "north"): "press_motor",
    ("pressing die", "north"): "press_head",
    ("pressing die", "south"): "press_head",
    ("load-bearing plinth", "north"): "base",
    ("crown", "north"): "header",
    ("rear drive", "south"): "vent",
    ("workpiece", "up"): "metal",
    ("reactor", "north"): "tank",
    ("gauge housing", "north"): "gauge",
    ("valve handle", "up"): "valve",
    ("rear cooler", "south"): "vent",
    ("drain", "north"): "port",
    ("wafer", "up"): "wafer",
    ("optical head", "north"): "optics",
    ("objective lens", "down"): "lens",
    ("lens barrel", "north"): "optics",
    ("control console", "north"): "controls",
    ("controller", "north"): "controls",
    ("controller", "up"): "controls",
    ("circuit board", "up"): "circuit",
    ("mounted chip", "up"): "chip",
    ("parts feeder", "north"): "feeder",
    ("left front coil", "north"): "coil",
    ("right front coil", "north"): "coil",
}

def panel_texture(style, material, w, h):
    body, shade, light, dark = MATERIALS[material]
    image = Image.new("RGBA", (w,h), body)
    d = ImageDraw.Draw(image)
    # Every coordinate is in actual pixels; no resampling.
    if style=="q_header":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.line((0,0,w-1,0),fill=light)
        d.line((w//2-3,h-1,w//2+2,h-1),fill="#89eff8")
    elif style=="q_coil":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        if h==1:
            for x in range(w):
                d.point((x,0),fill="#e2c6ff" if x%2==0 else "#644894")
        else:
            for y in range(0,h,2):
                d.line((0,y,w-1,y),fill="#d6b1ff")
    elif style=="q_column":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.line((0,0,0,h-1),fill=light)
        d.line((w-1,0,w-1,h-1),fill=light)
        d.line((w//2,3,w//2,h-4),fill="#68cadc")
    elif style=="q_cooler":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        for y in range(1,h,2):
            d.line((1,y,w-2,y),fill="#65becd")
    elif style in {"asm_base","asm_header","asm_head","asm_control","asm_feeder"}:
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.line((0,0,w-1,0),fill=shade)
        if h>1:
            d.line((1,h//2,w-2,h//2),fill="#65dce4")
    elif style=="asm_guide":
        d.line((0,0,w-1,0),fill="#dce6eb")
    elif style=="asm_safety":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.line((0,h-1,w-1,h-1),fill="#c6a155")
    elif style=="asm_socket":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.rectangle((1,1,w-2,h-2),fill="#263540")
    elif style in {"litho_base","litho_header","litho_stage"}:
        d.rectangle((0,0,w-1,h-1),fill=dark)
        if w>=4:
            d.line((2,h//2,w-3,h//2),fill="#6cdbdf" if style!="litho_base" else shade)
    elif style == "litho_socket":
        d.rectangle((0,0,w-1,h-1),fill=shade)
        d.rectangle((1,1,w-2,h-2),fill="#263540")
        d.line((0,0,w-1,0),fill=light)
        d.line((1,h-1,w-2,h-1),fill=dark)
        for x in (0,w-1):
            d.point((x,h//2),fill="#7396a7")
    elif style == "litho_controls":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.line((0,1,w-1,1),fill="#71d5dc")
        d.line((0,h-2,w-1,h-2),fill=light)
    elif style == "litho_safety":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.point((w//2,h-1),fill="#d4b45b")
    elif style == "litho_optic":
        d.rectangle((0,0,w-1,h-1),fill=shade)
        d.line((0,h//2,w-1,h//2),fill=light)
    elif style == "litho_wafer":
        d.rectangle((0,0,w-1,h-1),fill=body)
        d.line((0,0,w-1,0),fill=light)
        d.line((0,h-1,w-1,h-1),fill=shade)
    elif style == "refinery_base":
        d.line((0,h-1,w-1,h-1),fill=dark)
        d.line((2,0,w-3,0),fill=light)
    elif style == "refinery_pump":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.line((w//2,1,w//2,h-3),fill="#64dce3")
        d.line((0,h-1,w-1,h-1),fill=shade)
        d.point((w//2,h-2),fill=light)
    elif style == "refinery_screen":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.line((1,0,w-2,0),fill=light)
    elif style == "refinery_crucible":
        d.line((0,0,w-1,0),fill=light)
        d.line((0,h-1,w-1,h-1),fill=dark)
    elif style == "refinery_header":
        d.line((0,h-1,w-1,h-1),fill=dark)
        d.line((0,0,w-1,0),fill=light)
    elif style == "refinery_rail":
        d.line((0,1,w-1,1),fill=light)
        d.line((0,2,0,h-3),fill="#68d6dd")
        d.line((0,h-2,w-1,h-2),fill=shade)
    elif style == "refinery_tank":
        d.rectangle((0,0,w-1,h-1),fill=shade)
        d.rectangle((0,h//2,w-1,h-1),fill=body)
        d.line((0,h//2,w-1,h//2),fill=light)
        d.line((1,1,1,h-2),fill="#34777f")
    elif style == "refinery_cap":
        d.rectangle((0,0,w-1,h-1),outline=dark)
        d.rectangle((1,1,w-2,h-2),fill=light)
    elif style == "refinery_lamp":
        d.rectangle((0,0,w-1,h-1),fill="#74adb3")
    elif style == "refinery_blade":
        d.line((0,0,w-1,0),fill=light)
        d.line((0,h-1,w-1,h-1),fill="#6cbdc2")
    elif material.startswith("press_") and style=="base":
        d.line((0,h-1,w-1,h-1),fill=dark)
        for x in range(4,w-3,2):
            d.point((x,0),fill=dark)
        for x in (1,w-2):
            d.point((x,0),fill=light)
    elif material.startswith("press_") and style=="header":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.line((3,h//2,w-4,h//2),fill="#65dce4")
    elif style=="press_side":
        d.rectangle((0,0,w-1,h-1),outline=dark)
        d.rectangle((1,1,w-2,h-2),fill=shade)
        d.line((1,1,w-2,1),fill=light)
        for x in (3,5,7):
            d.line((x,4,x,min(7,h-2)),fill="#57cbd6")
        for xy in ((1,2),(w-2,h-2)):
            d.point(xy,fill=light)
    elif style=="press_post":
        d.line((0,0,0,h-1),fill=dark)
        d.line((w-1,0,w-1,h-1),fill=light)
    elif style=="press_bolt":
        d.point((w//2,h//2),fill=light)
    elif style=="press_top":
        d.rectangle((0,0,w-1,h-1),outline=dark)
        d.rectangle((2,2,w-3,h-3),fill=shade)
        d.line((2,2,w-3,2),fill=light)
    elif style=="press_motor":
        d.line((0,h-1,w-1,h-1),fill=dark)
        d.line((1,0,w-2,0),fill=light)
    elif style=="press_head":
        d.line((0,0,w-1,0),fill=light)
        d.line((0,h-1,w-1,h-1),fill=dark)
        d.point((1,0),fill="#64dce3")
        d.point((w-2,0),fill="#64dce3")
    elif style == "base":
        d.line((0,h-1,w-1,h-1),fill=dark)
        if w >= 8 and h >= 2:
            d.line((2,0,w-3,0),fill=shade)
    elif style in {"header","optics","controls","port"}:
        accent = "#75cbd2" if style != "optics" else "#b9a0ea"
        if w>=3 and h>=3:
            d.rectangle((1,1,w-2,h-2),fill=dark)
            d.line((1,h//2,w-2,h//2),fill=accent)
        else:
            d.line((1,h//2,w-2,h//2),fill=accent)
    elif style == "vent":
        for y in range(1,h-1,2):
            d.line((1,y,w-2,y),fill=dark)
    elif style == "tank":
        d.rectangle((0,0,w-1,h-1),outline=dark)
        d.rectangle((1,1,w-2,h-2),fill="#327681")
        d.rectangle((1,h//2,w-2,h-2),fill="#5bc0c1")
        d.line((1,1,1,h-2),fill="#9fdddd")
        d.line((2,h//2,w-2,h//2),fill="#b5e4df")
    elif style == "gauge":
        d.ellipse((0,0,w-1,h-1),fill="#dce2df",outline=dark)
        d.point((w//2,h//2),fill="#984e3c")
    elif style == "valve":
        d.line((0,h//2,w-1,h//2),fill=light)
        d.point((w//2,h//2),fill=dark)
    elif style in {"wafer","circuit"}:
        d.rectangle((0,0,w-1,h-1),outline=dark)
        for x in range(2,w-1,2):
            d.line((x,1,x,h-2),fill="#91a9cc" if style=="wafer" else "#d5b962")
        for y in range(2,h-1,2):
            d.line((1,y,w-2,y),fill=shade)
    elif style == "chip":
        d.point((0,0),fill="#d5b962")
    elif style == "feeder":
        for x in range(1,w-1,3):
            d.line((x,1,x,h-2),fill=dark)
    elif style == "coil":
        for y in range(1,h-1,2):
            d.line((0,y,w-1,y),fill=light)
    elif style == "core":
        d.rectangle((0,0,w-1,h-1),outline=shade)
        d.polygon([(w//2,0),(w-1,h//2),(w//2,h-1),(0,h//2)],fill=light)
        d.rectangle((w//2-1,h//2-1,w//2,h//2),fill="#f0e5ff")
    elif style == "lens":
        d.rectangle((0,0,w-1,h-1),fill=dark)
        d.line((0,h//2,w-1,h//2),fill=light)
    elif style == "metal":
        d.line((0,0,w-1,0),fill=light)
        d.line((0,h-1,w-1,h-1),fill=dark)
    if material.startswith(("refinery_", "litho_", "asm_")):
        mirror_horizontal(image)
    # Pad with edge texels so filtering at the UV boundary does not sample
    # transparent pixels or a different panel. Sprite remains 16x16.
    padded = Image.new("RGBA",(16,16))
    for y in range(16):
        for x in range(16):
            padded.putpixel((x,y),image.getpixel((min(x,w-1),min(y,h-1))))
    return padded

FACES = ("north","south","west","east","up","down")
# Axis, coordinate side; remaining axes describe rectangular face coverage.
PLANES = {"north":(2,0),"south":(2,1),"west":(0,0),"east":(0,1),"down":(1,0),"up":(1,1)}

def covered_face(parts, index, face):
    """Remove only faces fully hidden by touching solid neighbours."""
    _, a, b, _, _ = parts[index]
    axis, high = PLANES[face]
    plane = (b if high else a)[axis]
    u,v = [i for i in range(3) if i != axis]
    for x in range(a[u],b[u]):
        for y in range(a[v],b[v]):
            if not any(j != index and (c if high else e)[axis] == plane
                       and c[u] <= x < e[u] and c[v] <= y < e[v]
                       for j,(_,c,e,_,_) in enumerate(parts)):
                return False
    return True

def validate_geometry(parts):
    names=set()
    for i,(name,a,b,material,front) in enumerate(parts):
        assert name not in names
        names.add(name)
        assert all(0 <= lo < hi <= 16 for lo,hi in zip(a,b)),name
        assert material in MATERIALS and (front is None or front in MATERIALS)
        for other,c,e,_,_ in parts[:i]:
            assert not all(max(lo,clo)<min(hi,chi) for lo,hi,clo,chi in zip(a,b,c,e)),(name,other)

def face_uv(a, b, face):
    """Vanilla face projection, one UV unit per model unit on both axes."""
    x0,y0,z0 = a
    x1,y1,z1 = b
    return {
        "north": [16-x1,16-y1,16-x0,16-y0],
        "south": [x0,16-y1,x1,16-y0],
        "west": [z0,16-y1,z1,16-y0],
        "east": [16-z1,16-y1,16-z0,16-y0],
        "up": [x0,z0,x1,z1],
        "down": [x0,16-z1,x1,16-z0],
    }[face]

def surface(name,a,b,material,face):
    uv = face_uv(a,b,face)
    if name == "quantum core":
        return "q_core_face",[0,0,16,16],None
    if name in {"lower field ring","upper field ring"} and face in {"up","down"}:
        return "q_ring_face",[0,0,16,16],None
    if name in {"quantum left coil","quantum right coil"} and face in {"north","south","east","west"}:
        return "q_winding_face",[0,0,16,16],None
    if name == "quantum control" and face == "north":
        return "q_console_face",[0,0,16,16],None
    if name in {"left field contact","right field contact"} and face in {"east","west"}:
        return "q_contact_face",[0,0,16,16],None
    if name in {"sample chip","left feed component","right feed component"} and face == "up":
        return "asm_chip_top",[0,0,16,16],None
    if name in {"left reel","right reel"} and face == "north":
        return "asm_reel_face",[0,0,16,16],None
    if name in {"left feeder","right feeder"} and face == "up":
        return "asm_feed_top",[0,0,16,16],None
    if name == "assembly pcb" and face == "up":
        return "asm_pcb_top",[0,0,16,16],None
    if name.startswith("wafer ") and face == "up":
        return "litho_wafer_top",[(value-5)*16/6 for value in uv],None
    style = PANELS.get((name,face))
    if style is None:
        return material,uv,None
    w,h = uv[2]-uv[0],uv[3]-uv[1]
    key = f"panel_{style}_{material}_{w}x{h}"
    return key,[0,0,w,h],(style,material,w,h)

def model(parts):
    validate_geometry(parts)
    elements=[]
    for i,(name,a,b,material,front) in enumerate(parts):
        faces={}
        for face in FACES:
            if covered_face(parts,i,face):
                continue
            mat=front if face=="north" and front else material
            key,uv,_=surface(name,a,b,mat,face)
            faces[face]={"texture":"#"+key,"uv":uv}
            axis,high=PLANES[face]
            if (b if high else a)[axis] == (16 if high else 0):
                faces[face]["cullface"]=face
        if faces:
            elements.append({"name":name,"from":list(a),"to":list(b),"faces":faces})
    used={f["texture"][1:] for e in elements for f in e["faces"].values()}
    textures={name:"trading_cells:block/electronics/material/"+name for name in sorted(used)}
    textures["particle"]="trading_cells:block/electronics/material/chassis"
    return {"parent":"minecraft:block/block","ambientocclusion":True,"textures":textures,"elements":elements,
            "display":{"gui":{"rotation":[30,225,0],"translation":[0,0,0],"scale":[0.625,0.625,0.625]}}}

def java_geometry():
    lines=["package com.cosmocraft.trading_cells.feature.electronics.adapters.minecraft;",
           "", "import com.cosmocraft.trading_cells.feature.electronics.domain.model.IndustrialMachineKind;",
           "import java.util.EnumMap;", "import java.util.Map;", "import net.minecraft.core.Direction;",
           "import net.minecraft.world.level.block.Block;", "import net.minecraft.world.phys.shapes.Shapes;",
           "import net.minecraft.world.phys.shapes.VoxelShape;", "",
           "/** Generated by tools/electronics_machine_geometry.py. North-facing model boxes, rotated once. */",
           "final class IndustrialMachineGeometry {",
           "    private static final Map<IndustrialMachineKind, Map<Direction, VoxelShape>> SHAPES = build();",
           "", "    private IndustrialMachineGeometry() {}", "",
           "    static VoxelShape shape(IndustrialMachineKind kind, Direction facing) {",
           "        return SHAPES.get(kind).get(facing);", "    }", "",
           "    private static Map<IndustrialMachineKind, Map<Direction, VoxelShape>> build() {",
           "        var result = new EnumMap<IndustrialMachineKind, Map<Direction, VoxelShape>>(IndustrialMachineKind.class);"]
    for _,(kind,parts) in MACHINES.items():
        lines.append("        result.put(IndustrialMachineKind."+kind+", rotations(new int[][] {")
        for name,a,b,_,_ in (parts + PRESS_REST if kind == "PRESS" else parts + REFINERY_REST if kind == "REFINERY" else parts + LITHO_REST if kind == "LITHOGRAPHY" else parts + ASSEMBLER_REST if kind == "ASSEMBLER" else parts + SYNTH_REST if kind == "SYNTHESIZER" else parts):
            lines.append("                {"+", ".join(map(str,(*a,*b)))+"}, // "+name)
        lines.append("        }));")
    lines += ["        return Map.copyOf(result);","    }","",
              "    private static Map<Direction, VoxelShape> rotations(int[][] boxes) {",
              "        var result = new EnumMap<Direction, VoxelShape>(Direction.class);",
              "        for (Direction direction : Direction.Plane.HORIZONTAL) {",
              "            VoxelShape shape = Shapes.empty();",
              "            for (int[] b : boxes) {",
              "                int x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5];",
              "                VoxelShape part = switch (direction) {",
              "                    case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);",
              "                    case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);",
              "                    case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);",
              "                    default -> Block.box(x0, y0, z0, x1, y1, z1);",
              "                };",
              "                shape = Shapes.or(shape, part);",
              "            }",
              "            result.put(direction, shape.optimize());",
              "        }",
              "        return Map.copyOf(result);",
              "    }","}",""]
    return "\n".join(lines)

def models():
    for name,(_,parts) in MACHINES.items():
        yield ASSETS/"models/block/electronics"/(name+".json"), json.dumps(assembler_model(parts) if name=="electronics_assembler" else model(parts),indent=2)+"\n"
    yield ASSETS/"models/block/electronics/industrial_press_item.json", json.dumps(
        model(MACHINES["industrial_press"][1]+PRESS_REST),indent=2)+"\n"
    yield ASSETS/"models/block/electronics/material_refinery_item.json", json.dumps(
        model(MACHINES["material_refinery"][1]+REFINERY_REST),indent=2)+"\n"
    yield ASSETS/"models/block/electronics/material_refinery_glass.json", json.dumps(refinery_glass_model(),indent=2)+"\n"
    variants={}
    for facing,angle in (("north",0),("east",90),("south",180),("west",270)):
        variants["facing="+facing]={"type":"neoforge:composite","models":[
            {"model":"trading_cells:block/electronics/material_refinery","y":angle},
            {"model":"trading_cells:block/electronics/material_refinery_glass","y":angle}]}
    yield ASSETS/"blockstates/material_refinery.json",json.dumps({"variants":variants},indent=2)+"\n"
    yield ASSETS/"items/material_refinery.json",json.dumps({"model":{"type":"minecraft:composite","models":[
        {"type":"minecraft:model","model":"trading_cells:block/electronics/material_refinery_item"},
        {"type":"minecraft:model","model":"trading_cells:block/electronics/material_refinery_glass"}]}},indent=2)+"\n"
    yield ASSETS/"models/block/electronics/lithography_machine_item.json", json.dumps(
        litho_item_model(),indent=2)+"\n"
    yield ASSETS/"models/block/electronics/lithography_machine_glass.json", json.dumps(litho_glass_model(),indent=2)+"\n"
    variants={}
    for facing,angle in (("north",0),("east",90),("south",180),("west",270)):
        variants["facing="+facing]={"type":"neoforge:composite","models":[
            {"model":"trading_cells:block/electronics/lithography_machine","y":angle},
            {"model":"trading_cells:block/electronics/lithography_machine_glass","y":angle}]}
    yield ASSETS/"blockstates/lithography_machine.json",json.dumps({"variants":variants},indent=2)+"\n"
    yield ASSETS/"items/lithography_machine.json",json.dumps({"model":{"type":"minecraft:composite","models":[
        {"type":"minecraft:model","model":"trading_cells:block/electronics/lithography_machine_item"},
        {"type":"minecraft:model","model":"trading_cells:block/electronics/lithography_machine_glass"}]}},indent=2)+"\n"
    yield ASSETS/"models/block/electronics/electronics_assembler_item.json",json.dumps(
        assembler_model(MACHINES["electronics_assembler"][1]+ASSEMBLER_REST),indent=2)+"\n"
    yield ASSETS/"models/block/electronics/electronics_assembler_glass.json",json.dumps(assembler_glass_model(),indent=2)+"\n"
    variants={}
    for facing,angle in (("north",0),("east",90),("south",180),("west",270)):
        variants["facing="+facing]={"type":"neoforge:composite","models":[
            {"model":"trading_cells:block/electronics/electronics_assembler","y":angle},
            {"model":"trading_cells:block/electronics/electronics_assembler_glass","y":angle}]}
    yield ASSETS/"blockstates/electronics_assembler.json",json.dumps({"variants":variants},indent=2)+"\n"
    yield ASSETS/"items/electronics_assembler.json",json.dumps({"model":{"type":"minecraft:composite","models":[
        {"type":"minecraft:model","model":"trading_cells:block/electronics/electronics_assembler_item"},
        {"type":"minecraft:model","model":"trading_cells:block/electronics/electronics_assembler_glass"}]}},indent=2)+"\n"
    yield ASSETS/"models/block/electronics/quantum_synthesizer_item.json",json.dumps(
        model(MACHINES["quantum_synthesizer"][1]+SYNTH_REST),indent=2)+"\n"
    yield ASSETS/"items/quantum_synthesizer.json",json.dumps({"model":{
        "type":"minecraft:model","model":"trading_cells:block/electronics/quantum_synthesizer_item"}},indent=2)+"\n"
    yield JAVA, java_geometry()
    yield JAVA.parents[1]/"output/client/PressMovingGeometry.java", press_java()
    yield JAVA.parents[1]/"output/client/RefineryMovingGeometry.java", refinery_java()
    yield JAVA.parents[1]/"output/client/LithographyMovingGeometry.java", litho_java()
    yield JAVA.parents[1]/"output/client/AssemblerMovingGeometry.java", assembler_java()
    yield JAVA.parents[1]/"output/client/SynthesizerMovingGeometry.java", synthesizer_java()

def textures():
    directory = ASSETS/"textures/block/electronics/material"
    panels={}
    used=set()
    for parts in [p for _,p in MACHINES.values()] + [MACHINES["industrial_press"][1]+PRESS_REST, MACHINES["material_refinery"][1]+REFINERY_REST, MACHINES["lithography_machine"][1]+LITHO_REST, MACHINES["electronics_assembler"][1]+ASSEMBLER_REST, MACHINES["quantum_synthesizer"][1]+SYNTH_REST]:
        for i,(name,a,b,material,front) in enumerate(parts):
            for face in FACES:
                if covered_face(parts,i,face):
                    continue
                mat=front if face=="north" and front else material
                key,_,spec=surface(name,a,b,mat,face)
                if spec is None:
                    used.add(key)
                else:
                    panels[key]=spec
    used.add("chassis")
    for name in sorted(used):
        authored = {"litho_wafer_top": lambda: wafer_art(0), "asm_pcb_top": assembler_pcb,
                    "asm_chip_top": assembler_chip_top, "asm_reel_face": assembler_reel_face,
                    "asm_feed_top": assembler_feed_top, "q_core_face": synthesizer_core_art,
                    "q_ring_face": synthesizer_ring_art, "q_winding_face": synthesizer_winding_art,
                    "q_console_face": synthesizer_console_art, "q_contact_face": synthesizer_contact_art}.get(name)
        yield directory/(name+".png"), authored() if authored else texture(name)
    for key,spec in sorted(panels.items()):
        yield directory/(key+".png"), panel_texture(*spec)
    yield directory.parent/"press_moving.png", press_atlas()
    yield directory.parent/"refinery_moving.png", refinery_atlas()
    yield directory.parent/"refinery_glass.png", refinery_glass_texture()
    yield directory.parent/"lithography_moving.png", litho_atlas()
    yield directory.parent/"lithography_glass.png", litho_glass_texture()
    yield directory.parent/"assembler_moving.png", assembler_atlas()
    yield directory.parent/"synthesizer_moving.png", synthesizer_atlas()
    yield directory.parent/"assembler_glass.png", assembler_glass_texture()

def press_java():
    lines = [
        "package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;",
        "", "import java.util.List;", "import java.util.Map;", "import java.util.Set;",
        "import net.minecraft.client.model.geom.ModelPart;", "import net.minecraft.core.Direction;",
        "", "/** Generated from the press model; immutable shared geometry in model units. */",
        "final class PressMovingGeometry {",
        "    static final int ATLAS_WIDTH = 64;",
        "    static final int ATLAS_HEIGHT = 32;",
        "    private static final Set<Direction> FACES = Set.of(Direction.values());",
        "    static final ModelPart HEAD = new ModelPart(List.of(",
    ]
    for i,(p,u,v) in enumerate(PRESS_MOVING):
        name,a,b,_,_=p
        args=[u,v,*a,*(hi-lo for lo,hi in zip(a,b))]
        lines.append("            new ModelPart.Cube("+", ".join(map(str,args))+
                     ", 0, 0, 0, false, ATLAS_WIDTH, ATLAS_HEIGHT, FACES)"+
                     ("," if i+1<len(PRESS_MOVING) else "")+" // "+name)
    lines += ["    ), Map.of());","","    private PressMovingGeometry() {}","}",""]
    return "\n".join(lines)

def press_atlas():
    # Vanilla ModelPart cuboid unwrap: top/bottom row, four sides below.
    im=Image.new("RGBA",(64,32),MATERIALS["press_graphite"][0])
    occupied=set()
    for p,u,v in PRESS_MOVING:
        name,a,b,material,_=p
        w,h,d=(hi-lo for lo,hi in zip(a,b))
        rects={"west":(u,v+d,d,h),"north":(u+d,v+d,w,h),
               "east":(u+d+w,v+d,d,h),"south":(u+2*d+w,v+d,w,h),
               "down":(u+d,v,w,d),"up":(u+d+w,v,w,d)}
        for face,(x,y,width,height) in rects.items():
            pixels={(i,j) for i in range(x,x+width) for j in range(y,y+height)}
            assert not occupied & pixels and all(0<=i<64 and 0<=j<32 for i,j in pixels)
            occupied |= pixels
            style=PANELS.get((name,face))
            if style:
                image=panel_texture(style,material,width,height).crop((0,0,width,height))
                # ModelPart north/south use inverted V relative to the block model.
                image=image.transpose(Image.Transpose.FLIP_TOP_BOTTOM)
            else:
                image=texture(material).crop((0,0,width,height))
            im.paste(image,(x,y))
    return im

def refinery_glass_model():
    a,b=REFINERY_WINDOW
    return {"parent":"minecraft:block/block","ambientocclusion":False,
            "render_type":"minecraft:translucent",
            "textures":{"glass":"trading_cells:block/electronics/refinery_glass",
                        "particle":"trading_cells:block/electronics/material/refinery_graphite"},
            "elements":[{"name":"inspection glass","from":list(a),"to":list(b),
                         "shade":False,"faces":{"north":{"texture":"#glass","uv":[0,0,8,8]}}}],
            "display":{"gui":{"rotation":[30,225,0],"translation":[0,0,0],"scale":[0.625,0.625,0.625]}}}

def refinery_glass_texture():
    # Single translucent face, restrained neutral tint so the crystal remains readable.
    im=Image.new("RGBA",(16,16),(142,178,184,32))
    d=ImageDraw.Draw(im)
    d.line((0,0,7,0),fill=(185,215,218,112))
    d.line((0,0,0,7),fill=(185,215,218,96))
    d.line((7,0,7,7),fill=(185,215,218,96))
    d.line((0,7,7,7),fill=(89,124,135,88))
    d.point((1,1),fill=(213,250,247,165))
    d.point((6,1),fill=(213,250,247,165))
    d.point((7,0),fill=(185,215,218,96))
    for y in range(16):
        for x in range(16):
            if x>=8 or y>=8:
                im.putpixel((x,y),im.getpixel((min(x,7),min(y,7))))
    return im

def refinery_java():
    lines=["package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;",
           "", "import java.util.List;", "import java.util.Map;", "import java.util.Set;",
           "import net.minecraft.client.model.geom.ModelPart;", "import net.minecraft.core.Direction;",
           "", "/** Generated from the refinery model; shared native cuboids. */",
           "final class RefineryMovingGeometry {",
           "    private static final Set<Direction> FACES = Set.of(Direction.values());"]
    for field,parts in (("ROD",REFINERY_MOVING[:1]),("SEED",REFINERY_MOVING[1:2]),
                        ("MELT",REFINERY_MOVING[2:]),("CRYSTAL",REFINERY_CRYSTAL),
                        ("INDICATOR",REFINERY_INDICATOR),("HEATERS",REFINERY_THERMAL[:2]),
                        ("TEMPERATURE",REFINERY_THERMAL[2:])):
        lines.append("    static final ModelPart "+field+" = new ModelPart(List.of(")
        for i,(p,u,v) in enumerate(parts):
            name,a,b,_,_=p
            args=[u,v,*a,*(hi-lo for lo,hi in zip(a,b))]
            lines.append("            new ModelPart.Cube("+", ".join(map(str,args))+
                         ", 0, 0, 0, false, 64, 32, FACES)"+
                         ("," if i+1<len(parts) else "")+" // "+name)
        lines.append("    ), Map.of());")
    lines += ["", "    private RefineryMovingGeometry() {}", "}", ""]
    return "\n".join(lines)

def refinery_atlas():
    im=Image.new("RGBA",(64,32),MATERIALS["refinery_graphite"][0])
    occupied=set()
    for p,u,v in REFINERY_MOVING+REFINERY_INDICATOR+REFINERY_CRYSTAL+REFINERY_THERMAL:
        name,a,b,material,_=p
        w,h,d=(hi-lo for lo,hi in zip(a,b))
        rects={"west":(u,v+d,d,h),"north":(u+d,v+d,w,h),
               "east":(u+d+w,v+d,d,h),"south":(u+2*d+w,v+d,w,h),
               "down":(u+d,v,w,d),"up":(u+d+w,v,w,d)}
        for face,(x,y,width,height) in rects.items():
            pixels={(i,j) for i in range(x,x+width) for j in range(y,y+height)}
            assert not occupied & pixels and all(0<=i<64 and 0<=j<32 for i,j in pixels)
            occupied |= pixels
            style=PANELS.get((name,face))
            if material=="refinery_lamp":
                image=Image.new("RGBA",(width,height),"#ffffff")
            elif material=="refinery_heater":
                image=Image.new("RGBA",(width,height),"#777777")
                d=ImageDraw.Draw(image)
                for y in range(0,height,2):
                    d.line((0,y,width-1,y),fill="#e8e8e8")
            elif material=="refinery_melt":
                image=Image.new("RGBA",(width,height),"#dbdbdb")
                d=ImageDraw.Draw(image)
                for px,py in ((1,1),(4,2),(2,3)):
                    if px<width and py<height:
                        d.point((px,py),fill="#ffffff")
            elif style:
                image=panel_texture(style,material,width,height).crop((0,0,width,height))
            else:
                image=texture(material).crop((0,0,width,height))
            mirror_horizontal(image)
            im.paste(image,(x,y))
    return im

def litho_item_model():
    # The selection shape remains a conservative integer envelope. The visible
    # wafer is half a unit thick, with side UVs cropped, never resampled.
    result=model(MACHINES["lithography_machine"][1]+LITHO_REST)
    for element in result["elements"]:
        if element["name"].startswith("wafer "):
            element["to"][1]=5.5
            for face,data in element["faces"].items():
                if face not in ("up","down"):
                    data["uv"][1]+=0.5
    return result

def litho_glass_model():
    result=refinery_glass_model()
    result["textures"]={"glass":"trading_cells:block/electronics/lithography_glass",
                        "particle":"trading_cells:block/electronics/material/litho_graphite"}
    a,b=LITHO_WINDOW
    result["elements"][0].update({"from":list(a),"to":list(b)})
    result["elements"][0]["faces"]["north"]["uv"]=[0,0,10,8]
    return result

def litho_glass_texture():
    image=Image.new("RGBA",(10,8),(104,180,199,28))
    d=ImageDraw.Draw(image)
    d.line((0,0,9,0),fill=(151,215,226,110))
    d.line((0,7,9,7),fill=(85,146,165,85))
    for x in (0,9):
        d.line((x,1,x,6),fill=(155,218,229,100))
    for x in (1,8):
        d.point((x,1),fill=(208,244,250,155))
    padded=Image.new("RGBA",(16,16))
    for y in range(16):
        for x in range(16):
            padded.putpixel((x,y),image.getpixel((min(x,9),min(y,7))))
    return padded

# Five compact, pre-authored surfaces. One coordinate system spans all three
# wafer cuboids, so traces cross the joins without stretching or duplication.
LITHO_TILES = ((128,0),(192,0),(128,64),(192,64),(128,128))

def wafer_art(step):
    image=Image.new("RGBA",(64,64))
    for y in range(64):
        for x in range(64):
            # Restrained, symmetric iridescent bands, no interpolation.
            band=((min(x,63-x)+y)//8)%5
            image.putpixel((x,y),((54+band*3,79+band*3,110+band*4,255)))
    d=ImageDraw.Draw(image)
    d.rectangle((1,1,62,62),outline="#88a4bc",width=1)
    d.rectangle((3,3,60,60),outline="#324a64",width=1)
    # Four spatial regions, progressively exposed. Keep every prior texel.
    for region,(cx,cy) in enumerate(((43,20),(43,43),(20,43),(20,20)),1):
        if step<region:
            continue
        d.rectangle((cx-7,cy-7,cx+7,cy+7),fill="#253c50",outline="#9ab6ca")
        d.rectangle((cx-4,cy-4,cx+4,cy+4),fill="#6686a8")
        d.line((cx-3,cy-3,cx+3,cy-3,cx+3,cy+3),fill="#d0e6eb",width=1)
        for delta in (-5,0,5):
            for sign in (-1,1):
                x=cx+delta; y=cy+delta
                d.line((x,cy+sign*8,x,cy+sign*11),fill="#d0e6eb")
                d.line((cx+sign*8,y,cx+sign*11,y),fill="#d0e6eb")
                d.point((x,cy+sign*11),fill="#dcb879")
                d.point((cx+sign*11,y),fill="#dcb879")
    return image

def optical_spot():
    image=Image.new("RGBA",(8,8))
    for y in range(8):
        for x in range(8):
            radius=(x-3.5)**2+(y-3.5)**2
            alpha=255 if radius<=1 else 160 if radius<=4 else 65 if radius<=9 else 0
            image.putpixel((x,y),(255,255,255,alpha))
    return image

def litho_java():
    lines=["package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;",
           "", "import java.util.List;", "import java.util.Map;", "import java.util.Set;",
           "import net.minecraft.client.model.geom.ModelPart;", "import net.minecraft.core.Direction;",
           "", "/** Generated native lithography meshes; UVs are assigned once at construction. */",
           "final class LithographyMovingGeometry {",
           "    private static final Set<Direction> FACES = Set.of(Direction.values());"]
    for field,parts,step in (("STAGE",LITHO_STAGE,None),("WAFER",LITHO_WAFER,0),
                        *((f"PATTERN_{i+1}",parts,i+1) for i,parts in enumerate(LITHO_PATTERNS)),
                        ("INDICATOR",LITHO_INDICATOR,None),("BEAM",LITHO_BEAM,None)):
        lines.append("    static final ModelPart "+field+" = new ModelPart(List.of(")
        for i,(p,u,v) in enumerate(parts):
            name,a,b,_,_=p
            args=[u,v,*a,*(hi-lo for lo,hi in zip(a,b))]
            cube="new ModelPart.Cube("+", ".join(str(n)+("F" if isinstance(n,float) else "") for n in args)+", 0, 0, 0, false, 256, 256, FACES)"
            if step is not None:
                tu,tv=LITHO_TILES[step]
                cube=f"remapTop({cube}, {tu}, {tv}, 5, 5, 64F / 6)"
            lines.append("            "+cube+("," if i+1<len(parts) else "")+" // "+name)
        lines.append("    ), Map.of());")
    lines += [
        "    static final ModelPart SPOT = new ModelPart(List.of(",
        "            remapTop(new ModelPart.Cube(16, 16, 7.625F, 5.015625F, 7.625F, 0.75F, 1, 0.75F,",
        "                    0, 0, 0, false, 256, 256, Set.of(Direction.UP)), 96, 96, 7.625F, 7.625F, 8F / 0.75F)",
        "    ), Map.of());",
        "    static final ModelPart APERTURE = new ModelPart(List.of(",
        "            new ModelPart.Cube(16, 16, 7.5F, 9.984375F, 7.5F, 1, 1, 1,",
        "                    0, 0, 0, false, 256, 256, Set.of(Direction.DOWN))",
        "    ), Map.of());",
        "",
        "    private static ModelPart.Cube remapTop(ModelPart.Cube cube, float u, float v,",
        "                                           float xOrigin, float zOrigin, float density) {",
        "        for (var polygon : cube.polygons) {",
        "            if (polygon.normal().y() <= 0) {",
        "                continue;",
        "            }",
        "            var vertices = polygon.vertices();",
        "            for (int i = 0; i < vertices.length; i++) {",
        "                var vertex = vertices[i];",
        "                vertices[i] = vertex.remap((u + (vertex.x() - xOrigin) * density) / 256,",
        "                        (v + (vertex.z() - zOrigin) * density) / 256);",
        "            }",
        "        }",
        "        return cube;",
        "    }",
        "", "    private LithographyMovingGeometry() {}", "}", ""]
    return "\n".join(lines)

def litho_atlas():
    im=Image.new("RGBA",(256,256),MATERIALS["litho_graphite"][0])
    occupied=set()
    for parts in [LITHO_STAGE+LITHO_WAFER+LITHO_INDICATOR+LITHO_BEAM, *LITHO_PATTERNS]:
        for p,u,v in parts:
            name,a,b,material,_=p
            w,h,d=(int(hi-lo) for lo,hi in zip(a,b))
            rects={"west":(u,v+d,d,h),"north":(u+d,v+d,w,h),
                   "east":(u+d+w,v+d,d,h),"south":(u+2*d+w,v+d,w,h),
                   "down":(u+d,v,w,d),"up":(u+d+w,v,w,d)}
            for face,(x,y,width,height) in rects.items():
                pixels={(i,j) for i in range(x,x+width) for j in range(y,y+height)}
                assert not occupied & pixels and all(0<=i<128 and 0<=j<128 for i,j in pixels)
                occupied |= pixels
                if name in {"exposure beam","lithography status"}:
                    image=Image.new("RGBA",(width,height),"#ffffff")
                elif name=="alignment stage" and face=="up":
                    image=panel_texture("litho_socket",material,width,height).crop((0,0,width,height))
                elif name.startswith("wafer"):
                    image=Image.new("RGBA",(width,height),"#3b506d")
                else:
                    image=texture(material).crop((0,0,width,height))
                    mirror_horizontal(image)
                im.paste(image,(x,y))
    for step,(u,v) in enumerate(LITHO_TILES):
        im.paste(wafer_art(step),(u,v))
    im.paste(optical_spot(),(96,96))
    return im

# Only the rendered envelopes change; selection retains the conservative boxes.
ASSEMBLER_VISUAL_BOUNDS = {
    "assembly bed": ((5,2,4),(11,5.5,12)),
    "assembly pcb": ((5,5.5,5),(11,6,11)),
    "nozzle motor": ((7,10,7),(9,11,8)),
    "nozzle stem": ((7.5,9,7),(8.5,10,8)),
    "vacuum tip": ((7.75,7.5,7.25),(8.25,9,7.75)),
    "sample chip": ((6.125,6,7),(6.875,6.5,8)),
    "left feed component": ((4.125,6,7),(4.875,6.5,8)),
    "right feed component": ((11.125,6,7),(11.875,6.5,8)),
}

def assembler_model(parts):
    result=model(parts)
    for element in result["elements"]:
        bounds=ASSEMBLER_VISUAL_BOUNDS.get(element["name"])
        if bounds:
            element["from"],element["to"]=map(list,bounds)
    # Narrower stem exposes the annular underside of motor and stem.
    # Restore the two faces previously culled by the wider touching cubes.
    for element in result["elements"]:
        if element["name"] in {"nozzle motor","nozzle stem"}:
            original=next(p for p in parts if p[0]==element["name"])
            key,uv,_=surface(original[0],original[1],original[2],original[3],"down")
            element["faces"]["down"]={"texture":"#"+key,"uv":uv}
    return result

def assembler_chip_top():
    image=Image.new("RGBA",(16,16),"#1d2933")
    d=ImageDraw.Draw(image)
    d.rectangle((3,3,12,12),fill="#354550",outline="#73838d")
    d.rectangle((5,5,10,10),fill="#24323d")
    d.point((4,4),fill="#a7bbc3")
    for offset in (3,7,11):
        d.rectangle((offset,0,offset+1,2),fill="#d7b56e")
        d.rectangle((offset,13,offset+1,15),fill="#d7b56e")
        d.rectangle((0,offset,2,offset+1),fill="#d7b56e")
        d.rectangle((13,offset,15,offset+1),fill="#d7b56e")
    return image

def assembler_reel_face():
    image=Image.new("RGBA",(16,16),"#34434d")
    d=ImageDraw.Draw(image)
    d.ellipse((1,2,14,13),fill="#8d9da5",outline="#bbc9ce")
    d.ellipse((3,4,12,11),fill="#43535d",outline="#71818a")
    d.ellipse((5,5,10,10),fill="#a2b0b7")
    d.rectangle((7,7,8,8),fill="#25333d")
    return image

def assembler_feed_top():
    image=Image.new("RGBA",(16,16),"#25343d")
    d=ImageDraw.Draw(image)
    d.rectangle((3,0,12,15),fill="#566773")
    d.rectangle((5,0,10,15),fill="#22313a")
    for y in (1,5,9,13):
        d.point((3,y),fill="#c1cdd0")
        d.point((12,y),fill="#c1cdd0")
        d.rectangle((6,y,9,y+1),fill="#927849")
    return image

def assembler_pcb():
    image=Image.new("RGBA",(48,48),"#194f38")
    d=ImageDraw.Draw(image)
    d.rectangle((1,1,46,46),outline="#75b987")
    for x in (12,36):
        d.rectangle((x-5,14,x+4,25),fill="#173b2a",outline="#83b99a")
        for y in (16,19,22):
            d.line((x-9,y,x-5,y),fill="#d7b56e")
            d.line((x+4,y,x+8,y),fill="#d7b56e")
        d.line((x,25,x,33,24,33,24,42),fill="#94c4a3")
    for x in (5,9,13,17,30,34,38,42):
        d.rectangle((x,39,x+1,44),fill="#d7b56e")
    d.line((5,5,42,5,42,10),fill="#94c4a3")
    return image

def assembler_glass_model():
    result=litho_glass_model()
    result["textures"]={"glass":"trading_cells:block/electronics/assembler_glass",
                        "particle":"trading_cells:block/electronics/material/asm_graphite"}
    a,b=ASSEMBLER_WINDOW
    result["elements"][0].update({"from":list(a),"to":list(b)})
    result["elements"][0]["faces"]["north"]["uv"]=[0,0,12,9]
    return result

def assembler_glass_texture():
    image=Image.new("RGBA",(16,16),(110,185,200,24))
    d=ImageDraw.Draw(image)
    d.line((0,0,11,0),fill=(170,225,230,100))
    d.line((0,8,11,8),fill=(91,150,165,80))
    for x in (0,11):
        d.line((x,1,x,7),fill=(170,225,230,92))
    for x in (1,10):
        d.point((x,1),fill=(210,244,250,140))
    for y in range(16):
        for x in range(16):
            if x>=12 or y>=9:
                image.putpixel((x,y),image.getpixel((min(x,11),min(y,8))))
    return image

def assembler_groups():
    groups=(("HEAD",ASSEMBLER_HEAD),("STEM",ASSEMBLER_STEM),("TIP",ASSEMBLER_TIP),
            ("BOARD",ASSEMBLER_BOARD),("CHIP",ASSEMBLER_CHIP),
            ("INDICATOR",ASSEMBLER_LAMP),("HEAT",ASSEMBLER_HEAT))
    i=0
    for field,parts in groups:
        entries=[]
        for p in parts:
            entries.append((p,32*(i%4),16*(i//4)))
            i+=1
        yield field,entries

def assembler_java():
    lines=["package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;",
           "", "import java.util.List;", "import java.util.Map;", "import java.util.Set;",
           "import net.minecraft.client.model.geom.ModelPart;", "import net.minecraft.core.Direction;",
           "", "/** Generated shared assembly meshes. */", "final class AssemblerMovingGeometry {",
           "    private static final Set<Direction> FACES = Set.of(Direction.values());"]
    for field,parts in assembler_groups():
        lines.append("    static final ModelPart "+field+" = new ModelPart(List.of(")
        for i,(p,u,v) in enumerate(parts):
            name,a,b,_,_=p
            args=[u,v,*a,*(hi-lo for lo,hi in zip(a,b))]
            cube="new ModelPart.Cube("+", ".join(map(str,args))+", 0, 0, 0, false, 128, 128, FACES)"
            if name in ASSEMBLER_VISUAL_BOUNDS:
                lo,hi=ASSEMBLER_VISUAL_BOUNDS[name]
                visual=[u,v,*lo,*(end-start for start,end in zip(lo,hi))]
                actual="new ModelPart.Cube("+", ".join(str(n)+("F" if isinstance(n,float) else "") for n in visual)+", 0, 0, 0, false, 128, 128, FACES)"
                cube=f"copyUvs({actual}, {cube})"
            if field=="CHIP":
                cube="chipTop("+cube+")"
            if field=="BOARD":
                cube="boardTop("+cube+")"
            lines.append("            "+cube+("," if i+1<len(parts) else "")+" // "+name)
        lines.append("    ), Map.of());")
    lines += ["", "    // Construction only: actual thin cuboids retain the authored texel rectangles.",
              "    private static ModelPart.Cube copyUvs(ModelPart.Cube target, ModelPart.Cube source) {",
              "        for (int p = 0; p < target.polygons.length; p++) {",
              "            var vertices = target.polygons[p].vertices();",
              "            var original = source.polygons[p].vertices();",
              "            for (int i = 0; i < vertices.length; i++) {",
              "                vertices[i] = vertices[i].remap(original[i].u(), original[i].v());",
              "            }", "        }", "        return target;", "    }", "",
              "    private static ModelPart.Cube chipTop(ModelPart.Cube cube) {",
              "        for (var polygon : cube.polygons) {",
              "            if (polygon.normal().y() <= 0) { continue; }",
              "            var vertices = polygon.vertices();",
              "            for (int i = 0; i < vertices.length; i++) {",
              "                var vertex = vertices[i];",
              "                vertices[i] = vertex.remap((vertex.x() - 6.125F) / 6, (64 + (vertex.z() - 7) * 16) / 128);",
              "            }", "        }", "        return cube;", "    }", "",
              "    private static ModelPart.Cube boardTop(ModelPart.Cube cube) {",
              "        for (var polygon : cube.polygons) {",
              "            if (polygon.normal().y() <= 0) {", "                continue;", "            }",
              "            var vertices = polygon.vertices();",
              "            for (int i = 0; i < vertices.length; i++) {",
              "                var vertex = vertices[i];",
              "                vertices[i] = vertex.remap((64 + (vertex.x() - 5) * 8) / 128,",
              "                        (64 + (vertex.z() - 5) * 8) / 128);",
              "            }", "        }", "        return cube;", "    }",
              "", "    private AssemblerMovingGeometry() {}", "}", ""]
    return "\n".join(lines)

def assembler_atlas():
    image=Image.new("RGBA",(128,128),MATERIALS["asm_graphite"][0])
    occupied=set()
    for field,parts in assembler_groups():
        for p,u,v in parts:
            name,a,b,material,_=p
            w,h,d=(hi-lo for lo,hi in zip(a,b))
            rects={"west":(u,v+d,d,h),"north":(u+d,v+d,w,h),
                   "east":(u+d+w,v+d,d,h),"south":(u+2*d+w,v+d,w,h),
                   "down":(u+d,v,w,d),"up":(u+d+w,v,w,d)}
            for face,(x,y,width,height) in rects.items():
                pixels={(i,j) for i in range(x,x+width) for j in range(y,y+height)}
                assert not occupied & pixels and all(0<=i<128 and 0<=j<64 for i,j in pixels)
                occupied |= pixels
                style=PANELS.get((name,face))
                if field in {"INDICATOR","HEAT"}:
                    patch=Image.new("RGBA",(width,height),"#ffffff")
                elif style:
                    patch=panel_texture(style,material,width,height).crop((0,0,width,height))
                else:
                    patch=texture(material).crop((0,0,width,height))
                image.paste(patch,(x,y))
    image.paste(assembler_chip_top(),(0,64))
    image.paste(assembler_pcb(),(64,64))
    return image

def synthesizer_core_art():
    # A recessed dark chamber, faceted crystal and metallic cage rails.
    # Opaque art is deliberate: exactly one cube and no extra render pass.
    image=Image.new("RGBA",(16,16),"#1c182d")
    d=ImageDraw.Draw(image)
    d.polygon([(7,3),(8,3),(11,7),(11,8),(8,12),(7,12),(4,8),(4,7)],fill="#ac6ef7")
    d.polygon([(7,3),(8,3),(11,7),(8,7),(7,6)],fill="#e2c6ff")
    d.polygon([(8,7),(11,7),(11,8),(8,12),(7,12),(7,8)],fill="#7643c1")
    d.line((7,4,7,6),fill="#f4e4ff")
    d.line((5,7,6,6),fill="#d7adff")
    d.rectangle((0,0,15,15),outline="#8296ad",width=2)
    d.line((2,0,13,0),fill="#d3e1eb")
    d.line((0,2,0,13),fill="#c1d1df")
    d.line((15,2,15,13),fill="#53667d")
    d.line((2,15,13,15),fill="#53667d")
    for x,y in ((0,0),(13,0),(0,13),(13,13)):
        d.rectangle((x,y,x+2,y+2),fill="#53677d")
        d.point((x+1,y+1),fill="#a9efff")
    return image

def synthesizer_ring_art():
    image=Image.new("RGBA",(16,16),"#262038")
    d=ImageDraw.Draw(image)
    d.polygon([(5,0),(10,0),(15,5),(15,10),(10,15),(5,15),(0,10),(0,5)],
              fill="#55416f",outline="#8799af")
    d.polygon([(5,2),(10,2),(13,5),(13,10),(10,13),(5,13),(2,10),(2,5)],
              fill="#a67be9")
    d.polygon([(6,4),(9,4),(11,6),(11,9),(9,11),(6,11),(4,9),(4,6)],
              fill="#261f3a",outline="#e6caff")
    # Four insulated breaks and four bright metallic sectors.
    for box in ((7,0,8,3),(7,12,8,15),(0,7,3,8),(12,7,15,8)):
        d.rectangle(box,fill="#b1d7e7")
    for x,y in ((3,3),(12,3),(3,12),(12,12)):
        d.point((x,y),fill="#382b50")
    return image

def synthesizer_winding_art():
    image=Image.new("RGBA",(16,16),"#28313e")
    d=ImageDraw.Draw(image)
    for y in (2,5,8,11):
        d.rectangle((2,y,13,y+2),fill="#65459b")
        d.line((2,y,13,y),fill="#d6b1ff")
        d.line((3,y+2,12,y+2),fill="#39264e")
    for x in (0,1,14,15):
        d.line((x,0,x,15),fill="#9aabb9" if x in (1,14) else "#465563")
    d.rectangle((0,0,15,1),fill="#9aabb9")
    d.rectangle((0,14,15,15),fill="#596a7b")
    return image

def synthesizer_console_art():
    image=Image.new("RGBA",(16,16),"#26323e")
    d=ImageDraw.Draw(image)
    d.rectangle((1,1,14,14),outline="#778a9a")
    d.rectangle((2,3,10,10),fill="#121b2a",outline="#54667c")
    d.line([(3,8),(4,8),(5,5),(6,9),(7,6),(8,8),(9,8)],fill="#bc9af4")
    d.rectangle((12,3,13,5),fill="#8ce9f1")
    d.rectangle((12,7,13,9),fill="#9977d0")
    for x in (3,6,9,12):
        d.rectangle((x,12,x+1,13),fill="#728da0")
    return image

def synthesizer_contact_art():
    image=Image.new("RGBA",(16,16),"#344052")
    d=ImageDraw.Draw(image)
    d.polygon([(4,1),(11,1),(14,4),(14,11),(11,14),(4,14),(1,11),(1,4)],
              fill="#8294aa",outline="#c1d3e2")
    d.polygon([(5,4),(10,4),(11,5),(11,10),(10,11),(5,11),(4,10),(4,5)],
              fill="#a479eb",outline="#e2c6ff")
    d.rectangle((6,6,9,9),fill="#f2dfff")
    return image

def synthesizer_groups():
    yield "CORE", [(SYNTH_CORE[0],0,0)]
    yield "FIELD", [(p,32*(i%4),16+16*(i//4)) for i,p in enumerate(SYNTH_FIELD)]

def synthesizer_java():
    lines=["package com.cosmocraft.trading_cells.feature.electronics.adapters.output.client;",
           "", "import java.util.ArrayList;", "import java.util.List;", "import java.util.Map;", "import java.util.Set;",
           "import net.minecraft.client.model.geom.ModelPart;", "import net.minecraft.core.Direction;",
           "", "/** Generated immutable synthesizer meshes. */", "final class SynthesizerMovingGeometry {",
           "    private static final Set<Direction> FACES = Set.of(Direction.values());"]
    for field,entries in synthesizer_groups():
        if field=="FIELD":
            lines.append("    private static final List<ModelPart.Cube> FIELD_CUBES = List.of(")
        else:
            lines.append("    static final ModelPart "+field+" = new ModelPart(List.of(")
        for i,(p,u,v) in enumerate(entries):
            name,a,b,_,_=p
            args=[u,v,*a,*(hi-lo for lo,hi in zip(a,b))]
            cube="new ModelPart.Cube("+", ".join(map(str,args))+", 0, 0, 0, false, 128, 64, FACES)"
            if field=="CORE":
                cube=f"detailUvs({cube}, 0, 96, 4)"
            elif "ring" in name:
                cube=f"detailUvs({cube}, 1, 0, 6)"
            else:
                cube=f"detailUvs({cube}, 2, 32, 2)"
            lines.append("            "+cube+("," if i+1<len(entries) else "")+" // "+name)
        lines.append("    );" if field=="FIELD" else "    ), Map.of());")
    def energy_cube(bounds, faces, axial):
        lo,hi=bounds
        args=[*lo,*(end-start for start,end in zip(lo,hi))]
        values=", ".join(str(v)+("F" if isinstance(v,float) else "") for v in args)
        return (f"energyUvs(new ModelPart.Cube(0, 0, {values}, 0, 0, 0, false, "
                f"128, 64, {faces}), {str(axial).lower()})")
    lines += [
        "    // No caps at emitter interfaces or horizontal arc joins.",
        "    private static final Set<Direction> BEAM_SIDES = Set.of(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);",
        "    private static final Set<Direction> ARC_SIDES = Set.of(Direction.NORTH, Direction.SOUTH, Direction.UP, Direction.DOWN);",
        "    private static final ModelPart.Cube BEAM = "+energy_cube(SYNTH_BEAM,"BEAM_SIDES",True)+";",
        "    private static final List<ModelPart.Cube> ARCS = List.of(",
    ]
    for i,bounds in enumerate(SYNTH_ARCS):
        lines.append("            "+energy_cube(bounds,"FACES" if i%3==1 else "ARC_SIDES",False)
                     +("," if i+1<len(SYNTH_ARCS) else ""))
    lines += [
        "    );",
        "    static final ModelPart FIELD = new ModelPart(FIELD_CUBES, Map.of());",
        "    static final ModelPart FIELD_ACTIVE = fieldWithEnergy(false);",
        "    static final ModelPart FIELD_SURGE = fieldWithEnergy(true);",
        "",
        "    private static ModelPart fieldWithEnergy(boolean discharge) {",
        "        var cubes = new ArrayList<>(FIELD_CUBES);",
        "        cubes.add(BEAM);",
        "        if (discharge) { cubes.addAll(ARCS); }",
        "        return new ModelPart(List.copyOf(cubes), Map.of());",
        "    }",
        "",
        "    private static ModelPart.Cube energyUvs(ModelPart.Cube cube, boolean axial) {",
        "        for (var polygon : cube.polygons) {",
        "            var vertices = polygon.vertices();",
        "            for (int i = 0; i < vertices.length; i++) {",
        "                var vertex = vertices[i];",
        "                float across = polygon.normal().x() == 0 ? vertex.x() : vertex.z();",
        "                // Map the axial beam to the violet/white stripe; arcs sample its bright centre.",
        "                float u = axial ? 64.5F + (across - 7.875F) * 28 : 67.5F;",
        "                float v = axial ? 32.5F + (vertex.y() - 5) * (7F / 6) : 35.5F;",
        "                vertices[i] = vertex.remap(u / 128, v / 64);",
        "            }",
        "        }",
        "        return cube;",
        "    }",
    ]
    lines += ["", "    private static ModelPart.Cube detailUvs(ModelPart.Cube cube, int axis, int tileU, int faceSize) {",
              "        for (var polygon : cube.polygons) {",
              "            if ((axis == 1 && polygon.normal().y() == 0)",
              "                    || (axis == 2 && polygon.normal().x() == 0)) {",
              "                continue;",
              "            }",
              "            var vertices = polygon.vertices();",
              "            float minU = Float.POSITIVE_INFINITY, minV = Float.POSITIVE_INFINITY;",
              "            for (var vertex : vertices) {",
              "                minU = Math.min(minU, vertex.u());",
              "                minV = Math.min(minV, vertex.v());",
              "            }",
              "            for (int i = 0; i < vertices.length; i++) {",
              "                var vertex = vertices[i];",
              "                vertices[i] = vertex.remap(tileU / 128F + (vertex.u() - minU) * (16F / faceSize),",
              "                        32F / 64 + (vertex.v() - minV) * (16F / faceSize));",
              "            }", "        }", "        return cube;", "    }",
              "", "    private SynthesizerMovingGeometry() {}", "}", ""]
    return "\n".join(lines)

def synthesizer_atlas():
    image=Image.new("RGBA",(128,64),"#392754")
    occupied=set()
    for field,entries in synthesizer_groups():
        if field=="CORE": continue
        for p,u,v in entries:
            name,a,b,material,_=p
            w,h,d=(hi-lo for lo,hi in zip(a,b))
            rects={"west":(u,v+d,d,h),"north":(u+d,v+d,w,h),
                   "east":(u+d+w,v+d,d,h),"south":(u+2*d+w,v+d,w,h),
                   "down":(u+d,v,w,d),"up":(u+d+w,v,w,d)}
            for face,(x,y,width,height) in rects.items():
                pixels={(i,j) for i in range(x,x+width) for j in range(y,y+height)}
                assert not occupied & pixels and all(0<=i<128 and 0<=j<32 for i,j in pixels)
                occupied |= pixels
                style=PANELS.get((name,face))
                patch=panel_texture(style,material,width,height).crop((0,0,width,height)) if style else texture(material).crop((0,0,width,height))
                image.paste(patch,(x,y))
    image.paste(synthesizer_ring_art(),(0,32))
    image.paste(synthesizer_contact_art(),(32,32))
    # Eight texels of luminous violet, lilac and white; no new texture or alpha.
    beam=Image.new("RGBA",(8,8),"#9756e6")
    draw=ImageDraw.Draw(beam)
    draw.rectangle((1,0,6,7),fill="#d2a4ff")
    draw.rectangle((3,0,4,7),fill="#faeeff")
    image.paste(beam,(64,32))
    image.paste(synthesizer_core_art(),(96,32))
    return image
