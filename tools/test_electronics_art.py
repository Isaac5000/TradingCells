"""Independent resource oracles for clean electronics models."""
import json
import unittest
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources/assets/trading_cells"
MODELS = ROOT / "models/block/electronics"
NAMES = ("industrial_press", "industrial_press_item", "material_refinery", "material_refinery_item", "lithography_machine", "lithography_machine_item",
         "electronics_assembler", "electronics_assembler_item", "quantum_synthesizer", "quantum_synthesizer_item")
AXES = {"north": (0,1,2), "south": (0,1,2), "west": (2,1,0),
        "east": (2,1,0), "up": (0,2,1), "down": (0,2,1)}

def models():
    for name in NAMES:
        yield name, json.loads((MODELS / (name + ".json")).read_text(encoding="utf-8"))

def visible_pixels(elements, name, face):
    target = next(e for e in elements if e["name"] == name)
    a,b = target["from"],target["to"]
    u,v,axis = AXES[face]
    high = face in ("south","east","up")
    plane = (b if high else a)[axis]
    return sum(
        not any(e is not target
                and (e["from"][axis] >= plane if high else e["to"][axis] <= plane)
                and e["from"][u] <= x < e["to"][u]
                and e["from"][v] <= y < e["to"][v] for e in elements)
        for x in ((i+0.5)/2 for i in range(int(a[u]*2),int(b[u]*2)))
        for y in ((i+0.5)/2 for i in range(int(a[v]*2),int(b[v]*2)))
    ) / 4

