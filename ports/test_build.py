"""Check that the client test adapter never sees an unfinished build."""
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch
import build


class PublishTests(unittest.TestCase):
    def test_publish(self):
        with TemporaryDirectory() as tmp:
            kit=Path(tmp)
            marker=kit/'latest.txt'
            marker.write_text('old','utf8')
            target=kit/'out'/'mod.jar'
            target.parent.mkdir()
            target.write_bytes(b'old')
            def previous():
                self.assertEqual(marker.read_text('utf8'),'old')
                self.assertEqual(target.read_bytes(),b'old')

            def pack(candidate,*args):
                self.assertNotEqual(target,candidate)
                candidate.write_bytes(b'new')
                previous()
                if fail:raise ValueError('fixture')
                return candidate

            with patch.multiple(build,devdir=lambda *a:kit,OUT=target.parent,jar_name=lambda *a:target.name,
                                build_cp=lambda *a:[],java_sources=lambda *a:[],compile_src=lambda *a:kit/'classes',
                                configs=lambda:{'game':{'java':17}},writejar=lambda p,it:p.write_bytes(b'named'),
                                tiny_map=lambda *a:None,resources=lambda *a:[],package=pack):
                build.build('game','fabric',compile_only=True)
                previous()
                fail=True
                with self.assertRaises(ValueError):
                    build.build('game','fabric')
                previous()
                fail=False
                self.assertEqual(build.build('game','fabric'),target)
                self.assertEqual(target.read_bytes(),b'new')
                self.assertEqual((Path(marker.read_text('utf8'))/'named.jar').read_bytes(),b'named')
                self.assertEqual(list(target.parent.iterdir()),[target])


if __name__=='__main__':
    unittest.main()
