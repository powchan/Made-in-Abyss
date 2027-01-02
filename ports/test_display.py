"""The test launcher must use only a valid setting in a newly created test profile."""
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from client_check import configure_display
from fetch import configs


class DisplayTests(unittest.TestCase):
    def test_by_fml_version(self):
        for v,game in configs().items():
            if not game.get('forge'):
                continue
            fml=int(game['forge'].split('.')[0])
            key='splashscreen' if fml<=46 else 'earlyWindowControl'
            with self.subTest(game=v,forge=game['forge']), TemporaryDirectory() as temp:
                target=Path(temp)/'config'
                configure_display(target,v,'forge')
                self.assertEqual((target/'fml.toml').read_text('utf8'),key+'=false\n')

    def test_no_forge_config_on_fabric(self):
        with TemporaryDirectory() as temp:
            target=Path(temp)/'config'
            configure_display(target,'1.19','fabric')
            self.assertFalse(target.exists())

    def test_config_already_exists(self):
        with TemporaryDirectory() as temp:
            target=Path(temp)/'config'
            target.mkdir()
            note=target/'fml.toml'
            note.write_text('# existing','utf8')
            with self.assertRaises(FileExistsError):
                configure_display(target,'1.20.1','forge')
            self.assertEqual(note.read_text('utf8'),'# existing')


if __name__=='__main__':
    unittest.main()