class ElectronicsArtTests(unittest.TestCase):
    def test_every_face_has_native_texel_density(self):
        count = 0
        for name,model in models():
            for e in model["elements"]:
                a,b=e["from"],e["to"]
                for face,value in e["faces"].items():
                    u,v,_=AXES[face]
                    u0,v0,u1,v1=value["uv"]
                    with self.subTest(machine=name, part=e["name"], face=face):
                        scale = 16/6 if value["texture"] in {"#litho_wafer_top","#asm_pcb_top"} else 1
                        # Thin assembler pieces retain original authored UV rectangles.
                        original_sizes={"assembly bed":(6,3,8),"assembly pcb":(6,1,6),
                            "nozzle motor":(2,1,2),"nozzle stem":(2,1,2),"vacuum tip":(2,1,2),
                            "left feed component":(1,1,1),"right feed component":(1,1,1)}
                        if value["texture"] in {"#q_core_face","#q_ring_face","#q_winding_face","#q_console_face","#q_contact_face"}:
                            self.assertEqual((u0,v0,u1,v1),(0,0,16,16))
                        elif name.startswith("electronics_assembler") and value["texture"] in {
                                "#asm_chip_top","#asm_reel_face","#asm_feed_top"}:
                            self.assertEqual((u0,v0,u1,v1),(0,0,16,16))
                        else:
                            dims=original_sizes.get(e["name"]) if name.startswith("electronics_assembler") else None
                            self.assertAlmostEqual(u1-u0,(dims[u] if dims else b[u]-a[u])*scale)
                            self.assertAlmostEqual(v1-v0,(dims[v] if dims else b[v]-a[v])*scale)
                        self.assertTrue(0 <= u0 < u1 <= 16 and 0 <= v0 < v1 <= 16)
                    count+=1
        self.assertGreater(count,200)

    def test_press_ram_swept_volume_is_clear(self):
        body = json.loads((MODELS / "industrial_press.json").read_text(encoding="utf-8"))
        item = json.loads((MODELS / "industrial_press_item.json").read_text(encoding="utf-8"))
        static = {e["name"]: e for e in body["elements"]}
        rest = {e["name"]: e for e in item["elements"]}
        self.assertEqual(set(rest)-set(static), {"pressing die", "moving collar"})
        self.assertEqual(rest["pressing die"]["from"], [4,7,3])
        self.assertEqual(rest["pressing die"]["to"], [12,9,11])
        self.assertEqual(static["workpiece"]["to"][1],4)
        self.assertIn("press_iron", static["workpiece"]["faces"]["north"]["texture"])
        # Full swept volume of rigid head, collar and exposed shaft.
        for a,b in [((4,4,3),(12,9,11)),((6,6,6),(10,10,10)),((7,7,7),(9,10,9))]:
            for name,e in static.items():
                self.assertFalse(all(max(lo,clo)<min(hi,chi) for lo,hi,clo,chi in
                    zip(a,b,e["from"],e["to"])),name)
        # Rod enters the opaque fixed sleeve; never appears behind the crown.
        self.assertEqual(static["fixed sleeve"]["from"], [6,10,6])
        self.assertEqual(static["fixed sleeve"]["to"], [10,11,10])
        self.assertEqual(rest["moving collar"]["to"][1],10)
        self.assertEqual(rest["moving collar"]["from"][1],rest["pressing die"]["to"][1])
        self.assertEqual(static["hydraulic cylinder"]["from"][1],11)

    def test_press_native_atlas(self):
        path=ROOT/"textures/block/electronics/press_moving.png"
        with Image.open(path) as image:
            self.assertEqual(image.size,(64,32))
            self.assertEqual(image.convert("RGBA").getchannel("A").getextrema(),(255,255))
            # Native head front rectangle, two cyan indicator pixels.
            rgb=image.convert("RGB")
            self.assertEqual(rgb.getpixel((9,9)),(100,220,227))
            self.assertEqual(rgb.getpixel((14,9)),(100,220,227))

    def test_refinery_crystal_sweep_and_window(self):
        body = json.loads((MODELS / "material_refinery.json").read_text(encoding="utf-8"))
        item = json.loads((MODELS / "material_refinery_item.json").read_text(encoding="utf-8"))
        static = {e["name"]:e for e in body["elements"]}
        rest = {e["name"]:e for e in item["elements"]}
        moving = set(rest)-set(static)
        self.assertEqual(moving, {"extractor rod", "seed holder", "molten silicon", "status lamp",
                                  "left heater", "right heater", "temperature display"})
        self.assertFalse(any("paddle" in name or "agitator" in name for name in rest))
        # The stepped crystal has a corner radius sqrt(5), within the chamber.
        import electronics_machine_geometry as geometry
        for part, _, _ in geometry.REFINERY_CRYSTAL:
            _, lo, hi, _, _ = part
            for x in (lo[0], hi[0]):
                for z in (lo[2], hi[2]):
                    self.assertLessEqual((x-8)**2+(z-8)**2, 5)
        self.assertEqual(len(geometry.REFINERY_CRYSTAL), 3)
        a,b=(5,6,5),(11,12,11)
        for name,e in static.items():
            self.assertFalse(all(max(lo,clo)<min(hi,chi) for lo,hi,clo,chi in
                zip(a,b,e["from"],e["to"])),name)
        self.assertEqual(rest["molten silicon"]["to"][1],6)
        self.assertEqual(rest["molten silicon"]["from"],[5,5,6])
        self.assertEqual(rest["molten silicon"]["to"],[11,6,10])
        self.assertEqual(rest["seed holder"]["to"][1],rest["extractor rod"]["from"][1])
        self.assertEqual(rest["extractor rod"]["to"][1],static["vessel crown"]["from"][1])
        self.assertEqual(rest["seed holder"]["from"][1],10)
        self.assertEqual(static["crucible lining"]["to"][1],rest["molten silicon"]["from"][1])
        self.assertEqual(static["crucible lip"]["to"][1],5)
        self.assertEqual(static["crucible rear"]["to"][1],6)
        self.assertEqual(static["crucible left"]["to"][1],6)
        self.assertEqual(static["crucible right"]["to"][1],6)
        self.assertEqual(static["temperature gauge"]["from"][1],13)
        self.assertEqual(static["temperature gauge"]["to"][1],15)
        self.assertEqual(rest["temperature display"]["to"][2], static["temperature gauge"]["from"][2])
        for side in ("left", "right"):
            heater=rest[side+" heater"]
            self.assertTrue(heater["to"][0]<=5 or heater["from"][0]>=11)
        self.assertIn("refinery_chrome",static["left pipe riser"]["faces"]["north"]["texture"])
        self.assertIn("refinery_chrome",static["right pipe riser"]["faces"]["north"]["texture"])
        # The hidden transfer region has a continuous opaque roof over the crystal.
        crown=static["vessel crown"]
        self.assertTrue(crown["from"][0]<=5 and crown["to"][0]>=11)
        self.assertTrue(crown["from"][2]<=5 and crown["to"][2]>=11)
        self.assertEqual(crown["from"][1],12)
        glass=json.loads((MODELS/"material_refinery_glass.json").read_text(encoding="utf-8"))
        self.assertEqual(glass["render_type"],"minecraft:translucent")
        pane=glass["elements"][0]
        self.assertEqual((pane["from"],pane["to"]),([4,4,2],[12,12,3]))
        self.assertEqual(set(pane["faces"]),{"north"})
        self.assertEqual(pane["faces"]["north"]["uv"],[0,0,8,8])
        with Image.open(ROOT/"textures/block/electronics/refinery_glass.png") as image:
            self.assertEqual(image.size,(16,16))
            self.assertEqual(image.getpixel((4,4))[3],32)
            self.assertLess(image.getchannel("A").getextrema()[1],180)
        with Image.open(ROOT/"textures/block/electronics/refinery_moving.png") as image:
            self.assertEqual(image.size,(64,32))
            self.assertEqual(image.getchannel("A").getextrema(),(255,255))
        blockstate=json.loads((ROOT/"blockstates/material_refinery.json").read_text(encoding="utf-8"))
        for facing,angle in (("north",0),("east",90),("south",180),("west",270)):
            variant=blockstate["variants"]["facing="+facing]
            self.assertEqual(variant["type"],"neoforge:composite")
            self.assertEqual([m["y"] for m in variant["models"]],[angle,angle])
            self.assertEqual(len(variant["models"]),2)
        item_model=json.loads((ROOT/"items/material_refinery.json").read_text(encoding="utf-8"))
        self.assertEqual(item_model["model"]["type"],"minecraft:composite")
        self.assertEqual(len(item_model["model"]["models"]),2)

    def test_refinery_mirrored_surfaces(self):
        # Compare actual sampled texels, not merely texture names. Reflection
        # across x=8 reverses U in all six native face projections.
        count = 0
        for name in ("material_refinery", "material_refinery_item", "lithography_machine", "lithography_machine_item"):
            model = json.loads((MODELS / (name+".json")).read_text(encoding="utf8"))
            parts = {(tuple(e["from"]), tuple(e["to"])): e for e in model["elements"]}
            for e in model["elements"]:
                a,b = e["from"],e["to"]
                other = parts[((16-b[0],a[1],a[2]),(16-a[0],b[1],b[2]))]
                for face,value in e["faces"].items():
                    opposite = {"west":"east","east":"west"}.get(face,face)
                    def patch(v):
                        key = v["texture"][1:]
                        path = ROOT/"textures"/(model["textures"][key].split(":",1)[1]+".png")
                        with Image.open(path) as image:
                            scale = image.width / 16
                            return image.convert("RGBA").crop(tuple(round(x*scale) for x in v["uv"]))
                    with self.subTest(model=name,part=e["name"],face=face):
                        self.assertEqual(patch(value).tobytes(),
                            patch(other["faces"][opposite]).transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes())
                    count += 1
        self.assertGreater(count,250)
        with Image.open(ROOT/"textures/block/electronics/refinery_glass.png") as image:
            pane = image.crop((0,0,8,8))
            self.assertEqual(pane.tobytes(),pane.transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes())

    def test_lithography_stage_exposure_and_glass(self):
        body=json.loads((MODELS/"lithography_machine.json").read_text(encoding="utf-8"))
        item=json.loads((MODELS/"lithography_machine_item.json").read_text(encoding="utf-8"))
        static={e["name"]:e for e in body["elements"]}
        rest={e["name"]:e for e in item["elements"]}
        self.assertEqual(set(rest)-set(static),
            {"alignment stage","wafer center","wafer left","wafer right","lithography status"})
        self.assertEqual(rest["alignment stage"]["from"],[4,4,4])
        self.assertEqual(rest["alignment stage"]["to"],[12,5,12])
        # Full swept envelope: translations +/-1 in x,z; no static volume intersection.
        for a,b in (((3,4,3),(13,6,13)),((7.5,5.5,7.5),(8.5,10,8.5))):
            for name,e in static.items():
                self.assertFalse(all(max(lo,clo)<min(hi,chi) for lo,hi,clo,chi in
                    zip(a,b,e["from"],e["to"])),name)
        self.assertEqual(static["objective lens"]["from"][1],10)
        self.assertEqual(rest["wafer center"]["to"][1],5.5)
        # At every extreme the entire 1-unit optical ray falls inside the center wafer.
        for dx in (-1,1):
            for dz in (-1,1):
                self.assertLessEqual(rest["wafer center"]["from"][0]+dx,7.5)
                self.assertGreaterEqual(rest["wafer center"]["to"][0]+dx,8.5)
                self.assertLessEqual(rest["wafer center"]["from"][2]+dz,7.5)
                self.assertGreaterEqual(rest["wafer center"]["to"][2]+dz,8.5)
        glass=json.loads((MODELS/"lithography_machine_glass.json").read_text(encoding="utf-8"))
        self.assertEqual(glass["render_type"],"minecraft:translucent")
        pane=glass["elements"][0]
        self.assertEqual((pane["from"],pane["to"]),([3,4,1],[13,12,2]))
        self.assertEqual(pane["faces"]["north"]["uv"],[0,0,10,8])
        with Image.open(ROOT/"textures/block/electronics/lithography_glass.png") as image:
            self.assertEqual(image.size,(16,16))
            self.assertEqual(image.getpixel((5,4))[3],28)
            front=image.crop((0,0,10,8))
            self.assertEqual(front.tobytes(),front.transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes())
        with Image.open(ROOT/"textures/block/electronics/lithography_moving.png") as image:
            self.assertEqual(image.size,(256,256))
            # Inspect the authored 64x64 surfaces, excluding clipped corners.
            offsets=((128,0),(192,0),(128,64),(192,64),(128,128))
            stages=[[image.getpixel((u+x,v+y)) for y in range(64) for x in range(64)]
                    for u,v in offsets]
            raw=stages[0]
            changed=[{i for i,p in enumerate(stage) if p!=raw[i]} for stage in stages]
            for i in range(1,5):
                self.assertLess(changed[i-1],changed[i])
                self.assertTrue(all(stages[i-1][j]==stages[i][j] for j in changed[i-1]))
            self.assertIn((220,184,121,255),stages[-1])
            self.assertIn((208,230,235,255),stages[-1])
            self.assertIn((37,60,80,255),stages[-1])
            self.assertGreater(len(changed[-1]),500)
            spot=image.crop((96,96,104,104))
            self.assertEqual(spot.getpixel((0,0))[3],0)
            self.assertEqual(spot.getpixel((4,4))[3],255)
            self.assertTrue(any(0<a<255 for a in spot.getchannel("A").tobytes()))
            self.assertEqual(spot.tobytes(),spot.transpose(Image.Transpose.FLIP_LEFT_RIGHT).tobytes())
            # Dark socket has contrast against the metallic rim.
            stage=image.crop((16,0,24,8))
            self.assertLess(sum(stage.getpixel((4,4))[:3]),sum(stage.getpixel((0,0))[:3]))
            with Image.open(ROOT/"textures/block/electronics/material/litho_wafer_top.png") as item_top:
                self.assertEqual(item_top.size,(64,64))
                self.assertEqual(item_top.convert("RGBA").tobytes(),image.crop((128,0,192,64)).tobytes())
        blockstate=json.loads((ROOT/"blockstates/lithography_machine.json").read_text(encoding="utf-8"))
        for facing,angle in (("north",0),("east",90),("south",180),("west",270)):
            variant=blockstate["variants"]["facing="+facing]
            self.assertEqual(variant["type"],"neoforge:composite")
            self.assertEqual([m["y"] for m in variant["models"]],[angle,angle])
        self.assertEqual(json.loads((ROOT/"items/lithography_machine.json").read_text(encoding="utf-8"))["model"]["type"],"minecraft:composite")

    def test_lithography_optical_effect_is_not_an_opaque_post(self):
        # Verify the generated spot lies just above the moving wafer, not inside it.
        java = ROOT.parents[2]/"java/com/cosmocraft/trading_cells/feature/electronics/adapters/output/client"
        mesh = (java/"LithographyMovingGeometry.java").read_text(encoding="utf8")
        renderer = (java/"IndustrialMachineRenderer.java").read_text(encoding="utf8")
        self.assertIn("static final ModelPart SPOT", mesh)
        self.assertIn("static final ModelPart APERTURE", mesh)
        self.assertIn("remapTop",mesh)
        self.assertIn("Set.of(Direction.DOWN)", mesh)
        self.assertIn("Set.of(Direction.UP)", mesh)
        self.assertIn("entityTranslucentEmissive", renderer)
        self.assertIn("LithographyMovingGeometry.SPOT", renderer)
        # A single opaque metal pass must never render the optical ray.
        self.assertNotIn("LithographyMovingGeometry.BEAM, pose, LITHOGRAPHY_METAL", renderer)
        # Shared atlas contains neutral white ray/spot texels, tinted only at submission.
        with Image.open(ROOT/"textures/block/electronics/lithography_moving.png") as image:
            self.assertEqual(image.convert("RGBA").getpixel((18,16)),(255,255,255,255))

    def test_assembler_pick_and_place_clearance(self):
        body=json.loads((MODELS/"electronics_assembler.json").read_text(encoding="utf8"))
        item=json.loads((MODELS/"electronics_assembler_item.json").read_text(encoding="utf8"))
        static={e["name"]:e for e in body["elements"]}
        rest={e["name"]:e for e in item["elements"]}
        self.assertEqual(set(rest)-set(static), {"gantry carriage","nozzle motor","nozzle stem",
            "vacuum tip","assembly pcb","assembly status","reflow strip","left feed component","right feed component"})
        for a,b in (((2.5,11,7),(13.5,13,9)),((3.5,7,7),(12.5,11,9)),((4,6,7),(12,7,8))):
            for name,e in static.items():
                self.assertFalse(all(max(lo,clo)<min(hi,chi) for lo,hi,clo,chi in
                    zip(a,b,e["from"],e["to"])),name)
        self.assertEqual(rest["vacuum tip"]["from"][1]-1,6.5)
        self.assertEqual(rest["vacuum tip"]["to"][1],rest["nozzle stem"]["from"][1])
        self.assertEqual(rest["nozzle stem"]["to"][1],rest["nozzle motor"]["from"][1])
        self.assertEqual(rest["nozzle stem"]["to"][0]-rest["nozzle stem"]["from"][0],1)
        self.assertEqual(rest["vacuum tip"]["to"][0]-rest["vacuum tip"]["from"][0],.5)
        self.assertEqual(rest["assembly pcb"]["to"][1]-rest["assembly pcb"]["from"][1],.5)
        self.assertEqual(rest["assembly pcb"]["from"][1],static["assembly bed"]["to"][1])
        self.assertIn("down",rest["nozzle motor"]["faces"])
        self.assertIn("down",rest["nozzle stem"]["faces"])
        self.assertEqual(rest["assembly pcb"]["to"][1],6)
        self.assertEqual(static["assembly bed"]["to"][1],5.5)
        for side in ("left","right"):
            self.assertEqual(static[side+" feeder"]["to"][1],rest[side+" feed component"]["from"][1])
            self.assertEqual(rest[side+" feed component"]["to"][1]-rest[side+" feed component"]["from"][1],.5)
            feed=rest[side+" feed component"]
            reel=static[side+" reel"]
            self.assertGreater(feed["from"][0],reel["from"][0])
            self.assertLess(feed["to"][0],reel["to"][0])
            self.assertEqual(feed["to"][1],rest["vacuum tip"]["from"][1]-1)
            tip=rest["vacuum tip"]
            self.assertEqual(sum(feed[bound][2] for bound in ("from","to")),
                             sum(tip[bound][2] for bound in ("from","to")))
            self.assertGreaterEqual(tip["from"][2],feed["from"][2])
            self.assertLessEqual(tip["to"][2],feed["to"][2])
            self.assertEqual(static[side+" reel"]["faces"]["north"]["texture"],"#asm_reel_face")
            self.assertEqual(static[side+" feeder"]["faces"]["up"]["texture"],"#asm_feed_top")
        with Image.open(ROOT/"textures/block/electronics/material/asm_chip_top.png") as chip:
            self.assertEqual(chip.size,(16,16))
            self.assertIn((215,181,110,255),[chip.convert("RGBA").getpixel((x,y)) for x in range(16) for y in range(16)])
        with Image.open(ROOT/"textures/block/electronics/assembler_moving.png") as image:
            self.assertEqual(image.size,(128,128))
            self.assertEqual(image.getchannel("A").getextrema(),(255,255))
            with Image.open(ROOT/"textures/block/electronics/material/asm_chip_top.png") as chip:
                self.assertEqual(image.crop((0,64,16,80)).tobytes(),chip.convert("RGBA").tobytes())
            pcb=image.crop((64,64,112,112))
            self.assertIn((215,181,110,255),[pcb.getpixel((x,y)) for x in range(48) for y in range(48)])
            with Image.open(ROOT/"textures/block/electronics/material/asm_pcb_top.png") as top:
                self.assertEqual(top.size,(48,48))
                self.assertEqual(pcb.tobytes(),top.convert("RGBA").tobytes())
        with Image.open(ROOT/"textures/block/electronics/assembler_glass.png") as image:
            self.assertEqual(image.getpixel((6,4))[3],24)
        glass=json.loads((MODELS/"electronics_assembler_glass.json").read_text(encoding="utf8"))
        self.assertEqual(glass["render_type"],"minecraft:translucent")
        blockstate=json.loads((ROOT/"blockstates/electronics_assembler.json").read_text(encoding="utf8"))
        for facing,angle in (("north",0),("east",90),("south",180),("west",270)):
            variant=blockstate["variants"]["facing="+facing]
            self.assertEqual([m["y"] for m in variant["models"]],[angle,angle])

    def test_quantum_synthesis_chamber(self):
        body=json.loads((MODELS/"quantum_synthesizer.json").read_text(encoding="utf8"))
        item=json.loads((MODELS/"quantum_synthesizer_item.json").read_text(encoding="utf8"))
        fixed={e["name"]:e for e in body["elements"]}
        rest={e["name"]:e for e in item["elements"]}
        self.assertEqual(set(rest)-set(fixed),{"quantum core","lower field ring","upper field ring",
            "left field contact","right field contact"})
        core=rest["quantum core"]
        self.assertEqual((core["from"],core["to"]),([6,5,6],[10,9,10]))
        # Entire rotated 4x4 square lies inside the 6x6 clear space.
        radius=2**.5*2
        swept=((8-radius,5,8-radius),(8+radius,10.5,8+radius))
        for name,e in rest.items():
            if name=="quantum core": continue
            self.assertFalse(all(max(lo,clo)<min(hi,chi) for lo,hi,clo,chi in
                zip(*swept,e["from"],e["to"])),name)
        self.assertEqual(rest["lower field ring"]["to"][1],5)
        self.assertGreater(rest["upper field ring"]["from"][1],10.5)
        with Image.open(ROOT/"textures/block/electronics/synthesizer_moving.png") as atlas:
            self.assertEqual(atlas.size,(128,64))
            self.assertEqual(atlas.getchannel("A").getextrema(),(255,255))
            with Image.open(ROOT/"textures/block/electronics/material/q_core_face.png") as art:
                self.assertEqual(atlas.crop((96,32,112,48)).tobytes(),art.convert("RGBA").tobytes())
            with Image.open(ROOT/"textures/block/electronics/material/q_contact_face.png") as art:
                self.assertEqual(atlas.crop((32,32,48,48)).tobytes(),art.convert("RGBA").tobytes())
            with Image.open(ROOT/"textures/block/electronics/material/q_ring_face.png") as art:
                self.assertEqual(atlas.crop((0,32,16,48)).tobytes(),art.convert("RGBA").tobytes())
                self.assertEqual(art.getpixel((7,7)),(38,31,58,255))
                self.assertEqual(art.getpixel((7,1)),(177,215,231,255))
            with Image.open(ROOT/"textures/block/electronics/material/q_core_face.png") as art:
                # Crystal silhouette: pointed tip, wide middle, dark space beside it.
                self.assertEqual(art.getpixel((7,3)),(226,198,255,255))
                self.assertEqual(art.getpixel((3,3)),(28,24,45,255))
                self.assertEqual(art.getpixel((4,7)),(172,110,247,255))
                self.assertEqual(art.getpixel((4,3)),(28,24,45,255))
        for side in ("left","right"):
            contact=rest[side+" field contact"]
            self.assertEqual(contact["to"][2]-contact["from"][2],2)
            self.assertEqual(contact["from"][2]+contact["to"][2],16)
            self.assertEqual(fixed["quantum "+side+" coil"]["faces"]["north"]["texture"],"#q_winding_face")
        self.assertEqual(fixed["quantum control"]["faces"]["north"]["texture"],"#q_console_face")
        self.assertEqual(rest["lower field ring"]["faces"]["up"]["texture"],"#q_ring_face")
        self.assertEqual(rest["upper field ring"]["faces"]["down"]["texture"],"#q_ring_face")
        definition=json.loads((ROOT/"items/quantum_synthesizer.json").read_text(encoding="utf8"))
        self.assertEqual(definition["model"]["model"],"trading_cells:block/electronics/quantum_synthesizer_item")

    def test_synthesis_energy_geometry(self):
        import electronics_machine_geometry as g
        body=json.loads((MODELS/"quantum_synthesizer.json").read_text(encoding="utf8"))
        item=json.loads((MODELS/"quantum_synthesizer_item.json").read_text(encoding="utf8"))
        self.assertEqual(g.SYNTH_BEAM, ((7.875,5,7.875),(8.125,11,8.125)))
        self.assertEqual(len(g.SYNTH_ARCS),6)
        left,right=g.SYNTH_ARCS[:3],g.SYNTH_ARCS[3:]
        self.assertEqual(left[0][0][0],5)
        self.assertEqual(left[-1][1][0],6.5)
        for (lo,hi),(rlo,rhi) in zip(left,right):
            self.assertEqual((rlo,rhi),((16-hi[0],lo[1],lo[2]),(16-lo[0],hi[1],hi[2])))
            self.assertTrue(7.5 <= lo[1] < hi[1] <= 9)
            self.assertTrue(7 <= lo[2] < hi[2] <= 9)
        for a,b in zip(left,left[1:]):
            self.assertEqual(a[1][0],b[0][0])
            self.assertGreater(min(a[1][1],b[1][1]),max(a[0][1],b[0][1]))
        # Effects are render-only; no rest/item geometry or collision additions.
        for model in (body,item):
            self.assertFalse(any("beam" in e["name"] or "arc" in e["name"] for e in model["elements"]))
        with Image.open(ROOT/"textures/block/electronics/synthesizer_moving.png") as atlas:
            ray=atlas.crop((64,32,72,40))
            self.assertEqual(ray.getchannel("A").getextrema(),(255,255))
            self.assertEqual(ray.getpixel((0,3)),(151,86,230,255))
            self.assertEqual(ray.getpixel((3,3)),(250,238,255,255))
        generated=g.synthesizer_java()
        self.assertIn("FIELD_ACTIVE = fieldWithEnergy(false)",generated)
        self.assertIn("FIELD_SURGE = fieldWithEnergy(true)",generated)

    def test_standard_component_assets(self):
        # Check the public standard, translations, models and distinct sprites.
        data=ROOT.parent.parent/"data/trading_cells/tags/item/electronics"
        counts=(6,9,15,6)
        catalog=set()
        sprites=set()
        locales=[json.loads((ROOT/"lang"/(locale+".json")).read_text(encoding="utf8"))
                 for locale in ("en_us","es_es")]
        for tier,count in enumerate(counts):
            values=json.loads((data/("tier_"+str(tier)+".json")).read_text(encoding="utf8"))["values"]
            self.assertEqual(len(values),count)
            for value in values:
                self.assertTrue(value.startswith("#trading_cells:electronics/"))
                name=value.split("/")[-1]
                self.assertNotIn(name,catalog)
                catalog.add(name)
                tag=json.loads((data/(name+".json")).read_text(encoding="utf8"))
                self.assertEqual(tag["values"],["trading_cells:"+name])
                self.assertFalse(tag["replace"])
                for locale in locales:
                    self.assertTrue(locale["item.trading_cells."+name].strip())
                definition=json.loads((ROOT/"items"/(name+".json")).read_text(encoding="utf8"))
                self.assertEqual(definition["model"]["model"],"trading_cells:item/electronics/"+name)
                model=json.loads((ROOT/"models/item/electronics"/(name+".json")).read_text(encoding="utf8"))
                self.assertEqual(model["textures"]["layer0"],"trading_cells:item/electronics/"+name)
                with Image.open(ROOT/"textures/item/electronics"/(name+".png")) as source:
                    image=source.convert("RGBA")
                    self.assertEqual(image.size,(16,16))
                    self.assertEqual(image.getchannel("A").getextrema(),(0,255))
                    self.assertNotIn(image.tobytes(),sprites)
                    sprites.add(image.tobytes())
        self.assertEqual(len(catalog),36)
        self.assertEqual(catalog,{p.stem for p in (ROOT/"textures/item/electronics").glob("*.png")})
        aggregate=json.loads((data/"components.json").read_text(encoding="utf8"))
        self.assertEqual(aggregate["values"],["#trading_cells:electronics/tier_"+str(t) for t in range(4)])

    def test_only_boundary_faces_can_be_culled(self):
        for name,model in models():
            for e in model["elements"]:
                for face,value in e["faces"].items():
                    if "cullface" in value:
                        self.assertEqual(value["cullface"],face)
                        axis=AXES[face][2]
                        high=face in ("south","east","up")
                        self.assertEqual(e["to" if high else "from"][axis],16 if high else 0)

    def test_functional_parts_are_visible_from_front_or_top(self):
        expected = {
            "industrial_press": (("fixed sleeve","north",4),("workpiece","north",6)),
            "industrial_press_item": (("moving collar","north",4),("pressing die","north",8),("workpiece","north",6)),
            "material_refinery": (("crucible lip","north",6),("temperature gauge","north",8),("motor cap","up",16)),
            "material_refinery_item": (("seed holder","north",2),("extractor rod","north",2),("molten silicon","north",6),("temperature gauge","north",8)),
            "lithography_machine": (("objective lens","north",2),("optical chamber back","north",20)),
            "lithography_machine_item": (("objective lens","north",2),("wafer center","north",2),("alignment stage","north",8)),
            "electronics_assembler": (("roof bridge","north",24),("left reel","north",8)),
            "electronics_assembler_item": (("gantry carriage","north",8),("assembly pcb","north",3)),
            "quantum_synthesizer": (("quantum crown","north",24),),
            "quantum_synthesizer_item": (("quantum core","north",16),),
        }
        for name,model in models():
            for part,face,minimum in expected[name]:
                with self.subTest(machine=name,part=part):
                    self.assertGreaterEqual(visible_pixels(model["elements"],part,face),minimum)

    def test_simplified_geometry_budget_and_disjoint_volume(self):
        for name,model in models():
            elements=model["elements"]
            limit = {"material_refinery_item":40,"material_refinery":33,"lithography_machine":22,"lithography_machine_item":27,"electronics_assembler":25,"electronics_assembler_item":34,"quantum_synthesizer":25,"quantum_synthesizer_item":30}.get(name,20)
            self.assertLessEqual(len(elements),limit,name)
            face_limit = {"material_refinery_item":155,"material_refinery":135,"lithography_machine_item":120,"electronics_assembler":125,"electronics_assembler_item":165,"quantum_synthesizer":125,"quantum_synthesizer_item":155}.get(name,110)
            self.assertLessEqual(sum(len(e["faces"]) for e in elements),face_limit,name)
            for i,e in enumerate(elements):
                a,b=e["from"],e["to"]
                self.assertTrue(all(0<=lo<hi<=16 for lo,hi in zip(a,b)))
                for other in elements[:i]:
                    self.assertFalse(all(max(lo,clo)<min(hi,chi) for lo,hi,clo,chi in
                        zip(a,b,other["from"],other["to"])),(name,e["name"],other["name"]))

    def test_opaque_textures_and_exact_panel_padding(self):
        seen=set()
        for name,model in models():
            for e in model["elements"]:
                for face,value in e["faces"].items():
                    key=value["texture"][1:]
                    if key in seen:
                        continue
                    seen.add(key)
                    path=ROOT/"textures"/(model["textures"][key].split(":",1)[1]+".png")
                    with Image.open(path) as source:
                        image=source.convert("RGBA")
                        self.assertEqual(image.size,{"litho_wafer_top":(64,64),"asm_pcb_top":(48,48)}.get(key,(16,16)))
                        self.assertEqual(image.getchannel("A").getextrema(),(255,255))
                        if key.startswith("panel_"):
                            u,v,w,h=value["uv"]
                            self.assertEqual((u,v),(0,0))
                            for y in range(16):
                                for x in range(16):
                                    self.assertEqual(image.getpixel((x,y)),
                                        image.getpixel((min(x,w-1),min(y,h-1))))
        actual={p.stem for p in (ROOT/"textures/block/electronics/material").glob("*.png")}
        self.assertEqual(actual,seen | {"chassis"})

if __name__ == "__main__":
    unittest.main()
