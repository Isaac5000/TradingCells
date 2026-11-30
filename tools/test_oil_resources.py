import json
import itertools
import unittest
from PIL import Image
from generate_oil_resources import ROOT, assets

class OilResourcesTest(unittest.TestCase):
    def test_regeneration(self):
        for path, expected in assets():
            with Image.open(path) as actual:
                self.assertEqual(actual.size, expected.size)
                self.assertEqual(actual.convert('RGBA').tobytes(), expected.tobytes())

    def test_fluid_tile_and_animation(self):
        for name, size in [('crude_oil_still', 16), ('crude_oil_flow', 32)]:
            path = ROOT / 'block/oil' / (name + '.png')
            with Image.open(path) as image:
                self.assertEqual(image.size, (size, size * 8))
                self.assertEqual(image.getchannel('A').getextrema(), (255, 255))
                frames = [image.crop((0, i*size, size, (i+1)*size)) for i in range(8)]
                self.assertGreater(len({frame.tobytes() for frame in frames}), 4)
                for frame in frames:
                    self.assertLessEqual(frame.getchannel('R').getextrema()[1], 50)
                    for y in range(size):
                        self.assertLessEqual(abs(frame.getpixel((0,y))[0]-frame.getpixel((size-1,y))[0]), 12)
                    for x in range(size):
                        self.assertLessEqual(abs(frame.getpixel((x,0))[0]-frame.getpixel((x,size-1))[0]), 12)
            self.assertEqual(json.loads(path.with_suffix('.png.mcmeta').read_text())['animation']['frametime'], 5)

    def test_bucket_silhouette(self):
        with Image.open(ROOT / 'item/crude_oil_bucket.png') as im:
            self.assertEqual(im.size, (16,16))
            self.assertEqual(im.getbbox(), (2,1,14,15))
            self.assertEqual(im.getpixel((5,8)), (255,255,255,255))
            self.assertEqual(im.getpixel((3,7)), (216,216,216,255))
            self.assertEqual(im.getpixel((7,14)), (53,53,53,255))
            self.assertEqual(im.getpixel((5,4)), (89,69,54,255))

    def test_creative_reservoir_resources(self):
        assets_root = ROOT.parent
        definition = json.loads((assets_root/'items/oil_bedrock.json').read_text(encoding='utf8'))
        self.assertEqual(definition['model']['model'], 'trading_cells:block/oil_bedrock')
        self.assertTrue((assets_root/'models/block/oil_bedrock.json').is_file())
        data = assets_root.parent.parent/'data/trading_cells'
        self.assertFalse((data/'loot_table/blocks/oil_bedrock.json').exists())
        self.assertFalse((data/'recipe/oil_bedrock.json').exists())

    def test_reservoir_pack_overlay(self):
        model=json.loads((ROOT.parent/'models/block/oil_bedrock.json').read_text(encoding='utf8'))
        self.assertEqual(model['textures']['base'], 'minecraft:block/bedrock')
        self.assertEqual(model['textures']['particle'], 'minecraft:block/bedrock')
        self.assertEqual(model['render_type'], 'minecraft:cutout')
        self.assertEqual(len(model['elements']), 2)
        base, overlay = model['elements']
        self.assertEqual((base['from'],base['to']),([0,0,0],[16,16,16]))
        self.assertEqual(set(base['faces']), {'up','down','north','south','east','west'})
        self.assertEqual({f['texture'] for f in base['faces'].values()},{'#base'})
        self.assertEqual(set(overlay['faces']), {'up'})
        self.assertEqual(overlay['from'], [0,16.01,0])
        self.assertEqual(overlay['to'], [16,16.01,16])
        self.assertEqual(overlay['faces']['up']['cullface'],'up')
        self.assertEqual(overlay['faces']['up']['texture'],'#oil')
        with Image.open(ROOT/'block/oil/oil_bedrock.png') as image:
            self.assertEqual(image.size,(16,16))
            alpha=image.getchannel('A')
            self.assertEqual(set(alpha.tobytes()),{0,255})
            self.assertEqual(alpha.getpixel((0,0)),0)
            self.assertEqual(alpha.getpixel((8,8)),255)
            self.assertGreater(alpha.tobytes().count(0),128)

    def test_drill_model_geometry(self):
        from generate_oil_drill import ASSETS, JAVA, model, geometry, sprite, TEXTURES
        path = ASSETS / 'models/block/oil_drill.json'
        actual = json.loads(path.read_text(encoding='utf8'))
        self.assertEqual(actual, json.loads(json.dumps(model())))
        self.assertEqual(JAVA.read_text(encoding='utf8'), geometry())
        elements = actual['elements']
        self.assertEqual(len(elements), 12)
        self.assertLessEqual(sum(len(e['faces']) for e in elements), 72)
        for e in elements:
            self.assertTrue(all(0 <= a < b <= 16 for a,b in zip(e['from'],e['to'])))
        for a,b in itertools.combinations(elements,2):
            self.assertFalse(all(max(x,y)<min(z,w) for x,y,z,w in zip(
                a['from'],b['from'],a['to'],b['to'])), (a['name'],b['name']))
        names = {e['name']:e for e in elements}
        self.assertEqual(names['control panel']['faces']['north']['texture'],'#console')
        # The four bearing pieces surround an 8x8 central bore.
        for e in elements:
            self.assertFalse(e['from'][0] < 12 and e['to'][0] > 4
                             and e['from'][2] < 12 and e['to'][2] > 4)
        for name in ('left bearing','right bearing','front bearing','rear bearing'):
            self.assertEqual(names[name]['to'][1],5)
        for material,texture in TEXTURES.items():
            with Image.open(ROOT/'block/oil'/(texture+'.png')) as actual:
                self.assertEqual(actual.size,(16,16))
                self.assertEqual(actual.getchannel('A').getextrema(),(255,255))
                self.assertEqual(actual.convert('RGBA').tobytes(),sprite(material).tobytes())
        # The world and inventory use the same model.
        definition = json.loads((ASSETS/'items/oil_drill.json').read_text(encoding='utf8'))
        self.assertEqual(definition['model']['model'],'trading_cells:block/oil_drill')
        states = json.loads((ASSETS/'blockstates/oil_drill.json').read_text(encoding='utf8'))['variants']
        self.assertEqual({k:v['y'] for k,v in states.items()},
                         {'facing=north':0,'facing=east':90,'facing=south':180,'facing=west':270})
        for v in states.values():
            self.assertEqual(v['model'],'trading_cells:block/oil_drill')

    def test_oil_rig_parts(self):
        assets = ROOT.parent
        ids = ('oil_rig_frame','oil_rig_motor','oil_rig_energy_port','oil_rig_output_port')
        lang = json.loads((assets/'lang/es_es.json').read_text(encoding='utf8'))
        for name in ids:
            definition = json.loads((assets/'items'/(name+'.json')).read_text(encoding='utf8'))
            self.assertEqual(definition['model']['model'], 'trading_cells:block/'+name)
            self.assertTrue(lang['block.trading_cells.'+name])
            self.assertTrue((assets/'models/block'/(name+'.json')).is_file())
        frame = json.loads((assets/'models/block/oil_rig_frame.json').read_text(encoding='utf8'))
        self.assertEqual(len(frame['elements']),5)
        states = json.loads((assets/'blockstates/oil_rig_frame.json').read_text(encoding='utf8'))['multipart']
        self.assertEqual(len(states),6)
        self.assertEqual({next(iter(e['when'])) for e in states[2:]},{'north','east','south','west'})
        self.assertEqual(states[0]['when'], {'up':'true'})
        self.assertEqual(states[1]['when'], {'up':'false'})
        cap = json.loads((assets/'models/block/oil_rig_frame_cap.json').read_text(encoding='utf8'))
        self.assertEqual(cap['elements'][0]['to'], [10,5,10])
        self.assertNotIn('cullface',cap['elements'][0]['faces']['up'])
        post = json.loads((assets/'models/block/oil_rig_frame_post.json').read_text(encoding='utf8'))
        self.assertEqual(post['elements'][0]['to'], [10,16,10])
        for a,b in itertools.combinations(frame['elements'],2):
            self.assertFalse(all(max(x,y)<min(z,w) for x,y,z,w in zip(
                a['from'],b['from'],a['to'],b['to'])))
        motor = json.loads((assets/'models/block/oil_rig_motor.json').read_text(encoding='utf8'))
        for e in motor['elements']:
            self.assertTrue(all(0 <= a < b <= 16 for a,b in zip(e['from'],e['to'])))
        for a,b in itertools.combinations(motor['elements'],2):
            self.assertFalse(all(max(x,y)<min(z,w) for x,y,z,w in zip(
                a['from'],b['from'],a['to'],b['to'])))
        for name in ('rig_energy','rig_output','rig_shaft'):
            with Image.open(ROOT/'block/oil'/(name+'.png')) as image:
                self.assertEqual(image.size, (64,64) if name=='rig_shaft' else (16,16))
        self.assertEqual(lang['gui.trading_cells.multiblock.layer'].count('%s'),2)

    def test_spanish_localization(self):
        lang=json.loads((ROOT.parent/'lang/es_es.json').read_text(encoding='utf8'))
        for key, value in lang.items():
            self.assertNotIn('\ufffd', value, key)
            self.assertNotIn('?', value, key)
        self.assertEqual(lang['block.trading_cells.crude_oil'], 'Petr\u00f3leo crudo')
        self.assertEqual(lang['block.trading_cells.oil_bedrock'], 'Roca base petrol\u00edfera')
        self.assertEqual(lang['item.trading_cells.analog_microchip'], 'Microchip anal\u00f3gico')
        self.assertEqual(lang['item.trading_cells.navigation_module'], 'M\u00f3dulo de navegaci\u00f3n')
        self.assertEqual(lang['message.trading_cells.oil_drill.status'].count('%s'), 6)
        self.assertEqual(lang['jade.trading_cells.oil_storage'], 'Crudo: %s/%s mB')
        en=json.loads((ROOT.parent/'lang/en_us.json').read_text(encoding='utf8'))
        self.assertEqual(en['jade.trading_cells.oil_storage'], 'Oil: %s/%s mB')

if __name__ == '__main__':
    unittest.main()
